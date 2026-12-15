package com.velocity.kmpwinget.domain.repository

import com.velocity.kmpwinget.domain.model.CleanupDeleteReport
import com.velocity.kmpwinget.domain.model.CleanupItem
import com.velocity.kmpwinget.domain.model.CleanupScanProgress
import com.velocity.kmpwinget.domain.model.Package

interface ICleanupRepository {
    suspend fun scanLeftoverAppData(
        activeAppNames: List<String>,
        onProgress: (CleanupScanProgress) -> Unit
    ): List<CleanupItem>

    suspend fun findPackageAppData(pkg: Package): List<CleanupItem>

    suspend fun scanEmptyFolderChains(
        driveRoot: String,
        onProgress: (CleanupScanProgress) -> Unit
    ): List<CleanupItem>

    suspend fun scanRegistryIssues(
        onProgress: (CleanupScanProgress) -> Unit
    ): List<CleanupItem>

    suspend fun scanDriverLeftovers(
        activeAppNames: List<String>,
        onProgress: (CleanupScanProgress) -> Unit
    ): List<CleanupItem>

    suspend fun deleteItems(
        items: List<CleanupItem>,
        onProgress: (String) -> Unit
    ): CleanupDeleteReport

    fun revealInExplorer(item: CleanupItem): Boolean
}
