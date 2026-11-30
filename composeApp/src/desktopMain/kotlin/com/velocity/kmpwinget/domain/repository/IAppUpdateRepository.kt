package com.velocity.kmpwinget.domain.repository

import com.velocity.kmpwinget.domain.model.AppUpdateInfo

interface IAppUpdateRepository {
    suspend fun checkForUpdate(currentVersion: String): AppUpdateInfo
    suspend fun downloadInstaller(
        info: AppUpdateInfo,
        onProgress: (Float) -> Unit
    ): String
    fun launchInstaller(path: String): Boolean
}
