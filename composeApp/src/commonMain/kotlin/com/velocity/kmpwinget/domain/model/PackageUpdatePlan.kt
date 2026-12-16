package com.velocity.kmpwinget.domain.model

enum class PackageUpdateSource {
    WINGET_SILENT,
    WINGET_INTERACTIVE,
    VENDOR_INTERACTIVE,
    SCOOP
}

data class PackageUpdatePlan(
    val source: PackageUpdateSource,
    val targetId: String? = null,
    val wingetVerb: String? = null,
    val executablePath: String? = null,
    val scoopAppName: String? = null,
    val reason: String
) {
    val description: String
        get() = source.name.lowercase().replace('_', ' ')
}
