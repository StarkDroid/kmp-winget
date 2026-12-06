package com.velocity.kmpwinget.data.repository

import com.velocity.kmpwinget.core.Formatting
import com.velocity.kmpwinget.data.datasource.NativeUninstaller
import com.velocity.kmpwinget.data.datasource.WinGetExecutor
import com.velocity.kmpwinget.data.datasource.WinGetParser
import com.velocity.kmpwinget.data.datasource.WindowsCleanupScanner
import com.velocity.kmpwinget.data.datasource.WindowsRegistryScanner
import com.velocity.kmpwinget.domain.model.OperationResult
import com.velocity.kmpwinget.domain.model.Package
import com.velocity.kmpwinget.domain.model.UninstallOptions
import com.velocity.kmpwinget.domain.service.PackageDeduplicator
import com.velocity.kmpwinget.domain.model.PackageDetails
import com.velocity.kmpwinget.domain.service.VersionComparator
import com.velocity.kmpwinget.domain.repository.IPackageRepository
import com.velocity.kmpwinget.platform.WindowsFileActions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.coroutineContext

class PackageRepositoryImpl : IPackageRepository {

    private var cachedPackages: List<Package> = emptyList()
    private var cachedUpgrades: List<Package> = emptyList()

    private data class CachedLocalResolution(
        val availableVersion: String?,
        val matchedWingetId: String?,
        val createdAt: Long,
        val fromDisk: Boolean = false
    )

    private val localResolutionCache = ConcurrentHashMap<String, CachedLocalResolution>()
    private val localResolutionTtlMs = 5 * 60 * 1000L
    private val persistedResolutionTtlMs = 12 * 60 * 60 * 1000L

    private val localCacheFile: File by lazy {
        val root = System.getenv("LOCALAPPDATA")?.takeIf { it.isNotBlank() }
            ?: System.getProperty("user.home")
        File(root, "KMPWinGet/local-update-cache.json")
    }

    @Volatile
    private var diskCacheLoaded = false

    private fun localCacheKey(pkg: Package): String =
        "${pkg.id}|${pkg.version}|${pkg.name.lowercase()}"

    private fun ensurePersistedCacheLoaded() {
        if (diskCacheLoaded) return

        synchronized(this) {
            if (diskCacheLoaded) return
            diskCacheLoaded = true

            try {
                if (!localCacheFile.isFile) return
                val root = Json.parseToJsonElement(localCacheFile.readText()).jsonObject
                val entries = root["entries"]?.jsonObject ?: return
                val now = System.currentTimeMillis()

                entries.forEach { (key, element) ->
                    val entry = element.jsonObject
                    val cachedAt = entry["at"]?.jsonPrimitive?.longOrNull ?: return@forEach
                    if (now - cachedAt > persistedResolutionTtlMs) return@forEach

                    localResolutionCache[key] = CachedLocalResolution(
                        availableVersion = entry["availableVersion"]?.jsonPrimitive?.contentOrNull,
                        matchedWingetId = entry["matchedWingetId"]?.jsonPrimitive?.contentOrNull,
                        createdAt = cachedAt,
                        fromDisk = true
                    )
                }
            } catch (_: Throwable) {
                // A corrupt cache must never block the update check.
            }
        }
    }

    private fun persistLocalCache() {
        try {
            val now = System.currentTimeMillis()
            val root = buildJsonObject {
                put("version", 1)
                put("entries", buildJsonObject {
                    localResolutionCache.forEach { (key, value) ->
                        if (now - value.createdAt <= persistedResolutionTtlMs) {
                            put(key, buildJsonObject {
                                value.availableVersion?.let { put("availableVersion", it) }
                                value.matchedWingetId?.let { put("matchedWingetId", it) }
                                put("at", value.createdAt)
                            })
                        }
                    }
                })
            }

            localCacheFile.parentFile?.mkdirs()
            localCacheFile.writeText(root.toString())
        } catch (_: Throwable) {
            // Cache is an optimisation only; disk errors are non-fatal.
        }
    }

    override fun getInstalledPackages(forceRefresh: Boolean): Flow<List<Package>> = flow {
        if (!forceRefresh && cachedPackages.isNotEmpty()) {
            emit(cachedPackages)
            return@flow
        }

        // 1. Fast initial emission from cache or Windows Registry (<30ms)
        var fastRegistryApps: List<Package> = emptyList()
        if (cachedPackages.isNotEmpty()) {
            emit(cachedPackages)
        } else {
            fastRegistryApps = WindowsRegistryScanner.scanInstalledApps()
            if (fastRegistryApps.isNotEmpty()) {
                emit(PackageDeduplicator.deduplicate(fastRegistryApps))
            }
        }

        // 2. Real-time authoritative list from WinGet CLI (~1.2s)
        val result = WinGetExecutor.execute("list", "--accept-source-agreements", "--disable-interactivity")
        val packages = WinGetParser.parseListOutput(result.stdout)

        if (packages.isNotEmpty()) {
            val upgradeMap = cachedUpgrades.associate { it.id to (it.availableVersion ?: "") }
            val mergedPackages = packages.map { pkg ->
                if (upgradeMap.containsKey(pkg.id)) {
                    pkg.copy(availableVersion = upgradeMap[pkg.id])
                } else {
                    pkg
                }
            }

            val combined = if (fastRegistryApps.isNotEmpty()) {
                mergedPackages + fastRegistryApps
            } else if (cachedPackages.isNotEmpty()) {
                mergedPackages + cachedPackages.filter { it.isLocal }
            } else {
                mergedPackages
            }

            val deduplicated = PackageDeduplicator.deduplicate(combined)
            cachedPackages = deduplicated
            emit(deduplicated)
        } else if (cachedPackages.isNotEmpty()) {
            emit(cachedPackages)
        }
    }.flowOn(Dispatchers.IO)

    override fun getUpgradablePackages(forceRefresh: Boolean): Flow<List<Package>> = flow {
        if (!forceRefresh && cachedUpgrades.isNotEmpty()) {
            emit(cachedUpgrades)
            return@flow
        }

        // 1. Fast initial emission from cache or known upgradable packages
        if (cachedUpgrades.isNotEmpty()) {
            emit(cachedUpgrades)
        } else {
            val knownFromCached = cachedPackages.filter { it.hasUpdate }
            if (knownFromCached.isNotEmpty()) {
                emit(knownFromCached)
            }
        }

        // 2. Real-time authoritative upgrades from WinGet CLI (~1.5s)
        val result = WinGetExecutor.execute("list", "--upgrade-available", "--accept-source-agreements", "--disable-interactivity")
        val upgrades = WinGetParser.parseListOutput(result.stdout).filter { it.hasUpdate }
        val deduplicated = PackageDeduplicator.deduplicate(upgrades)

        cachedUpgrades = deduplicated
        emit(deduplicated)
    }.flowOn(Dispatchers.IO)

    override suspend fun resolveUpdatesForLocalPackages(
        packages: List<Package>,
        forceRefresh: Boolean,
        onProgress: ((processed: Int, total: Int) -> Unit)?
    ): List<Package> = withContext(Dispatchers.IO) {
        if (forceRefresh) {
            localResolutionCache.clear()
            runCatching { localCacheFile.delete() }
            diskCacheLoaded = true
        } else {
            ensurePersistedCacheLoaded()
        }

        val eligible = packages.filter {
            it.isLocal &&
                    it.availableVersion.isNullOrBlank() &&
                    it.version.isNotBlank() &&
                    !it.version.contains("Unknown", ignoreCase = true)
        }
        if (eligible.isEmpty()) {
            onProgress?.invoke(0, 0)
            return@withContext packages
        }

        val resolvedMap = mutableMapOf<String, Package>()
        var processed = 0
        onProgress?.invoke(0, eligible.size)

        // Local app resolution is network-bound. Run a wider batch than before and cache the
        // result on disk so restarts stay fast too.
        eligible.chunked(8).forEach { chunk ->
            coroutineScope {
                val deferreds = chunk.map { pkg ->
                    async {
                        val cacheKey = localCacheKey(pkg)
                        localResolutionCache[cacheKey]?.let { cached ->
                            val ttl = if (cached.fromDisk) persistedResolutionTtlMs else localResolutionTtlMs
                            if (System.currentTimeMillis() - cached.createdAt < ttl) {
                                return@async pkg.copy(
                                    availableVersion = cached.availableVersion ?: pkg.availableVersion,
                                    matchedWingetId = cached.matchedWingetId ?: pkg.matchedWingetId
                                )
                            }
                        }

                        try {
                            val cleanName = cleanNameForQuery(pkg.name)
                            if (cleanName.length < 2) return@async pkg

                            // Search the WinGet source only. Querying every source for every local
                            // app is slower and more likely to return an unrelated Store match.
                            var searchResult = WinGetExecutor.execute(
                                "search", "--count", "3", "-q", cleanName,
                                "--source", "winget",
                                "--accept-source-agreements", "--disable-interactivity"
                            )
                            var candidates = WinGetParser.parseListOutput(searchResult.stdout)

                            // Fallback to first word if multi-word name returned no candidates
                            if (candidates.isEmpty() && cleanName.contains(" ")) {
                                val firstWord = cleanName.substringBefore(" ").trim()
                                if (firstWord.length >= 3) {
                                    searchResult = WinGetExecutor.execute(
                                        "search", "--count", "3", "-q", firstWord,
                                        "--source", "winget",
                                        "--accept-source-agreements", "--disable-interactivity"
                                    )
                                    candidates = WinGetParser.parseListOutput(searchResult.stdout)
                                }
                            }

                            val matched = candidates.firstOrNull { cand ->
                                cand.name.equals(cleanName, ignoreCase = true) ||
                                        cand.name.contains(cleanName, ignoreCase = true) ||
                                        cleanName.contains(cand.name, ignoreCase = true)
                            }

                            if (matched != null && VersionComparator.isNewer(current = pkg.version, available = matched.version)) {
                                val fullId = if (matched.id.endsWith("…")) {
                                    val showResult = WinGetExecutor.execute(
                                        "show", "-q", cleanName,
                                        "--source", "winget",
                                        "--accept-source-agreements", "--disable-interactivity"
                                    )
                                    val showDetails = WinGetParser.parseShowOutput(showResult.stdout)
                                    showDetails?.id ?: matched.id.removeSuffix("…")
                                } else {
                                    matched.id
                                }

                                pkg.copy(
                                    availableVersion = matched.version,
                                    matchedWingetId = fullId
                                )
                            } else {
                                pkg
                            }
                        } catch (_: Throwable) {
                            pkg
                        }
                    }
                }
                val resolvedAt = System.currentTimeMillis()
                deferreds.awaitAll().forEach { resolvedPkg ->
                    resolvedMap[resolvedPkg.id] = resolvedPkg
                    localResolutionCache[localCacheKey(resolvedPkg)] = CachedLocalResolution(
                        availableVersion = resolvedPkg.availableVersion,
                        matchedWingetId = resolvedPkg.matchedWingetId,
                        createdAt = resolvedAt
                    )
                }
            }

            processed = (processed + chunk.size).coerceAtMost(eligible.size)
            onProgress?.invoke(processed, eligible.size)
        }

        persistLocalCache()
        PackageDeduplicator.deduplicate(packages.map { resolvedMap[it.id] ?: it })
    }

    override suspend fun upgradePackage(
        packageId: String,
        packageName: String,
        matchedWingetId: String?
    ): Flow<OperationResult> = flow {
        emit(
            OperationResult.Loading(
                title = "Updating $packageName",
                message = "Connecting to repository...",
                currentProgress = 0.2f
            )
        )

        val targetId = matchedWingetId ?: if (!packageId.startsWith("ARP\\")) packageId else null
        val logOutput = StringBuilder()
        var isSuccess = false

        val args = if (!targetId.isNullOrBlank()) {
            listOf("upgrade", "--id", targetId, "--exact", "--silent", "--accept-package-agreements", "--accept-source-agreements", "--disable-interactivity")
        } else {
            val cleanName = cleanNameForQuery(packageName)
            listOf("upgrade", "--name", cleanName, "--silent", "--accept-package-agreements", "--accept-source-agreements", "--disable-interactivity")
        }

        try {
            WinGetExecutor.streamExecution(*args.toTypedArray()).collect { line ->
                logOutput.appendLine(line)
                emit(
                    OperationResult.Loading(
                        title = "Updating $packageName",
                        message = line.take(80),
                        currentProgress = 0.6f,
                        logOutput = logOutput.toString()
                    )
                )
                if (line.contains("Successfully installed", ignoreCase = true) ||
                    line.contains("No applicable update found", ignoreCase = true)) {
                    isSuccess = true
                }
            }

            var finalLog = logOutput.toString()

            // If "No installed package found" or upgrade couldn't match local ARP, run in-place install
            if (!isSuccess && !targetId.isNullOrBlank() && (finalLog.contains("No installed package found", ignoreCase = true) || finalLog.contains("Failed", ignoreCase = true))) {
                emit(
                    OperationResult.Loading(
                        title = "Updating $packageName",
                        message = "Running in-place package installer...",
                        currentProgress = 0.7f,
                        logOutput = finalLog
                    )
                )

                val installArgs = listOf("install", "--id", targetId, "--exact", "--silent", "--accept-package-agreements", "--accept-source-agreements", "--disable-interactivity")
                WinGetExecutor.streamExecution(*installArgs.toTypedArray()).collect { line ->
                    logOutput.appendLine(line)
                    emit(
                        OperationResult.Loading(
                            title = "Updating $packageName",
                            message = line.take(80),
                            currentProgress = 0.85f,
                            logOutput = logOutput.toString()
                        )
                    )
                    if (line.contains("Successfully installed", ignoreCase = true)) {
                        isSuccess = true
                    }
                }
                finalLog = logOutput.toString()
            }

            if (isSuccess || finalLog.contains("Successfully installed", ignoreCase = true) || finalLog.contains("No applicable update found", ignoreCase = true)) {
                cachedPackages = emptyList()
                cachedUpgrades = emptyList()
                emit(
                    OperationResult.Success(
                        message = "Successfully updated $packageName",
                        logOutput = finalLog
                    )
                )
            } else {
                emit(
                    OperationResult.Error(
                        message = "Update could not be completed for $packageName",
                        details = finalLog.lines().takeLast(5).joinToString("\n"),
                        logOutput = finalLog
                    )
                )
            }
        } catch (e: Exception) {
            emit(
                OperationResult.Error(
                    message = "Error during upgrade: ${e.message}",
                    logOutput = logOutput.toString()
                )
            )
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun uninstallPackage(
        pkg: Package,
        options: UninstallOptions
    ): Flow<OperationResult> = flow {
        emit(
            OperationResult.Loading(
                title = "Uninstalling ${pkg.name}",
                message = "Preparing the uninstaller...",
                currentProgress = 0.2f
            )
        )

        val logOutput = StringBuilder()
        val isSuccess = performUninstall(pkg, options) { line ->
            logOutput.appendLine(line)
            emit(
                OperationResult.Loading(
                    title = "Uninstalling ${pkg.name}",
                    message = line.take(120),
                    currentProgress = 0.6f,
                    logOutput = logOutput.toString()
                )
            )
        }

        val finalLog = logOutput.toString()
        if (isSuccess) {
            cachedPackages = emptyList()
            cachedUpgrades = emptyList()
            emit(
                OperationResult.Success(
                    message = "Successfully uninstalled ${pkg.name}",
                    logOutput = finalLog
                )
            )
        } else {
            emit(
                OperationResult.Error(
                    message = "Failed to uninstall ${pkg.name}",
                    details = finalLog.lines().filter { it.isNotBlank() }.takeLast(6).joinToString("\n"),
                    logOutput = finalLog
                )
            )
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Shared uninstall pipeline: registered Windows uninstaller, then WinGet,
     * then the optional force-remove fallback, and finally app-data cleanup.
     */
    private suspend fun performUninstall(
        pkg: Package,
        options: UninstallOptions,
        onLog: suspend (String) -> Unit
    ): Boolean {
        coroutineContext.ensureActive()

        var success = false
        val isLocal = pkg.isLocal || pkg.id.startsWith("ARP\\", ignoreCase = true)
        val hasRegisteredUninstaller =
            !pkg.quietUninstallString.isNullOrBlank() || !pkg.uninstallString.isNullOrBlank()
        var nativeAttempted = false

        suspend fun runRegisteredUninstaller(): Boolean {
            nativeAttempted = true
            onLog("Running the registered Windows uninstaller...")
            val native = NativeUninstaller.uninstall(pkg)
            native.log.lineSequence().filter { it.isNotBlank() }.forEach { onLog(it) }
            if (!native.attempted) {
                onLog("No registered uninstaller could be used.")
            }
            return native.success
        }

        // 1. Prefer the vendor's own uninstall command for local/ARP entries.
        if (isLocal && hasRegisteredUninstaller) {
            success = runRegisteredUninstaller()
        }

        // 2. WinGet uninstall for WinGet/MSStore packages, or as a fallback.
        if (!success) {
            val args = if (pkg.id.startsWith("ARP\\")) {
                val cleanName = cleanNameForQuery(pkg.name)
                listOf("uninstall", "--name", cleanName, "--silent", "--accept-source-agreements", "--disable-interactivity")
            } else {
                listOf("uninstall", "--id", pkg.id, "--exact", "--silent", "--accept-source-agreements", "--disable-interactivity")
            }

            var wingetSuccess = false
            try {
                WinGetExecutor.streamExecution(*args.toTypedArray()).collect { line ->
                    onLog(line)
                    if (line.contains("Successfully uninstalled", ignoreCase = true)) {
                        wingetSuccess = true
                    }
                }
            } catch (e: Exception) {
                onLog("WinGet uninstall error: ${e.message}")
            }
            success = wingetSuccess
        }

        // 2b. If WinGet failed but a registered vendor uninstaller exists, try it.
        if (!success && !nativeAttempted && hasRegisteredUninstaller) {
            success = runRegisteredUninstaller()
        }

        // 3. Explicitly consented force-remove fallback for stubborn local packages.
        if (!success && options.forceRemoveOnFailure && isLocal) {
            onLog("Force-removing the uninstall entry and install folder...")
            val forced = NativeUninstaller.forceRemove(pkg)
            forced.log.lineSequence().filter { it.isNotBlank() }.forEach { onLog(it) }
            success = forced.success
        }

        // 4. Remove app data only after the package is actually gone.
        if (success && options.removeAppData) {
            onLog("Searching for leftover app data...")
            val appData = try {
                WindowsCleanupScanner.scanPackageAppData(pkg, onProgress = {})
            } catch (e: Exception) {
                onLog("App data scan failed: ${e.message}")
                emptyList()
            }

            if (appData.isEmpty()) {
                onLog("No matching app data folders were found.")
            } else {
                var removed = 0
                var failed = 0
                var reclaimedBytes = 0L

                appData.forEach { item ->
                    coroutineContext.ensureActive()
                    onLog("Removing ${item.path}...")
                    val result = WindowsFileActions.moveToTrash(item.path)
                    if (result.isSuccess) {
                        removed++
                        reclaimedBytes += item.sizeBytes
                    } else {
                        failed++
                        onLog("Could not remove ${item.name}: ${result.exceptionOrNull()?.message ?: "unknown error"}")
                    }
                }

                val suffix = if (failed > 0) " ($failed could not be removed)" else ""
                onLog(
                    "Moved $removed app data folder(s) to the Recycle Bin " +
                        "(${Formatting.bytes(reclaimedBytes)})$suffix."
                )
            }
        }

        return success
    }

    override suspend fun upgradeMultiplePackages(packages: List<Package>): Flow<OperationResult> = flow {
        if (packages.isEmpty()) {
            emit(OperationResult.Idle)
            return@flow
        }

        val total = packages.size
        var succeeded = 0
        var failed = 0
        val combinedLogs = StringBuilder()

        packages.forEachIndexed { index, pkg ->
            val progress = (index.toFloat()) / total.toFloat()
            emit(
                OperationResult.Loading(
                    title = "Updating Packages (${index + 1}/$total)",
                    message = "Currently updating ${pkg.name}...",
                    currentProgress = progress,
                    step = index + 1,
                    totalSteps = total,
                    logOutput = combinedLogs.toString()
                )
            )

            val targetId = pkg.targetUpgradeId.takeIf { !it.startsWith("ARP\\") }
            val args = if (!targetId.isNullOrBlank()) {
                listOf("upgrade", "--id", targetId, "--exact", "--silent", "--accept-package-agreements", "--accept-source-agreements", "--disable-interactivity")
            } else {
                val cleanName = cleanNameForQuery(pkg.name)
                listOf("upgrade", "--name", cleanName, "--silent", "--accept-package-agreements", "--accept-source-agreements", "--disable-interactivity")
            }

            var pkgSuccess = false
            try {
                WinGetExecutor.streamExecution(*args.toTypedArray()).collect { line ->
                    combinedLogs.appendLine("[${pkg.name}] $line")
                    if (line.contains("Successfully installed", ignoreCase = true) ||
                        line.contains("No applicable update found", ignoreCase = true)) {
                        pkgSuccess = true
                    }
                }
                if (pkgSuccess) {
                    succeeded++
                } else {
                    failed++
                }
            } catch (_: Exception) {
                failed++
            }
        }

        cachedPackages = emptyList()
        cachedUpgrades = emptyList()

        if (failed == 0) {
            emit(
                OperationResult.Success(
                    message = "All $succeeded packages updated successfully!",
                    logOutput = combinedLogs.toString()
                )
            )
        } else {
            emit(
                OperationResult.Success(
                    message = "Updated $succeeded packages ($failed failed)",
                    details = "Check operation logs for details.",
                    logOutput = combinedLogs.toString()
                )
            )
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun uninstallMultiplePackages(
        packages: List<Package>,
        options: UninstallOptions
    ): Flow<OperationResult> = flow {
        if (packages.isEmpty()) {
            emit(OperationResult.Idle)
            return@flow
        }

        val total = packages.size
        var succeeded = 0
        var failed = 0
        val combinedLogs = StringBuilder()

        packages.forEachIndexed { index, pkg ->
            val progress = (index.toFloat()) / total.toFloat()
            emit(
                OperationResult.Loading(
                    title = "Uninstalling Packages (${index + 1}/$total)",
                    message = "Removing ${pkg.name}...",
                    currentProgress = progress,
                    step = index + 1,
                    totalSteps = total,
                    logOutput = combinedLogs.toString()
                )
            )

            val pkgSuccess = performUninstall(pkg, options) { line ->
                combinedLogs.appendLine("[${pkg.name}] $line")
            }
            if (pkgSuccess) {
                succeeded++
            } else {
                failed++
            }
        }

        cachedPackages = emptyList()
        cachedUpgrades = emptyList()

        if (failed == 0) {
            emit(
                OperationResult.Success(
                    message = "All $succeeded packages uninstalled successfully!",
                    logOutput = combinedLogs.toString()
                )
            )
        } else {
            emit(
                OperationResult.Success(
                    message = "Uninstalled $succeeded packages ($failed failed)",
                    details = "Check logs for any packages requiring manual removal.",
                    logOutput = combinedLogs.toString()
                )
            )
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun getPackageDetails(pkg: Package): PackageDetails = withContext(Dispatchers.IO) {
        try {
            val targetId = pkg.matchedWingetId ?: pkg.id
            var result = if (!targetId.startsWith("ARP\\", ignoreCase = true) && targetId.isNotBlank()) {
                WinGetExecutor.execute("show", "--id", targetId, "--accept-source-agreements", "--disable-interactivity")
            } else {
                WinGetExecutor.execute("show", "-q", cleanNameForQuery(pkg.name), "--accept-source-agreements", "--disable-interactivity")
            }

            if (!result.isSuccess || result.stdout.isBlank() || result.stdout.contains("No package found", ignoreCase = true)) {
                val cleanName = cleanNameForQuery(pkg.name)
                result = WinGetExecutor.execute("show", "-q", cleanName, "--accept-source-agreements", "--disable-interactivity")
            }

            WinGetParser.parseFullPackageDetails(result.stdout, pkg)
        } catch (_: Throwable) {
            WinGetParser.parseFullPackageDetails("", pkg)
        }
    }

    private fun cleanNameForQuery(name: String): String {
        return name
            .replace(Regex("\\s*\\(.*?\\)"), "")
            .replace(Regex("\\s*v?\\d+(\\.\\d+)*.*$"), "")
            .replace(Regex("\\s*version\\s*\\d+.*$", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s*\\d+-bit", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { name.trim() }
    }
}
