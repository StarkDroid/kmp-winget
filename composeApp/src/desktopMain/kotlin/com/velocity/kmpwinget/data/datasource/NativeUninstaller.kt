package com.velocity.kmpwinget.data.datasource

import com.sun.jna.platform.win32.Advapi32Util
import com.sun.jna.platform.win32.WinReg
import com.velocity.kmpwinget.domain.model.Package
import com.velocity.kmpwinget.domain.model.UninstallAssessment
import com.velocity.kmpwinget.domain.model.UninstallSupport
import com.velocity.kmpwinget.domain.service.PackageDeduplicator
import com.velocity.kmpwinget.platform.WindowsFileActions
import com.velocity.kmpwinget.platform.WindowsHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object NativeUninstaller {

    data class Result(
        val success: Boolean,
        val attempted: Boolean,
        val log: String
    )

    data class Resolved(
        val assessment: UninstallAssessment,
        val entries: List<Package>
    )

    internal data class RegistryTarget(
        val hKey: WinReg.HKEY,
        val hiveName: String,
        val hiveArgument: String,
        val basePath: String,
        val subKey: String
    ) {
        val fullPath: String
            get() = "$basePath\\$subKey"

        val identity: String
            get() = "$hiveArgument|$basePath|$subKey".lowercase()
    }

    private val successExitCodes = setOf(0, 1605, 1641, 3010)
    private val protectedSegmentNames = setOf(
        "windows", "system32", "syswow64", "winsxs", "driverstore",
        "system volume information", "\$recycle.bin", "recovery", "boot", "efi"
    )
    private val protectedRoots = setOf(
        "c:\\", "c:\\program files", "c:\\program files (x86)",
        "c:\\programdata", "c:\\windows", "c:\\users"
    )

    suspend fun resolve(pkg: Package): Resolved = withContext(Dispatchers.IO) {
        val entries = resolveRegistryEntries(pkg)
        Resolved(assessment = assessPackage(pkg, entries), entries = entries)
    }

    internal fun assessPackage(pkg: Package, entries: List<Package>): UninstallAssessment {
        val canForceRemove = entries.isNotEmpty() || registryTargetFor(pkg.id) != null
        val isArpBacked = pkg.id.startsWith("ARP\\", ignoreCase = true) ||
            !pkg.uninstallString.isNullOrBlank() ||
            !pkg.quietUninstallString.isNullOrBlank() ||
            !pkg.installLocation.isNullOrBlank() ||
            entries.isNotEmpty()
        if (!isArpBacked) {
            return UninstallAssessment(support = UninstallSupport.REGISTERED)
        }

        if (usableUninstallerPackage(pkg, entries) != null) {
            return UninstallAssessment(
                support = UninstallSupport.REGISTERED,
                canForceRemove = canForceRemove
            )
        }

        val ownRaw = rawUninstallCommand(pkg)
        val ownCommandMissing = ownRaw != null && isMissingExecutable(ownRaw)
        val anyInstallDirExists = installLocationFile(pkg)?.exists() == true ||
            entries.any { installLocationFile(it)?.exists() == true }
        val entryAssessments = entries.map { assessSingle(it) }
        val hasToolboxEntry = entries.any { entry ->
            isToolboxKey(entry) && assessSingle(entry).support == UninstallSupport.TOOLBOX_MANAGED
        }

        if (ownRaw != null) {
            if (!ownCommandMissing) {
                return UninstallAssessment(
                    support = UninstallSupport.REGISTERED,
                    canForceRemove = canForceRemove
                )
            }
            return when {
                hasToolboxEntry -> toolboxAssessment(canForceRemove)
                anyInstallDirExists -> brokenAssessment(canForceRemove)
                else -> staleAssessment(canForceRemove)
            }
        }

        return when {
            entries.any { isJetBrainsToolboxManaged(it) } || isToolboxKey(pkg) ->
                toolboxAssessment(canForceRemove)
            entryAssessments.isNotEmpty() && entryAssessments.all { it.support == UninstallSupport.STALE_REGISTRATION } ->
                staleAssessment(canForceRemove)
            isJetBrainsToolboxManaged(pkg) ->
                toolboxAssessment(canForceRemove)
            entryAssessments.any { it.support == UninstallSupport.BROKEN_UNINSTALLER } || anyInstallDirExists ->
                brokenAssessment(canForceRemove)
            else -> noUninstallerAssessment(canForceRemove)
        }
    }

    internal fun assessSingle(pkg: Package): UninstallAssessment {
        val raw = rawUninstallCommand(pkg)
        val canForceRemove = registryTargetFor(pkg.id) != null
        if (raw == null) {
            return if (isJetBrainsToolboxManaged(pkg)) {
                toolboxAssessment(canForceRemove)
            } else {
                noUninstallerAssessment(canForceRemove)
            }
        }
        if (isMissingExecutable(raw)) {
            return if (installLocationFile(pkg)?.exists() == true) {
                brokenAssessment(canForceRemove)
            } else {
                staleAssessment(canForceRemove)
            }
        }
        return UninstallAssessment(
            support = UninstallSupport.REGISTERED,
            canForceRemove = canForceRemove
        )
    }

    private fun staleAssessment(canForceRemove: Boolean) = UninstallAssessment(
        support = UninstallSupport.STALE_REGISTRATION,
        headline = "Leftover uninstall entry",
        summary = "The registered uninstaller and install folder no longer exist. Uninstall will " +
            "back up and remove this stale Windows uninstall entry.",
        canForceRemove = canForceRemove
    )

    private fun toolboxAssessment(canForceRemove: Boolean) = UninstallAssessment(
        support = UninstallSupport.TOOLBOX_MANAGED,
        headline = "Managed by JetBrains Toolbox",
        summary = "JetBrains Toolbox manages this app without a Windows uninstaller. Tick " +
            "\"Force-remove this app\" below, then confirm Uninstall to back up and remove its " +
            "Windows uninstall entries and move the install folder to the Recycle Bin. If " +
            "JetBrains Toolbox is installed, also remove the app there so it is not restored.",
        forceRemoveRecommended = true,
        canForceRemove = canForceRemove
    )

    private fun noUninstallerAssessment(canForceRemove: Boolean) = UninstallAssessment(
        support = UninstallSupport.NO_UNINSTALLER,
        headline = "No uninstaller registered",
        summary = "This app has no registered Windows uninstaller. Tick \"Force-remove this app\" " +
            "below, then confirm Uninstall to back up and remove its uninstall entry and move the " +
            "install folder to the Recycle Bin.",
        forceRemoveRecommended = true,
        canForceRemove = canForceRemove
    )

    private fun brokenAssessment(canForceRemove: Boolean) = UninstallAssessment(
        support = UninstallSupport.BROKEN_UNINSTALLER,
        headline = "Uninstaller missing",
        summary = "The registered uninstaller file is missing, but the install folder still " +
            "exists. Tick \"Force-remove this app\" below, then confirm Uninstall to back up and " +
            "remove the uninstall entry and move the install folder to the Recycle Bin.",
        forceRemoveRecommended = true,
        canForceRemove = canForceRemove
    )

    internal fun nativeTarget(pkg: Package, entries: List<Package>): Package? =
        usableUninstallerPackage(pkg, entries)

    private fun usableUninstallerPackage(pkg: Package, entries: List<Package>): Package? {
        if (hasUsableUninstaller(pkg)) return pkg
        return entries.firstOrNull { hasUsableUninstaller(it) }
    }

    private fun hasUsableUninstaller(pkg: Package): Boolean {
        val raw = rawUninstallCommand(pkg) ?: return false
        return !isMissingExecutable(raw)
    }

    private fun isMissingExecutable(rawCommand: String): Boolean {
        val path = WindowsRegistryCleaner.extractExecutablePath(rawCommand) ?: return false
        return !File(path).exists()
    }

    private fun rawUninstallCommand(pkg: Package): String? =
        pkg.quietUninstallString?.trim().takeUnless { it.isNullOrBlank() }
            ?: pkg.uninstallString?.trim().takeUnless { it.isNullOrBlank() }

    private fun installLocationFile(pkg: Package): File? {
        val raw = pkg.installLocation
            ?.trim()
            ?.trim('"')
            ?.takeIf { it.isNotBlank() }
            ?: return null
        return File(WindowsRegistryCleaner.expandEnvironmentVariables(raw))
    }

    private fun isToolboxKey(pkg: Package): Boolean =
        pkg.id.substringAfterLast('\\').contains("JetBrains Toolbox", ignoreCase = true)

    private fun isJetBrainsToolboxManaged(pkg: Package): Boolean {
        if (isToolboxKey(pkg)) return true
        val publisher = pkg.publisher.orEmpty()
        return publisher.contains("JetBrains", ignoreCase = true) &&
            rawUninstallCommand(pkg) == null
    }

    private suspend fun resolveRegistryEntries(pkg: Package): List<Package> {
        val byIdentity = linkedMapOf<String, Package>()

        fun add(entry: Package) {
            if (!entry.id.startsWith("ARP\\", ignoreCase = true)) return
            val target = registryTargetFor(entry.id) ?: return
            if (!byIdentity.containsKey(target.identity)) {
                byIdentity[target.identity] = entry
            }
        }

        if (pkg.id.startsWith("ARP\\", ignoreCase = true)) add(pkg)

        val arpScan = try {
            WindowsRegistryScanner.scanInstalledApps()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            emptyList()
        }

        arpScan.filter { matchesDirectly(pkg, it) }.forEach(::add)

        val pkgNorm = PackageDeduplicator.normalizeName(pkg.name)
        if (pkgNorm.length >= 3) {
            arpScan.filter { entry ->
                val target = registryTargetFor(entry.id) ?: return@filter false
                !byIdentity.containsKey(target.identity) &&
                    PackageDeduplicator.normalizeName(entry.name) == pkgNorm &&
                    assessSingle(entry).support != UninstallSupport.REGISTERED
            }.forEach(::add)
        }

        return byIdentity.values.toList()
    }

    private fun matchesDirectly(pkg: Package, entry: Package): Boolean {
        if (!pkg.uninstallString.isNullOrBlank() &&
            pkg.uninstallString.trim().equals(entry.uninstallString?.trim(), ignoreCase = true)
        ) return true
        if (!pkg.quietUninstallString.isNullOrBlank() &&
            pkg.quietUninstallString.trim().equals(entry.quietUninstallString?.trim(), ignoreCase = true)
        ) return true
        if (!pkg.installLocation.isNullOrBlank() &&
            normalizePath(pkg.installLocation) == normalizePath(entry.installLocation)
        ) return true

        val pkgName = PackageDeduplicator.normalizeName(pkg.name)
        val entryName = PackageDeduplicator.normalizeName(entry.name)
        if (pkgName.length < 3 || pkgName != entryName) return false
        return pkg.version.isNotBlank() &&
            entry.version.isNotBlank() &&
            pkg.version.equals(entry.version, ignoreCase = true)
    }

    private fun normalizePath(path: String?): String {
        val trimmed = path?.trim()?.trim('"').orEmpty()
        if (trimmed.isEmpty()) return ""
        return WindowsRegistryCleaner.expandEnvironmentVariables(trimmed)
            .replace('/', '\\')
            .trimEnd('\\')
            .lowercase()
    }

    suspend fun uninstall(pkg: Package, interactive: Boolean = false): Result = withContext(Dispatchers.IO) {
        val quietCommand = pkg.quietUninstallString?.trim().orEmpty()
        val regularCommand = pkg.uninstallString?.trim().orEmpty()
        val rawCommand = if (interactive) {
            regularCommand.ifBlank { quietCommand }
        } else {
            quietCommand.ifBlank { regularCommand }
        }

        if (rawCommand.isBlank()) {
            return@withContext Result(
                success = false,
                attempted = false,
                log = "No uninstall command is registered for this application."
            )
        }

        val command = prepareCommand(rawCommand, interactive = interactive)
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
            val result = ProcessRunner.runStreaming(
                command = command,
                timeoutMs = if (interactive) {
                    ProcessRunner.INSTALL_TIMEOUT_MS
                } else {
                    15 * 60 * 1000L
                },
                waitForProcessTree = true,
                onLine = { line ->
                    if (log.length < 60_000) log.appendLine(line)
                }
            )

            if (result.timedOut) {
                log.appendLine("The uninstaller timed out and was stopped.")
                return@withContext Result(success = false, attempted = true, log = log.toString())
            }

            val exitCode = result.exitCode ?: -1
            log.appendLine("Exit code: $exitCode")
            Result(success = exitCode in successExitCodes, attempted = true, log = log.toString())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result(
                success = false,
                attempted = true,
                log = log.appendLine("Failed to run the uninstaller: ${e.message}").toString()
            )
        }
    }

    suspend fun removeStaleRegistrations(pkg: Package, entries: List<Package>): Result =
        withContext(Dispatchers.IO) {
            val log = StringBuilder()
            val staleEntries = entries.filter { assessSingle(it).support == UninstallSupport.STALE_REGISTRATION }
            if (staleEntries.isEmpty()) {
                return@withContext Result(
                    success = false,
                    attempted = false,
                    log = "The uninstall entry is no longer stale. Nothing was removed.\n"
                )
            }

            var allRemoved = true
            for (entry in staleEntries) {
                val target = registryTargetFor(entry.id)
                if (target == null) {
                    log.appendLine("Could not resolve the registry location for ${entry.name}.")
                    allRemoved = false
                    continue
                }
                if (removeRegistryEntry(target, log)) {
                    log.appendLine("Removed the leftover uninstall entry for ${entry.name}.")
                } else {
                    allRemoved = false
                }
            }
            Result(success = allRemoved, attempted = true, log = log.toString())
        }

    suspend fun forceRemove(pkg: Package, entries: List<Package>): Result = withContext(Dispatchers.IO) {
        val log = StringBuilder()
        if (entries.isEmpty()) {
            return@withContext Result(
                success = false,
                attempted = false,
                log = "This package has no Windows uninstall entry to remove.\n"
            )
        }

        val existingTargets = mutableListOf<Pair<Package, RegistryTarget>>()
        for (entry in entries) {
            val target = registryTargetFor(entry.id)
            if (target == null) {
                log.appendLine("Could not resolve the registry location for ${entry.name}.")
                return@withContext Result(success = false, attempted = true, log = log.toString())
            }
            if (!registryKeyExists(target)) {
                log.appendLine("The uninstall entry for ${entry.name} was already gone.")
                continue
            }
            val backup = WindowsRegistryCleaner.backupRegistryKey(target.hiveName, target.fullPath)
            if (backup == null) {
                log.appendLine(
                    "The uninstall entry for ${entry.name} could not be backed up to a .reg file, " +
                        "so nothing was changed."
                )
                return@withContext Result(success = false, attempted = true, log = log.toString())
            }
            log.appendLine("Backed up the uninstall entry for ${entry.name} to ${backup.absolutePath}.")
            existingTargets += entry to target
        }

        val installCandidates = buildList {
            installLocationFile(pkg)?.let(::add)
            entries.mapNotNull { installLocationFile(it) }.forEach(::add)
        }.distinctBy { directory ->
            try {
                directory.canonicalPath.lowercase()
            } catch (_: Throwable) {
                directory.absolutePath.lowercase()
            }
        }

        for (directory in installCandidates) {
            if (!directory.exists()) continue
            if (!isSafeToTrash(directory)) {
                log.appendLine("Skipped the install folder because it is a protected location: ${directory.absolutePath}")
                return@withContext Result(success = false, attempted = true, log = log.toString())
            }
            val result = WindowsFileActions.moveToTrash(directory.absolutePath)
            if (result.isSuccess) {
                log.appendLine("Moved the install folder to the Recycle Bin: ${directory.absolutePath}")
            } else {
                log.appendLine(
                    "Could not move the install folder: ${result.exceptionOrNull()?.message ?: "unknown error"}"
                )
                return@withContext Result(success = false, attempted = true, log = log.toString())
            }
        }

        var allRemoved = true
        for ((_, target) in existingTargets) {
            if (!removeRegistryEntry(target, log, backupAlreadyCreated = true)) {
                allRemoved = false
            }
        }
        if (allRemoved) {
            log.appendLine("Removed the uninstall entries for ${pkg.name}.")
        }
        Result(success = allRemoved, attempted = true, log = log.toString())
    }

    private fun registryKeyExists(target: RegistryTarget): Boolean = try {
        Advapi32Util.registryKeyExists(target.hKey, target.fullPath)
    } catch (_: Throwable) {
        false
    }

    private suspend fun removeRegistryEntry(
        target: RegistryTarget,
        log: StringBuilder,
        backupAlreadyCreated: Boolean = false
    ): Boolean {
        val fullPath = target.fullPath
        if (!registryKeyExists(target)) {
            log.appendLine("The uninstall entry was already gone.")
            return true
        }

        if (!backupAlreadyCreated) {
            val backup = WindowsRegistryCleaner.backupRegistryKey(target.hiveName, fullPath)
            if (backup == null) {
                log.appendLine("The uninstall entry could not be backed up to a .reg file, so nothing was changed.")
                return false
            }
            log.appendLine("Backed up the uninstall entry to ${backup.absolutePath}.")
        }

        val direct = try {
            deleteKeyTree(target.hKey, fullPath)
            true
        } catch (e: Throwable) {
            log.appendLine("Direct removal failed: ${e.message ?: "access denied"}.")
            false
        }

        if (!direct) {
            log.appendLine("Requesting administrator approval to remove the uninstall entry...")
            val exitCode = try {
                WindowsHelper.run(
                    listOf("registry-delete", "--hive", target.hiveArgument, "--key", fullPath)
                ) { line ->
                    if (log.length < 60_000) log.appendLine(line)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.appendLine("The elevated helper could not be started: ${e.message}")
                -1
            }
            if (exitCode != 0) {
                log.appendLine("The uninstall entry could not be removed (helper exit $exitCode).")
                return false
            }
        }

        if (registryKeyExists(target)) {
            log.appendLine("The uninstall entry still exists after removal.")
            return false
        }
        return true
    }

    private fun deleteKeyTree(hKey: WinReg.HKEY, path: String) {
        val children = try {
            if (Advapi32Util.registryKeyExists(hKey, path)) {
                Advapi32Util.registryGetKeys(hKey, path)?.toList().orEmpty()
            } else {
                emptyList()
            }
        } catch (_: Throwable) {
            emptyList()
        }
        children.forEach { child -> deleteKeyTree(hKey, "$path\\$child") }
        Advapi32Util.registryDeleteKey(hKey, path)
    }

    private fun prepareCommand(raw: String, interactive: Boolean): List<String> {
        val parts = splitCommandLine(raw)
        if (parts.isEmpty()) return emptyList()

        val executable = parts.first()
        val args = parts.drop(1).toMutableList()

        if (!executable.endsWith("msiexec.exe", ignoreCase = true)) {
            return listOf(executable) + args
        }

        args.replaceAll { arg ->
            when {
                arg.startsWith("/I", ignoreCase = true) -> "/X" + arg.substring(2)
                arg.startsWith("-I", ignoreCase = true) -> "/X" + arg.substring(2)
                else -> arg
            }
        }

        if (!interactive) {
            if (args.none { it.equals("/qn", ignoreCase = true) || it.equals("-qn", ignoreCase = true) }) {
                args += "/qn"
            }
            if (args.none { it.equals("/norestart", ignoreCase = true) || it.equals("-norestart", ignoreCase = true) }) {
                args += "/norestart"
            }
        }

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

    internal fun registryTargetFor(packageId: String): RegistryTarget? {
        val machineX64 = "ARP\\Machine\\X64\\"
        val machineX86 = "ARP\\Machine\\X86\\"
        val userX64 = "ARP\\User\\X64\\"
        val userX86 = "ARP\\User\\X86\\"
        val user = "ARP\\User\\"

        return when {
            packageId.startsWith(machineX64, ignoreCase = true) -> RegistryTarget(
                hKey = WinReg.HKEY_LOCAL_MACHINE,
                hiveName = "HKEY_LOCAL_MACHINE",
                hiveArgument = "HKLM",
                basePath = "SOFTWARE\\Microsoft\\Windows\\CurrentVersion\\Uninstall",
                subKey = packageId.substring(machineX64.length)
            )
            packageId.startsWith(machineX86, ignoreCase = true) -> RegistryTarget(
                hKey = WinReg.HKEY_LOCAL_MACHINE,
                hiveName = "HKEY_LOCAL_MACHINE",
                hiveArgument = "HKLM",
                basePath = "SOFTWARE\\WOW6432Node\\Microsoft\\Windows\\CurrentVersion\\Uninstall",
                subKey = packageId.substring(machineX86.length)
            )
            packageId.startsWith(userX64, ignoreCase = true) -> RegistryTarget(
                hKey = WinReg.HKEY_CURRENT_USER,
                hiveName = "HKEY_CURRENT_USER",
                hiveArgument = "HKCU",
                basePath = "Software\\Microsoft\\Windows\\CurrentVersion\\Uninstall",
                subKey = packageId.substring(userX64.length)
            )
            packageId.startsWith(userX86, ignoreCase = true) -> RegistryTarget(
                hKey = WinReg.HKEY_CURRENT_USER,
                hiveName = "HKEY_CURRENT_USER",
                hiveArgument = "HKCU",
                basePath = "Software\\Microsoft\\Windows\\CurrentVersion\\Uninstall",
                subKey = packageId.substring(userX86.length)
            )
            packageId.startsWith(user, ignoreCase = true) -> RegistryTarget(
                hKey = WinReg.HKEY_CURRENT_USER,
                hiveName = "HKEY_CURRENT_USER",
                hiveArgument = "HKCU",
                basePath = "Software\\Microsoft\\Windows\\CurrentVersion\\Uninstall",
                subKey = packageId.substring(user.length)
            )
            else -> null
        }?.takeIf { it.subKey.isNotBlank() }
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
