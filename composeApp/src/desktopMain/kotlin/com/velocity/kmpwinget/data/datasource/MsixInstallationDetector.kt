package com.velocity.kmpwinget.data.datasource

import com.sun.jna.platform.win32.Advapi32Util
import com.sun.jna.platform.win32.WinReg
import com.velocity.kmpwinget.domain.service.PackageUpdatePlanner
import com.velocity.kmpwinget.platform.WindowsNativeBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object MsixInstallationDetector {

    private const val MSIX_REPOSITORY =
        "Software\\Classes\\Local Settings\\Software\\Microsoft\\Windows\\CurrentVersion\\AppModel\\Repository\\Packages"
    private const val WINDOWS_APPS_SEGMENT = "\\windowsapps\\"

    suspend fun installedMainPackageNames(): Set<String> = withContext(Dispatchers.IO) {
        if (!WindowsNativeBridge.isWindows) return@withContext emptySet()

        try {
            if (!Advapi32Util.registryKeyExists(WinReg.HKEY_CURRENT_USER, MSIX_REPOSITORY)) {
                return@withContext emptySet()
            }
            val keys = Advapi32Util.registryGetKeys(WinReg.HKEY_CURRENT_USER, MSIX_REPOSITORY)
                ?.toList()
                .orEmpty()
            val names = mutableSetOf<String>()
            for (key in keys) {
                try {
                    val keyPath = "$MSIX_REPOSITORY\\$key"
                    val rootFolder = Advapi32Util.registryGetStringValue(
                        WinReg.HKEY_CURRENT_USER, keyPath, "PackageRootFolder"
                    )
                    if (!rootFolder.contains(WINDOWS_APPS_SEGMENT, ignoreCase = true)) continue

                    val displayName = Advapi32Util.registryGetStringValue(
                        WinReg.HKEY_CURRENT_USER, keyPath, "DisplayName"
                    ).trim()
                    if (displayName.isNotEmpty()) names += displayName
                } catch (_: Throwable) {
                }
            }
            names
        } catch (_: Throwable) {
            emptySet()
        }
    }

    internal fun isInstalledAsMsix(
        installedNames: Set<String>,
        pkgName: String,
        catalogName: String? = null
    ): Boolean {
        if (installedNames.isEmpty()) return false
        return installedNames.any { rawName ->
            val installed = rawName.trim()
            if (installed.isEmpty()) return@any false
            installed.equals(pkgName.trim(), ignoreCase = true) ||
                installed.equals(catalogName?.trim(), ignoreCase = true) ||
                PackageUpdatePlanner.isConfidentNameMatch(pkgName, installed) ||
                (!catalogName.isNullOrBlank() &&
                    PackageUpdatePlanner.isConfidentNameMatch(catalogName, installed))
        }
    }
}
