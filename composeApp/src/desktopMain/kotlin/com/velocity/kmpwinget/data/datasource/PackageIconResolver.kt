package com.velocity.kmpwinget.data.datasource

import com.sun.jna.platform.win32.Advapi32Util
import com.sun.jna.platform.win32.WinReg
import com.velocity.kmpwinget.domain.model.Package
import com.velocity.kmpwinget.platform.WindowsFileVersionInfo
import com.velocity.kmpwinget.platform.WindowsIconLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

object PackageIconResolver {

    private const val MIN_MATCH_SCORE = 0.6
    private const val SUBSET_SCORE = 0.85
    private const val MAX_SHORTCUTS = 2000
    private const val MAX_SCOOP_APPS = 300
    private const val MAX_PROGRAM_DIRS = 120
    private const val PROGRAM_DIR_EXE_BUDGET = 400
    private const val ICON_RESOLVE_CONCURRENCY = 6
    private const val SOURCE_CACHE_TTL_MS = 5 * 60 * 1000L

    private const val MSIX_REPOSITORY =
        "Software\\Classes\\Local Settings\\Software\\Microsoft\\Windows\\CurrentVersion\\AppModel\\Repository\\Packages"

    private val stopwords = setOf(
        "x64", "x86", "bit", "version", "ver", "the", "for", "and", "neutral",
        "inc", "llc", "ltd", "corp", "corporation", "gmbh"
    )

    private val exeNoise = setOf(
        "unins", "uninstall", "uninstaller", "setup", "installer", "update", "updater",
        "helper", "crash", "crashpad", "crashreporter", "service", "elevate",
        "elevation", "maintenancetool", "vc_redist"
    )

    private data class IconCandidate(
        val tokens: Set<String>,
        val resolve: () -> String?
    )

    private class TtlCache<T>(private val ttlMs: Long, private val loader: () -> T) {
        @Volatile
        private var loadedAt: Long = 0L

        @Volatile
        private var value: T? = null

        fun get(): T {
            val cached = value
            if (cached != null && System.currentTimeMillis() - loadedAt < ttlMs) return cached
            return synchronized(this) {
                val current = value
                if (current != null && System.currentTimeMillis() - loadedAt < ttlMs) {
                    current
                } else {
                    loader().also {
                        value = it
                        loadedAt = System.currentTimeMillis()
                    }
                }
            }
        }
    }

    private val shortcutCache = TtlCache(SOURCE_CACHE_TTL_MS) { loadShortcutCandidates() }
    private val wingetPackageCache = TtlCache(SOURCE_CACHE_TTL_MS) { loadWinGetPackageCandidates() }
    private val scoopCache = TtlCache(SOURCE_CACHE_TTL_MS) { loadScoopCandidates() }
    private val msixCache = TtlCache(SOURCE_CACHE_TTL_MS) { loadMsixEntries() }
    private val programDirCache = TtlCache(SOURCE_CACHE_TTL_MS) { loadProgramDirs() }
    private val msixLogoCache = ConcurrentHashMap<String, String>()

    suspend fun enrich(
        packages: List<Package>,
        arpPackages: List<Package>,
        onProgress: ((stage: String, fraction: Float) -> Unit)? = null
    ): List<Package> = coroutineScope {
        val needsIcon = packages.filter { !hasUsableIcon(it) }
        if (needsIcon.isEmpty()) return@coroutineScope packages

        val arpCandidates = arpPackages
            .filter {
                !it.iconPath.isNullOrBlank() ||
                    !it.installLocation.isNullOrBlank() ||
                    !it.uninstallString.isNullOrBlank() ||
                    !it.quietUninstallString.isNullOrBlank()
            }
            .map { entry -> IconCandidate(tokensOf(entry)) { resolveFromArpEntry(entry) } }

        val shortcuts by lazy { shortcutCache.get() }
        val wingetPackageCandidates by lazy { wingetPackageCache.get() }
        val scoopCandidates by lazy { scoopCache.get() }
        val msixEntries by lazy { msixCache.get() }
        val msixRoots by lazy { msixEntries.associateBy { it.fullName.lowercase() } }
        val msixCandidates by lazy {
            msixEntries
                .filter { it.displayName.isNotBlank() && !it.displayName.startsWith("ms-resource:", ignoreCase = true) }
                .mapNotNull { entry ->
                    val tokens = tokenize(entry.displayName)
                    if (tokens.isEmpty()) null else IconCandidate(tokens) { resolveMsixLogo(entry.rootFolder) }
                }
        }
        val arpById by lazy { arpPackages.associateBy { it.id.lowercase() } }
        val sources by lazy {
            listOf(arpCandidates, shortcuts, wingetPackageCandidates, scoopCandidates, msixCandidates)
        }

        val resolved = ConcurrentHashMap<String, String>()
        val processed = AtomicInteger()
        val total = needsIcon.size

        needsIcon.chunked(ICON_RESOLVE_CONCURRENCY).forEach { chunk ->
            chunk.map { pkg ->
                async(Dispatchers.IO) {
                    val direct = resolveDirectSource(pkg, arpById, msixRoots)
                    val path = direct ?: run {
                        val tokens = tokensOf(pkg)
                        if (tokens.isEmpty()) null else bestResolve(tokens, sources)?.invoke()
                    }
                    if (!path.isNullOrBlank()) resolved[pkg.id] = path

                    val done = processed.incrementAndGet()
                    onProgress?.invoke(
                        "Collecting application icons ($done/$total)",
                        0.85f * done / total
                    )
                }
            }.awaitAll()
        }

        var exeBudget = PROGRAM_DIR_EXE_BUDGET
        var attempted = 0
        val unresolvedCount = needsIcon.count { !resolved.containsKey(it.id) }
        for (pkg in needsIcon) {
            if (resolved.containsKey(pkg.id) || exeBudget <= 0) continue
            val tokens = tokensOf(pkg)
            if (tokens.isEmpty()) continue

            attempted++
            onProgress?.invoke(
                "Matching installed applications ($attempted/$unresolvedCount)",
                0.85f + 0.15f * (attempted.toFloat() / unresolvedCount.coerceAtLeast(1)).coerceAtMost(1f)
            )

            val (path, remaining) = resolveFromProgramFiles(tokens, exeBudget)
            exeBudget = remaining
            if (path != null) resolved[pkg.id] = path
        }

        if (resolved.isEmpty()) return@coroutineScope packages
        packages.map { pkg ->
            resolved[pkg.id]?.let { pkg.copy(iconPath = it) } ?: pkg
        }
    }

    private fun bestResolve(
        tokens: Set<String>,
        sources: List<List<IconCandidate>>
    ): (() -> String?)? {
        var bestScore = 0.0
        var bestResolve: (() -> String?)? = null
        for (source in sources) {
            for (candidate in source) {
                val score = matchScore(tokens, candidate.tokens)
                if (score > bestScore) {
                    bestScore = score
                    bestResolve = candidate.resolve
                }
            }
        }
        return if (bestScore >= MIN_MATCH_SCORE) bestResolve else null
    }

    private fun hasUsableIcon(pkg: Package): Boolean {
        val cleaned = WindowsIconLoader.cleanIconPath(pkg.iconPath) ?: return false
        return File(cleaned).exists()
    }

    private fun resolveFromArpEntry(entry: Package): String? {
        val displayIcon = WindowsIconLoader.cleanIconPath(entry.iconPath)
        if (displayIcon != null && File(displayIcon).exists()) return displayIcon

        val installLocation = entry.installLocation?.trim()?.trim('"')
        if (!installLocation.isNullOrBlank()) {
            findExeInInstallDir(File(expandEnv(installLocation)), tokensOf(entry))?.let { return it }
        }

        val uninstallCommand = entry.quietUninstallString ?: entry.uninstallString
        val uninstallExe = WindowsRegistryCleaner.extractExecutablePath(uninstallCommand)
        if (uninstallExe != null && File(uninstallExe).exists()) return uninstallExe

        return null
    }

    internal fun findExeInInstallDir(dir: File, tokens: Set<String>): String? {
        if (!dir.isDirectory || tokens.isEmpty()) return null

        val candidates = mutableListOf<File>()
        dir.listFiles()?.filterTo(candidates) { it.isFile && it.extension.equals("exe", ignoreCase = true) }
        val binDir = File(dir, "bin")
        if (binDir.isDirectory) {
            binDir.listFiles()?.filterTo(candidates) { it.isFile && it.extension.equals("exe", ignoreCase = true) }
        }

        val usable = candidates.filter { file ->
            val stem = tokenize(file.nameWithoutExtension)
            stem.none { it in exeNoise } && stem.none { it.startsWith("unins") }
        }
        if (usable.isEmpty()) return null

        var best: File? = null
        var bestScore = 0
        var bestStemSize = Int.MAX_VALUE
        for (file in usable.take(256)) {
            val stemTokens = tokenize(file.nameWithoutExtension)
            val exact = stemTokens.intersect(tokens).size
            val overlap = if (exact == 0 && tokenOverlap(stemTokens, tokens)) 1 else exact
            if (overlap == 0) continue
            if (overlap > bestScore || (overlap == bestScore && stemTokens.size < bestStemSize)) {
                best = file
                bestScore = overlap
                bestStemSize = stemTokens.size
            }
        }
        if (best != null) return best.absolutePath

        return if (usable.size == 1) usable.single().absolutePath else null
    }

    private fun loadShortcutCandidates(): List<IconCandidate> {
        val roots = listOfNotNull(
            System.getenv("ProgramData")?.let {
                File(it, "Microsoft\\Windows\\Start Menu\\Programs")
            },
            System.getenv("APPDATA")?.let {
                File(it, "Microsoft\\Windows\\Start Menu\\Programs")
            }
        )

        val candidates = mutableListOf<IconCandidate>()
        for (root in roots) {
            if (!root.isDirectory) continue
            root.walkTopDown()
                .maxDepth(4)
                .filter { it.isFile && it.extension.equals("lnk", ignoreCase = true) }
                .take(MAX_SHORTCUTS)
                .forEach { link ->
                    val tokens = tokenize(link.nameWithoutExtension)
                    if (tokens.isNotEmpty()) {
                        candidates += IconCandidate(tokens) { link.absolutePath }
                    }
                }
        }
        return candidates
    }

    private fun loadWinGetPackageCandidates(): List<IconCandidate> {
        val localAppData = System.getenv("LOCALAPPDATA") ?: return emptyList()
        val packagesDir = File(localAppData, "Microsoft\\WinGet\\Packages")
        if (!packagesDir.isDirectory) return emptyList()

        val candidates = mutableListOf<IconCandidate>()
        val appDirs = packagesDir.listFiles()?.filter { it.isDirectory } ?: emptyList()
        for (appDir in appDirs.take(MAX_SCOOP_APPS)) {
            val tokens = tokenize(appDir.name)
            if (tokens.isEmpty()) continue
            val exe = findExeInInstallDir(appDir, tokens) ?: continue
            candidates += IconCandidate(tokens) { exe }
        }
        return candidates
    }

    private fun loadScoopCandidates(): List<IconCandidate> {
        val appsDir = File(System.getProperty("user.home"), "scoop/apps")
        if (!appsDir.isDirectory) return emptyList()

        val candidates = mutableListOf<IconCandidate>()
        val appDirs = appsDir.listFiles()?.filter { it.isDirectory } ?: emptyList()
        for (appDir in appDirs.take(MAX_SCOOP_APPS)) {
            val tokens = tokenize(appDir.name)
            if (tokens.isEmpty()) continue
            val currentDir = File(appDir, "current")
            val searchDir = if (currentDir.isDirectory) currentDir else appDir
            val exe = findExeInInstallDir(searchDir, tokens) ?: continue
            candidates += IconCandidate(tokens) { exe }
        }
        return candidates
    }

    private data class MsixEntry(
        val fullName: String,
        val displayName: String,
        val rootFolder: String
    )

    private fun loadMsixEntries(): List<MsixEntry> {
        val entries = mutableListOf<MsixEntry>()
        val packageKeys = try {
            if (!Advapi32Util.registryKeyExists(WinReg.HKEY_CURRENT_USER, MSIX_REPOSITORY)) {
                emptyList()
            } else {
                Advapi32Util.registryGetKeys(WinReg.HKEY_CURRENT_USER, MSIX_REPOSITORY)?.toList().orEmpty()
            }
        } catch (_: Throwable) {
            emptyList()
        }

        for (packageKey in packageKeys) {
            try {
                val keyPath = "$MSIX_REPOSITORY\\$packageKey"
                val rootFolder = Advapi32Util.registryGetStringValue(
                    WinReg.HKEY_CURRENT_USER, keyPath, "PackageRootFolder"
                )
                if (rootFolder.isBlank()) continue

                val displayName = try {
                    Advapi32Util.registryGetStringValue(
                        WinReg.HKEY_CURRENT_USER, keyPath, "DisplayName"
                    ).trim()
                } catch (_: Throwable) {
                    ""
                }

                entries += MsixEntry(
                    fullName = packageKey,
                    displayName = displayName,
                    rootFolder = rootFolder
                )
            } catch (_: Throwable) {
            }
        }
        return entries
    }

    private fun resolveDirectSource(
        pkg: Package,
        arpById: Map<String, Package>,
        msixRoots: Map<String, MsixEntry>
    ): String? {
        arpById[pkg.id.lowercase()]?.let { entry ->
            resolveFromArpEntry(entry)?.let { return it }
        }

        if (pkg.id.startsWith("MSIX\\", ignoreCase = true)) {
            val fullName = pkg.id.substringAfter('\\').lowercase()
            msixRoots[fullName]?.let { entry ->
                resolveMsixLogo(entry.rootFolder)?.let { return it }
            }
        }

        return null
    }

    internal fun resolveMsixLogo(rootFolder: String): String? {
        msixLogoCache[rootFolder]?.let { return it }

        val root = File(rootFolder)
        val manifest = File(root, "AppxManifest.xml")
        if (!manifest.isFile) return null

        val text = try {
            manifest.readText()
        } catch (_: Throwable) {
            return null
        }

        val relativeLogo = Regex("Square44x44Logo=\"([^\"]+)\"").find(text)?.groupValues?.get(1)
            ?: Regex("<Logo>([^<]+)</Logo>").find(text)?.groupValues?.get(1)
            ?: return null

        return bestLogoVariant(root, relativeLogo)?.also { msixLogoCache[rootFolder] = it }
    }

    internal fun bestLogoVariant(root: File, relativeLogo: String): String? {
        val base = File(root, relativeLogo.replace('/', '\\'))
        val directory = base.parentFile ?: return null
        val extension = base.extension.ifBlank { "png" }
        val baseName = base.nameWithoutExtension

        val variants = directory.listFiles { file ->
            file.isFile &&
                file.extension.equals(extension, ignoreCase = true) &&
                file.name.startsWith("$baseName.", ignoreCase = true)
        }.orEmpty()

        if (variants.isEmpty()) return base.takeIf { it.isFile }?.absolutePath

        val best = variants.maxByOrNull { variant ->
            val size = Regex("targetsize-(\\d+)")
                .find(variant.name)
                ?.groupValues?.get(1)
                ?.toIntOrNull() ?: 0
            var score = size.coerceAtMost(256)
            if (variant.name.contains("altform-unplated", ignoreCase = true)) score += 1000
            else if (variant.name.contains("altform-lightunplated", ignoreCase = true)) score += 500
            score
        }
        return best?.absolutePath
    }

    private fun programRoots(): List<File> = listOfNotNull(
        System.getenv("ProgramFiles")?.let { File(it) },
        System.getenv("ProgramFiles(x86)")?.let { File(it) },
        System.getenv("LOCALAPPDATA")?.let { File(it, "Programs") }
    ).filter { it.isDirectory }

    private data class ProgramDir(val directory: File, val tokens: Set<String>)

    private fun loadProgramDirs(): List<ProgramDir> {
        val dirs = mutableListOf<ProgramDir>()
        for (root in programRoots()) {
            val topDirs = root.listFiles()?.filter { it.isDirectory }?.take(MAX_PROGRAM_DIRS) ?: continue
            for (top in topDirs) {
                addProgramDir(dirs, top)
                top.listFiles()?.filter { it.isDirectory }?.take(48)?.forEach { addProgramDir(dirs, it) }
            }
        }
        return dirs
    }

    private fun addProgramDir(target: MutableList<ProgramDir>, dir: File) {
        val tokens = tokenize(dir.name)
        if (tokens.isNotEmpty()) target += ProgramDir(dir, tokens)
    }

    private fun resolveFromProgramFiles(
        packageTokens: Set<String>,
        budget: Int
    ): Pair<String?, Int> {
        var remaining = budget
        for (entry in programDirCache.get()) {
            if (!tokenOverlap(entry.tokens, packageTokens)) continue

            val executables = entry.directory.listFiles { file ->
                file.isFile && file.extension.equals("exe", ignoreCase = true)
            }?.take(10) ?: continue

            for (exe in executables) {
                val stemTokens = tokenize(exe.nameWithoutExtension)
                if (!tokenOverlap(stemTokens, packageTokens)) continue
                if (remaining <= 0) return null to 0
                remaining--

                val productTokens = WindowsFileVersionInfo.readProductNames(exe)
                    .flatMap { tokenize(it) }
                    .toSet()
                if (matchScore(packageTokens, productTokens) >= SUBSET_SCORE) {
                    return exe.absolutePath to remaining
                }
            }
        }
        return null to remaining
    }

    internal fun tokensOf(pkg: Package): Set<String> {
        val fromName = tokenize(pkg.name)
        val fromId = pkg.id
            .substringAfterLast('\\')
            .replace(Regex("\\{[0-9A-Fa-f-]{36}}"), " ")
            .split('.', '_', '-')
            .filterNot { part -> part.length >= 12 && part.all { it.isDigit() || it.isUpperCase() } }
            .flatMap { tokenize(it) }
            .filterNot { token -> token.length >= 8 && token.any(Char::isDigit) }
            .toSet()
        val fromLocation = pkg.installLocation
            ?.trim()
            ?.trim('"')
            ?.takeIf { it.isNotBlank() }
            ?.let { tokenize(File(it).name) }
            ?: emptySet()
        return fromName + fromId + fromLocation
    }

    internal fun tokenize(name: String): Set<String> =
        name.replace(Regex("([a-z0-9])([A-Z])"), "$1 $2")
            .lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { token ->
                token.length >= 2 &&
                    token.any(Char::isLetter) &&
                    token !in stopwords &&
                    !(token.all { it in "0123456789abcdef" } && token.any(Char::isDigit))
            }
            .toSet()

    internal fun tokenOverlap(a: Set<String>, b: Set<String>): Boolean {
        if (a.intersect(b).isNotEmpty()) return true
        return a.any { first -> b.any { second -> first.startsWith(second) || second.startsWith(first) } }
    }

    internal fun matchScore(a: Set<String>, b: Set<String>): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val overlap = a.intersect(b).size
        if (overlap == 0) return 0.0
        val jaccard = overlap.toDouble() / a.union(b).size
        val smaller = minOf(a.size, b.size)
        val subset = a.containsAll(b) || b.containsAll(a)
        return if (subset && smaller >= 2) {
            maxOf(jaccard, SUBSET_SCORE)
        } else {
            jaccard
        }
    }

    private fun expandEnv(path: String): String =
        Regex("%([^%]+)%").replace(path) { match ->
            val name = match.groupValues[1]
            System.getenv(name) ?: System.getenv(name.uppercase()) ?: match.value
        }
}
