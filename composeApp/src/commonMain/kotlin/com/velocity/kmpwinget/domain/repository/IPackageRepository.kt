package com.velocity.kmpwinget.domain.repository

import com.velocity.kmpwinget.domain.model.OperationResult
import com.velocity.kmpwinget.domain.model.Package
import com.velocity.kmpwinget.domain.model.PackageDetails
import com.velocity.kmpwinget.domain.model.PackageLoadProgress
import com.velocity.kmpwinget.domain.model.UninstallOptions
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface IPackageRepository {
    val loadProgress: StateFlow<PackageLoadProgress>
    fun getInstalledPackages(forceRefresh: Boolean = false): Flow<List<Package>>
    fun getUpgradablePackages(forceRefresh: Boolean = false): Flow<List<Package>>
    suspend fun resolveUpdatesForLocalPackages(
        packages: List<Package>,
        forceRefresh: Boolean = false,
        onProgress: ((processed: Int, total: Int) -> Unit)? = null
    ): List<Package>
    fun upgradePackage(pkg: Package): Flow<OperationResult>
    fun uninstallPackage(pkg: Package, options: UninstallOptions = UninstallOptions()): Flow<OperationResult>
    fun uninstallMultiplePackages(
        packages: List<Package>,
        options: UninstallOptions = UninstallOptions()
    ): Flow<OperationResult>
    suspend fun getPackageDetails(pkg: Package): PackageDetails
}
