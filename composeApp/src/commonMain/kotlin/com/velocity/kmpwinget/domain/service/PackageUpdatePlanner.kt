package com.velocity.kmpwinget.domain.service

import com.velocity.kmpwinget.domain.model.Package
import com.velocity.kmpwinget.domain.model.PackageSource

enum class PackageUpdateSource {
    WINGET_SILENT,

    WINGET_INTERACTIVE,

    VENDOR_INTERACTIVE,

    SCOOP
}

data class PackageUpdatePlan(
    val sources: List<PackageUpdateSource>,
    val reason: String
)

object PackageUpdatePlanner {

    fun plan(pkg: Package): PackageUpdatePlan {
        if (isScoopManaged(pkg)) {
            return PackageUpdatePlan(
                sources = listOf(PackageUpdateSource.SCOOP),
                reason = "Managed by Scoop on this machine"
            )
        }

        val hasWingetIdentity = !pkg.isLocal && !pkg.id.startsWith("ARP\\", ignoreCase = true)
        if (hasWingetIdentity || pkg.source == PackageSource.MSSTORE) {
            return PackageUpdatePlan(
                sources = listOf(
                    PackageUpdateSource.WINGET_SILENT,
                    PackageUpdateSource.WINGET_INTERACTIVE
                ),
                reason = "Exact ${pkg.source.displayName} package identity"
            )
        }

        val hasConfidentWinGetMatch = !pkg.matchedWingetId.isNullOrBlank()
        return if (hasConfidentWinGetMatch) {
            PackageUpdatePlan(
                sources = listOf(
                    PackageUpdateSource.WINGET_SILENT,
                    PackageUpdateSource.WINGET_INTERACTIVE,
                    PackageUpdateSource.VENDOR_INTERACTIVE
                ),
                reason = "Local package with a confident WinGet identity match"
            )
        } else {
            PackageUpdatePlan(
                sources = listOf(
                    PackageUpdateSource.VENDOR_INTERACTIVE,
                    PackageUpdateSource.WINGET_INTERACTIVE
                ),
                reason = "Local package without a confident WinGet match; vendor installer first"
            )
        }
    }

    fun isScoopManaged(pkg: Package): Boolean {
        if (pkg.id.startsWith("scoop\\", ignoreCase = true)) return true
        val location = pkg.installLocation?.lowercase().orEmpty()
        return location.contains("\\scoop\\apps\\") || location.contains("/scoop/apps/")
    }
}
