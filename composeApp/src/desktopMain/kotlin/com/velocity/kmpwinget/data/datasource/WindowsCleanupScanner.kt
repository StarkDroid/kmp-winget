package com.velocity.kmpwinget.data.datasource

import com.sun.jna.platform.win32.Kernel32
import com.velocity.kmpwinget.domain.model.CleanupCategory
import com.velocity.kmpwinget.domain.model.CleanupItem
import com.velocity.kmpwinget.domain.model.CleanupSafety
import com.velocity.kmpwinget.domain.model.CleanupScanProgress
import com.velocity.kmpwinget.domain.model.Package
import com.velocity.kmpwinget.domain.service.PackageDeduplicator
import kotlinx.coroutines.ensureActive
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.attribute.DosFileAttributes
import java.util.Locale
import kotlin.coroutines.coroutineContext
import kotlin.math.exp

private const val PROGRESS_INTERVAL_MS = 350L
private val NON_ALPHANUMERIC = Regex("[^a-z0-9]+")

private val cleanupStopWords = setOf(
    "update", "updates", "installer", "installers", "install", "setup",
    "program", "programs", "system", "systems", "software", "driver", "drivers",
    "service", "services", "common", "data", "cache", "caches", "temp", "temporary",
    "local", "roaming", "package", "packages", "tool", "tools", "app", "apps",
    "application", "applications", "client", "edition", "version", "runtime",
    "library", "libraries", "framework", "support", "assistant", "helper",
    "manager", "launcher", "media", "player", "viewer", "reader", "editor",
    "browser", "suite", "office", "corporation", "company", "limited", "inc",
    "llc", "gmbh", "technology", "technologies", "network", "networks",
    "security", "developer", "development", "desktop", "windows", "x86", "x64",
    "bin", "lib", "libs", "share", "resources", "assets", "config", "configs",
    "settings", "logs", "log", "plugins", "extensions", "crash", "reports"
)

private fun normalizeName(value: String): String {
    return value
        .lowercase(Locale.ROOT)
        .filter { it.isLetterOrDigit() }
}

private fun tokenizeName(value: String): List<String> {
    return value
        .lowercase(Locale.ROOT)
        .split(NON_ALPHANUMERIC)
        .filter { it.isNotBlank() }
}

/**
 * Filesystem scanner backing the Cleanup page.
 *
 * Leftover app data is discovered by comparing immediate children of the common
 * per-user and machine data roots against the names of installed applications and
 * drivers. Empty folder chains are discovered with a depth-first walk that treats
 * a directory as empty only when its whole subtree contains no real files.
 *
 * The scanner never follows reparse points and refuses to descend into Windows
 * system directories.
 */
object WindowsCleanupScanner {

    private const val FILE_ATTRIBUTE_REPARSE_POINT = 0x400
    private const val DAY_MS = 24L * 60L * 60L * 1000L
    private const val TEMP_MIN_AGE_MS = DAY_MS
    private const val TEMP_SAFE_AFTER_DAYS = 7L
    private const val EMPTY_FOLDER_SAFE_AFTER_DAYS = 30L
    private const val APP_DATA_SAFE_AFTER_DAYS = 90L
    private const val MAX_LEFTOVER_ITEMS = 600
    private const val MAX_TEMP_ITEMS = 400
    private const val MAX_EMPTY_FOLDER_ITEMS = 3_000
    private const val MAX_EMPTY_SCAN_VISITED = 400_000
    private const val MAX_EMPTY_SCAN_DEPTH = 64
    private const val MAX_MEASURED_ENTRIES = 150_000

    private val ignoredMetadataFiles = setOf(
        "desktop.ini",
        "thumbs.db",
        "ehthumbs.db",
        ".ds_store"
    )

    private val leftoverSkipNames = setOf(
        "microsoft",
        "packages",
        "temp",
        "tmp",
        "programs",
        "virtualstore",
        "connecteddevicesplatform",
        "comms",
        "d3dscache",
        "placeholdertilelogofolder",
        "publishers",
        "activesync",
        "elevateddiagnostics",
        "application data",
        "history",
        "temporary internet files",
        "crashdumps",
        "package cache",
        "nuget",
        "npm",
        "npm-cache",
        "pip",
        "yarn",
        "pnpm",
        "pnpm-store",
        "m2",
        "gradle",
        "docker",
        "wsl",
        "windowsapps",
        "microsoft edge",
        "edge",
        "office",
        "onedrive",
        "cache",
        "logs",
        "log",
        "config",
        "configs",
        "settings",
        "resources",
        "assets",
        "bin",
        "lib",
        "libs",
        "share",
        "plugins",
        "extensions",
        "updates",
        "installer",
        "installers",
        "setup"
    ).map(::normalizeName).toSet()

    private val emptyScanNoRecurseNames = setOf(
        "windows",
        "system32",
        "syswow64",
        "winsxs",
        "servicing",
        "driverstore",
        "systemapps",
        "systemresources",
        "assembly",
        "microsoft.net",
        "\$recycle.bin",
        "system volume information",
        "recovery",
        "boot",
        "efi",
        "perflogs",
        "config.msi",
        "msocache",
        "\$windows.~bt",
        "\$windows.~ws",
        "\$sysreset",
        "microsoft",
        "windows defender",
        "windows nt",
        "internet explorer",
        "common files",
        "installshield installation information",
        "package cache",
        "packages",
        "temp",
        "tmp"
    )

    suspend fun scanLeftoverAppData(
        activeAppNames: List<String>,
        onProgress: (CleanupScanProgress) -> Unit
    ): List<CleanupItem> {
        coroutineContext.ensureActive()

        val matcher = ActiveAppMatcher(activeAppNames)
        val reporter = ProgressReporter(onProgress)
        val items = mutableListOf<CleanupItem>()
        val roots = leftoverRoots()
        val tempRoots = tempRoots()
        val totalSegments = (roots.size + if (tempRoots.isEmpty()) 0 else 1).coerceAtLeast(1)
        val runningProcesses = runningProcessPaths()

        reporter.update("Preparing cleanup scan...", 0, force = true)

        roots.forEachIndexed { segmentIndex, root ->
            coroutineContext.ensureActive()
            if (!Files.isDirectory(root.path)) return@forEachIndexed

            val children = listChildren(root.path)
            val totalChildren = children.size.coerceAtLeast(1)

            children.forEachIndexed { childIndex, child ->
                coroutineContext.ensureActive()
                val percent = segmentPercent(
                    segmentIndex = segmentIndex,
                    itemIndex = childIndex,
                    itemCount = totalChildren,
                    totalSegments = totalSegments,
                    span = 85
                )
                reporter.update("Scanning ${root.label}...", percent)

                if (items.count { it.category == CleanupCategory.APP_DATA } >= MAX_LEFTOVER_ITEMS) {
                    return@forEachIndexed
                }

                val attributes = readDosAttributes(child) ?: return@forEachIndexed
                if (!attributes.isDirectory) return@forEachIndexed
                if (attributes.isSymbolicLink || isReparsePoint(child)) return@forEachIndexed
                if (attributes.isSystem) return@forEachIndexed

                val name = child.fileName?.toString() ?: return@forEachIndexed
                val normalizedName = normalizeName(name)
                if (normalizedName.isBlank()) return@forEachIndexed
                if (normalizedName in leftoverSkipNames) return@forEachIndexed
                if (matcher.matches(name)) return@forEachIndexed

                reporter.update("Measuring $name...", percent)

                val measurement = measurePath(child, reporter, percent)
                val lastModified = maxOf(
                    attributes.lastModifiedTime()?.toMillis() ?: 0L,
                    measurement.newestModifiedEpochMs ?: 0L
                ).takeIf { it > 0L }
                val (safety, safetyReason) = assessSafety(
                    path = child.toString(),
                    category = CleanupCategory.APP_DATA,
                    newestModifiedEpochMs = lastModified,
                    runningProcesses = runningProcesses
                )

                items += CleanupItem(
                    path = child.toString(),
                    name = name,
                    category = CleanupCategory.APP_DATA,
                    rootLabel = root.label,
                    sizeBytes = measurement.sizeBytes,
                    fileCount = measurement.fileCount,
                    folderCount = measurement.folderCount,
                    lastModifiedEpochMs = lastModified,
                    isDirectory = true,
                    reason = "No installed application or driver matches this folder name.",
                    safety = safety,
                    safetyReason = safetyReason
                )
            }
        }

        scanTempEntries(
            reporter = reporter,
            items = items,
            segmentIndex = roots.size,
            totalSegments = totalSegments,
            runningProcesses = runningProcesses
        )

        reporter.update("Finalizing results...", 97, force = true)

        return items
            .sortedWith(
                compareByDescending<CleanupItem> { it.sizeBytes }
                    .thenBy { it.category.ordinal }
                    .thenBy { it.name.lowercase(Locale.ROOT) }
            )
    }

    /**
     * Finds app-data folders that belong to a single package before it is uninstalled.
     *
     * Unlike the leftover scan, this matches folder names against the package name
     * itself. Only direct children of the known data roots are considered, and a
     * folder must match the package name exactly (or by a conservative prefix), so
     * shared vendor folders are never selected.
     */
    suspend fun scanPackageAppData(
        pkg: Package,
        onProgress: (CleanupScanProgress) -> Unit
    ): List<CleanupItem> {
        coroutineContext.ensureActive()

        val matcher = PackageDataMatcher(pkg)
        if (!matcher.hasTokens) return emptyList()

        val reporter = ProgressReporter(onProgress)
        val items = mutableListOf<CleanupItem>()
        val roots = buildList {
            addAll(leftoverRoots())
            System.getenv("USERPROFILE")?.let { profile ->
                runCatching { Paths.get(profile, "Documents") }.getOrNull()
                    ?.takeIf { Files.isDirectory(it) }
                    ?.let { add(ScanRoot("Documents", it)) }
                runCatching { Paths.get(profile, "Saved Games") }.getOrNull()
                    ?.takeIf { Files.isDirectory(it) }
                    ?.let { add(ScanRoot("Saved Games", it)) }
            }
        }.distinctBy { it.path.toString().lowercase(Locale.ROOT) }

        val runningProcesses = runningProcessPaths()

        reporter.update("Searching app data for ${pkg.name}...", 0, force = true)

        roots.forEachIndexed { segmentIndex, root ->
            coroutineContext.ensureActive()
            val children = listChildren(root.path)
            val totalChildren = children.size.coerceAtLeast(1)

            children.forEachIndexed { childIndex, child ->
                coroutineContext.ensureActive()
                val percent = segmentPercent(
                    segmentIndex = segmentIndex,
                    itemIndex = childIndex,
                    itemCount = totalChildren,
                    totalSegments = roots.size.coerceAtLeast(1),
                    span = 95
                )
                reporter.update("Checking ${root.label}...", percent)

                val attributes = readDosAttributes(child) ?: return@forEachIndexed
                if (!attributes.isDirectory) return@forEachIndexed
                if (attributes.isSymbolicLink || isReparsePoint(child)) return@forEachIndexed
                if (attributes.isSystem) return@forEachIndexed

                val name = child.fileName?.toString() ?: return@forEachIndexed
                if (normalizeName(name) in leftoverSkipNames) return@forEachIndexed
                if (!matcher.matches(name)) return@forEachIndexed

                reporter.update("Measuring $name...", percent)
                val measurement = measurePath(child, reporter, percent)
                val lastModified = maxOf(
                    attributes.lastModifiedTime()?.toMillis() ?: 0L,
                    measurement.newestModifiedEpochMs ?: 0L
                ).takeIf { it > 0L }
                val (safety, safetyReason) = assessSafety(
                    path = child.toString(),
                    category = CleanupCategory.APP_DATA,
                    newestModifiedEpochMs = lastModified,
                    runningProcesses = runningProcesses
                )

                items += CleanupItem(
                    path = child.toString(),
                    name = name,
                    category = CleanupCategory.APP_DATA,
                    rootLabel = root.label,
                    sizeBytes = measurement.sizeBytes,
                    fileCount = measurement.fileCount,
                    folderCount = measurement.folderCount,
                    lastModifiedEpochMs = lastModified,
                    isDirectory = true,
                    reason = "Matches the uninstalled application '${pkg.name}'.",
                    safety = safety,
                    safetyReason = safetyReason
                )
            }
        }

        reporter.update("App data scan complete.", 100, force = true)
        return items
            .distinctBy { it.id }
            .sortedWith(compareByDescending<CleanupItem> { it.sizeBytes }.thenBy { it.name.lowercase(Locale.ROOT) })
    }

    private class PackageDataMatcher(pkg: Package) {
        private val names: Set<String> = buildSet {
            val normalized = normalizeName(PackageDeduplicator.normalizeName(pkg.name))
            if (normalized.length >= 3 && normalized !in cleanupStopWords) add(normalized)

            // Drop a leading vendor word so "Microsoft Teams" also matches a "Teams" folder.
            val withoutVendor = pkg.name
                .replace(Regex("^\\s*(microsoft|google|adobe)\\s+", RegexOption.IGNORE_CASE), "")
            val normalizedShort = normalizeName(PackageDeduplicator.normalizeName(withoutVendor))
            if (normalizedShort.length >= 4 && normalizedShort != normalized && normalizedShort !in cleanupStopWords) {
                add(normalizedShort)
            }
        }

        val hasTokens: Boolean get() = names.isNotEmpty()

        fun matches(folderName: String): Boolean {
            val folder = normalizeName(folderName)
            if (folder.length < 3 || folder in cleanupStopWords) return false

            return names.any { name ->
                when {
                    folder == name -> true
                    folder.length >= 5 && name.startsWith(folder) -> true
                    name.length >= 5 && folder.startsWith(name) -> true
                    else -> false
                }
            }
        }
    }

    suspend fun scanEmptyFolderChains(
        driveRoot: String,
        onProgress: (CleanupScanProgress) -> Unit
    ): List<CleanupItem> {
        coroutineContext.ensureActive()

        val root = try {
            Paths.get(driveRoot)
        } catch (_: Exception) {
            return emptyList()
        }
        if (!Files.isDirectory(root)) return emptyList()

        val reporter = ProgressReporter(onProgress)
        val state = EmptyScanState(runningProcessPaths())
        val topLevel = listChildren(root).filter { path ->
            val name = path.fileName?.toString() ?: return@filter false
            if (isIgnoredMetadataFile(name)) return@filter false
            try {
                Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS)
            } catch (_: Exception) {
                false
            }
        }

        state.topLevelCount = topLevel.size.coerceAtLeast(1)
        reporter.update("Preparing drive scan...", 0, force = true)

        topLevel.forEachIndexed { index, child ->
            coroutineContext.ensureActive()
            state.topLevelIndex = index
            state.topLevelStartVisited = state.visited

            val label = child.fileName?.toString() ?: child.toString()
            reporter.update(
                "Searching $label...",
                ((index.toDouble() / state.topLevelCount) * 90).toInt(),
                force = true
            )

            val result = scanEmptyTree(
                directory = child,
                depth = 1,
                driveLabel = root.toString(),
                state = state,
                reporter = reporter
            )
            if (!result.hasFiles) {
                addEmptyFolderItem(child, root.toString(), result.emptyFolders, state)
            }

            reporter.update(
                "Scanned ${state.visited} folders...",
                (((index + 1.0) / state.topLevelCount) * 90).toInt(),
                force = true
            )
        }

        reporter.update("Finalizing results...", 97, force = true)

        return state.results
            .sortedBy { it.path.lowercase(Locale.ROOT) }
            .take(MAX_EMPTY_FOLDER_ITEMS)
    }

    private suspend fun scanEmptyTree(
        directory: Path,
        depth: Int,
        driveLabel: String,
        state: EmptyScanState,
        reporter: ProgressReporter
    ): EmptyTreeResult {
        coroutineContext.ensureActive()
        state.visited++
        reportEmptyProgress(directory, state, reporter)

        if (state.results.size >= MAX_EMPTY_FOLDER_ITEMS ||
            state.visited > MAX_EMPTY_SCAN_VISITED ||
            depth > MAX_EMPTY_SCAN_DEPTH
        ) {
            return EmptyTreeResult(hasFiles = true, emptyFolders = 0)
        }

        val attributes = readDosAttributes(directory)
            ?: return EmptyTreeResult(hasFiles = true, emptyFolders = 0)
        if (attributes.isSymbolicLink || isReparsePoint(directory)) {
            return EmptyTreeResult(hasFiles = true, emptyFolders = 0)
        }
        if (attributes.isSystem || shouldSkipEmptyScanDirectory(directory)) {
            return EmptyTreeResult(hasFiles = true, emptyFolders = 0)
        }

        val children = listChildren(directory)
        if (children.isEmpty()) {
            return EmptyTreeResult(hasFiles = false, emptyFolders = 1)
        }

        var hasFiles = false
        val emptyChildren = mutableListOf<Pair<Path, Int>>()

        for (child in children) {
            coroutineContext.ensureActive()

            val name = child.fileName?.toString() ?: continue
            if (isIgnoredMetadataFile(name)) continue

            val attributes = readDosAttributes(child)
            if (attributes == null) {
                hasFiles = true
                continue
            }
            if (attributes.isSymbolicLink || isReparsePoint(child)) {
                hasFiles = true
                continue
            }

            if (attributes.isDirectory) {
                if (attributes.isSystem || shouldSkipEmptyScanDirectory(child)) {
                    // Protected subtrees count as content so their parent is never
                    // offered for deletion.
                    hasFiles = true
                    continue
                }

                val childResult = scanEmptyTree(
                    directory = child,
                    depth = depth + 1,
                    driveLabel = driveLabel,
                    state = state,
                    reporter = reporter
                )
                if (childResult.hasFiles) {
                    hasFiles = true
                } else {
                    emptyChildren += child to childResult.emptyFolders
                }
            } else {
                hasFiles = true
            }
        }

        if (!hasFiles) {
            return EmptyTreeResult(
                hasFiles = false,
                emptyFolders = 1 + emptyChildren.sumOf { it.second }
            )
        }

        // This directory has real content, so every empty child subtree is an
        // independent chain that can be cleaned on its own.
        emptyChildren.forEach { (child, emptyFolderCount) ->
            addEmptyFolderItem(child, driveLabel, emptyFolderCount, state)
        }
        return EmptyTreeResult(hasFiles = true, emptyFolders = 0)
    }

    private fun addEmptyFolderItem(
        path: Path,
        driveLabel: String,
        emptyFolderCount: Int,
        state: EmptyScanState
    ) {
        if (state.results.size >= MAX_EMPTY_FOLDER_ITEMS) return
        val attributes = readDosAttributes(path) ?: return
        val lastModified = attributes.lastModifiedTime()?.toMillis()
        val (safety, safetyReason) = assessSafety(
            path = path.toString(),
            category = CleanupCategory.EMPTY_FOLDER,
            newestModifiedEpochMs = lastModified,
            runningProcesses = state.runningProcesses
        )

        state.results += CleanupItem(
            path = path.toString(),
            name = path.fileName?.toString() ?: path.toString(),
            category = CleanupCategory.EMPTY_FOLDER,
            rootLabel = driveLabel,
            sizeBytes = 0L,
            fileCount = 0,
            folderCount = emptyFolderCount.coerceAtLeast(1),
            lastModifiedEpochMs = lastModified,
            isDirectory = true,
            reason = "This folder and all of its subfolders contain no files.",
            safety = safety,
            safetyReason = safetyReason
        )
    }

    private suspend fun scanTempEntries(
        reporter: ProgressReporter,
        items: MutableList<CleanupItem>,
        segmentIndex: Int,
        totalSegments: Int,
        runningProcesses: List<String>
    ) {
        val cutoff = System.currentTimeMillis() - TEMP_MIN_AGE_MS

        for (root in tempRoots()) {
            coroutineContext.ensureActive()
            if (!Files.isDirectory(root.path)) continue

            val children = listChildren(root.path)
            val totalChildren = children.size.coerceAtLeast(1)

            children.forEachIndexed { childIndex, child ->
                coroutineContext.ensureActive()
                val percent = segmentPercent(
                    segmentIndex = segmentIndex,
                    itemIndex = childIndex,
                    itemCount = totalChildren,
                    totalSegments = totalSegments,
                    span = 85
                )
                reporter.update("Scanning ${root.label}...", percent)

                if (items.count { it.category == CleanupCategory.TEMP } >= MAX_TEMP_ITEMS) {
                    return@forEachIndexed
                }

                val attributes = readDosAttributes(child) ?: return@forEachIndexed
                if (attributes.isSymbolicLink || isReparsePoint(child)) return@forEachIndexed

                val modified = attributes.lastModifiedTime()?.toMillis() ?: 0L
                if (modified > cutoff) return@forEachIndexed

                val name = child.fileName?.toString() ?: return@forEachIndexed

                val measurement = if (attributes.isDirectory) {
                    measurePath(child, reporter, percent)
                } else {
                    Measurement(
                        sizeBytes = attributes.size(),
                        fileCount = 1,
                        folderCount = 0,
                        newestModifiedEpochMs = modified
                    )
                }

                val lastModified = maxOf(modified, measurement.newestModifiedEpochMs ?: 0L)
                    .takeIf { it > 0L }
                val (safety, safetyReason) = assessSafety(
                    path = child.toString(),
                    category = CleanupCategory.TEMP,
                    newestModifiedEpochMs = lastModified,
                    runningProcesses = runningProcesses
                )

                items += CleanupItem(
                    path = child.toString(),
                    name = name,
                    category = CleanupCategory.TEMP,
                    rootLabel = root.label,
                    sizeBytes = measurement.sizeBytes,
                    fileCount = measurement.fileCount,
                    folderCount = measurement.folderCount,
                    lastModifiedEpochMs = lastModified,
                    isDirectory = attributes.isDirectory,
                    reason = "Temporary item untouched for more than 24 hours.",
                    safety = safety,
                    safetyReason = safetyReason
                )
            }
        }
    }

    private suspend fun measurePath(
        root: Path,
        reporter: ProgressReporter,
        percent: Int
    ): Measurement {
        var sizeBytes = 0L
        var fileCount = 0
        var folderCount = 0
        var visited = 0
        var newestModified = 0L

        val stack = ArrayDeque<Path>()
        stack.add(root)

        while (stack.isNotEmpty() && visited < MAX_MEASURED_ENTRIES) {
            coroutineContext.ensureActive()
            val directory = stack.removeLast()
            for (child in listChildren(directory)) {
                if (++visited >= MAX_MEASURED_ENTRIES) break

                val attributes = readDosAttributes(child) ?: continue
                if (attributes.isSymbolicLink || isReparsePoint(child)) continue

                attributes.lastModifiedTime()?.toMillis()?.let { modified ->
                    if (modified > newestModified) newestModified = modified
                }

                if (attributes.isDirectory) {
                    folderCount++
                    stack.add(child)
                } else {
                    sizeBytes += attributes.size()
                    fileCount++
                }
            }
            if (visited % 2_000 == 0) {
                reporter.update("Measuring ${root.fileName ?: root}...", percent)
            }
        }

        return Measurement(
            sizeBytes = sizeBytes,
            fileCount = fileCount,
            folderCount = folderCount,
            newestModifiedEpochMs = newestModified.takeIf { it > 0L }
        )
    }

    private fun segmentPercent(
        segmentIndex: Int,
        itemIndex: Int,
        itemCount: Int,
        totalSegments: Int,
        span: Int
    ): Int {
        if (totalSegments <= 0) return 0
        val fraction = (segmentIndex + (itemIndex.toDouble() / itemCount.coerceAtLeast(1))) /
            totalSegments
        return (fraction * span).toInt().coerceIn(0, span)
    }

    private fun reportEmptyProgress(
        directory: Path,
        state: EmptyScanState,
        reporter: ProgressReporter
    ) {
        val slot = 90.0 / state.topLevelCount.coerceAtLeast(1)
        val scannedInSlot = (state.visited - state.topLevelStartVisited).coerceAtLeast(0)
        val fraction = 1.0 - exp(-scannedInSlot / 2_500.0)
        val percent = ((state.topLevelIndex + fraction) * slot).toInt().coerceIn(0, 90)
        reporter.update("Searching $directory...", percent)
    }

    private fun runningProcessPaths(): List<String> {
        return try {
            ProcessHandle.allProcesses()
                .iterator()
                .asSequence()
                .mapNotNull { handle -> handle.info().command().orElse(null) }
                .map(::normalizePath)
                .filter { it.isNotBlank() }
                .distinct()
                .toList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun normalizePath(value: String): String {
        return value
            .lowercase(Locale.ROOT)
            .replace('/', '\\')
            .trimEnd('\\')
    }

    private fun findProcessUsing(path: String, runningProcesses: List<String>): String? {
        val normalized = normalizePath(path)
        if (normalized.isBlank()) return null

        val match = runningProcesses.firstOrNull { processPath ->
            processPath == normalized || processPath.startsWith("$normalized\\")
        } ?: return null

        return match.substringAfterLast('\\').ifBlank { match }
    }

    private fun assessSafety(
        path: String,
        category: CleanupCategory,
        newestModifiedEpochMs: Long?,
        runningProcesses: List<String>
    ): Pair<CleanupSafety, String> {
        findProcessUsing(path, runningProcesses)?.let { processName ->
            return CleanupSafety.IN_USE to "Currently used by $processName."
        }

        // Last-access timestamps are deliberately ignored: Windows frequently
        // disables them, and directory traversal can update them by itself.
        val newestActivity = newestModifiedEpochMs ?: 0L
        if (newestActivity <= 0L) {
            return CleanupSafety.RECENTLY_USED to
                "Activity timestamps are unavailable. Review this item before removing it."
        }

        val ageDays = ((System.currentTimeMillis() - newestActivity).coerceAtLeast(0L)) / DAY_MS
        val safeAfterDays = when (category) {
            CleanupCategory.TEMP -> TEMP_SAFE_AFTER_DAYS
            CleanupCategory.EMPTY_FOLDER -> EMPTY_FOLDER_SAFE_AFTER_DAYS
            CleanupCategory.APP_DATA -> APP_DATA_SAFE_AFTER_DAYS
            CleanupCategory.REGISTRY_UNINSTALL,
            CleanupCategory.REGISTRY_STARTUP,
            CleanupCategory.REGISTRY_SHARED_DLL,
            CleanupCategory.REGISTRY_MUICACHE,
            CleanupCategory.REGISTRY_APP_PATH,
            CleanupCategory.DRIVER_PACKAGE,
            CleanupCategory.DRIVER_SERVICE -> APP_DATA_SAFE_AFTER_DAYS
        }

        return when {
            ageDays >= safeAfterDays -> CleanupSafety.SAFE to
                "No running process uses this item and it has been inactive for $ageDays days."
            ageDays <= 1L -> CleanupSafety.RECENTLY_USED to
                "Modified or accessed in the last 24 hours. Review this item before removing it."
            else -> CleanupSafety.RECENTLY_USED to
                "Last activity was $ageDays days ago. Review this item before removing it."
        }
    }

    private fun leftoverRoots(): List<ScanRoot> {
        val roots = linkedMapOf<String, ScanRoot>()

        fun add(label: String, value: String?) {
            if (value.isNullOrBlank()) return
            val path = try {
                Paths.get(value)
            } catch (_: Exception) {
                return
            }
            if (!Files.isDirectory(path)) return
            roots.putIfAbsent(path.toString().lowercase(Locale.ROOT), ScanRoot(label, path))
        }

        add("Local AppData", System.getenv("LOCALAPPDATA"))
        add("Roaming AppData", System.getenv("APPDATA"))
        System.getenv("LOCALAPPDATA")?.let { localAppData ->
            val low = try {
                Paths.get(localAppData).parent?.resolve("LocalLow")
            } catch (_: Exception) {
                null
            }
            add("LocalLow", low?.toString())
        }
        add("ProgramData", System.getenv("ProgramData"))

        return roots.values.toList()
    }

    private fun tempRoots(): List<ScanRoot> {
        val roots = linkedMapOf<String, ScanRoot>()

        fun add(label: String, value: String?) {
            if (value.isNullOrBlank()) return
            val path = try {
                Paths.get(value)
            } catch (_: Exception) {
                return
            }
            if (!Files.isDirectory(path)) return
            roots.putIfAbsent(path.toString().lowercase(Locale.ROOT), ScanRoot(label, path))
        }

        add("User Temp", System.getenv("TEMP"))
        add("User Temp", System.getenv("TMP"))

        return roots.values.toList()
    }

    private fun shouldSkipEmptyScanDirectory(directory: Path): Boolean {
        val name = directory.fileName?.toString()?.lowercase(Locale.ROOT) ?: return true
        if (name.startsWith("\$")) return true
        return name in emptyScanNoRecurseNames
    }

    private fun listChildren(directory: Path): List<Path> {
        return try {
            Files.newDirectoryStream(directory).use { stream -> stream.toList() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun readDosAttributes(path: Path): DosFileAttributes? {
        return try {
            Files.readAttributes(
                path,
                DosFileAttributes::class.java,
                LinkOption.NOFOLLOW_LINKS
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun isReparsePoint(path: Path): Boolean {
        return try {
            val attributes = Kernel32.INSTANCE.GetFileAttributes(path.toString())
            attributes != -1 && (attributes and FILE_ATTRIBUTE_REPARSE_POINT) != 0
        } catch (_: Throwable) {
            false
        }
    }

    private fun isIgnoredMetadataFile(name: String): Boolean {
        return name.lowercase(Locale.ROOT) in ignoredMetadataFiles
    }

    private data class ScanRoot(
        val label: String,
        val path: Path
    )

    private data class Measurement(
        val sizeBytes: Long,
        val fileCount: Int,
        val folderCount: Int,
        val newestModifiedEpochMs: Long?
    )

    private data class EmptyTreeResult(
        val hasFiles: Boolean,
        val emptyFolders: Int
    )

    private class EmptyScanState(
        val runningProcesses: List<String>
    ) {
        var visited: Int = 0
        var topLevelIndex: Int = 0
        var topLevelCount: Int = 1
        var topLevelStartVisited: Int = 0
        val results: MutableList<CleanupItem> = mutableListOf()
    }

    private class ActiveAppMatcher(names: List<String>) {

        private val normalizedNames: Set<String> = names
            .map(::normalizeName)
            .filter { it.length >= 3 }
            .toSet()

        private val tokens: Set<String> = names
            .flatMap(::tokenizeName)
            .filter { it.length >= 4 && it !in cleanupStopWords }
            .toSet()

        fun matches(folderName: String): Boolean {
            val normalized = normalizeName(folderName)
            if (normalized.isBlank()) return false

            if (normalized.length >= 3 && normalized !in cleanupStopWords) {
                val normalizedMatch = normalizedNames.any { active ->
                    active == normalized ||
                        (normalized.length >= 4 && active.startsWith(normalized)) ||
                        (normalized.length >= 5 && active.contains(normalized)) ||
                        (active.length >= 4 && normalized.startsWith(active))
                }
                if (normalizedMatch) return true
            }

            return tokenizeName(folderName)
                .asSequence()
                .filter { it.length >= 4 && it !in cleanupStopWords }
                .any { it in tokens }
        }
    }

    private class ProgressReporter(
        private val onProgress: (CleanupScanProgress) -> Unit
    ) {
        private var lastReportedAt: Long = 0L

        fun update(message: String, percent: Int, force: Boolean = false) {
            val now = System.currentTimeMillis()
            if (!force && now - lastReportedAt < PROGRESS_INTERVAL_MS) return
            lastReportedAt = now
            onProgress(CleanupScanProgress(percent = percent.coerceIn(0, 100), status = message))
        }
    }
}
