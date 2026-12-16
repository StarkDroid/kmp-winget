package com.velocity.kmpwinget.domain.usecase

import com.velocity.kmpwinget.domain.model.CleanupDeleteReport
import com.velocity.kmpwinget.domain.model.CleanupItem
import com.velocity.kmpwinget.domain.model.CleanupScanProgress
import com.velocity.kmpwinget.domain.model.Package
import com.velocity.kmpwinget.domain.repository.ICleanupRepository

class CleanupUseCase(
    private val cleanupRepository: ICleanupRepository
) {
    suspend fun findLeftoverAppData(
        packages: List<Package>,
        driverProviders: List<String>,
        onProgress: (CleanupScanProgress) -> Unit
    ): List<CleanupItem> {
        val activeNames = buildList {
            packages.forEach { pkg ->
                add(pkg.name)
                pkg.publisher?.let(::add)
                add(pkg.id)
                add(pkg.id.substringAfterLast('\\'))
                pkg.matchedWingetId?.let(::add)
            }
            addAll(driverProviders)
        }.filter { it.isNotBlank() }.distinct()

        return cleanupRepository.scanLeftoverAppData(activeNames, onProgress)
    }

    suspend fun findPackageAppData(pkg: Package): List<CleanupItem> {
        return cleanupRepository.findPackageAppData(pkg)
    }

    suspend fun findEmptyFolderChains(
        driveRoot: String,
        onProgress: (CleanupScanProgress) -> Unit
    ): List<CleanupItem> {
        return cleanupRepository.scanEmptyFolderChains(driveRoot, onProgress)
    }

    suspend fun findRegistryIssues(
        onProgress: (CleanupScanProgress) -> Unit
    ): List<CleanupItem> {
        return cleanupRepository.scanRegistryIssues(onProgress)
    }

    suspend fun findDriverLeftovers(
        packages: List<Package>,
        onProgress: (CleanupScanProgress) -> Unit
    ): List<CleanupItem> {
        val activeNames = buildList {
            packages.forEach { pkg ->
                add(pkg.name)
                pkg.publisher?.let(::add)
                add(pkg.id)
                add(pkg.id.substringAfterLast('\\'))
                pkg.matchedWingetId?.let(::add)
            }
        }.filter { it.isNotBlank() }.distinct()

        return cleanupRepository.scanDriverLeftovers(activeNames, onProgress)
    }

    suspend fun deleteItems(
        items: List<CleanupItem>,
        onProgress: (String) -> Unit
    ): CleanupDeleteReport {
        return cleanupRepository.deleteItems(items, onProgress)
    }

    fun revealInExplorer(item: CleanupItem): Boolean {
        return cleanupRepository.revealInExplorer(item)
    }
}
