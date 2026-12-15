package com.velocity.kmpwinget.domain.usecase

import com.velocity.kmpwinget.domain.model.OperationResult
import com.velocity.kmpwinget.domain.model.Package
import com.velocity.kmpwinget.domain.repository.IPackageRepository
import kotlinx.coroutines.flow.Flow

class UpgradePackageUseCase(
    private val packageRepository: IPackageRepository
) {
    suspend fun execute(pkg: Package): Flow<OperationResult> {
        return packageRepository.upgradePackage(pkg)
    }
}
