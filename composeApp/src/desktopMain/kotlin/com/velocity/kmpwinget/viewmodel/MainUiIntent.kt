package com.velocity.kmpwinget.viewmodel

import com.velocity.kmpwinget.domain.model.CleanupItem
import com.velocity.kmpwinget.domain.model.CleanupMode
import com.velocity.kmpwinget.domain.model.CleanupSafety
import com.velocity.kmpwinget.domain.model.DriverClass
import com.velocity.kmpwinget.domain.model.DriverPackage
import com.velocity.kmpwinget.domain.model.NavigationTab
import com.velocity.kmpwinget.domain.model.Package
import com.velocity.kmpwinget.domain.model.PackageSortOption
import com.velocity.kmpwinget.domain.model.SourceFilterOption
import com.velocity.kmpwinget.domain.model.UninstallOptions

sealed interface MainUiIntent {
    data class ChangeTab(val tab: NavigationTab) : MainUiIntent
    data class UpdateSearchQuery(val query: String) : MainUiIntent
    data class ChangeSortOption(val sort: PackageSortOption) : MainUiIntent
    data class ChangeSourceFilter(val filter: SourceFilterOption) : MainUiIntent
    data object ToggleMultiSelectMode : MainUiIntent
    data class TogglePackageSelection(val packageId: String) : MainUiIntent
    data object SelectAllDisplayed : MainUiIntent
    data object ClearSelection : MainUiIntent
    data class Refresh(val force: Boolean = true) : MainUiIntent
    data class RequestUpgrade(val pkg: Package) : MainUiIntent
    data class RequestUninstall(val pkg: Package) : MainUiIntent
    data class ConfirmUninstall(val pkg: Package, val options: UninstallOptions = UninstallOptions()) : MainUiIntent
    data object DismissUninstallConfirm : MainUiIntent
    data object RequestBatchUpgrade : MainUiIntent
    data object RequestBatchUninstall : MainUiIntent
    data class ConfirmBatchUninstall(val options: UninstallOptions = UninstallOptions()) : MainUiIntent
    data object DismissBatchUninstallConfirm : MainUiIntent
    data object ClearOperationResult : MainUiIntent
    data object LaunchDiskCleanup : MainUiIntent
    data object OptimizeSystem : MainUiIntent
    data class EnqueueBackgroundUpdates(val packages: List<Package>) : MainUiIntent
    data object ToggleQueueExpanded : MainUiIntent
    data object DismissQueue : MainUiIntent
    data class RequestDriverUpdate(val driver: DriverPackage) : MainUiIntent
    data class RequestDriverDelete(val driver: DriverPackage) : MainUiIntent
    data class ConfirmDriverDelete(val driver: DriverPackage) : MainUiIntent
    data object DismissDriverDeleteConfirm : MainUiIntent
    data object RescanPnpDevices : MainUiIntent
    data class FilterDriversByClass(val driverClass: DriverClass?) : MainUiIntent
    data class InspectPackage(val pkg: Package) : MainUiIntent
    data object DismissPackageDetails : MainUiIntent

    data object OpenAppUpdateDialog : MainUiIntent
    data object DismissAppUpdateDialog : MainUiIntent
    data object CheckAppUpdate : MainUiIntent
    data object DownloadAppUpdate : MainUiIntent
    data object ClearAppUpdateError : MainUiIntent

    data class ChangeCleanupMode(val mode: CleanupMode) : MainUiIntent
    data class SelectCleanupDrive(val root: String) : MainUiIntent
    data object ScanCleanup : MainUiIntent
    data object CancelCleanupScan : MainUiIntent
    data class UpdateCleanupFilter(val query: String) : MainUiIntent
    data class FilterCleanupBySafety(val safety: CleanupSafety?) : MainUiIntent
    data class ToggleCleanupItem(val itemId: String) : MainUiIntent
    data object SelectAllCleanupItems : MainUiIntent
    data object SelectSafeCleanupItems : MainUiIntent
    data object ClearCleanupSelection : MainUiIntent
    data class RevealCleanupItem(val item: CleanupItem) : MainUiIntent
    data object RequestCleanupDelete : MainUiIntent
    data object ConfirmCleanupDelete : MainUiIntent
    data object DismissCleanupDelete : MainUiIntent
    data object ClearCleanupResult : MainUiIntent
}
