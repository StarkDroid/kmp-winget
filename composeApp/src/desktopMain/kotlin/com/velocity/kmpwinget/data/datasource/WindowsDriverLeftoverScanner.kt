package com.velocity.kmpwinget.data.datasource

import com.sun.jna.platform.win32.Advapi32Util
import com.sun.jna.platform.win32.WinReg
import com.velocity.kmpwinget.domain.model.CleanupCategory
import com.velocity.kmpwinget.domain.model.CleanupItem
import com.velocity.kmpwinget.domain.model.CleanupSafety
import com.velocity.kmpwinget.domain.model.CleanupScanProgress
import com.velocity.kmpwinget.domain.model.DriverCleanupTarget
import com.velocity.kmpwinget.domain.model.DriverPackage
import com.velocity.kmpwinget.domain.model.RegistryCleanupTarget
import com.velocity.kmpwinget.platform.WindowsNativeBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.charset.Charset
import java.nio.file.Files
import kotlin.coroutines.coroutineContext

/**
 * Finds driver-package and driver-service leftovers from uninstalled software.
 *
 * The scanner combines three sources:
 * - `pnputil /enum-drivers` for the installed Driver Store packages,
 * - `pnputil /enum-devices /drivers` to map device instances to the `oemNN.inf`
 *   package currently bound to them,
 * - `HKLM\SYSTEM\CurrentControlSet\Services` for kernel driver services whose
 *   binary no longer exists.
 *
 * A package is only reported when its provider does not match any installed
 * application. It is skipped when Microsoft supplies the driver, when a real
 * (non root-enumerated) device is currently attached, or when the provider is
 * owned by an installed app. Virtual devices created by the driver (for example
 * a leftover audio cable) stay visible so the user can remove the device together
 * with the package.
 */
object WindowsDriverLeftoverScanner {

    private const val HIVE_MACHINE = "HKEY_LOCAL_MACHINE"
    private const val SERVICES_KEY_PATH = "SYSTEM\\CurrentControlSet\\Services"
    private const val VIRTUAL_DEVICE_PREFIX = "ROOT\\"
    private const val MIN_BRAND_PREFIX = 5
    private const val DAY_MS = 24 * 60 * 60 * 1000L
    private const val DRIVER_SAFE_AFTER_DAYS = 90L

    internal data class BoundDevice(
        val instanceId: String,
        val description: String,
        val status: String,
        val driverName: String
    ) {
        val isPresent: Boolean
            get() = status.isNotBlank() && !status.equals("Disconnected", ignoreCase = true)

        val isVirtual: Boolean
            get() = instanceId.startsWith(VIRTUAL_DEVICE_PREFIX, ignoreCase = true)
    }

    internal data class DriverService(
        val serviceName: String,
        val imagePath: String
    ) {
        val target: RegistryCleanupTarget
            get() = RegistryCleanupTarget(HIVE_MACHINE, "$SERVICES_KEY_PATH\\$serviceName")
    }

    internal data class DriverAssessment(
        val safety: CleanupSafety,
        val reason: String
    )

    /**
     * One unowned Driver Store package before packages that share a repository folder are merged.
     * Several `oemNN.inf` entries can point at the same folder when the INF content is identical.
     */
    internal data class DriverCandidate(
        val driver: DriverPackage,
        val assessment: DriverAssessment,
        val folder: File?,
        val deviceInstanceIds: List<String>,
        val residualRegistryKeys: List<RegistryCleanupTarget>
    )

    suspend fun scan(
        activeAppNames: List<String>,
        onProgress: (CleanupScanProgress) -> Unit
    ): List<CleanupItem> = withContext(Dispatchers.IO) {
        if (!WindowsNativeBridge.isWindows) return@withContext emptyList()
        coroutineContext.ensureActive()

        onProgress(CleanupScanProgress(5, "Reading the Windows Driver Store..."))
        val drivers = WindowsDriverStoreScanner.scanInstalledDrivers()
        coroutineContext.ensureActive()

        onProgress(CleanupScanProgress(20, "Mapping devices to their installed drivers..."))
        val deviceOutput = runPnPUtil("/enum-devices", "/drivers")
            ?: throw IllegalStateException("Windows could not enumerate Plug and Play devices.")
        val devicesByDriver = groupDevicesByDriver(parseDeviceDrivers(deviceOutput.lines()))

        onProgress(CleanupScanProgress(40, "Checking driver services..."))
        val services = readDriverServices()
        val matcher = ProviderOwnershipMatcher(activeAppNames)
        val repositoryDir = driverStoreRepository()
        val systemRoot = systemRoot()
        val candidates = mutableListOf<DriverCandidate>()

        drivers.forEachIndexed { index, driver ->
            coroutineContext.ensureActive()
            val folder = findRepositoryFolder(repositoryDir, driver.originalName)
            val boundDevices = devicesByDriver[driver.publishedName.lowercase()].orEmpty()
            val ageDays = folder?.lastModified()?.takeIf { it > 0L }?.let { timestamp ->
                ((System.currentTimeMillis() - timestamp).coerceAtLeast(0L)) / DAY_MS
            }
            val assessment = assessDriverLeftover(
                providerName = driver.providerName,
                signerName = driver.signerName,
                devices = boundDevices,
                packageAgeDays = ageDays,
                isProviderOwned = matcher::isOwned
            )
            if (assessment != null) {
                val packageReference = folder?.name
                    ?: driver.originalName.removeSuffix(".inf").removeSuffix(".INF")
                val residualServices = services.filter { service ->
                    service.imagePath.contains(packageReference, ignoreCase = true)
                }
                candidates += DriverCandidate(
                    driver = driver,
                    assessment = assessment,
                    folder = folder,
                    deviceInstanceIds = boundDevices.map { it.instanceId },
                    residualRegistryKeys = residualServices.map { it.target }
                )
            }

            val percent = 40 + ((index + 1) * 45 / drivers.size.coerceAtLeast(1))
            onProgress(
                CleanupScanProgress(
                    percent.coerceIn(40, 85),
                    "Checked ${index + 1} of ${drivers.size} driver packages..."
                )
            )
        }

        val results = buildDriverItems(candidates).toMutableList()

        onProgress(CleanupScanProgress(88, "Looking for orphaned driver services..."))
        services
            .filter { service -> isStaleDriverService(service.imagePath, systemRoot) }
            .forEach { service ->
                val missingFile = resolveDriverImagePath(service.imagePath, systemRoot).orEmpty()
                results += CleanupItem(
                    path = "${HIVE_MACHINE}\\$SERVICES_KEY_PATH\\${service.serviceName}",
                    name = service.serviceName,
                    category = CleanupCategory.DRIVER_SERVICE,
                    rootLabel = "HKLM · Driver Services",
                    sizeBytes = service.imagePath.length.toLong().coerceAtLeast(128L),
                    fileCount = 0,
                    folderCount = 0,
                    lastModifiedEpochMs = null,
                    isDirectory = true,
                    reason = "Driver service points to a driver file that no longer exists: $missingFile",
                    safety = CleanupSafety.SAFE,
                    safetyReason = "The referenced driver file no longer exists. Administrator rights may be required to remove it.",
                    registryTarget = service.target
                )
            }

        onProgress(CleanupScanProgress(100, "Driver cleanup scan complete."))
        results
            .distinctBy { it.id }
            .sortedWith(compareBy({ it.category.ordinal }, { it.name.lowercase() }))
    }

    /**
     * Merges candidates that share one Driver Store folder into a single item.
     *
     * Windows can register several `oemNN.inf` packages against the same repository
     * folder when the vendor INFs are identical. Keeping them as separate rows would
     * duplicate the list key, so all published names are carried by one target and
     * removed together.
     */
    internal fun buildDriverItems(candidates: List<DriverCandidate>): List<CleanupItem> =
        candidates
            .groupBy { candidate ->
                candidate.folder?.absolutePath?.lowercase()
                    ?: "driverstore\\${candidate.driver.publishedName.lowercase()}"
            }
            .values
            .map { group ->
                val base = group.first()
                val assessment = group
                    .map { it.assessment }
                    .minByOrNull { assessmentRank(it.safety) }
                    ?: base.assessment
                val folder = base.folder
                val (bytes, files) = folder?.let(::measureDirectory) ?: (0L to 0)
                CleanupItem(
                    path = folder?.absolutePath ?: "DriverStore\\${base.driver.publishedName}",
                    name = base.driver.displayName,
                    category = CleanupCategory.DRIVER_PACKAGE,
                    rootLabel = "Windows Driver Store",
                    sizeBytes = bytes,
                    fileCount = files,
                    folderCount = if (folder != null) 1 else 0,
                    lastModifiedEpochMs = folder?.lastModified()?.takeIf { it > 0L },
                    isDirectory = true,
                    reason = assessment.reason,
                    safety = assessment.safety,
                    safetyReason = driverSafetyReason(assessment.safety),
                    driverTarget = DriverCleanupTarget(
                        publishedNames = group.map { it.driver.publishedName }.distinct(),
                        originalName = base.driver.originalName,
                        providerName = base.driver.providerName,
                        deviceInstanceIds = group.flatMap { it.deviceInstanceIds }.distinct(),
                        residualRegistryKeys = group.flatMap { it.residualRegistryKeys }.distinct()
                    )
                )
            }

    private fun assessmentRank(safety: CleanupSafety): Int = when (safety) {
        CleanupSafety.IN_USE -> 0
        CleanupSafety.RECENTLY_USED -> 1
        CleanupSafety.SAFE -> 2
    }

    internal fun groupDevicesByDriver(devices: List<BoundDevice>): Map<String, List<BoundDevice>> =
        devices
            .filter { it.driverName.startsWith("oem", ignoreCase = true) }
            .groupBy { it.driverName.lowercase() }

    internal fun parseDeviceDrivers(lines: List<String>): List<BoundDevice> {
        val devices = mutableListOf<BoundDevice>()
        var instanceId = ""
        var description = ""
        var status = ""
        var driverName = ""
        var readingMatchingDrivers = false

        fun flush() {
            if (instanceId.isNotEmpty() && driverName.isNotEmpty()) {
                devices += BoundDevice(
                    instanceId = instanceId,
                    description = description,
                    status = status,
                    driverName = driverName
                )
            }
            instanceId = ""
            description = ""
            status = ""
            driverName = ""
            readingMatchingDrivers = false
        }

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            if (line.startsWith("Instance ID:", ignoreCase = true)) {
                flush()
                instanceId = line.substringAfter(":").trim()
                continue
            }
            if (instanceId.isEmpty()) continue
            if (line.startsWith("Matching Drivers:", ignoreCase = true)) {
                readingMatchingDrivers = true
                continue
            }
            if (readingMatchingDrivers) continue

            val key = line.substringBefore(":").trim().lowercase()
            val value = line.substringAfter(":", "").trim()
            when (key) {
                "device description" -> description = value
                "status" -> status = value
                "driver name" -> if (driverName.isEmpty()) driverName = value
            }
        }
        flush()
        return devices
    }

    internal fun assessDriverLeftover(
        providerName: String,
        signerName: String?,
        devices: List<BoundDevice>,
        isProviderOwned: (String) -> Boolean,
        packageAgeDays: Long? = null
    ): DriverAssessment? {
        if (providerName.isBlank()) return null
        if (isMicrosoftProvider(providerName, signerName)) return null
        if (isProviderOwned(providerName)) return null

        if (devices.isEmpty()) {
            // An unreferenced package can be freshly staged by Windows Update or a
            // vendor installer, so only older unbound packages count as safe.
            return if (packageAgeDays != null && packageAgeDays >= DRIVER_SAFE_AFTER_DAYS) {
                DriverAssessment(
                    CleanupSafety.SAFE,
                    "No device instance or installed application references this driver package."
                )
            } else {
                DriverAssessment(
                    CleanupSafety.RECENTLY_USED,
                    "No device instance or installed application references this driver package, and it was added recently."
                )
            }
        }

        val presentDevices = devices.filter { it.isPresent }
        val virtualDevices = devices.all { it.isVirtual }
        return when {
            virtualDevices && presentDevices.isNotEmpty() -> DriverAssessment(
                CleanupSafety.IN_USE,
                "A virtual device created by this driver is still active, and no installed application matches its provider."
            )
            virtualDevices -> DriverAssessment(
                CleanupSafety.RECENTLY_USED,
                "Only disabled virtual devices reference this driver, and no installed application matches its provider."
            )
            presentDevices.isEmpty() -> DriverAssessment(
                CleanupSafety.RECENTLY_USED,
                "Only disconnected devices reference this driver, and no installed application matches its provider."
            )
            else -> null
        }
    }

    internal fun isMicrosoftProvider(providerName: String, signerName: String?): Boolean {
        val provider = providerName.trim().lowercase()
        if (provider == "microsoft" ||
            provider.startsWith("microsoft ") ||
            provider.startsWith("microsoft,")
        ) {
            return true
        }
        return signerName?.trim().equals("Microsoft Windows", ignoreCase = true)
    }

    /**
     * Matches a driver provider against installed application names and publishers.
     *
     * Two signals count as ownership: a shared brand prefix of at least five
     * characters (so "VB-Audio Software" matches "VB-Audio Virtual Cable"), or a
     * distinctive provider token (four or more characters, excluding generic words
     * such as "audio" or "software") that also appears in an installed app name.
     */
    internal class ProviderOwnershipMatcher(activeAppNames: List<String>) {
        private val normalizedNames: List<String> = activeAppNames
            .map(::normalizeName)
            .filter { it.length >= 3 }
            .distinct()

        private val tokens: Set<String> = activeAppNames
            .flatMap(::tokenize)
            .filter { it.length >= 4 && it !in GENERIC_TOKENS }
            .toSet()

        fun isOwned(providerName: String): Boolean {
            val normalizedProvider = normalizeName(providerName)
            if (normalizedProvider.isEmpty() || normalizedProvider in GENERIC_TOKENS) return false
            if (normalizedNames.any { app -> sharesBrandPrefix(normalizedProvider, app) }) return true
            return tokenize(providerName)
                .filter { it.length >= 4 && it !in GENERIC_TOKENS }
                .any { it in tokens }
        }

        private fun sharesBrandPrefix(provider: String, app: String): Boolean {
            if (provider == app) return true
            val limit = minOf(provider.length, app.length)
            var common = 0
            while (common < limit && provider[common] == app[common]) common++
            if (common >= MIN_BRAND_PREFIX) return true
            // Short vendors such as "AMD" still own apps whose name starts with them.
            return provider.length in 3..4 && common == provider.length && app.length > provider.length
        }
    }

    internal fun readDriverServices(): List<DriverService> {
        val names = safeSubKeys(SERVICES_KEY_PATH)
        return names.mapNotNull { name ->
            val keyPath = "$SERVICES_KEY_PATH\\$name"
            val imagePath = safeStringValue(keyPath, "ImagePath")?.trim()
            if (imagePath.isNullOrEmpty()) null else DriverService(name, imagePath)
        }
    }

    internal fun isStaleDriverService(
        imagePath: String,
        systemRoot: String,
        fileExists: (String) -> Boolean = { File(it).exists() }
    ): Boolean {
        val resolved = resolveDriverImagePath(imagePath, systemRoot) ?: return false
        return !fileExists(resolved)
    }

    internal fun resolveDriverImagePath(imagePath: String, systemRoot: String): String? {
        var raw = imagePath.trim()
        if (raw.isEmpty()) return null
        if (raw.startsWith("\"")) {
            raw = raw.substring(1).substringBefore("\"")
        } else {
            val sysIndex = raw.indexOf(".sys", ignoreCase = true)
            if (sysIndex >= 0) raw = raw.substring(0, sysIndex + 4)
        }
        raw = raw.trim()
        if (raw.startsWith("\\??\\")) raw = raw.substring(4)
        val expanded = WindowsRegistryCleaner.expandEnvironmentVariables(raw)
        val normalized = when {
            expanded.startsWith("\\SystemRoot\\", ignoreCase = true) ->
                File(systemRoot, expanded.removePrefix("\\SystemRoot\\")).path
            expanded.startsWith("SystemRoot\\", ignoreCase = true) ->
                File(systemRoot, expanded.removePrefix("SystemRoot\\")).path
            expanded.startsWith("\\System32\\", ignoreCase = true) ->
                File(systemRoot, expanded.removePrefix("\\")).path
            expanded.startsWith("System32\\", ignoreCase = true) ->
                File(systemRoot, expanded).path
            else -> expanded
        }
        return if (normalized.endsWith(".sys", ignoreCase = true)) normalized else null
    }

    internal fun driverStoreRepository(
        systemRoot: String = systemRoot()
    ): File = File(systemRoot, "System32\\DriverStore\\FileRepository")

    internal fun findRepositoryFolder(repositoryDir: File?, originalName: String): File? {
        if (repositoryDir == null || originalName.isBlank()) return null
        val prefix = originalName.trim().lowercase()
        return repositoryDir.listFiles()
            ?.filter { entry -> entry.isDirectory && entry.name.lowercase().startsWith(prefix) }
            ?.maxByOrNull { entry -> entry.lastModified() }
    }

    private fun measureDirectory(folder: File): Pair<Long, Int> {
        var bytes = 0L
        var files = 0
        try {
            folder.walkTopDown()
                .onEnter { entry -> entry.isDirectory && !Files.isSymbolicLink(entry.toPath()) }
                .forEach { entry ->
                    if (entry.isFile) {
                        bytes += entry.length()
                        files++
                    }
                }
        } catch (_: Throwable) {
            // A partially readable package folder still reports what was measured.
        }
        return bytes to files
    }

    private fun driverSafetyReason(safety: CleanupSafety): String = when (safety) {
        CleanupSafety.SAFE ->
            "No device or installed application references this driver package. Administrator rights are required to remove it."
        CleanupSafety.RECENTLY_USED ->
            "Review this driver before removing it. Administrator rights are required to remove it."
        CleanupSafety.IN_USE ->
            "A device is still using this driver; removing it removes the device as well. Administrator rights are required."
    }

    private fun systemRoot(): String =
        System.getenv("SystemRoot")?.takeIf { it.isNotBlank() } ?: "C:\\Windows"

    internal fun runPnPUtil(vararg arguments: String): String? = try {
        val process = ProcessBuilder(listOf("pnputil.exe") + arguments)
            .redirectErrorStream(true)
            .start()
        val output = process.inputStream.bufferedReader(Charset.defaultCharset()).use { it.readText() }
        process.waitFor()
        if (process.exitValue() == 0) output else null
    } catch (_: Throwable) {
        null
    }

    private fun safeSubKeys(path: String): List<String> = try {
        if (!Advapi32Util.registryKeyExists(WinReg.HKEY_LOCAL_MACHINE, path)) {
            emptyList()
        } else {
            Advapi32Util.registryGetKeys(WinReg.HKEY_LOCAL_MACHINE, path)?.toList().orEmpty()
        }
    } catch (_: Throwable) {
        emptyList()
    }

    private fun safeStringValue(keyPath: String, valueName: String): String? = try {
        if (!Advapi32Util.registryKeyExists(WinReg.HKEY_LOCAL_MACHINE, keyPath)) {
            null
        } else {
            val values = Advapi32Util.registryGetValues(WinReg.HKEY_LOCAL_MACHINE, keyPath)
            values.entries
                .firstOrNull { (name, _) -> name.equals(valueName, ignoreCase = true) }
                ?.value as? String
        }
    } catch (_: Throwable) {
        null
    }

    private fun normalizeName(value: String): String =
        value.lowercase().filter { it.isLetterOrDigit() }

    private fun tokenize(value: String): List<String> =
        value.lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.isNotEmpty() }

    private val GENERIC_TOKENS = setOf(
        "update", "updates", "installer", "installers", "install", "setup",
        "program", "programs", "system", "systems", "software", "driver",
        "drivers", "service", "services", "common", "data", "cache", "caches",
        "temp", "temporary", "local", "roaming", "package", "packages", "tool",
        "tools", "app", "apps", "application", "applications", "client",
        "edition", "version", "runtime", "library", "libraries", "framework",
        "support", "assistant", "helper", "manager", "launcher", "media",
        "player", "viewer", "reader", "editor", "browser", "suite", "office",
        "corporation", "corp", "company", "limited", "inc", "llc", "gmbh",
        "technology", "technologies", "network", "networks", "security",
        "developer", "development", "desktop", "windows", "microsoft",
        "audio", "video", "graphics", "wireless", "bluetooth", "wifi",
        "ethernet", "semiconductor", "semiconductors", "electronics",
        "international", "global", "solutions", "computers", "computer",
        "labs", "lab", "microsystems", "connected", "digital", "mobile",
        "gaming", "entertainment", "device", "devices", "controller",
        "chipset", "virtual", "cable", "studio", "ga", "mon"
    )
}
