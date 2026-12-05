package com.velocity.kmpwinget.data.datasource

import com.sun.jna.platform.win32.Advapi32Util
import com.sun.jna.platform.win32.WinReg
import com.velocity.kmpwinget.domain.model.Package
import com.velocity.kmpwinget.platform.WindowsFileActions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Runs the uninstall command registered in Windows Add/Remove Programs and, as a
 * last resort, removes the orphaned uninstall entry and install folder.
 *
 * This is what lets the app uninstall local packages that WinGet cannot resolve,
 * such as store-less games and vendor installers. Every destructive step is only
 * reached after the user explicitly opts into the force-remove fallback, and file
 * deletions are moved to the Recycle Bin.
 */
object NativeUninstaller {

    data class Result(
        val success: Boolean,
        val attempted: Boolean,
        val log: String
    )

    private val successExitCodes = setOf(0, 1605, 1641, 3010)
    private val protectedSegmentNames = setOf(
        "windows", "system32", "syswow64", "winsxs", "driverstore",
        "system volume information", "\$recycle.bin", "recovery", "boot", "efi"
    )
    private val protectedRoots = setOf(
        "c:\\", "c:\\program files", "c:\\program files (x86)",
        "c:\\programdata", "c:\\windows", "c:\\users"
    )

    suspend fun uninstall(pkg: Package): Result = withContext(Dispatchers.IO) {
        val quietCommand = pkg.quietUninstallString?.trim().orEmpty()
        val rawCommand = quietCommand.ifBlank { pkg.uninstallString?.trim().orEmpty() }

        if (rawCommand.isBlank()) {
            return@withContext Result(
                success = false,
                attempted = false,
                log = "No uninstall command is registered for this application."
            )
        }

        val command = prepareCommand(rawCommand, preferQuiet = quietCommand.isNotBlank())
        if (command.isEmpty()) {
            return@withContext Result(
                success = false,
                attempted = true,
                log = "The registered uninstall command could not be parsed."
            )
        }

        val log = StringBuilder()
        log.appendLine("Command: ${command.joinToString(" ")}")

        try {
            val process = ProcessBuilder(command)
                .redirectErrorStream(true)
                .start()

            val reader = Thread {
                try {
                    process.inputStream.bufferedReader().useLines { lines ->
                        lines.forEach { line ->
                            if (line.isNotBlank() && log.length < 60_000) {
                                log.appendLine(line)
                            }
                        }
                    }
                } catch (_: Throwable) {}
            }
            reader.start()

            val finished = process.waitFor(15, TimeUnit.MINUTES)
            if (!finished) {
                process.destroyForcibly()
                return@withContext Result(
                    success = false,
                    attempted = true,
                    log = log.appendLine("The uninstaller timed out after 15 minutes.").toString()
                )
            }

            reader.join(3_000)
            val exitCode = process.exitValue()
            val success = exitCode in successExitCodes ||
                log.contains("successfully", ignoreCase = true)

            log.appendLine("Exit code: $exitCode")
            Result(success = success, attempted = true, log = log.toString())
        } catch (e: Exception) {
            Result(
                success = false,
                attempted = true,
                log = log.appendLine("Failed to run the uninstaller: ${e.message}").toString()
            )
        }
    }

    suspend fun forceRemove(pkg: Package): Result = withContext(Dispatchers.IO) {
        val log = StringBuilder()
        var removedSomething = false

        val registryTarget = registryTargetFor(pkg.id)
        if (registryTarget != null) {
            val (hKey, basePath, subKey) = registryTarget
            if (subKey.isNotBlank()) {
                val fullPath = "$basePath\\$subKey"
                try {
                    if (Advapi32Util.registryKeyExists(hKey, fullPath)) {
                        Advapi32Util.registryDeleteKey(hKey, fullPath)
                        removedSomething = true
                        log.appendLine("Removed the uninstall entry for ${pkg.name}.")
                    } else {
                        log.appendLine("The uninstall entry was already gone.")
                    }
                } catch (e: Throwable) {
                    log.appendLine("Could not remove the uninstall entry: ${e.message}")
                }
            }
        }

        val installLocation = pkg.installLocation
            ?.trim()
            ?.trim('"')
            ?.takeIf { it.isNotBlank() }

        if (installLocation != null) {
            val directory = File(installLocation)
            if (!directory.exists()) {
                log.appendLine("The install folder no longer exists.")
            } else if (!isSafeToTrash(directory)) {
                log.appendLine("Skipped the install folder because it is a protected location: $installLocation")
            } else {
                val result = WindowsFileActions.moveToTrash(directory.absolutePath)
                if (result.isSuccess) {
                    removedSomething = true
                    log.appendLine("Moved the install folder to the Recycle Bin: $installLocation")
                } else {
                    log.appendLine(
                        "Could not move the install folder: ${result.exceptionOrNull()?.message ?: "unknown error"}"
                    )
                }
            }
        }

        if (!removedSomething) {
            log.appendLine("No removable install entry or folder was found.")
        }

        Result(success = removedSomething, attempted = true, log = log.toString())
    }

    private fun prepareCommand(raw: String, preferQuiet: Boolean): List<String> {
        val parts = splitCommandLine(raw)
        if (parts.isEmpty()) return emptyList()

        val executable = parts.first()
        val args = parts.drop(1).toMutableList()

        if (!executable.endsWith("msiexec.exe", ignoreCase = true)) {
            return listOf(executable) + args
        }

        // MsiExec uninstall strings are often written as /I{GUID}; /X is the uninstall verb.
        args.replaceAll { arg ->
            when {
                arg.startsWith("/I", ignoreCase = true) -> "/X" + arg.substring(2)
                arg.startsWith("-I", ignoreCase = true) -> "/X" + arg.substring(2)
                else -> arg
            }
        }
        if (args.none { it.equals("/qn", ignoreCase = true) || it.equals("-qn", ignoreCase = true) }) {
            args += "/qn"
        }
        if (args.none { it.equals("/norestart", ignoreCase = true) || it.equals("-norestart", ignoreCase = true) }) {
            args += "/norestart"
        }

        // A quiet command may already carry a UI level; keep the first one.
        return listOf(executable) + args
    }

    private fun splitCommandLine(raw: String): List<String> {
        val command = raw.trim()
        if (command.isEmpty()) return emptyList()

        if (command.startsWith("\"")) {
            val end = command.indexOf('"', startIndex = 1)
            if (end > 1) {
                val executable = command.substring(1, end)
                val rest = command.substring(end + 1).trim()
                return listOf(executable) + splitArguments(rest)
            }
        }

        val exeEnd = Regex("\\.exe", RegexOption.IGNORE_CASE).find(command)?.range?.last?.plus(1)
        if (exeEnd != null) {
            val executable = command.substring(0, exeEnd).trim()
            val rest = command.substring(exeEnd).trim()
            return listOf(executable) + splitArguments(rest)
        }

        return splitArguments(command)
    }

    private fun splitArguments(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()

        val args = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false

        raw.forEach { ch ->
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch.isWhitespace() && !inQuotes -> {
                    if (current.isNotEmpty()) {
                        args += current.toString()
                        current.clear()
                    }
                }
                else -> current.append(ch)
            }
        }
        if (current.isNotEmpty()) args += current.toString()
        return args
    }

    private fun registryTargetFor(packageId: String): Triple<WinReg.HKEY, String, String>? {
        val machineX64 = "ARP\\Machine\\X64\\"
        val machineX86 = "ARP\\Machine\\X86\\"
        val user = "ARP\\User\\"

        return when {
            packageId.startsWith(machineX64, ignoreCase = true) -> Triple(
                WinReg.HKEY_LOCAL_MACHINE,
                "SOFTWARE\\Microsoft\\Windows\\CurrentVersion\\Uninstall",
                packageId.substring(machineX64.length)
            )
            packageId.startsWith(machineX86, ignoreCase = true) -> Triple(
                WinReg.HKEY_LOCAL_MACHINE,
                "SOFTWARE\\WOW6432Node\\Microsoft\\Windows\\CurrentVersion\\Uninstall",
                packageId.substring(machineX86.length)
            )
            packageId.startsWith(user, ignoreCase = true) -> Triple(
                WinReg.HKEY_CURRENT_USER,
                "Software\\Microsoft\\Windows\\CurrentVersion\\Uninstall",
                packageId.substring(user.length)
            )
            else -> null
        }
    }

    private fun isSafeToTrash(directory: File): Boolean {
        val path = try {
            directory.canonicalPath
        } catch (_: Throwable) {
            return false
        }
        val trimmed = path.trimEnd('\\').lowercase()
        if (trimmed in protectedRoots) return false
        if (Regex("^[a-z]:\\\\?$").matches(trimmed)) return false

        val segments = trimmed.split('\\').filter { it.isNotBlank() }
        if (segments.size < 2) return false
        if (segments.any { it in protectedSegmentNames }) return false

        return directory.isDirectory
    }
}
