package com.velocity.kmpwinget.domain.usecase

import com.velocity.kmpwinget.domain.model.OperationResult
import com.velocity.kmpwinget.domain.model.Package
import com.velocity.kmpwinget.domain.model.UninstallOptions
import com.velocity.kmpwinget.domain.repository.IPackageRepository
import kotlinx.coroutines.flow.Flow

class UninstallPackageUseCase(
    private val packageRepository: IPackageRepository
) {
    suspend fun execute(pkg: Package, options: UninstallOptions = UninstallOptions()): Flow<OperationResult> {
        return packageRepository.uninstallPackage(pkg, options)
    }
}
