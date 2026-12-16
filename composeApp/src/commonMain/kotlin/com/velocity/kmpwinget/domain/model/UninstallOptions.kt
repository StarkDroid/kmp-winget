package com.velocity.kmpwinget.domain.model

data class UninstallOptions(
    val removeAppData: Boolean = false,
    val forceRemoveOnFailure: Boolean = false
)
