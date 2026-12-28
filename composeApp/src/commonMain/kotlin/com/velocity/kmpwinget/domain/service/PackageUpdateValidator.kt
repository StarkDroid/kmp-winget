package com.velocity.kmpwinget.domain.service

import com.velocity.kmpwinget.domain.model.Package

data class UpdateValidation(
    val accepted: Boolean,
    val usesVendorFallback: Boolean = false,
    val reason: String = ""
)

object PackageUpdateValidator {

    private val falsePositivePatterns = listOf(
        Regex("\\bfalse\\s+positive\\b", RegexOption.IGNORE_CASE),
        Regex("\\bnot\\s+(?:a\\s+)?(?:valid\\s+|genuine\\s+|real\\s+)?(?:update|upgrade)\\b", RegexOption.IGNORE_CASE),
        Regex(
            "\\bincorrectly\\s+(?:lists?|reports?|shows?)\\b[^.]*\\b(?:update|upgrade)\\b",
            RegexOption.IGNORE_CASE
        ),
        Regex(
            "\\bshould\\s+not\\s+be\\s+(?:offered|listed|shown)\\s+as\\s+an?\\s+(?:update|upgrade)\\b",
            RegexOption.IGNORE_CASE
        )
    )

    fun isFalsePositiveListing(description: String?): Boolean {
        val text = description?.trim().orEmpty()
        if (text.isEmpty()) return false
        return falsePositivePatterns.any { it.containsMatchIn(text) }
    }

    fun validate(
        pkg: Package,
        catalogName: String?,
        catalogVersion: String?,
        catalogDescription: String?,
        vendorExecutable: String?
    ): UpdateValidation {
        if (!pkg.hasUpdate) {
            return UpdateValidation(false, reason = "No newer version is available")
        }
        if (isFalsePositiveListing(catalogDescription)) {
            return UpdateValidation(
                accepted = false,
                reason = "The WinGet catalog explicitly marks this update listing as a false positive"
            )
        }
        if (!catalogName.isNullOrBlank() &&
            !PackageUpdatePlanner.isConfidentNameMatch(pkg.name, catalogName)
        ) {
            if (!vendorExecutable.isNullOrBlank()) {
                return UpdateValidation(
                    accepted = true,
                    usesVendorFallback = true,
                    reason = "Catalog entry $catalogName resolves to a different product; using the vendor updater"
                )
            }
            return UpdateValidation(
                accepted = false,
                reason = "The WinGet catalog entry resolves to a different product ($catalogName)"
            )
        }
        val catalogVer = catalogVersion?.trim().orEmpty()
        if (catalogVer.isNotEmpty() &&
            !catalogVer.contains("Unknown", ignoreCase = true) &&
            pkg.version.isNotBlank() &&
            !pkg.version.contains("Unknown", ignoreCase = true) &&
            !VersionComparator.isNewer(pkg.version, catalogVer)
        ) {
            return UpdateValidation(
                accepted = false,
                reason = "Catalog version $catalogVer is not newer than installed version ${pkg.version}"
            )
        }
        return UpdateValidation(accepted = true)
    }
}
