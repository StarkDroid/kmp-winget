package com.velocity.kmpwinget.domain.service

import com.velocity.kmpwinget.domain.model.Package
import com.velocity.kmpwinget.domain.model.PackageSource

/**
 * A source that can actually change the installed software on this machine.
 *
 * Ordered by trust: an authoritative identity (exact WinGet/MSStore ID or a
 * Scoop install) beats a heuristic name match, and the vendor's own
 * installer on disk beats guessing from a catalog search.
 */
enum class PackageUpdateSource {
    /** `winget upgrade/install ... --silent` by exact package ID. */
    WINGET_SILENT,

    /** Same as [WINGET_SILENT] without `--silent`, so the user can drive the vendor wizard. */
    WINGET_INTERACTIVE,

    /**
     * The vendor executable registered in Add/Remove Programs (or found in
     * the install folder), run interactively. Its maintenance UI is where
     * repair/update happens for packages Winget cannot upgrade in place
     * (for example the AMD installer stack behind "AMD Software").
     */
    VENDOR_INTERACTIVE,

    /** `scoop update <app>` for packages Scoop actually manages on this machine. */
    SCOOP
}

data class PackageUpdatePlan(
    val sources: List<PackageUpdateSource>,
    val reason: String
)

/**
 * Decides, purely from package metadata, which update sources may be tried
 * and in which order. Every source is verified against the installed state
 * after it runs; this planner only controls ordering and eligibility.
 */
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
