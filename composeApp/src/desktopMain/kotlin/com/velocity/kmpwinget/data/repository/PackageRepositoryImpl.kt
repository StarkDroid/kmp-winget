package com.velocity.kmpwinget.data.repository

import com.velocity.kmpwinget.core.Formatting
import com.velocity.kmpwinget.data.datasource.MsixInstallationDetector
import com.velocity.kmpwinget.data.datasource.NativeUninstaller
import com.velocity.kmpwinget.data.datasource.PackageDiskCache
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
import com.velocity.kmpwinget.domain.model.PackageLoadProgress
import com.velocity.kmpwinget.domain.model.PackageSource
import com.velocity.kmpwinget.domain.model.PackageUpdatePlan
import com.velocity.kmpwinget.domain.model.PackageUpdateSource
import com.velocity.kmpwinget.domain.model.UninstallOptions
import com.velocity.kmpwinget.domain.model.UninstallSupport
import com.velocity.kmpwinget.domain.service.PackageDeduplicator
import com.velocity.kmpwinget.domain.service.PackageUpdatePlanner
import com.velocity.kmpwinget.domain.service.PackageUpdateValidator
import com.velocity.kmpwinget.domain.service.VersionComparator
import com.velocity.kmpwinget.domain.model.PackageDetails
import com.velocity.kmpwinget.domain.repository.IPackageRepository
import com.velocity.kmpwinget.platform.WindowsFileActions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.update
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

    private val _loadProgress = MutableStateFlow(PackageLoadProgress())
    override val loadProgress: StateFlow<PackageLoadProgress> = _loadProgress.asStateFlow()

    private fun reportLoadProgress(stage: String, fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        _loadProgress.update { current ->
            if (clamped >= current.fraction) PackageLoadProgress(stage = stage, fraction = clamped) else current
        }
    }

    private fun resetLoadProgress(stage: String, fraction: Float) {
        _loadProgress.value = PackageLoadProgress(stage = stage, fraction = fraction.coerceIn(0f, 1f))
    }

    private val operationMutex = Mutex()
    private val catalogLookupMutex = Mutex()

    private data class CachedLocalResolution(
        val availableVersion: String?,
        val matchedWingetId: String?,
        val createdAt: Long,
        val fromDisk: Boolean = false
    )

    private val localResolutionCache = ConcurrentHashMap<String, CachedLocalResolution>()

    private data class CatalogInfo(
        val title: String,
        val version: String?,
        val installerType: String?,
        val description: String?
    )

    private data class UninstallOutcome(
        val success: Boolean,
        val failureMessage: String? = null
    )

    private data class ReplaceOutcome(
        val result: ProcessRunResult?,
        val failureDetail: String? = null
    )

    private val catalogInfoCache = ConcurrentHashMap<String, CatalogInfo>()
    private val catalogInfoFailures = ConcurrentHashMap.newKeySet<String>()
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
        }
    }

    override fun getInstalledPackages(forceRefresh: Boolean): Flow<List<Package>> = channelFlow {
        resetLoadProgress("Preparing package scan", 0.02f)

        if (!forceRefresh && cachedPackages.isNotEmpty()) {
            reportLoadProgress("Loading cached packages", 1f)
            send(cachedPackages)
            return@channelFlow
        }

        var fastRegistryApps: List<Package> = emptyList()
        if (cachedPackages.isNotEmpty()) {
            reportLoadProgress("Using cached applications", 0.05f)
            send(cachedPackages)
        } else if (!forceRefresh) {
            val savedPackages = PackageDiskCache.load()
            if (savedPackages.isNotEmpty()) {
                reportLoadProgress("Showing saved package list", 0.06f)
                send(savedPackages)
            }
        }

        val registryDeferred = async(Dispatchers.IO) {
            if (cachedPackages.isNotEmpty()) return@async emptyList<Package>()
            reportLoadProgress("Scanning the Windows registry", 0.05f)
            WindowsRegistryScanner.scanInstalledApps()
        }
        val wingetDeferred = async(Dispatchers.IO) {
            reportLoadProgress("Reading the WinGet package list", 0.18f)
            WinGetExecutor.execute("list", "--accept-source-agreements", "--disable-interactivity")
        }

        fastRegistryApps = registryDeferred.await()
        if (fastRegistryApps.isNotEmpty()) {
            reportLoadProgress("Installed applications found", 0.15f)
            send(PackageDeduplicator.deduplicate(fastRegistryApps))
        }

        val result = wingetDeferred.await()
        reportLoadProgress("Parsing the WinGet package list", 0.55f)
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

            reportLoadProgress("Matching packages across sources", 0.60f)
            val deduplicated = PackageDeduplicator.deduplicate(combined)
            val arpSource = fastRegistryApps.ifEmpty {
                cachedPackages.filter { it.isLocal }
            }

            val enriched = PackageIconResolver.enrich(deduplicated, arpSource) { stage, fraction ->
                reportLoadProgress(stage, 0.62f + 0.28f * fraction.coerceIn(0f, 1f))
            }

            reportLoadProgress("Preparing update methods", 0.92f)
            val prepared = prepareUpdatePlans(enriched)
            reportLoadProgress("Packages ready", 1f)
            cachedPackages = prepared
            PackageDiskCache.save(prepared)
            send(prepared)
        } else if (cachedPackages.isNotEmpty()) {
            reportLoadProgress("Packages ready", 1f)
            send(cachedPackages)
        } else {
            reportLoadProgress("Packages ready", 1f)
        }
    }.flowOn(Dispatchers.IO)

    override fun getUpgradablePackages(forceRefresh: Boolean): Flow<List<Package>> = flow {
        if (!forceRefresh && cachedUpgrades.isNotEmpty()) {
            emit(cachedUpgrades)
            return@flow
        }

        if (cachedUpgrades.isNotEmpty()) {
            emit(cachedUpgrades)
        } else {
            val knownFromCached = cachedPackages.filter { it.hasUpdate }
            if (knownFromCached.isNotEmpty()) {
                emit(knownFromCached)
            }
        }

        val result = WinGetExecutor.execute("list", "--upgrade-available", "--accept-source-agreements", "--disable-interactivity")
        val upgrades = WinGetParser.parseListOutput(result.stdout).filter { it.hasUpdate }
        val deduplicated = PackageDeduplicator.deduplicate(upgrades)
        val prepared = prepareUpdatePlans(deduplicated).filter { it.hasUpdate }

        cachedUpgrades = prepared
        emit(prepared)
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

                            var searchResult = WinGetExecutor.execute(
                                "search", "--count", "3", "-q", cleanName,
                                "--source", "winget",
                                "--accept-source-agreements", "--disable-interactivity"
                            )
                            var candidates = WinGetParser.parseListOutput(searchResult.stdout)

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

                                val catalogInfo = catalogInfoFor(fullId, PackageSource.WINGET, pkg)
                                val availableVersion = catalogInfo?.version
                                    ?.takeIf { VersionComparator.isNewer(pkg.version, it) }
                                    ?: matched.version
                                val candidate = pkg.copy(
                                    availableVersion = availableVersion,
                                    matchedWingetId = fullId
                                )
                                val validation = PackageUpdateValidator.validate(
                                    pkg = candidate,
                                    catalogName = catalogInfo?.title,
                                    catalogVersion = catalogInfo?.version,
                                    catalogDescription = catalogInfo?.description,
                                    vendorExecutable = vendorExecutableFor(candidate)
                                )
                                if (validation.accepted) candidate else pkg
                            } else {
                                pkg
                            }
                        } catch (e: CancellationException) {
                            throw e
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
        val resolved = PackageDeduplicator.deduplicate(packages.map { resolvedMap[it.id] ?: it })
        prepareUpdatePlans(resolved)
    }

    private suspend fun prepareUpdatePlans(packages: List<Package>): List<Package> {
        if (packages.isEmpty()) return emptyList()
        val installedMsixNames = if (packages.any { pkg ->
                pkg.hasUpdate && !pkg.isLocal && !pkg.id.startsWith("ARP\\", ignoreCase = true)
            }
        ) {
            MsixInstallationDetector.installedMainPackageNames()
        } else {
            emptySet()
        }
        return packages.chunked(6).flatMap { chunk ->
            coroutineScope {
                chunk.map { pkg -> async { prepareUpdatePlan(pkg, installedMsixNames) } }.awaitAll()
            }
        }
    }

    private suspend fun prepareUpdatePlan(pkg: Package, installedMsixNames: Set<String>): Package {
        return try {
            val hasWingetIdentity = !pkg.isLocal && !pkg.id.startsWith("ARP\\", ignoreCase = true)
            val catalogInfo = if (pkg.hasUpdate && catalogTargetId(pkg) != null) {
                catalogInfoFor(pkg)
            } else {
                null
            }
            val catalogName = catalogInfo?.title
            val mismatched = !catalogName.isNullOrBlank() &&
                !PackageUpdatePlanner.isConfidentNameMatch(pkg.name, catalogName)
            val needsVendor = pkg.isLocal ||
                pkg.id.startsWith("ARP\\", ignoreCase = true) ||
                mismatched
            val vendorExecutable = if (needsVendor) vendorExecutableFor(pkg) else null

            if (pkg.hasUpdate) {
                val validation = PackageUpdateValidator.validate(
                    pkg = pkg,
                    catalogName = catalogName,
                    catalogVersion = catalogInfo?.version,
                    catalogDescription = catalogInfo?.description,
                    vendorExecutable = vendorExecutable
                )
                if (!validation.accepted) {
                    val localRecord = pkg.isLocal || pkg.id.startsWith("ARP\\", ignoreCase = true)
                    return pkg.copy(
                        availableVersion = null,
                        matchedWingetId = if (localRecord) null else pkg.matchedWingetId,
                        updatePlan = null
                    )
                }
            }

            val scoopManaged = PackageUpdatePlanner.isScoopManaged(pkg)
            val scoopAppName = if (scoopManaged) scoopAppDirFor(pkg)?.name else null
            val scoopScript = if (scoopManaged) scoopScriptPath() else null
            val installedAsMsix = hasWingetIdentity &&
                MsixInstallationDetector.isInstalledAsMsix(installedMsixNames, pkg.name, catalogName)
            pkg.copy(
                updatePlan = PackageUpdatePlanner.plan(
                    pkg = pkg,
                    catalogName = catalogName,
                    vendorExecutable = vendorExecutable,
                    scoopAppName = scoopAppName,
                    scoopScript = scoopScript,
                    installedAsMsix = installedAsMsix,
                    catalogInstallerType = catalogInfo?.installerType
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            prepareFallbackPlan(pkg)
        }
    }

    private fun catalogTargetId(pkg: Package): String? {
        pkg.matchedWingetId?.takeIf { it.isNotBlank() }?.let { return it }
        val id = pkg.id
        if (id.isBlank() || id.startsWith("ARP\\", ignoreCase = true) || id.startsWith("MSIX\\", ignoreCase = true)) {
            return null
        }
        return id
    }

    private suspend fun catalogInfoFor(pkg: Package): CatalogInfo? {
        val targetId = catalogTargetId(pkg) ?: return null
        return catalogInfoFor(targetId, pkg.source, pkg)
    }

    private suspend fun catalogInfoFor(
        targetId: String,
        source: PackageSource,
        contextPkg: Package
    ): CatalogInfo? {
        val lookupSource = if (source == PackageSource.MSSTORE) PackageSource.MSSTORE else PackageSource.WINGET
        val cacheKey = "${lookupSource.name}:${targetId.lowercase()}"
        catalogInfoCache[cacheKey]?.let { return it }
        if (catalogInfoFailures.contains(cacheKey)) return null
        return catalogLookupMutex.withLock {
            catalogInfoCache[cacheKey]?.let { return@withLock it }
            if (catalogInfoFailures.contains(cacheKey)) return@withLock null
            val sourceArg = if (lookupSource == PackageSource.MSSTORE) "msstore" else "winget"
            val args = listOf("show", "--id", targetId, "--exact", "--source", sourceArg) +
                listOf("--accept-source-agreements", "--disable-interactivity")
            var info: CatalogInfo? = null
            for (attempt in 0 until 2) {
                val result = try {
                    WinGetExecutor.execute(*args.toTypedArray(), timeoutMs = 15_000L)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    null
                }
                if (result != null && result.isSuccess && result.stdout.isNotBlank()) {
                    val details = WinGetParser.parseFullPackageDetails(result.stdout, contextPkg)
                    val title = details.name.takeIf { it.isNotBlank() }
                    if (title != null) {
                        val showDetails = WinGetParser.parseShowOutput(result.stdout)
                        info = CatalogInfo(
                            title = title,
                            version = showDetails?.version
                                ?.trim()
                                ?.takeIf { it.isNotBlank() && !it.equals("Unknown", ignoreCase = true) },
                            installerType = details.installerType?.trim()?.takeIf { it.isNotBlank() },
                            description = details.description?.trim()?.takeIf { it.isNotBlank() }
                        )
                        break
                    }
                }
            }
            if (info == null) {
                catalogInfoFailures += cacheKey
            } else {
                catalogInfoCache[cacheKey] = info
            }
            info
        }
    }

    private fun prepareFallbackPlan(pkg: Package): Package {
        val scoopManaged = PackageUpdatePlanner.isScoopManaged(pkg)
        return pkg.copy(
            updatePlan = PackageUpdatePlanner.plan(
                pkg = pkg,
                vendorExecutable = vendorExecutableFor(pkg),
                scoopAppName = if (scoopManaged) scoopAppDirFor(pkg)?.name else null,
                scoopScript = if (scoopManaged) scoopScriptPath() else null
            )
        )
    }

    override fun upgradePackage(pkg: Package): Flow<OperationResult> = channelFlow {
        operationMutex.withLock {
            if (!pkg.hasUpdate) {
                send(
                    OperationResult.Error(
                        message = "No verified update is available for ${pkg.name}",
                        details = "The available version is not newer than the installed version."
                    )
                )
                return@withLock
            }

            send(
                OperationResult.Loading(
                    title = "Updating ${pkg.name}",
                    message = "Connecting to repository...",
                    currentProgress = 0.1f
                )
            )

            val plan = pkg.updatePlan ?: checkNotNull(prepareFallbackPlan(pkg).updatePlan)
            val logOutput = StringBuilder()

            suspend fun onLine(line: String) {
                logOutput.appendLine(line)
                send(
                    OperationResult.Loading(
                        title = "Updating ${pkg.name}",
                        message = line.take(100),
                        currentProgress = 0.5f,
                        logOutput = logOutput.toString()
                    )
                )
            }

            logOutput.appendLine("--- Method: ${plan.source} (${plan.reason}) ---")
            onLine("Trying ${plan.description} source...")

            var verifiedVersion: String? = null
            var failureDetail: String? = null
            var replaceFailure: String? = null

            try {
                coroutineContext.ensureActive()
                val result = when (plan.source) {
                    PackageUpdateSource.WINGET_SILENT ->
                        attemptWingetUpdate(pkg, plan, silent = true, onLine = ::onLine)
                    PackageUpdateSource.WINGET_INTERACTIVE ->
                        attemptWingetUpdate(pkg, plan, silent = false, onLine = ::onLine)
                    PackageUpdateSource.WINGET_REPLACE -> {
                        val replace = runWingetReplace(pkg, plan, ::onLine)
                        replaceFailure = replace.failureDetail
                        replace.result
                    }
                    PackageUpdateSource.VENDOR_INTERACTIVE ->
                        runVendorInstaller(plan, ::onLine)
                    PackageUpdateSource.SCOOP ->
                        runScoopUpdate(plan, ::onLine)
                }
                when {
                    replaceFailure != null -> {
                        logOutput.appendLine(replaceFailure)
                        failureDetail = replaceFailure
                    }
                    result == null -> {
                        failureDetail = "The prepared ${plan.description} method could not be started."
                    }
                    result.timedOut -> {
                        logOutput.appendLine("${pkg.name} installer timed out; stopping the operation.")
                        failureDetail = "The ${plan.description} update timed out."
                    }
                    else -> {
                        val installed = installedVersionOf(pkg, plan)
                        if (isUpgradeVerified(installed, pkg.availableVersion, pkg.version)) {
                            verifiedVersion = installed
                        } else {
                            logOutput.appendLine(
                                "Installer finished (exit ${result.exitCode}) but ${pkg.name} is still on " +
                                    "version ${installed ?: pkg.version}."
                            )
                            failureDetail = when {
                                plan.source == PackageUpdateSource.WINGET_REPLACE -> {
                                    "Replacing the MSIX/AppX copy did not complete (winget exit " +
                                        "${result.exitCode}); ${pkg.name} reports version " +
                                        "${installed ?: pkg.version}. Uninstall it from Windows Settings " +
                                        "or WinGet, then install it from WinGet."
                                }
                                isInstallerTechnologyMismatch(logOutput.toString()) -> {
                                    "WinGet found a newer version, but the installed copy uses a different " +
                                        "installer technology. Uninstall ${pkg.name} and then install it " +
                                        "again from WinGet to switch to the prepared package."
                                }
                                else -> {
                                    "Still on version ${installed ?: pkg.version} after the " +
                                        "${plan.description} method."
                                }
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logOutput.appendLine("Update failed: ${e.message ?: e::class.simpleName}")
                failureDetail = e.message ?: "The update could not be started."
            }

            if (verifiedVersion != null) {
                cachedPackages = emptyList()
                cachedUpgrades = emptyList()
                send(
                    OperationResult.Success(
                        message = "Successfully updated ${pkg.name} to $verifiedVersion",
                        details = "Verified against the installed package list (method: ${plan.description}).",
                        logOutput = logOutput.toString()
                    )
                )
            } else {
                send(
                    OperationResult.Error(
                        message = "Update could not be verified for ${pkg.name}",
                        details = "${failureDetail ?: "The installed version did not change."} " +
                            "Prepared method: ${plan.description} (${plan.reason}).",
                        logOutput = logOutput.toString()
                    )
                )
            }
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun attemptWingetUpdate(
        pkg: Package,
        plan: PackageUpdatePlan,
        silent: Boolean,
        onLine: suspend (String) -> Unit
    ): ProcessRunResult {
        val args = wingetUpdateArgs(pkg, plan, silent)
        return WinGetExecutor.streamExecutionResult(*args.toTypedArray(), onLine = onLine)
    }

    private suspend fun runWingetReplace(
        pkg: Package,
        plan: PackageUpdatePlan,
        onLine: suspend (String) -> Unit
    ): ReplaceOutcome {
        val targetId = plan.targetId?.takeIf { it.isNotBlank() }
            ?: return ReplaceOutcome(null, "No WinGet package identity was prepared for the replacement install.")

        val uninstallArgs = listOf(
            "uninstall",
            "--name", cleanNameForQuery(pkg.name),
            "--exact",
            "--silent",
            "--disable-interactivity",
            "--accept-source-agreements"
        )
        onLine("Removing the existing MSIX/AppX install before installing the WinGet package...")
        val uninstall = WinGetExecutor.streamExecutionResult(*uninstallArgs.toTypedArray(), onLine = onLine)
        if (uninstall.timedOut) {
            return ReplaceOutcome(
                uninstall,
                "Removing the previous install timed out before the replacement could be installed."
            )
        }
        if (!uninstall.isSuccess) {
            return ReplaceOutcome(
                uninstall,
                "The existing MSIX/AppX install could not be removed " +
                    "(winget uninstall exit ${uninstall.exitCode}). Nothing was installed."
            )
        }

        val installArgs = listOf(
            "install",
            "--id", targetId,
            "--exact",
            "--source", "winget",
            "--silent",
            "--disable-interactivity",
            "--accept-package-agreements",
            "--accept-source-agreements"
        )
        onLine("Installing $targetId from the WinGet source...")
        val install = WinGetExecutor.streamExecutionResult(*installArgs.toTypedArray(), onLine = onLine)
        return ReplaceOutcome(install)
    }

    private fun wingetUpdateArgs(pkg: Package, plan: PackageUpdatePlan, silent: Boolean): List<String> {
        val targetId = plan.targetId?.takeIf { it.isNotBlank() }
        val verb = plan.wingetVerb?.takeIf { it.isNotBlank() } ?: "upgrade"
        val base = if (targetId != null) {
            listOf(verb, "--id", targetId, "--exact")
        } else {
            listOf(verb, "--name", cleanNameForQuery(pkg.name))
        }
        val source = if (pkg.source == PackageSource.MSSTORE) {
            listOf("--source", "msstore")
        } else {
            listOf("--source", "winget")
        }
        val flags = if (silent) {
            listOf("--silent", "--disable-interactivity")
        } else {
            emptyList()
        }
        return base + source + flags + listOf("--accept-package-agreements", "--accept-source-agreements")
    }

    private suspend fun runVendorInstaller(
        plan: PackageUpdatePlan,
        onLine: suspend (String) -> Unit
    ): ProcessRunResult? {
        val executable = plan.executablePath?.takeIf { it.isNotBlank() } ?: run {
            onLine("No vendor installer executable is available for this update.")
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
            !isUninstallerExecutable(uninstallExe) &&
            File(uninstallExe).exists()
        ) {
            return uninstallExe
        }

        val installLocation = pkg.installLocation?.trim()?.trim('"')
        if (!installLocation.isNullOrBlank()) {
            val dir = File(expandEnvVariables(installLocation))
            val matchedExe = PackageIconResolver.findExeInInstallDir(dir, PackageIconResolver.tokensOf(pkg))
            if (matchedExe != null && !isUninstallerExecutable(matchedExe)) return matchedExe
            val setupLike = dir.listFiles()
                ?.filter { it.isFile && it.extension.equals("exe", ignoreCase = true) }
                ?.firstOrNull { file ->
                    if (isUninstallerExecutable(file.name)) return@firstOrNull false
                    val name = file.name.lowercase()
                    name.contains("setup") || name.contains("install") || name.contains("update")
                }
            if (setupLike != null) return setupLike.absolutePath
        }
        return null
    }

    private fun isUninstallerExecutable(path: String): Boolean {
        val name = File(path).nameWithoutExtension.lowercase()
        return name.startsWith("unins") ||
            name.contains("uninstall") ||
            name.contains("uninst") ||
            name.contains("unwise") ||
            name.contains("cleanup")
    }

    private suspend fun runScoopUpdate(
        plan: PackageUpdatePlan,
        onLine: suspend (String) -> Unit
    ): ProcessRunResult? {
        val appName = plan.scoopAppName?.takeIf { it.isNotBlank() } ?: run {
            onLine("No matching Scoop app directory was prepared.")
            return null
        }
        val scoopScript = plan.executablePath?.takeIf { it.isNotBlank() } ?: run {
            onLine("Scoop itself was not found, so the Scoop update was skipped.")
            return null
        }
        onLine("Updating $appName via Scoop...")
        return ProcessRunner.runStreaming(
            command = listOf(
                "powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass",
                "-File", scoopScript, "update", appName
            ),
            timeoutMs = ProcessRunner.INSTALL_TIMEOUT_MS,
            waitForProcessTree = true,
            onLine = onLine
        )
    }

    private fun scoopScriptPath(): String? {
        val script = File(
            System.getProperty("user.home"),
            "scoop/apps/scoop/current/bin/scoop.ps1"
        )
        return script.takeIf { it.isFile }?.absolutePath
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

    private fun scoopManifestVersion(appName: String): String? {
        val appsDir = File(System.getProperty("user.home"), "scoop/apps")
        val manifest = File(File(appsDir, appName), "current/manifest.json")
        if (!manifest.isFile) return null
        return Regex("\"version\"\\s*:\\s*\"([^\"]+)\"")
            .find(manifest.readText())
            ?.groupValues
            ?.get(1)
    }

    private suspend fun installedVersionOf(pkg: Package, plan: PackageUpdatePlan): String? {
        if (plan.source == PackageUpdateSource.SCOOP) {
            val appName = plan.scoopAppName?.takeIf { it.isNotBlank() }
                ?: scoopAppDirFor(pkg)?.name
                ?: return null
            return scoopManifestVersion(appName)
        }

        if (plan.source == PackageUpdateSource.VENDOR_INTERACTIVE) {
            registryInstalledVersionOf(pkg)?.let { return it }
        }

        val targetId = plan.targetId
            ?: pkg.matchedWingetId
            ?: pkg.id.takeUnless { it.startsWith("ARP\\", ignoreCase = true) }
        if (!targetId.isNullOrBlank()) {
            val result = WinGetExecutor.execute(
                "list", "--id", targetId, "--exact",
                "--accept-source-agreements", "--disable-interactivity",
                timeoutMs = 60_000L
            )
            WinGetParser.parseListOutput(result.stdout)
                .firstOrNull()
                ?.version
                ?.takeIf { it.isNotBlank() && !it.equals("Unknown", ignoreCase = true) }
                ?.let { return it }
        }

        return registryInstalledVersionOf(pkg)
    }

    private suspend fun registryInstalledVersionOf(pkg: Package): String? {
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

    override fun uninstallPackage(
        pkg: Package,
        options: UninstallOptions
    ): Flow<OperationResult> = channelFlow {
        operationMutex.withLock {
            send(
                OperationResult.Loading(
                    title = "Uninstalling ${pkg.name}",
                    message = "Preparing the uninstaller...",
                    currentProgress = 0.2f
                )
            )

            val logOutput = StringBuilder()
            val outcome = try {
                performUninstall(pkg, options) { line ->
                    logOutput.appendLine(line)
                    send(
                        OperationResult.Loading(
                            title = "Uninstalling ${pkg.name}",
                            message = line.take(120),
                            currentProgress = 0.6f,
                            logOutput = logOutput.toString()
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logOutput.appendLine("Uninstall failed: ${e.message ?: e::class.simpleName}")
                UninstallOutcome(false)
            }

            val finalLog = logOutput.toString()
            if (outcome.success) {
                cachedPackages = emptyList()
                cachedUpgrades = emptyList()
                send(
                    OperationResult.Success(
                        message = "Successfully uninstalled ${pkg.name}",
                        logOutput = finalLog
                    )
                )
            } else {
                send(
                    OperationResult.Error(
                        message = outcome.failureMessage ?: "Failed to uninstall ${pkg.name}",
                        details = finalLog.lines().filter { it.isNotBlank() }.takeLast(6).joinToString("\n"),
                        logOutput = finalLog
                    )
                )
            }
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun performUninstall(
        pkg: Package,
        options: UninstallOptions,
        onLog: suspend (String) -> Unit
    ): UninstallOutcome {
        coroutineContext.ensureActive()

        val resolved = NativeUninstaller.resolve(pkg)
        val assessment = resolved.assessment
        val isLocal = pkg.isLocal || pkg.id.startsWith("ARP\\", ignoreCase = true)
        val nativeTarget = NativeUninstaller.nativeTarget(pkg, resolved.entries)
        val hasRegisteredUninstaller = nativeTarget != null
        var nativeAttempted = false

        if (assessment.summary.isNotBlank() && assessment.support != UninstallSupport.REGISTERED) {
            onLog(assessment.summary)
        }

        suspend fun attemptNative(interactive: Boolean): Boolean {
            nativeAttempted = true
            val target = nativeTarget ?: return false
            onLog(
                if (interactive) {
                    "Opening the registered uninstaller for ${pkg.name}..."
                } else {
                    "Running the registered Windows uninstaller..."
                }
            )
            val native = NativeUninstaller.uninstall(target, interactive = interactive)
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

        if (assessment.isStaleRegistration) {
            onLog("Removing the leftover Windows uninstall entry...")
            val stale = NativeUninstaller.removeStaleRegistrations(pkg, resolved.entries)
            stale.log.lineSequence().filter { it.isNotBlank() }.forEach { onLog(it) }
            val removed = stale.success && isPackageRemoved(pkg)
            if (!removed) {
                return UninstallOutcome(
                    false,
                    "Could not remove the leftover uninstall entry for ${pkg.name}"
                )
            }
            if (options.removeAppData) {
                removePackageAppData(pkg, onLog)
            }
            return UninstallOutcome(true)
        }

        var removed = false

        if (isLocal && hasRegisteredUninstaller) {
            removed = attemptNative(interactive = false)
        }

        if (!removed) {
            removed = attemptWinGet(silent = true)
        }

        if (!removed && !nativeAttempted && hasRegisteredUninstaller) {
            removed = attemptNative(interactive = false)
        }

        if (!removed && hasRegisteredUninstaller) {
            removed = attemptNative(interactive = true)
        }
        if (!removed && !assessment.forceRemoveRecommended) {
            removed = attemptWinGet(silent = false)
        }

        if (!removed && options.forceRemoveOnFailure && resolved.entries.isNotEmpty()) {
            onLog("Force-removing the uninstall entries and install folder...")
            val forced = NativeUninstaller.forceRemove(pkg, resolved.entries)
            forced.log.lineSequence().filter { it.isNotBlank() }.forEach { onLog(it) }
            removed = forced.success && isPackageRemoved(pkg)
        }

        if (!removed) {
            if (assessment.forceRemoveRecommended && !options.forceRemoveOnFailure) {
                onLog(
                    "This app has no working uninstaller. Enable \"Force-remove\" in the " +
                        "uninstall dialog and confirm again to remove its uninstall entries and " +
                        "move the install folder to the Recycle Bin."
                )
                return UninstallOutcome(
                    false,
                    "${pkg.name} has no working uninstaller. Enable \"Force-remove this app\" " +
                        "and confirm again."
                )
            }
            if (assessment.forceRemoveRecommended && options.forceRemoveOnFailure) {
                return UninstallOutcome(false, "Could not force-remove ${pkg.name}")
            }
            return UninstallOutcome(false)
        }

        if (options.removeAppData) {
            removePackageAppData(pkg, onLog)
        }

        return UninstallOutcome(true)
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

    private suspend fun isPackageRemoved(pkg: Package): Boolean {
        val arpId = pkg.id.takeIf { it.startsWith("ARP\\", ignoreCase = true) }
        val targetId = pkg.targetUpgradeId.takeIf { !it.startsWith("ARP\\", ignoreCase = true) }
        val arpScan = WindowsRegistryScanner.scanInstalledApps()

        if (arpId != null) {
            if (arpScan.any { it.id.equals(arpId, ignoreCase = true) }) {
                return false
            }
            val registryTarget = NativeUninstaller.registryTargetFor(arpId)
            if (registryTarget != null) {
                val subKey = registryTarget.subKey
                if (arpScan.any { entry ->
                        entry.id.startsWith("ARP\\", ignoreCase = true) &&
                            entry.id.substringAfterLast('\\').equals(subKey, ignoreCase = true)
                    }
                ) {
                    return false
                }
            }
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

    override fun uninstallMultiplePackages(
        packages: List<Package>,
        options: UninstallOptions
    ): Flow<OperationResult> = channelFlow {
        if (packages.isEmpty()) {
            send(OperationResult.Idle)
            return@channelFlow
        }

        operationMutex.withLock {
            val total = packages.size
            var succeeded = 0
            var failed = 0
            val combinedLogs = StringBuilder()

            packages.forEachIndexed { index, pkg ->
                coroutineContext.ensureActive()
                val progress = (index.toFloat()) / total.toFloat()
                send(
                    OperationResult.Loading(
                        title = "Uninstalling Packages (${index + 1}/$total)",
                        message = "Removing ${pkg.name}...",
                        currentProgress = progress,
                        step = index + 1,
                        totalSteps = total,
                        logOutput = combinedLogs.toString()
                    )
                )

                val pkgSuccess = try {
                    performUninstall(pkg, options) { line ->
                        combinedLogs.appendLine("[${pkg.name}] $line")
                        send(
                            OperationResult.Loading(
                                title = "Uninstalling Packages (${index + 1}/$total)",
                                message = line.take(120),
                                currentProgress = progress,
                                step = index + 1,
                                totalSteps = total,
                                logOutput = combinedLogs.toString()
                            )
                        )
                    }.success
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    combinedLogs.appendLine("[${pkg.name}] Uninstall failed: ${e.message ?: e::class.simpleName}")
                    false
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
                send(
                    OperationResult.Success(
                        message = "All $succeeded packages uninstalled successfully!",
                        logOutput = combinedLogs.toString()
                    )
                )
            } else {
                send(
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

            val parsed = WinGetParser.parseFullPackageDetails(result.stdout, pkg)
            validatePackageDetails(pkg, parsed)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            validatePackageDetails(pkg, WinGetParser.parseFullPackageDetails("", pkg))
        }
    }

    private fun validatePackageDetails(pkg: Package, details: PackageDetails): PackageDetails {
        if (!pkg.hasUpdate) {
            return details.copy(availableVersion = null, hasUpdate = false)
        }
        val validation = PackageUpdateValidator.validate(
            pkg = pkg,
            catalogName = details.name,
            catalogVersion = details.version,
            catalogDescription = details.description,
            vendorExecutable = vendorExecutableFor(pkg)
        )
        return if (validation.accepted) {
            details.copy(
                availableVersion = pkg.availableVersion ?: details.availableVersion,
                hasUpdate = true
            )
        } else {
            details.copy(availableVersion = null, hasUpdate = false)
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

internal fun isConfidentNameMatch(localName: String, candidateName: String): Boolean =
    PackageUpdatePlanner.isConfidentNameMatch(localName, candidateName)

internal fun isInstallerTechnologyMismatch(output: String): Boolean {
    val normalized = output.lowercase()
    return normalized.contains("install technology is different") ||
        normalized.contains("installer technology is different") ||
        normalized.contains("install technology differs")
}
