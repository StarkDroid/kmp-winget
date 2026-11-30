package com.velocity.kmpwinget.domain.repository

import com.velocity.kmpwinget.domain.model.CleanupDeleteReport
import com.velocity.kmpwinget.domain.model.CleanupItem
import com.velocity.kmpwinget.domain.model.CleanupScanProgress

interface ICleanupRepository {
    suspend fun scanLeftoverAppData(
        activeAppNames: List<String>,
        onProgress: (CleanupScanProgress) -> Unit
    ): List<CleanupItem>

    suspend fun scanEmptyFolderChains(
        driveRoot: String,
        onProgress: (CleanupScanProgress) -> Unit
    ): List<CleanupItem>

    suspend fun deleteItems(
        items: List<CleanupItem>,
        onProgress: (String) -> Unit
    ): CleanupDeleteReport

    fun revealInExplorer(path: String): Boolean
}
