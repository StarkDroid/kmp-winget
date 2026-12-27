package com.velocity.kmpwinget.domain.model

enum class PackageUpdateSource {
    WINGET_SILENT,
    WINGET_INTERACTIVE,
    WINGET_REPLACE,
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
        get() = when (source) {
            PackageUpdateSource.WINGET_SILENT -> "winget silent"
            PackageUpdateSource.WINGET_INTERACTIVE -> "winget interactive"
            PackageUpdateSource.WINGET_REPLACE -> "winget replace"
            PackageUpdateSource.VENDOR_INTERACTIVE -> "vendor interactive"
            PackageUpdateSource.SCOOP -> "scoop"
        }
}
