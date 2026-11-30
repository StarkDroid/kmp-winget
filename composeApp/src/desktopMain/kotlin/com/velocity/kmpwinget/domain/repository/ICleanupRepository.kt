package com.velocity.kmpwinget.domain.repository

import com.velocity.kmpwinget.domain.model.CleanupDeleteReport
import com.velocity.kmpwinget.domain.model.CleanupItem

interface ICleanupRepository {
    suspend fun scanLeftoverAppData(
        activeAppNames: List<String>,
        onProgress: (String) -> Unit
    ): List<CleanupItem>

    suspend fun scanEmptyFolderChains(
        driveRoot: String,
        onProgress: (String) -> Unit
    ): List<CleanupItem>

    suspend fun deleteItems(
        items: List<CleanupItem>,
        onProgress: (String) -> Unit
    ): CleanupDeleteReport

    fun revealInExplorer(path: String): Boolean
}
