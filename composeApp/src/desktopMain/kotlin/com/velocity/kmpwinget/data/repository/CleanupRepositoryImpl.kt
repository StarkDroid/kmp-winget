package com.velocity.kmpwinget.data.repository

import com.velocity.kmpwinget.data.datasource.WindowsCleanupHelper
import com.velocity.kmpwinget.data.datasource.WindowsCleanupScanner
import com.velocity.kmpwinget.data.datasource.WindowsDriverCleaner
import com.velocity.kmpwinget.data.datasource.WindowsDriverLeftoverScanner
import com.velocity.kmpwinget.data.datasource.WindowsRegistryCleaner
import com.velocity.kmpwinget.domain.model.CleanupDeleteReport
import com.velocity.kmpwinget.domain.model.CleanupFailure
import com.velocity.kmpwinget.domain.model.CleanupItem
import com.velocity.kmpwinget.domain.model.CleanupScanProgress
import com.velocity.kmpwinget.domain.model.Package
import com.velocity.kmpwinget.domain.repository.ICleanupRepository
import com.velocity.kmpwinget.platform.WindowsFileActions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.coroutineContext

class CleanupRepositoryImpl : ICleanupRepository {

    override suspend fun scanLeftoverAppData(
        activeAppNames: List<String>,
        onProgress: (CleanupScanProgress) -> Unit
    ): List<CleanupItem> = withContext(Dispatchers.IO) {
        WindowsCleanupHelper.scanLeftoverAppData(activeAppNames, onProgress)
            ?: WindowsCleanupScanner.scanLeftoverAppData(activeAppNames, onProgress)
    }

    override suspend fun scanRegistryIssues(
        onProgress: (CleanupScanProgress) -> Unit
    ): List<CleanupItem> = withContext(Dispatchers.IO) {
        WindowsRegistryCleaner.scan(onProgress)
    }

    override suspend fun scanDriverLeftovers(
        activeAppNames: List<String>,
        onProgress: (CleanupScanProgress) -> Unit
    ): List<CleanupItem> = withContext(Dispatchers.IO) {
        WindowsDriverLeftoverScanner.scan(activeAppNames, onProgress)
    }

    override suspend fun findPackageAppData(pkg: Package): List<CleanupItem> = withContext(Dispatchers.IO) {
        WindowsCleanupScanner.scanPackageAppData(pkg, onProgress = {})
    }

    override suspend fun scanEmptyFolderChains(
        driveRoot: String,
        onProgress: (CleanupScanProgress) -> Unit
    ): List<CleanupItem> = withContext(Dispatchers.IO) {
        WindowsCleanupHelper.scanEmptyFolderChains(driveRoot, onProgress)
            ?: WindowsCleanupScanner.scanEmptyFolderChains(driveRoot, onProgress)
    }

    override suspend fun deleteItems(
        items: List<CleanupItem>,
        onProgress: (String) -> Unit
    ): CleanupDeleteReport = withContext(Dispatchers.IO) {
        val deleted = mutableListOf<CleanupItem>()
        val failed = mutableListOf<CleanupFailure>()
        var reclaimedBytes = 0L
        var backupLocation: String? = null

        val driverItems = items.filter { it.driverTarget != null }
        val registryItems = items.filter { it.registryTarget != null }
        val fileItems = items.filter { it.registryTarget == null && it.driverTarget == null }

        driverItems.forEachIndexed { index, item ->
            coroutineContext.ensureActive()
            val target = item.driverTarget ?: return@forEachIndexed
            onProgress("Removing ${item.name} (${index + 1}/${driverItems.size})...")
            val outcome = WindowsDriverCleaner.remove(target, onProgress)
            if (outcome.success) {
                deleted += item
                // Several oem packages can share one repository folder; only count the
                // space when the folder itself is actually gone.
                if (item.sizeBytes > 0L && !File(item.path).exists()) {
                    reclaimedBytes += item.sizeBytes
                }
                outcome.backupDir?.let { backupLocation = it.absolutePath }
            } else {
                failed += CleanupFailure(item = item, message = outcome.message)
            }
        }

        if (registryItems.isNotEmpty()) {
            val outcome = WindowsRegistryCleaner.backupAndDelete(registryItems, onProgress)
            deleted += outcome.deleted
            failed += outcome.failed
            outcome.backupDir?.let { backupLocation = it.absolutePath }
        }

        val removedRoots = mutableListOf<String>()
        val separator = File.separator

        // Remove parents before children so a selected folder chain does not
        // produce failures for subfolders that are already inside the bin.
        val ordered = fileItems.sortedBy { it.path.length }

        ordered.forEachIndexed { index, item ->
            coroutineContext.ensureActive()

            if (removedRoots.any { root -> item.path.startsWith("$root$separator", ignoreCase = true) }) {
                deleted += item
                return@forEachIndexed
            }

            onProgress("Moving ${item.name} to the Recycle Bin (${index + 1}/${ordered.size})...")

            val result = WindowsFileActions.moveToTrash(item.path)
            if (result.isSuccess) {
                deleted += item
                reclaimedBytes += item.sizeBytes
                removedRoots += item.path
            } else {
                failed += CleanupFailure(
                    item = item,
                    message = result.exceptionOrNull()?.message ?: "Windows could not move this item."
                )
            }
        }

        CleanupDeleteReport(
            deleted = deleted,
            failed = failed,
            reclaimedBytes = reclaimedBytes,
            backupLocation = backupLocation
        )
    }

    override fun revealInExplorer(item: CleanupItem): Boolean {
        // Driver leftovers live behind an administrator-only Driver Store folder, so
        // reveal them where they are actionable instead of in Explorer.
        if (item.driverTarget != null) {
            return try {
                ProcessBuilder("devmgmt.msc").start()
                true
            } catch (_: Exception) {
                false
            }
        }
        val path = item.path
        if (path.startsWith("HKEY_LOCAL_MACHINE", ignoreCase = true) ||
            path.startsWith("HKEY_CURRENT_USER", ignoreCase = true)
        ) {
            return WindowsRegistryCleaner.openRegistryEditor()
        }
        return WindowsFileActions.revealInExplorer(path)
    }
}
