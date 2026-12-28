package com.velocity.kmpwinget.data.datasource

import com.sun.jna.platform.win32.Advapi32Util
import com.sun.jna.platform.win32.WinReg
import com.velocity.kmpwinget.domain.model.CleanupCategory
import com.velocity.kmpwinget.domain.model.CleanupFailure
import com.velocity.kmpwinget.domain.model.CleanupItem
import com.velocity.kmpwinget.domain.model.CleanupSafety
import com.velocity.kmpwinget.domain.model.CleanupScanProgress
import com.velocity.kmpwinget.domain.model.RegistryCleanupTarget
import com.velocity.kmpwinget.platform.WindowsNativeBridge
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.charset.Charset
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.coroutineContext

object WindowsRegistryCleaner {

    private const val HIVE_MACHINE = "HKEY_LOCAL_MACHINE"
    private const val HIVE_USER = "HKEY_CURRENT_USER"

    private data class RegistryRoot(
        val hiveName: String,
        val hKey: WinReg.HKEY,
        val path: String,
        val rootLabel: String
    )

    private val uninstallRoots = listOf(
        RegistryRoot(
            HIVE_MACHINE, WinReg.HKEY_LOCAL_MACHINE,
            "SOFTWARE\\Microsoft\\Windows\\CurrentVersion\\Uninstall", "HKLM · Uninstall"
        ),
        RegistryRoot(
            HIVE_MACHINE, WinReg.HKEY_LOCAL_MACHINE,
            "SOFTWARE\\WOW6432Node\\Microsoft\\Windows\\CurrentVersion\\Uninstall", "HKLM · Uninstall (32-bit)"
        ),
        RegistryRoot(
            HIVE_USER, WinReg.HKEY_CURRENT_USER,
            "Software\\Microsoft\\Windows\\CurrentVersion\\Uninstall", "HKCU · Uninstall"
        )
    )

    private val startupRoots = listOf(
        RegistryRoot(
            HIVE_MACHINE, WinReg.HKEY_LOCAL_MACHINE,
            "SOFTWARE\\Microsoft\\Windows\\CurrentVersion\\Run", "HKLM · Startup"
        ),
        RegistryRoot(
            HIVE_MACHINE, WinReg.HKEY_LOCAL_MACHINE,
            "SOFTWARE\\WOW6432Node\\Microsoft\\Windows\\CurrentVersion\\Run", "HKLM · Startup (32-bit)"
        ),
        RegistryRoot(
            HIVE_USER, WinReg.HKEY_CURRENT_USER,
            "Software\\Microsoft\\Windows\\CurrentVersion\\Run", "HKCU · Startup"
        )
    )

    private val appPathsRoot = RegistryRoot(
        HIVE_MACHINE, WinReg.HKEY_LOCAL_MACHINE,
        "SOFTWARE\\Microsoft\\Windows\\CurrentVersion\\App Paths", "HKLM · App Paths"
    )

    private val sharedDllsRoot = RegistryRoot(
        HIVE_MACHINE, WinReg.HKEY_LOCAL_MACHINE,
        "SOFTWARE\\Microsoft\\Windows\\CurrentVersion\\SharedDLLs", "HKLM · Shared DLLs"
    )

    private val muiCacheRoot = RegistryRoot(
        HIVE_USER, WinReg.HKEY_CURRENT_USER,
        "Software\\Classes\\Local Settings\\Software\\Microsoft\\Windows\\Shell\\MuiCache", "HKCU · MuiCache"
    )

    private val envVarPattern = Regex("%([^%]+)%")

    suspend fun scan(onProgress: (CleanupScanProgress) -> Unit): List<CleanupItem> =
        withContext(Dispatchers.IO) {
            if (!WindowsNativeBridge.isWindows) return@withContext emptyList()
            coroutineContext.ensureActive()

            val uninstallEntries = uninstallRoots.flatMap { root ->
                safeSubKeys(root).map { subKey -> root to subKey }
            }
            val appPathEntries = safeSubKeys(appPathsRoot)
            val startupValues = startupRoots.map { root -> root to safeValues(root.hKey, root.path) }
            val sharedDllValues = safeValues(sharedDllsRoot.hKey, sharedDllsRoot.path)
            val muiCacheValues = safeValues(muiCacheRoot.hKey, muiCacheRoot.path)

            val total = uninstallEntries.size + appPathEntries.size +
                startupValues.sumOf { it.second.size } + sharedDllValues.size + muiCacheValues.size
            var processed = 0
            var lastPercent = -1

            fun tick(status: String) {
                processed++
                if (total <= 0) return
                if (processed % 64 != 0 && processed != total) return
                coroutineContext.ensureActive()
                val percent = (processed * 100 / total).coerceIn(0, 100)
                if (percent != lastPercent) {
                    lastPercent = percent
                    onProgress(CleanupScanProgress(percent, status))
                }
            }

            onProgress(CleanupScanProgress(0, "Checking uninstall entries..."))
            val results = mutableListOf<CleanupItem>()

            for ((root, subKey) in uninstallEntries) {
                scanUninstallEntry(root, subKey)?.let(results::add)
                tick("Checking uninstall entries...")
            }

            onProgress(CleanupScanProgress(percentOf(processed, total), "Checking startup commands..."))
            for ((root, values) in startupValues) {
                for ((valueName, data) in values) {
                    scanStartupValue(root, valueName, data)?.let(results::add)
                    tick("Checking startup commands...")
                }
            }

            onProgress(CleanupScanProgress(percentOf(processed, total), "Checking shared DLL references..."))
            for ((path, _) in sharedDllValues) {
                scanSharedDllValue(path)?.let(results::add)
                tick("Checking shared DLL references...")
            }

            onProgress(CleanupScanProgress(percentOf(processed, total), "Checking application path cache..."))
            for ((valueName, _) in muiCacheValues) {
                scanMuiCacheValue(valueName)?.let(results::add)
                tick("Checking application path cache...")
            }

            onProgress(CleanupScanProgress(percentOf(processed, total), "Checking App Paths..."))
            for (subKey in appPathEntries) {
                scanAppPathEntry(subKey)?.let(results::add)
                tick("Checking App Paths...")
            }

            onProgress(CleanupScanProgress(100, "Registry scan complete."))
            results.sortedBy { it.name.lowercase() }
        }

    private fun percentOf(processed: Int, total: Int): Int =
        if (total <= 0) 100 else (processed * 100 / total).coerceIn(0, 100)

    private fun scanUninstallEntry(root: RegistryRoot, subKey: String): CleanupItem? {
        val keyPath = "${root.path}\\$subKey"
        val values = safeValues(root.hKey, keyPath)
        if (values.isEmpty()) return null

        val displayName = values.stringValue("DisplayName")?.trim().orEmpty()
        if (displayName.isBlank()) return null
        if (values.intValue("SystemComponent") == 1) return null
        if (values.containsKeyIgnoreCase("ParentKeyName")) return null

        val uninstallCommand = values.stringValue("QuietUninstallString")
            ?: values.stringValue("UninstallString")
        val installLocation = values.stringValue("InstallLocation")?.trim().orEmpty()
        val installFolderExists = installLocation.isNotBlank() && File(expandEnvironmentVariables(installLocation)).exists()

        val (safety, reason) = classifyUninstall(
            uninstallCommand = uninstallCommand,
            installLocation = installLocation,
            installLocationExists = installFolderExists
        ) ?: return null

        return CleanupItem(
            path = "$root.hiveName\\$keyPath",
            name = displayName,
            category = CleanupCategory.REGISTRY_UNINSTALL,
            rootLabel = root.rootLabel,
            sizeBytes = estimateSize(subKey, values),
            fileCount = 0,
            folderCount = 0,
            lastModifiedEpochMs = null,
            isDirectory = true,
            reason = reason,
            safety = safety,
            safetyReason = safetyReason(safety, root.hiveName == HIVE_MACHINE),
            registryTarget = RegistryCleanupTarget(root.hiveName, keyPath)
        )
    }

    internal fun classifyUninstall(
        uninstallCommand: String?,
        installLocation: String,
        installLocationExists: Boolean
    ): Pair<CleanupSafety, String>? {
        if (isMsiExecCommand(uninstallCommand)) {
            return if (installLocation.isNotBlank() && !installLocationExists) {
                CleanupSafety.RECENTLY_USED to
                    "Windows Installer entry whose install folder no longer exists."
            } else {
                null
            }
        }

        val uninstallExe = extractExecutablePath(uninstallCommand)
        return when {
            uninstallExe != null && !File(uninstallExe).exists() -> {
                if (installLocationExists) {
                    CleanupSafety.RECENTLY_USED to
                        "The uninstaller is missing although the install folder still exists."
                } else {
                    CleanupSafety.SAFE to
                        "The uninstaller and install folder no longer exist."
                }
            }
            uninstallExe == null && uninstallCommand.isNullOrBlank() && !installLocationExists -> {
                CleanupSafety.RECENTLY_USED to
                    "No usable uninstall command and the install folder is missing."
            }
            else -> null
        }
    }

    private fun scanStartupValue(
        root: RegistryRoot,
        valueName: String,
        data: Any?
    ): CleanupItem? {
        if (valueName.isBlank()) return null
        val command = data as? String ?: return null
        val exePath = extractExecutablePath(command) ?: return null
        if (File(exePath).exists()) return null

        return CleanupItem(
            path = "${root.hiveName}\\${root.path}::$valueName",
            name = valueName,
            category = CleanupCategory.REGISTRY_STARTUP,
            rootLabel = root.rootLabel,
            sizeBytes = (valueName.length + command.length).toLong().coerceAtLeast(64L),
            fileCount = 0,
            folderCount = 0,
            lastModifiedEpochMs = null,
            isDirectory = false,
            reason = "Startup command points to a missing file: $exePath",
            safety = CleanupSafety.SAFE,
            safetyReason = safetyReason(CleanupSafety.SAFE, root.hiveName == HIVE_MACHINE),
            registryTarget = RegistryCleanupTarget(root.hiveName, root.path, valueName)
        )
    }

    private fun scanSharedDllValue(path: String): CleanupItem? {
        val expanded = expandEnvironmentVariables(path)
        if (File(expanded).exists()) return null

        return CleanupItem(
            path = "$HIVE_MACHINE\\${sharedDllsRoot.path}::$path",
            name = File(expanded).name.ifBlank { path },
            category = CleanupCategory.REGISTRY_SHARED_DLL,
            rootLabel = sharedDllsRoot.rootLabel,
            sizeBytes = path.length.toLong().coerceAtLeast(64L),
            fileCount = 0,
            folderCount = 0,
            lastModifiedEpochMs = null,
            isDirectory = false,
            reason = "Tracked shared DLL no longer exists: $expanded",
            safety = CleanupSafety.SAFE,
            safetyReason = safetyReason(CleanupSafety.SAFE, isMachineWide = true),
            registryTarget = RegistryCleanupTarget(HIVE_MACHINE, sharedDllsRoot.path, path)
        )
    }

    private fun scanMuiCacheValue(valueName: String): CleanupItem? {
        val exeEnd = valueName.indexOf(".exe", ignoreCase = true)
        if (exeEnd < 0) return null
        val exePath = valueName.substring(0, exeEnd + 4)
        if (!exePath.contains('\\')) return null
        if (File(expandEnvironmentVariables(exePath)).exists()) return null

        val friendly = valueName.substring(exeEnd + 4).trim('.')
        val displayName = friendly.ifBlank { File(exePath).name }

        return CleanupItem(
            path = "$HIVE_USER\\${muiCacheRoot.path}::$valueName",
            name = displayName,
            category = CleanupCategory.REGISTRY_MUICACHE,
            rootLabel = muiCacheRoot.rootLabel,
            sizeBytes = valueName.length.toLong().coerceAtLeast(64L),
            fileCount = 0,
            folderCount = 0,
            lastModifiedEpochMs = null,
            isDirectory = false,
            reason = "Cached application reference points to a missing file: $exePath",
            safety = CleanupSafety.SAFE,
            safetyReason = safetyReason(CleanupSafety.SAFE, isMachineWide = false),
            registryTarget = RegistryCleanupTarget(HIVE_USER, muiCacheRoot.path, valueName)
        )
    }

    private fun scanAppPathEntry(subKey: String): CleanupItem? {
        val keyPath = "${appPathsRoot.path}\\$subKey"
        val values = safeValues(appPathsRoot.hKey, keyPath)
        val defaultPath = values.stringValue("") ?: values.stringValue(subKey) ?: return null
        val exePath = extractExecutablePath(defaultPath) ?: return null
        if (File(exePath).exists()) return null

        return CleanupItem(
            path = "$HIVE_MACHINE\\$keyPath",
            name = subKey,
            category = CleanupCategory.REGISTRY_APP_PATH,
            rootLabel = appPathsRoot.rootLabel,
            sizeBytes = estimateSize(subKey, values),
            fileCount = 0,
            folderCount = 0,
            lastModifiedEpochMs = null,
            isDirectory = true,
            reason = "App Path points to a missing executable: $exePath",
            safety = CleanupSafety.SAFE,
            safetyReason = safetyReason(CleanupSafety.SAFE, isMachineWide = true),
            registryTarget = RegistryCleanupTarget(HIVE_MACHINE, keyPath)
        )
    }

    private fun safetyReason(safety: CleanupSafety, isMachineWide: Boolean): String {
        val base = when (safety) {
            CleanupSafety.SAFE -> "The referenced file no longer exists."
            CleanupSafety.RECENTLY_USED -> "The evidence is weaker; review this entry before removing it."
            CleanupSafety.IN_USE -> "Still in use."
        }
        return if (isMachineWide) {
            "$base Administrator rights may be required to remove it."
        } else {
            base
        }
    }

    data class RegistryDeleteOutcome(
        val deleted: List<CleanupItem>,
        val failed: List<CleanupFailure>,
        val backupDir: File?
    )

    suspend fun backupRegistryKey(hive: String, keyPath: String): File? = withContext(Dispatchers.IO) {
        try {
            val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(Date())
            val backupDir = File(appDataRoot(), "KMPWinGet/registry-backups/$stamp")
            backupDir.mkdirs()
            val base = keyPath.substringAfterLast('\\')
                .replace(Regex("[^A-Za-z0-9._-]"), "_")
                .ifBlank { "uninstall-entry" }
            var backupFile = File(backupDir, "$base.reg")
            var suffix = 2
            while (backupFile.exists()) {
                backupFile = File(backupDir, "$base-$suffix.reg")
                suffix++
            }
            if (exportKey(RegistryCleanupTarget(hive, keyPath), backupFile)) backupFile else null
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    suspend fun backupAndDelete(
        items: List<CleanupItem>,
        onProgress: (String) -> Unit
    ): RegistryDeleteOutcome = withContext(Dispatchers.IO) {
        if (items.isEmpty()) return@withContext RegistryDeleteOutcome(emptyList(), emptyList(), null)

        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(Date())
        val backupDir = File(appDataRoot(), "KMPWinGet/registry-backups/$stamp")
        backupDir.mkdirs()

        val deleted = mutableListOf<CleanupItem>()
        val failed = mutableListOf<CleanupFailure>()

        items.forEachIndexed { index, item ->
            coroutineContext.ensureActive()
            val target = item.registryTarget ?: return@forEachIndexed

            onProgress("Backing up ${item.name} (${index + 1}/${items.size})...")
            val backupFile = backupFileFor(backupDir, index, target)
            if (!exportKey(target, backupFile)) {
                failed += CleanupFailure(
                    item,
                    "The entry could not be backed up, so nothing was changed."
                )
                return@forEachIndexed
            }

            onProgress("Removing ${item.name} (${index + 1}/${items.size})...")
            try {
                val hKey = hKeyFor(target.hive)
                if (target.valueName == null) {
                    deleteKeyTree(hKey, target.keyPath)
                } else {
                    Advapi32Util.registryDeleteValue(hKey, target.keyPath, target.valueName)
                }
                deleted += item
            } catch (e: Exception) {
                failed += CleanupFailure(item, friendlyError(e))
            }
        }

        RegistryDeleteOutcome(deleted, failed, backupDir.takeIf { it.listFiles()?.isNotEmpty() == true })
    }

    fun openRegistryEditor(): Boolean = try {
        ProcessBuilder("regedit.exe").start()
        true
    } catch (_: Exception) {
        false
    }

    private suspend fun exportKey(target: RegistryCleanupTarget, file: File): Boolean {
        return try {
            val result = ProcessRunner.runCapture(
                command = listOf(
                    "reg.exe", "export",
                    "${target.hive}\\${target.keyPath}",
                    file.absolutePath, "/y"
                ),
                timeoutMs = 60_000L,
                charset = Charset.defaultCharset(),
                waitForProcessTree = false
            )
            result.isSuccess && file.isFile && file.length() > 0L
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    private fun deleteKeyTree(hKey: WinReg.HKEY, path: String) {
        safeSubKeys(hKey, path).forEach { child -> deleteKeyTree(hKey, "$path\\$child") }
        Advapi32Util.registryDeleteKey(hKey, path)
    }

    private fun backupFileFor(dir: File, index: Int, target: RegistryCleanupTarget): File {
        val keyName = target.keyPath.substringAfterLast('\\')
        val suffix = target.valueName?.let { "-value" } ?: ""
        val base = "${index + 1}-$keyName$suffix".replace(Regex("[^A-Za-z0-9._-]"), "_")
        return File(dir, "$base.reg")
    }

    private fun friendlyError(error: Exception): String {
        val message = error.message.orEmpty()
        return if (message.contains("denied", ignoreCase = true) ||
            message.contains("access is denied", ignoreCase = true)
        ) {
            "Administrator rights are required to remove this entry."
        } else {
            message.ifBlank { "Windows refused to remove this entry." }
        }
    }

    private fun hKeyFor(hive: String): WinReg.HKEY = when (hive) {
        HIVE_USER -> WinReg.HKEY_CURRENT_USER
        else -> WinReg.HKEY_LOCAL_MACHINE
    }

    private fun appDataRoot(): File =
        File(System.getenv("LOCALAPPDATA")?.takeIf { it.isNotBlank() } ?: System.getProperty("user.home"))

    private fun safeSubKeys(root: RegistryRoot): List<String> = safeSubKeys(root.hKey, root.path)

    private fun safeSubKeys(hKey: WinReg.HKEY, path: String): List<String> = try {
        if (!Advapi32Util.registryKeyExists(hKey, path)) {
            emptyList()
        } else {
            Advapi32Util.registryGetKeys(hKey, path)?.toList().orEmpty()
        }
    } catch (_: Throwable) {
        emptyList()
    }

    private fun safeValues(hKey: WinReg.HKEY, path: String): Map<String, Any?> = try {
        if (!Advapi32Util.registryKeyExists(hKey, path)) {
            emptyMap()
        } else {
            Advapi32Util.registryGetValues(hKey, path) ?: emptyMap()
        }
    } catch (_: Throwable) {
        emptyMap()
    }

    private fun estimateSize(keyName: String, values: Map<String, Any?>): Long {
        val content = values.entries.sumOf { (name, data) ->
            name.length + when (data) {
                is String -> data.length * 2
                is Array<*> -> data.size * 8
                is ByteArray -> data.size
                else -> 8
            }
        }
        return (content + keyName.length).toLong().coerceAtLeast(128L)
    }

    internal fun isMsiExecCommand(command: String?): Boolean =
        command?.contains("msiexec", ignoreCase = true) == true

    internal fun extractExecutablePath(command: String?): String? {
        val trimmed = command?.trim().orEmpty()
        if (trimmed.isEmpty()) return null

        val raw = if (trimmed.startsWith("\"")) {
            trimmed.substring(1).substringBefore("\"")
        } else {
            val exeIndex = trimmed.indexOf(".exe", ignoreCase = true)
            if (exeIndex < 0) return null
            trimmed.substring(0, exeIndex + 4)
        }.trim()

        if (raw.isEmpty() || (!raw.contains('\\') && !raw.contains('/'))) return null
        return expandEnvironmentVariables(raw)
    }

    internal fun expandEnvironmentVariables(path: String): String =
        expandEnvironmentVariables(path, System.getenv())

    internal fun expandEnvironmentVariables(path: String, env: Map<String, String>): String =
        envVarPattern.replace(path) { match ->
            val name = match.groupValues[1]
            env[name]
                ?: env.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value
                ?: match.value
        }

    private fun Map<String, Any?>.stringValue(name: String): String? =
        entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value as? String

    private fun Map<String, Any?>.intValue(name: String): Int? =
        entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value as? Int

    private fun Map<String, Any?>.containsKeyIgnoreCase(name: String): Boolean =
        keys.any { it.equals(name, ignoreCase = true) }
}
