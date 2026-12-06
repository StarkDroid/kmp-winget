package com.velocity.kmpwinget.domain.model

data class AppUpdateInfo(
    val currentVersion: String,
    val latestVersion: String?,
    val changelogMarkdown: String,
    val downloadUrl: String?,
    val releaseUrl: String?,
    val publishedAt: String?,
    val isUpdateAvailable: Boolean,
    val error: String? = null
)
