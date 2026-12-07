package com.velocity.kmpwinget.data.datasource

import com.velocity.kmpwinget.domain.model.Package
import com.velocity.kmpwinget.platform.WindowsIconLoader
import java.io.File

/**
 * Resolves app icon paths for packages that arrive without a usable
 * `DisplayIcon` (most WinGet/MSIX/portable installs).
 *
 * Resolution is purely local and tried in order:
 * 1. A matching Add/Remove Programs entry (its DisplayIcon, an executable in
 *    its install folder, or its uninstaller executable).
 * 2. A matching Start Menu shortcut (the shell renders the target icon for `.lnk` files).
 * 3. A matching directory under `%LOCALAPPDATA%\Microsoft\WinGet\Packages`.
 * 4. A matching Scoop app directory.
 *
 * Matching is token-based on normalized names so differently-worded
 * equivalents ("Git" vs "Git version 2.x (x64)") still line up, while the
 * 0.6 similarity floor keeps unrelated apps from borrowing each other's icons.
 */
object PackageIconResolver {

    private const val MIN_MATCH_SCORE = 0.6
    private const val SUBSET_SCORE = 0.85
    private const val MAX_SHORTCUTS = 2000
    private const val MAX_SCOOP_APPS = 300

    private val stopwords = setOf(
        "x64", "x86", "bit", "version", "ver", "the", "for", "and",
        "inc", "llc", "ltd", "corp", "corporation", "gmbh"
    )

    private data class IconCandidate(
        val tokens: Set<String>,
        val resolve: () -> String?
    )

    fun enrich(packages: List<Package>, arpPackages: List<Package>): List<Package> {
        val needsIcon = packages.filter { !hasUsableIcon(it) }
        if (needsIcon.isEmpty()) return packages

        val arpCandidates = arpPackages
            .filter {
                !it.iconPath.isNullOrBlank() ||
                    !it.installLocation.isNullOrBlank() ||
                    !it.uninstallString.isNullOrBlank() ||
                    !it.quietUninstallString.isNullOrBlank()
            }
            .map { entry -> IconCandidate(tokensOf(entry)) { resolveFromArpEntry(entry) } }

        val shortcuts by lazy { loadShortcutCandidates() }
        val wingetPackageCandidates by lazy { loadWinGetPackageCandidates() }
        val scoopCandidates by lazy { loadScoopCandidates() }

        val resolved = mutableMapOf<String, String>()
        for (pkg in needsIcon) {
            val tokens = tokensOf(pkg)
            if (tokens.isEmpty()) continue
            val path = bestMatch(tokens, arpCandidates)?.invoke()
                ?: bestMatch(tokens, shortcuts)?.invoke()
                ?: bestMatch(tokens, wingetPackageCandidates)?.invoke()
                ?: bestMatch(tokens, scoopCandidates)?.invoke()
            if (!path.isNullOrBlank()) {
                resolved[pkg.id] = path
            }
        }

        if (resolved.isEmpty()) return packages
        return packages.map { pkg ->
            resolved[pkg.id]?.let { pkg.copy(iconPath = it) } ?: pkg
        }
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

        var best: File? = null
        var bestScore = 0
        var bestStemSize = Int.MAX_VALUE
        for (file in candidates.take(256)) {
            val stemTokens = tokenize(file.nameWithoutExtension)
            val overlap = stemTokens.intersect(tokens).size
            if (overlap == 0) continue
            if (overlap > bestScore || (overlap == bestScore && stemTokens.size < bestStemSize)) {
                best = file
                bestScore = overlap
                bestStemSize = stemTokens.size
            }
        }
        if (best != null) return best.absolutePath

        // A lone executable in an install folder is almost always the app itself,
        // even when its file name does not share tokens with the package name
        // (for example gh.exe for GitHub CLI).
        return if (candidates.size == 1) candidates.single().absolutePath else null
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

    private fun bestMatch(tokens: Set<String>, candidates: List<IconCandidate>): (() -> String?)? {
        var best: IconCandidate? = null
        var bestScore = 0.0
        for (candidate in candidates) {
            val score = matchScore(tokens, candidate.tokens)
            if (score > bestScore) {
                bestScore = score
                best = candidate
            }
        }
        return if (bestScore >= MIN_MATCH_SCORE) best?.resolve else null
    }

    internal fun tokensOf(pkg: Package): Set<String> {
        val fromName = tokenize(pkg.name)
        val fromId = pkg.id
            .substringAfterLast('\\')
            .split('.', '_', '-')
            .flatMap { tokenize(it) }
            .toSet()
        return fromName + fromId
    }

    internal fun tokenize(name: String): Set<String> =
        name.lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { token ->
                token.length >= 2 && token.any(Char::isLetter) && token !in stopwords
            }
            .toSet()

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
