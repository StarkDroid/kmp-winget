package com.velocity.kmpwinget.data.repository

import com.velocity.kmpwinget.data.datasource.WindowsDriverStoreScanner
import com.velocity.kmpwinget.data.datasource.WindowsUpdateDriver
import com.velocity.kmpwinget.data.datasource.WindowsUpdateDriverScanner
import com.velocity.kmpwinget.domain.model.DriverClass
import com.velocity.kmpwinget.domain.model.DriverPackage
import com.velocity.kmpwinget.domain.model.OperationResult
import com.velocity.kmpwinget.domain.repository.IDriverRepository
import com.velocity.kmpwinget.domain.service.VersionComparator
import com.velocity.kmpwinget.platform.WindowsDriverUpdateInstaller
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.charset.Charset

class DriverRepositoryImpl : IDriverRepository {

    private var cachedDrivers: List<DriverPackage> = emptyList()
    private var cachedUpdates: List<WindowsUpdateDriver> = emptyList()
    private var lastUpdateSearchAt: Long = 0L

    private val updateSearchTtlMs = 10 * 60 * 1000L

    override fun getInstalledDrivers(forceRefresh: Boolean): Flow<List<DriverPackage>> = flow {
        if (!forceRefresh && cachedDrivers.isNotEmpty()) {
            emit(cachedDrivers)
            return@flow
        }

        val installed = WindowsDriverStoreScanner.scanInstalledDrivers()
        cachedDrivers = installed
        emit(installed)
    }.flowOn(Dispatchers.IO)

    override suspend fun resolveDriverUpdates(drivers: List<DriverPackage>): List<DriverPackage> = withContext(Dispatchers.IO) {
        if (drivers.isEmpty()) return@withContext emptyList()

        val now = System.currentTimeMillis()
        val updates = if (lastUpdateSearchAt > 0 && now - lastUpdateSearchAt < updateSearchTtlMs) {
            cachedUpdates
        } else {
            WindowsUpdateDriverScanner.searchDriverUpdates().also {
                cachedUpdates = it
                lastUpdateSearchAt = System.currentTimeMillis()
            }
        }

        val resolved = drivers.map { driver ->
            val cleanDriver = driver.copy(
                availableVersion = null,
                availableUpdateTitle = null,
                availableUpdateId = null,
                availableUpdateRevision = null
            )
            val update = findUpdateForDriver(driver, updates)
            if (update?.version != null) {
                cleanDriver.copy(
                    availableVersion = update.version,
                    availableUpdateTitle = update.title,
                    availableUpdateId = update.updateId,
                    availableUpdateRevision = update.revisionNumber
                )
            } else {
                cleanDriver
            }
        }
        cachedDrivers = resolved
        resolved
    }

    override suspend fun updateDriver(driver: DriverPackage): Flow<OperationResult> = flow {
        emit(
            OperationResult.Loading(
                title = "Checking for Driver Updates",
                message = "Searching Windows Update for ${driver.displayName}...",
                currentProgress = 0.1f
            )
        )

        val update = if (driver.hasUpdate && !driver.availableUpdateId.isNullOrBlank() &&
            driver.availableUpdateRevision != null
        ) {
            // The update was already resolved from the Windows Update Agent, so we
            // can go straight to download and install using its stable identity.
            WindowsUpdateDriver(
                title = driver.availableUpdateTitle ?: driver.displayName,
                version = driver.availableVersion,
                date = null,
                updateId = driver.availableUpdateId,
                revisionNumber = driver.availableUpdateRevision
            )
        } else {
            val search = WindowsUpdateDriverScanner.searchDriverUpdatesResult()
            if (!search.isSuccess) {
                emit(
                    OperationResult.Error(
                        message = "Could not check for driver updates.",
                        details = search.error,
                        logOutput = search.error.orEmpty()
                    )
                )
                return@flow
            }

            cachedUpdates = search.updates
            lastUpdateSearchAt = System.currentTimeMillis()
            findUpdateForDriver(driver, search.updates)
        }

        if (update == null) {
            emit(
                OperationResult.Success(
                    message = "No driver update available for ${driver.displayName}.",
                    details = "Windows Update reports that the installed version " +
                        "${driver.driverVersion.ifBlank { "of this driver" }} is current."
                )
            )
            return@flow
        }

        if (!driver.hasUpdate) {
            // "Scan / Update" performs a check only. Installation requires a
            // second, explicit click on the now-visible "Update Driver" action.
            emit(
                OperationResult.Success(
                    message = "Driver update found for ${driver.displayName}.",
                    details = "Windows Update offers version ${update.version ?: "newer"}. " +
                        "The driver list will refresh so you can install it with Update Driver."
                )
            )
            return@flow
        }

        emit(
            OperationResult.Loading(
                title = "Installing Driver Update",
                message = "Downloading ${update.title.ifBlank { driver.displayName }}...",
                currentProgress = 0.35f
            )
        )

        val result = WindowsDriverUpdateInstaller.install(update)
        if (result.success) {
            // Force the next refresh to re-query WUA instead of reusing the
            // pre-installation search cache.
            cachedUpdates = emptyList()
            lastUpdateSearchAt = 0L
            emit(
                OperationResult.Success(
                    message = result.message,
                    details = buildString {
                        append("Windows Update Agent installed the driver package.")
                        if (result.rebootRequired) {
                            append(" A system restart is required to complete the installation.")
                        }
                    },
                    logOutput = result.logOutput
                )
            )
        } else {
            emit(
                OperationResult.Error(
                    message = result.message,
                    details = result.details,
                    logOutput = result.logOutput
                )
            )
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun deleteDriver(driver: DriverPackage): Flow<OperationResult> = flow {
        emit(
            OperationResult.Loading(
                title = "Deleting Driver Package",
                message = "Uninstalling ${driver.publishedName} (${driver.displayName}) from the Windows Driver Store...",
                currentProgress = 0.2f
            )
        )

        val logOutput = StringBuilder()
        try {
            val process = ProcessBuilder("pnputil.exe", "/delete-driver", driver.publishedName, "/uninstall")
                .redirectErrorStream(true)
                .start()

            BufferedReader(InputStreamReader(process.inputStream, Charset.defaultCharset())).use { reader ->
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    val outputLine = line ?: continue
                    if (outputLine.isBlank()) continue
                    logOutput.appendLine(outputLine)
                    emit(
                        OperationResult.Loading(
                            title = "Deleting Driver Package",
                            message = outputLine.take(80),
                            currentProgress = 0.6f,
                            logOutput = logOutput.toString()
                        )
                    )
                }
            }
            process.waitFor()

            val finalLog = logOutput.toString()
            if (process.exitValue() == 0) {
                cachedDrivers = cachedDrivers.filterNot {
                    it.publishedName.equals(driver.publishedName, ignoreCase = true)
                }
                emit(
                    OperationResult.Success(
                        message = "Driver package ${driver.publishedName} successfully deleted and uninstalled.",
                        logOutput = finalLog
                    )
                )
            } else {
                emit(
                    OperationResult.Error(
                        message = "Failed to delete driver package ${driver.publishedName}",
                        details = "This operation requires administrator privileges.",
                        logOutput = finalLog
                    )
                )
            }
        } catch (e: Exception) {
            emit(
                OperationResult.Error(
                    message = "Error deleting driver: ${e.message}",
                    logOutput = logOutput.toString()
                )
            )
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun scanPnpDevices(): OperationResult = withContext(Dispatchers.IO) {
        try {
            val process = ProcessBuilder("pnputil.exe", "/scan-devices")
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader(Charset.defaultCharset()).use { it.readText() }
            process.waitFor()

            if (process.exitValue() == 0) {
                OperationResult.Success("Windows Plug and Play device scan completed successfully.")
            } else {
                OperationResult.Error(
                    message = "Windows Plug and Play device scan failed.",
                    details = output.lines().filter { it.isNotBlank() }.takeLast(4).joinToString("\n")
                )
            }
        } catch (e: Exception) {
            OperationResult.Error("Device scan failed: ${e.message}")
        }
    }

    /**
     * Matches a Windows Update driver package to an installed Driver Store package.
     *
     * Windows Update titles follow the pattern "<Provider> - <Class> - <Version>", so a
     * match requires both the vendor and the device class to be present in the title.
     */
    private fun findUpdateForDriver(
        driver: DriverPackage,
        updates: List<WindowsUpdateDriver>
    ): WindowsUpdateDriver? {
        val providerTokens = providerTokens(driver.providerName)
        if (providerTokens.isEmpty()) return null

        val classTokens = classTokens(driver.driverClass)
        return updates.asSequence()
            .filter { update ->
                val title = normalize(update.title)
                val version = update.version
                !version.isNullOrBlank() &&
                    providerTokens.any { title.contains(it) } &&
                    (classTokens.isEmpty() || classTokens.any { title.contains(it) }) &&
                    VersionComparator.isNewer(driver.driverVersion, version)
            }
            .reduceOrNull { best, candidate ->
                val bestVersion = best.version.orEmpty()
                val candidateVersion = candidate.version.orEmpty()
                if (VersionComparator.compare(candidateVersion, bestVersion) > 0) candidate else best
            }
    }

    private fun providerTokens(provider: String): List<String> {
        val normalized = normalize(provider)
        if (normalized.length < 4) return emptyList()

        val tokens = mutableListOf(normalized)
        val lower = provider.lowercase()
        when {
            lower.contains("intel") -> tokens += "intel"
            lower.contains("amd") || lower.contains("advanced micro") -> tokens += "amd"
            lower.contains("nvidia") -> tokens += "nvidia"
            lower.contains("realtek") -> tokens += "realtek"
            lower.contains("qualcomm") -> tokens += "qualcomm"
            lower.contains("broadcom") -> tokens += "broadcom"
            lower.contains("mediatek") -> tokens += "mediatek"
            lower.contains("synaptics") -> tokens += "synaptics"
        }
        return tokens.filter { it.length >= 4 }.distinct()
    }

    private fun classTokens(driverClass: DriverClass): List<String> {
        return when (driverClass) {
            DriverClass.DISPLAY -> listOf("display", "graphics", "video")
            DriverClass.NETWORK -> listOf("network", "net", "wifi", "wlan", "ethernet", "wireless")
            DriverClass.AUDIO -> listOf("audio", "media", "sound")
            DriverClass.BLUETOOTH -> listOf("bluetooth")
            DriverClass.SYSTEM -> listOf("system", "chipset", "processor", "firmware")
            DriverClass.PERIPHERALS -> listOf("hid", "keyboard", "mouse", "usb", "input", "touchpad")
            DriverClass.OTHER -> emptyList()
        }
    }

    private fun normalize(value: String): String {
        return value.lowercase().replace(Regex("[^a-z0-9]"), "")
    }
}
