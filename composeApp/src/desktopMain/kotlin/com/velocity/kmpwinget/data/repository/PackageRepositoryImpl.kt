package com.velocity.kmpwinget.data.repository

import com.velocity.kmpwinget.core.Formatting
import com.velocity.kmpwinget.data.datasource.NativeUninstaller
import com.velocity.kmpwinget.data.datasource.PackageIconResolver
import com.velocity.kmpwinget.data.datasource.ProcessRunResult
import com.velocity.kmpwinget.data.datasource.ProcessRunner
import com.velocity.kmpwinget.data.datasource.WinGetExecutor
import com.velocity.kmpwinget.data.datasource.WinGetParser
import com.velocity.kmpwinget.data.datasource.WindowsCleanupScanner
import com.velocity.kmpwinget.data.datasource.WindowsRegistryCleaner
import com.velocity.kmpwinget.data.datasource.WindowsRegistryScanner
import com.velocity.kmpwinget.domain.model.OperationResult
import com.velocity.kmpwinget.domain.model.Package
import com.velocity.kmpwinget.domain.model.UninstallOptions
import com.velocity.kmpwinget.domain.service.PackageDeduplicator
import com.velocity.kmpwinget.domain.service.PackageUpdatePlanner
import com.velocity.kmpwinget.domain.service.PackageUpdateSource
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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

    /**
     * Serializes every mutating package operation (upgrade, uninstall, batch
     * uninstall). Vendor installers are interactive processes; running two
     * at once interleaves wizards and risks corrupting shared components.
     * Operations queue on this mutex instead of overlapping.
     */
    private val operationMutex = Mutex()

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

        // Fast initial emission from cache or Windows Registry (<30ms)
        var fastRegistryApps: List<Package> = emptyList()
        if (cachedPackages.isNotEmpty()) {
            emit(cachedPackages)
        } else {
            fastRegistryApps = WindowsRegistryScanner.scanInstalledApps()
            if (fastRegistryApps.isNotEmpty()) {
                emit(PackageDeduplicator.deduplicate(fastRegistryApps))
            }
        }

        // Real-time authoritative list from WinGet CLI (~1.2s)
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
            val arpSource = fastRegistryApps.ifEmpty {
                cachedPackages.filter { it.isLocal }
            }
            val enriched = PackageIconResolver.enrich(deduplicated, arpSource)
            cachedPackages = enriched
            emit(enriched)
        } else if (cachedPackages.isNotEmpty()) {
            emit(cachedPackages)
        }
    }.flowOn(Dispatchers.IO)

    override fun getUpgradablePackages(forceRefresh: Boolean): Flow<List<Package>> = flow {
        if (!forceRefresh && cachedUpgrades.isNotEmpty()) {
            emit(cachedUpgrades)
            return@flow
        }

        // Fast initial emission from cache or known upgradable packages
        if (cachedUpgrades.isNotEmpty()) {
            emit(cachedUpgrades)
        } else {
            val knownFromCached = cachedPackages.filter { it.hasUpdate }
            if (knownFromCached.isNotEmpty()) {
                emit(knownFromCached)
            }
        }

        // Real-time authoritative upgrades from WinGet CLI (~1.5s)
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
                                isConfidentNameMatch(pkg.name, cand.name)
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

    override suspend fun upgradePackage(pkg: Package): Flow<OperationResult> = flow {
        operationMutex.withLock {
            emit(
                OperationResult.Loading(
                    title = "Updating ${pkg.name}",
                    message = "Connecting to repository...",
                    currentProgress = 0.1f
                )
            )

            val plan = PackageUpdatePlanner.plan(pkg)
            val targetId = pkg.matchedWingetId
                ?: pkg.id.takeUnless { it.startsWith("ARP\\", ignoreCase = true) }
            val logOutput = StringBuilder()
            var verifiedVersion: String? = null
            var usedSource: PackageUpdateSource? = null

            suspend fun onLine(line: String) {
                logOutput.appendLine(line)
                emit(
                    OperationResult.Loading(
                        title = "Updating ${pkg.name}",
                        message = line.take(100),
                        currentProgress = 0.5f,
                        logOutput = logOutput.toString()
                    )
                )
            }

            for (source in plan.sources) {
                coroutineContext.ensureActive()
                logOutput.appendLine("--- Source: $source (${plan.reason}) ---")
                onLine("Trying ${source.name.lowercase().replace('_', ' ')} source...")

                val result = when (source) {
                    PackageUpdateSource.WINGET_SILENT ->
                        attemptWingetUpdate(pkg, targetId, silent = true, onLine = ::onLine)
                    PackageUpdateSource.WINGET_INTERACTIVE ->
                        attemptWingetUpdate(pkg, targetId, silent = false, onLine = ::onLine)
                    PackageUpdateSource.VENDOR_INTERACTIVE ->
                        runVendorInstallerInteractively(pkg, ::onLine)
                    PackageUpdateSource.SCOOP ->
                        runScoopUpdate(pkg, ::onLine)
                } ?: continue

                if (result.timedOut) {
                    logOutput.appendLine("${pkg.name} installer timed out; stopping that attempt.")
                    continue
                }

                val installed = installedVersionOf(pkg, targetId)
                if (isUpgradeVerified(installed, pkg.availableVersion, pkg.version)) {
                    verifiedVersion = installed
                    usedSource = source
                    break
                }

                logOutput.appendLine(
                    "Installer finished (exit ${result.exitCode}) but ${pkg.name} is still on " +
                        "version ${installed ?: pkg.version}."
                )
                onLine("Finished, but the version did not change. Trying the next source...")
            }

            if (verifiedVersion != null) {
                cachedPackages = emptyList()
                cachedUpgrades = emptyList()
                emit(
                    OperationResult.Success(
                        message = "Successfully updated ${pkg.name} to $verifiedVersion",
                        details = "Verified against the installed package list (source: $usedSource).",
                        logOutput = logOutput.toString()
                    )
                )
            } else {
                emit(
                    OperationResult.Error(
                        message = "Update could not be verified for ${pkg.name}",
                        details = "Still on version ${verifiedVersion ?: pkg.version} after trying " +
                            "${plan.sources.joinToString()} (${plan.reason}). The package may require " +
                            "a manual update from the vendor.",
                        logOutput = logOutput.toString()
                    )
                )
            }
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun attemptWingetUpdate(
        pkg: Package,
        targetId: String?,
        silent: Boolean,
        onLine: suspend (String) -> Unit
    ): ProcessRunResult {
        val args = wingetUpgradeArgs("upgrade", pkg, targetId, silent)
        var result = WinGetExecutor.streamExecutionResult(*args.toTypedArray(), onLine = onLine)

        // Some ARP installs are unknown to WinGet as installed packages; the
        // vendor installer then has to run in-place via `winget install`.
        if (!targetId.isNullOrBlank() && isNoInstalledPackage(result.output)) {
            onLine("Running the in-place package installer...")
            result = WinGetExecutor.streamExecutionResult(
                *wingetUpgradeArgs("install", pkg, targetId, silent).toTypedArray(),
                onLine = onLine
            )
        }
        return result
    }

    private fun wingetUpgradeArgs(verb: String, pkg: Package, targetId: String?, silent: Boolean): List<String> {
        val base = if (!targetId.isNullOrBlank()) {
            listOf(verb, "--id", targetId, "--exact")
        } else {
            listOf(verb, "--name", cleanNameForQuery(pkg.name))
        }
        val flags = if (silent) {
            listOf("--silent", "--disable-interactivity")
        } else {
            emptyList()
        }
        return base + flags + listOf("--accept-package-agreements", "--accept-source-agreements")
    }

    private fun isNoInstalledPackage(output: String): Boolean =
        output.contains("No installed package found", ignoreCase = true) ||
            output.contains("No package found matching", ignoreCase = true)

    private suspend fun runVendorInstallerInteractively(
        pkg: Package,
        onLine: suspend (String) -> Unit
    ): ProcessRunResult? {
        val executable = vendorExecutableFor(pkg) ?: run {
            onLine("No vendor installer executable was found on disk.")
            return null
        }
        onLine("Opening the vendor installer: $executable")
        return ProcessRunner.runStreaming(
            command = listOf(executable),
            timeoutMs = ProcessRunner.INSTALL_TIMEOUT_MS,
            waitForProcessTree = true,
            onLine = onLine
        )
    }

    private fun vendorExecutableFor(pkg: Package): String? {
        val uninstallCommand = pkg.quietUninstallString ?: pkg.uninstallString
        val uninstallExe = WindowsRegistryCleaner.extractExecutablePath(uninstallCommand)
        if (uninstallExe != null &&
            !uninstallExe.endsWith("msiexec.exe", ignoreCase = true) &&
            File(uninstallExe).exists()
        ) {
            return uninstallExe
        }

        val installLocation = pkg.installLocation?.trim()?.trim('"')
        if (!installLocation.isNullOrBlank()) {
            val dir = File(expandEnvVariables(installLocation))
            PackageIconResolver.findExeInInstallDir(dir, PackageIconResolver.tokensOf(pkg))?.let { return it }
            val setupLike = dir.listFiles()
                ?.filter { it.isFile && it.extension.equals("exe", ignoreCase = true) }
                ?.firstOrNull { file ->
                    val name = file.name.lowercase()
                    name.contains("setup") || name.contains("install") || name.contains("update")
                }
            if (setupLike != null) return setupLike.absolutePath
        }
        return null
    }

    private suspend fun runScoopUpdate(
        pkg: Package,
        onLine: suspend (String) -> Unit
    ): ProcessRunResult? {
        val appDir = scoopAppDirFor(pkg) ?: run {
            onLine("No matching Scoop app directory was found.")
            return null
        }
        val scoopScript = File(
            System.getProperty("user.home"),
            "scoop/apps/scoop/current/bin/scoop.ps1"
        )
        if (!scoopScript.isFile) {
            onLine("Scoop itself was not found, so the Scoop update was skipped.")
            return null
        }
        onLine("Updating ${appDir.name} via Scoop...")
        return ProcessRunner.runStreaming(
            command = listOf(
                "powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass",
                "-File", scoopScript.absolutePath, "update", appDir.name
            ),
            timeoutMs = ProcessRunner.INSTALL_TIMEOUT_MS,
            waitForProcessTree = true,
            onLine = onLine
        )
    }

    private fun scoopAppDirFor(pkg: Package): File? {
        val appsDir = File(System.getProperty("user.home"), "scoop/apps")
        if (!appsDir.isDirectory) return null
        val targetTokens = PackageIconResolver.tokensOf(pkg)
        val byIdSegment = pkg.id.substringAfterLast('\\').substringAfterLast('/')
        return appsDir.listFiles()?.filter { it.isDirectory }?.firstOrNull { dir ->
            dir.name.equals(byIdSegment, ignoreCase = true) ||
                PackageIconResolver.tokenize(dir.name) == targetTokens
        }
    }

    private fun scoopManifestVersion(pkg: Package): String? {
        val manifest = File(scoopAppDirFor(pkg) ?: return null, "current/manifest.json")
        if (!manifest.isFile) return null
        return Regex("\"version\"\\s*:\\s*\"([^\"]+)\"")
            .find(manifest.readText())
            ?.groupValues
            ?.get(1)
    }

    private suspend fun installedVersionOf(pkg: Package, targetId: String?): String? {
        scoopManifestVersion(pkg)?.let { return it }

        if (!targetId.isNullOrBlank()) {
            val result = WinGetExecutor.execute(
                "list", "--id", targetId, "--exact",
                "--accept-source-agreements", "--disable-interactivity"
            )
            WinGetParser.parseListOutput(result.stdout)
                .firstOrNull()
                ?.version
                ?.takeIf { it.isNotBlank() && !it.equals("Unknown", ignoreCase = true) }
                ?.let { return it }
        }

        val arpScan = WindowsRegistryScanner.scanInstalledApps()
        val byId = arpScan.firstOrNull { it.id.equals(pkg.id, ignoreCase = true) }
        if (byId != null) return byId.version.takeIf { it.isNotBlank() }
        val normalized = PackageDeduplicator.normalizeName(pkg.name)
        return arpScan.firstOrNull {
            PackageDeduplicator.normalizeName(it.name) == normalized
        }?.version?.takeIf { it.isNotBlank() }
    }

    private fun expandEnvVariables(path: String): String =
        Regex("%([^%]+)%").replace(path) { match ->
            val name = match.groupValues[1]
            System.getenv(name) ?: System.getenv(name.uppercase()) ?: match.value
        }

    override suspend fun uninstallPackage(
        pkg: Package,
        options: UninstallOptions
    ): Flow<OperationResult> = flow {
        operationMutex.withLock {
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
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Uninstall pipeline. Strategies run strictly one at a time; a strategy
     * only counts as successful when the package is verifiably gone from the
     * installed list afterwards, so an interactive wizard that is still open
     * can never be reported as done while the next uninstall starts.
     */
    private suspend fun performUninstall(
        pkg: Package,
        options: UninstallOptions,
        onLog: suspend (String) -> Unit
    ): Boolean {
        coroutineContext.ensureActive()

        val isLocal = pkg.isLocal || pkg.id.startsWith("ARP\\", ignoreCase = true)
        val hasRegisteredUninstaller =
            !pkg.quietUninstallString.isNullOrBlank() || !pkg.uninstallString.isNullOrBlank()
        var nativeAttempted = false

        suspend fun attemptNative(interactive: Boolean): Boolean {
            nativeAttempted = true
            onLog(
                if (interactive) {
                    "Opening the registered uninstaller for ${pkg.name}..."
                } else {
                    "Running the registered Windows uninstaller..."
                }
            )
            val native = NativeUninstaller.uninstall(pkg, interactive = interactive)
            native.log.lineSequence().filter { it.isNotBlank() }.forEach { onLog(it) }
            if (!native.attempted) {
                onLog("No registered uninstaller could be used.")
                return false
            }
            if (!native.success) {
                onLog("The registered uninstaller did not finish cleanly (exit reported).")
                return false
            }
            return isPackageRemoved(pkg)
        }

        suspend fun attemptWinGet(silent: Boolean): Boolean {
            val args = wingetUninstallArgs(pkg, silent)
            onLog(if (silent) "Running WinGet uninstall..." else "Opening the interactive WinGet uninstaller...")
            val result = WinGetExecutor.streamExecutionResult(*args.toTypedArray()) { line -> onLog(line) }
            onLog("WinGet exit code: ${result.exitCode}")
            return result.isSuccess && isPackageRemoved(pkg)
        }

        var removed = false

        // Prefer the vendor's own uninstall command for local/ARP entries.
        if (isLocal && hasRegisteredUninstaller) {
            removed = attemptNative(interactive = false)
        }

        // WinGet uninstall for WinGet/MSStore packages, or as a fallback.
        if (!removed) {
            removed = attemptWinGet(silent = true)
        }

        // If WinGet failed but a registered vendor uninstaller exists, try it unattended.
        if (!removed && !nativeAttempted && hasRegisteredUninstaller) {
            removed = attemptNative(interactive = false)
        }

        // Interactive stage: some uninstallers ignore silent switches and
        // need the user to drive the wizard. Wait for the whole process tree,
        // then verify before moving on.
        if (!removed && hasRegisteredUninstaller) {
            removed = attemptNative(interactive = true)
        }
        if (!removed) {
            removed = attemptWinGet(silent = false)
        }

        // Explicitly consented force-remove fallback for stubborn local packages.
        if (!removed && options.forceRemoveOnFailure && isLocal) {
            onLog("Force-removing the uninstall entry and install folder...")
            val forced = NativeUninstaller.forceRemove(pkg)
            forced.log.lineSequence().filter { it.isNotBlank() }.forEach { onLog(it) }
            removed = forced.success && isPackageRemoved(pkg)
        }

        if (!removed) return false

        // Remove app data only after the package is verifiably gone.
        if (options.removeAppData) {
            removePackageAppData(pkg, onLog)
        }

        return true
    }

    private suspend fun removePackageAppData(
        pkg: Package,
        onLog: suspend (String) -> Unit
    ) {
        onLog("Searching for leftover app data...")
        val appData = try {
            WindowsCleanupScanner.scanPackageAppData(pkg, onProgress = {})
        } catch (e: Exception) {
            onLog("App data scan failed: ${e.message}")
            emptyList()
        }

        if (appData.isEmpty()) {
            onLog("No matching app data folders were found.")
            return
        }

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

    private fun wingetUninstallArgs(pkg: Package, silent: Boolean): List<String> {
        val base = if (pkg.id.startsWith("ARP\\", ignoreCase = true)) {
            listOf("uninstall", "--name", cleanNameForQuery(pkg.name))
        } else {
            listOf("uninstall", "--id", pkg.id, "--exact")
        }
        val flags = if (silent) {
            listOf("--silent", "--disable-interactivity")
        } else {
            emptyList()
        }
        return base + flags + listOf("--accept-source-agreements")
    }

    /**
     * Verifies that [pkg] no longer appears as installed: its ARP entry (if
     * any) is gone and Winget no longer lists its package ID. This is the
     * only evidence accepted for a successful uninstall — installer exit
     * codes and output text alone are not trusted.
     */
    private suspend fun isPackageRemoved(pkg: Package): Boolean {
        val arpId = pkg.id.takeIf { it.startsWith("ARP\\", ignoreCase = true) }
        val targetId = pkg.targetUpgradeId.takeIf { !it.startsWith("ARP\\", ignoreCase = true) }
        val arpScan = WindowsRegistryScanner.scanInstalledApps()

        if (arpId != null && arpScan.any { it.id.equals(arpId, ignoreCase = true) }) {
            return false
        }

        if (!targetId.isNullOrBlank()) {
            val result = WinGetExecutor.execute(
                "list", "--id", targetId, "--exact",
                "--accept-source-agreements", "--disable-interactivity"
            )
            if (WinGetParser.parseListOutput(result.stdout).isNotEmpty()) {
                return false
            }
        }

        // Entries deduplicated by name can carry a WinGet ID while still
        // being backed by an ARP record; match those by uninstaller identity.
        val sameUninstaller = !pkg.uninstallString.isNullOrBlank() && arpScan.any { entry ->
            entry.id.startsWith("ARP\\", ignoreCase = true) &&
                entry.uninstallString.equals(pkg.uninstallString, ignoreCase = true)
        }
        if (sameUninstaller) return false

        if (arpId == null && targetId.isNullOrBlank()) {
            val normalized = PackageDeduplicator.normalizeName(pkg.name)
            if (arpScan.any {
                    PackageDeduplicator.normalizeName(it.name) == normalized &&
                        it.version.equals(pkg.version, ignoreCase = true)
                }
            ) {
                return false
            }
        }

        return true
    }

    override suspend fun uninstallMultiplePackages(
        packages: List<Package>,
        options: UninstallOptions
    ): Flow<OperationResult> = flow {
        if (packages.isEmpty()) {
            emit(OperationResult.Idle)
            return@flow
        }

        // Batch uninstalls are strictly sequential: each package (including
        // any interactive vendor wizard it opens) must finish and be
        // verified removed before the next one starts.
        operationMutex.withLock {
        val total = packages.size
        var succeeded = 0
        var failed = 0
        val combinedLogs = StringBuilder()

        packages.forEachIndexed { index, pkg ->
            coroutineContext.ensureActive()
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
                emit(
                    OperationResult.Loading(
                        title = "Uninstalling Packages (${index + 1}/$total)",
                        message = line.take(120),
                        currentProgress = progress,
                        step = index + 1,
                        totalSteps = total,
                        logOutput = combinedLogs.toString()
                    )
                )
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

/**
 * Decides whether an upgrade attempt actually landed, from the installed
 * version observed *after* the installer finished. This is the only
 * evidence accepted for success: installer exit codes and output text are
 * not trusted, because vendor installers routinely exit 0 without
 * upgrading (the AMD Cloud Edition installer paired by name with the
 * desktop "AMD Software" ARP entry is the canonical example).
 */
internal fun isUpgradeVerified(
    installedVersion: String?,
    expectedVersion: String?,
    previousVersion: String
): Boolean {
    val installed = installedVersion?.trim().orEmpty()
    if (installed.isBlank() || installed.equals("Unknown", ignoreCase = true)) return false

    if (!expectedVersion.isNullOrBlank()) {
        return VersionComparator.compare(installed, expectedVersion) >= 0
    }

    val previous = previousVersion.trim()
    if (previous.isBlank() || previous.equals("Unknown", ignoreCase = true)) return true
    return VersionComparator.isNewer(previous, installed)
}

/**
 * Whether a catalog candidate may be treated as the same product as a
 * local installation. Name token sets must be equal (after dropping
 * versions, architectures and filler words), so extra product-defining
 * tokens such as "Cloud Edition" or "for Workstations" reject the match
 * instead of silently upgrading to a different variant. When both names
 * carry a version family (Python 3.11 vs Python 3.13), the families must
 * also agree so side-by-side runtimes are not confused.
 */
internal fun isConfidentNameMatch(localName: String, candidateName: String): Boolean {
    val localTokens = PackageIconResolver.tokenize(localName)
    val candidateTokens = PackageIconResolver.tokenize(candidateName)
    if (localTokens.isEmpty() || candidateTokens.isEmpty()) return false
    if (localTokens != candidateTokens) return false

    val localFamily = Regex("\\d+\\.\\d+").find(localName)?.value
    val candidateFamily = Regex("\\d+\\.\\d+").find(candidateName)?.value
    if (localFamily != null && candidateFamily != null && localFamily != candidateFamily) {
        return false
    }
    return true
}
