package com.velocity.kmpwinget.domain.usecase

import com.velocity.kmpwinget.domain.model.AppUpdateInfo
import com.velocity.kmpwinget.domain.repository.IAppUpdateRepository

class AppUpdateUseCase(
    private val repository: IAppUpdateRepository
) {
    suspend fun checkForUpdate(currentVersion: String): AppUpdateInfo {
        return repository.checkForUpdate(currentVersion)
    }

    suspend fun downloadInstaller(
        info: AppUpdateInfo,
        onProgress: (Float) -> Unit
    ): String {
        return repository.downloadInstaller(info, onProgress)
    }

    fun launchInstaller(path: String): Boolean {
        return repository.launchInstaller(path)
    }
}
