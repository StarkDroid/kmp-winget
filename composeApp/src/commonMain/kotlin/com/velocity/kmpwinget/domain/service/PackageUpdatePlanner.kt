package com.velocity.kmpwinget.domain.service

import com.velocity.kmpwinget.domain.model.Package
import com.velocity.kmpwinget.domain.model.PackageSource
import com.velocity.kmpwinget.domain.model.PackageUpdatePlan
import com.velocity.kmpwinget.domain.model.PackageUpdateSource

object PackageUpdatePlanner {

    private val stopwords = setOf(
        "x64", "x86", "amd64", "arm64", "aarch64", "win64", "win32",
        "64bit", "32bit", "bit", "version", "ver", "the", "for", "and",
        "inc", "llc", "ltd", "corp", "corporation", "gmbh"
    )
    private val versionSuffixToken = Regex("^[a-z]+\\d+$")
    private val versionFamily = Regex("\\d+\\.\\d+")

    fun plan(
        pkg: Package,
        catalogName: String? = null,
        vendorExecutable: String? = null,
        scoopAppName: String? = null,
        scoopScript: String? = null,
        installedAsMsix: Boolean = false,
        catalogInstallerType: String? = null
    ): PackageUpdatePlan {
        if (isScoopManaged(pkg)) {
            return PackageUpdatePlan(
                source = PackageUpdateSource.SCOOP,
                executablePath = scoopScript,
                scoopAppName = scoopAppName,
                reason = "Managed by Scoop on this machine"
            )
        }

        val identityMismatch = !catalogName.isNullOrBlank() &&
            !isConfidentNameMatch(pkg.name, catalogName)
        if (identityMismatch) {
            if (!vendorExecutable.isNullOrBlank()) {
                return PackageUpdatePlan(
                    source = PackageUpdateSource.VENDOR_INTERACTIVE,
                    executablePath = vendorExecutable,
                    reason = "WinGet identity ${pkg.id} resolves to a different product ($catalogName)"
                )
            }
            return PackageUpdatePlan(
                source = PackageUpdateSource.WINGET_INTERACTIVE,
                targetId = null,
                wingetVerb = "install",
                reason = "WinGet identity ${pkg.id} resolves to a different product ($catalogName); no vendor updater is available"
            )
        }

        val hasWingetIdentity = !pkg.isLocal && !pkg.id.startsWith("ARP\\", ignoreCase = true)
        if (hasWingetIdentity || pkg.source == PackageSource.MSSTORE) {
            if (pkg.source != PackageSource.MSSTORE &&
                installedAsMsix &&
                !catalogInstallerType.isNullOrBlank() &&
                !isMsixInstallerType(catalogInstallerType)
            ) {
                return PackageUpdatePlan(
                    source = PackageUpdateSource.WINGET_REPLACE,
                    targetId = pkg.id,
                    wingetVerb = "install",
                    reason = "Installed copy is MSIX/AppX while the WinGet catalog uses a " +
                        "${catalogInstallerType.trim()} installer"
                )
            }
            return PackageUpdatePlan(
                source = PackageUpdateSource.WINGET_SILENT,
                targetId = pkg.id,
                wingetVerb = "upgrade",
                reason = "Exact ${pkg.source.displayName} package identity"
            )
        }

        val matchedId = pkg.matchedWingetId?.takeIf { it.isNotBlank() }
        if (matchedId != null) {
            return PackageUpdatePlan(
                source = PackageUpdateSource.WINGET_SILENT,
                targetId = matchedId,
                wingetVerb = "install",
                reason = "Local package with a confident WinGet identity match"
            )
        }

        if (!vendorExecutable.isNullOrBlank()) {
            return PackageUpdatePlan(
                source = PackageUpdateSource.VENDOR_INTERACTIVE,
                executablePath = vendorExecutable,
                reason = "Local package with a registered vendor installer"
            )
        }

        return PackageUpdatePlan(
            source = PackageUpdateSource.WINGET_INTERACTIVE,
            targetId = null,
            wingetVerb = "install",
            reason = "Local package without a confident WinGet match or vendor installer"
        )
    }

    fun isScoopManaged(pkg: Package): Boolean {
        if (pkg.id.startsWith("scoop\\", ignoreCase = true)) return true
        val location = pkg.installLocation?.lowercase().orEmpty()
        return location.contains("\\scoop\\apps\\") || location.contains("/scoop/apps/")
    }

    fun isMsixInstallerType(installerType: String?): Boolean {
        val normalized = installerType?.trim()?.lowercase().orEmpty()
        if (normalized.isEmpty()) return false
        return normalized.startsWith("msix") || normalized.startsWith("appx")
    }

    fun isConfidentNameMatch(localName: String, candidateName: String): Boolean {
        val localTokens = nameTokens(localName)
        val candidateTokens = nameTokens(candidateName)
        if (localTokens.isEmpty() || candidateTokens.isEmpty()) return false
        val tokensMatch = localTokens == candidateTokens ||
            localTokens.joinToString("") == candidateTokens.joinToString("")
        if (!tokensMatch) return false

        val localFamily = versionFamily.find(localName)?.value
        val candidateFamily = versionFamily.find(candidateName)?.value
        if (localFamily != null && candidateFamily != null && localFamily != candidateFamily) {
            return false
        }
        return true
    }

    private fun nameTokens(name: String): Set<String> =
        name.lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { token ->
                token.length >= 2 &&
                    token.any(Char::isLetter) &&
                    token !in stopwords &&
                    !versionSuffixToken.matches(token)
            }
            .toSet()
}
