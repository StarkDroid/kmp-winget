package com.velocity.kmpwinget.domain.model

enum class UninstallSupport {
    REGISTERED,
    STALE_REGISTRATION,
    TOOLBOX_MANAGED,
    NO_UNINSTALLER,
    BROKEN_UNINSTALLER
}

data class UninstallAssessment(
    val support: UninstallSupport,
    val headline: String = "",
    val summary: String = "",
    val forceRemoveRecommended: Boolean = false,
    val canForceRemove: Boolean = false
) {
    val isStaleRegistration: Boolean
        get() = support == UninstallSupport.STALE_REGISTRATION

    val hasUsableUninstaller: Boolean
        get() = support == UninstallSupport.REGISTERED
}
