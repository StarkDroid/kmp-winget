package com.velocity.kmpwinget.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.velocity.kmpwinget.core.BuildConfig
import com.velocity.kmpwinget.core.Formatting
import com.velocity.kmpwinget.data.datasource.NativeUninstaller
import com.velocity.kmpwinget.domain.model.BackgroundQueueState
import com.velocity.kmpwinget.domain.model.CleanupItem
import com.velocity.kmpwinget.domain.model.CleanupMode
import com.velocity.kmpwinget.domain.model.CleanupSafety
import com.velocity.kmpwinget.domain.model.CleanupScanProgress
import com.velocity.kmpwinget.domain.model.DriverClass
import com.velocity.kmpwinget.domain.model.DriverPackage
import com.velocity.kmpwinget.domain.model.NavigationTab
import com.velocity.kmpwinget.domain.model.OperationResult
import com.velocity.kmpwinget.domain.model.Package
import com.velocity.kmpwinget.domain.service.PackageDeduplicator
import com.velocity.kmpwinget.domain.model.PackageSortOption
import com.velocity.kmpwinget.domain.model.PackageSource
import com.velocity.kmpwinget.domain.model.SourceFilterOption
import com.velocity.kmpwinget.domain.model.TaskStatus
import com.velocity.kmpwinget.domain.model.UninstallOptions
import com.velocity.kmpwinget.domain.model.UpdateTask
import com.velocity.kmpwinget.domain.usecase.BatchOperationUseCase
import com.velocity.kmpwinget.domain.usecase.AppUpdateUseCase
import com.velocity.kmpwinget.domain.usecase.CleanupUseCase
import com.velocity.kmpwinget.domain.usecase.GetDriversUseCase
import com.velocity.kmpwinget.domain.usecase.GetPackageDetailsUseCase
import com.velocity.kmpwinget.domain.usecase.GetPackagesUseCase
import com.velocity.kmpwinget.domain.usecase.SystemToolsUseCase
import com.velocity.kmpwinget.domain.usecase.UninstallPackageUseCase
import com.velocity.kmpwinget.domain.usecase.UpdateDriverUseCase
import com.velocity.kmpwinget.domain.usecase.UpgradePackageUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainViewModel(
    private val getPackagesUseCase: GetPackagesUseCase,
    private val upgradePackageUseCase: UpgradePackageUseCase,
    private val uninstallPackageUseCase: UninstallPackageUseCase,
    private val batchOperationUseCase: BatchOperationUseCase,
    private val systemToolsUseCase: SystemToolsUseCase,
    private val getDriversUseCase: GetDriversUseCase,
    private val updateDriverUseCase: UpdateDriverUseCase,
    private val getPackageDetailsUseCase: GetPackageDetailsUseCase,
    private val cleanupUseCase: CleanupUseCase,
    private val appUpdateUseCase: AppUpdateUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var packagesJob: Job? = null
    private var upgradesJob: Job? = null
    private var driversJob: Job? = null
    private var queueWorkerJob: Job? = null
    private var telemetryJob: Job? = null
    private var detailsJob: Job? = null
    private val cleanupJobs = mutableMapOf<CleanupMode, Job>()
    private var uninstallDataJob: Job? = null

    private val knownUpgradeMap = mutableMapOf<String, String>()

    init {
        refreshSystemStats()
        loadData(forceRefresh = false)
    }

    fun onIntent(intent: MainUiIntent) {
        when (intent) {
            is MainUiIntent.ChangeTab -> {
                val previousTab = _uiState.value.activeTab
                _uiState.update { it.copy(activeTab = intent.tab) }
                updateDisplayedPackages()
                updateDisplayedDrivers()

                if (previousTab == NavigationTab.CLEANUP && intent.tab != NavigationTab.CLEANUP) {
                    cancelCleanupScan(announce = false)
                }
                if (intent.tab == NavigationTab.SYSTEM_TOOLS) {
                    startTelemetryPolling()
                } else {
                    telemetryJob?.cancel()
                }
                if (intent.tab == NavigationTab.CLEANUP) {
                    ensureCleanupDrive()
                }
            }
            is MainUiIntent.UpdateSearchQuery -> {
                _uiState.update { it.copy(searchQuery = intent.query) }
                updateDisplayedPackages()
                updateDisplayedDrivers()
            }
            is MainUiIntent.ChangeSortOption -> {
                _uiState.update { it.copy(sortOption = intent.sort) }
                updateDisplayedPackages()
            }
            is MainUiIntent.ChangeSourceFilter -> {
                _uiState.update { it.copy(sourceFilter = intent.filter) }
                updateDisplayedPackages()
            }
            is MainUiIntent.ToggleMultiSelectMode -> {
                _uiState.update {
                    val newMode = !it.isMultiSelectMode
                    it.copy(
                        isMultiSelectMode = newMode,
                        selectedPackageIds = if (newMode) it.selectedPackageIds else emptySet()
                    )
                }
            }
            is MainUiIntent.TogglePackageSelection -> {
                _uiState.update { state ->
                    val set = state.selectedPackageIds.toMutableSet()
                    if (set.contains(intent.packageId)) {
                        set.remove(intent.packageId)
                    } else {
                        set.add(intent.packageId)
                    }
                    state.copy(selectedPackageIds = set)
                }
            }
            is MainUiIntent.SelectAllDisplayed -> {
                _uiState.update { state ->
                    val allIds = state.displayedPackages.map { it.id }.toSet()
                    val newSelection = if (state.isAllSelected) emptySet() else allIds
                    state.copy(selectedPackageIds = newSelection)
                }
            }
            is MainUiIntent.ClearSelection -> {
                _uiState.update { it.copy(selectedPackageIds = emptySet()) }
            }
            is MainUiIntent.Refresh -> {
                loadData(forceRefresh = intent.force)
            }
            is MainUiIntent.RequestUpgrade -> {
                val fresh = _uiState.value.allPackages.firstOrNull { it.id == intent.pkg.id } ?: intent.pkg
                upgradeSingle(fresh)
            }
            is MainUiIntent.RequestUninstall -> {
                uninstallDataJob?.cancel()
                _uiState.update {
                    it.copy(
                        packageToConfirmUninstall = intent.pkg,
                        uninstallAssessment = null,
                        uninstallAppDataPreview = emptyList(),
                        isScanningUninstallAppData = true,
                        uninstallAppDataScanError = null
                    )
                }
                uninstallDataJob = viewModelScope.launch {
                    try {
                        val resolved = NativeUninstaller.resolve(intent.pkg)
                        _uiState.update { state ->
                            if (state.packageToConfirmUninstall?.id == intent.pkg.id) {
                                state.copy(uninstallAssessment = resolved.assessment)
                            } else {
                                state
                            }
                        }
                        val items = cleanupUseCase.findPackageAppData(intent.pkg)
                        _uiState.update { state ->
                            if (state.packageToConfirmUninstall?.id == intent.pkg.id) {
                                state.copy(
                                    uninstallAppDataPreview = items,
                                    isScanningUninstallAppData = false
                                )
                            } else {
                                state
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        _uiState.update { state ->
                            if (state.packageToConfirmUninstall?.id == intent.pkg.id) {
                                state.copy(
                                    isScanningUninstallAppData = false,
                                    uninstallAppDataScanError = e.message ?: "Could not scan app data."
                                )
                            } else {
                                state
                            }
                        }
                    }
                }
            }
            is MainUiIntent.ConfirmUninstall -> {
                uninstallDataJob?.cancel()
                _uiState.update {
                    it.copy(
                        packageToConfirmUninstall = null,
                        uninstallAssessment = null,
                        uninstallAppDataPreview = emptyList(),
                        isScanningUninstallAppData = false,
                        uninstallAppDataScanError = null
                    )
                }
                uninstallSingle(intent.pkg, intent.options)
            }
            is MainUiIntent.DismissUninstallConfirm -> {
                uninstallDataJob?.cancel()
                _uiState.update {
                    it.copy(
                        packageToConfirmUninstall = null,
                        uninstallAssessment = null,
                        uninstallAppDataPreview = emptyList(),
                        isScanningUninstallAppData = false,
                        uninstallAppDataScanError = null
                    )
                }
            }
            is MainUiIntent.RequestBatchUpgrade -> {
                val selectedIds = _uiState.value.selectedPackageIds
                val packagesToUpgrade = _uiState.value.allPackages.filter {
                    selectedIds.contains(it.id) && it.hasUpdate
                }
                if (packagesToUpgrade.isNotEmpty()) {
                    _uiState.update { it.copy(selectedPackageIds = emptySet(), isMultiSelectMode = false) }
                    enqueueBackgroundUpdates(packagesToUpgrade)
                }
            }
            is MainUiIntent.RequestBatchUninstall -> {
                _uiState.update { it.copy(batchUninstallConfirm = true) }
            }
            is MainUiIntent.ConfirmBatchUninstall -> {
                _uiState.update { it.copy(batchUninstallConfirm = false) }
                uninstallBatch(intent.options)
            }
            is MainUiIntent.DismissBatchUninstallConfirm -> {
                _uiState.update { it.copy(batchUninstallConfirm = false) }
            }
            is MainUiIntent.ClearOperationResult -> {
                _uiState.update { it.copy(operationResult = OperationResult.Idle) }
            }
            is MainUiIntent.LaunchDiskCleanup -> {
                viewModelScope.launch {
                    systemToolsUseCase.openDiskCleanup()
                }
            }
            is MainUiIntent.OptimizeSystem -> {
                viewModelScope.launch {
                    _uiState.update {
                        it.copy(
                            operationResult = OperationResult.Loading(
                                title = "Optimizing System",
                                message = "Refreshing winget sources and package caches..."
                            )
                        )
                    }
                    val result = systemToolsUseCase.optimizeSystem()
                    _uiState.update { it.copy(operationResult = result) }
                    loadData(forceRefresh = true)
                }
            }
            is MainUiIntent.EnqueueBackgroundUpdates -> {
                enqueueBackgroundUpdates(intent.packages)
            }
            is MainUiIntent.ToggleQueueExpanded -> {
                _uiState.update {
                    it.copy(
                        backgroundQueue = it.backgroundQueue.copy(isExpanded = !it.backgroundQueue.isExpanded)
                    )
                }
            }
            is MainUiIntent.DismissQueue -> {
                _uiState.update {
                    it.copy(backgroundQueue = BackgroundQueueState())
                }
            }
            is MainUiIntent.FilterDriversByClass -> {
                _uiState.update { it.copy(driverClassFilter = intent.driverClass) }
                updateDisplayedDrivers()
            }
            is MainUiIntent.RequestDriverUpdate -> {
                viewModelScope.launch {
                    try {
                        updateDriverUseCase.execute(intent.driver).collect { result ->
                            _uiState.update { it.copy(operationResult = result) }
                            if (result is OperationResult.Success) {
                                loadData(forceRefresh = true)
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        _uiState.update {
                            it.copy(
                                operationResult = OperationResult.Error(
                                    "Driver update failed: ${e.message ?: "Unknown error"}"
                                )
                            )
                        }
                    }
                }
            }
            is MainUiIntent.RequestDriverDelete -> {
                _uiState.update { it.copy(driverToConfirmDelete = intent.driver) }
            }
            is MainUiIntent.ConfirmDriverDelete -> {
                _uiState.update { it.copy(driverToConfirmDelete = null) }
                deleteSingleDriver(intent.driver)
            }
            is MainUiIntent.DismissDriverDeleteConfirm -> {
                _uiState.update { it.copy(driverToConfirmDelete = null) }
            }
            is MainUiIntent.RescanPnpDevices -> {
                viewModelScope.launch {
                    _uiState.update {
                        it.copy(
                            isScanningDrivers = true,
                            operationResult = OperationResult.Loading(
                                title = "Scanning Plug & Play Devices",
                                message = "Scanning for hardware changes and new device drivers..."
                            )
                        )
                    }
                    val result = updateDriverUseCase.scanPnpDevices()
                    _uiState.update {
                        it.copy(
                            isScanningDrivers = false,
                            operationResult = result
                        )
                    }
                    loadData(forceRefresh = true)
                }
            }
            is MainUiIntent.InspectPackage -> {
                inspectPackage(intent.pkg)
            }
            is MainUiIntent.DismissPackageDetails -> {
                detailsJob?.cancel()
                _uiState.update {
                    it.copy(
                        inspectingPackage = null,
                        packageDetails = null,
                        isLoadingDetails = false
                    )
                }
            }
            is MainUiIntent.OpenAppUpdateDialog -> {
                _uiState.update { it.copy(showAppUpdateDialog = true) }
                checkAppUpdate()
            }
            is MainUiIntent.DismissAppUpdateDialog -> {
                if (!_uiState.value.isDownloadingAppUpdate) {
                    _uiState.update {
                        it.copy(
                            showAppUpdateDialog = false,
                            appUpdateError = null,
                            appUpdateProgress = null
                        )
                    }
                }
            }
            is MainUiIntent.CheckAppUpdate -> checkAppUpdate()
            is MainUiIntent.DownloadAppUpdate -> downloadAppUpdate()
            is MainUiIntent.ClearAppUpdateError -> {
                _uiState.update { it.copy(appUpdateError = null) }
            }
            is MainUiIntent.ChangeCleanupMode -> {
                _uiState.update { state ->
                    state.copy(
                        cleanup = state.cleanup.copy(
                            mode = intent.mode,
                            selectedIds = emptySet(),
                            safetyFilter = null,
                            resultMessage = null,
                            resultIsError = false
                        )
                    )
                }
            }
            is MainUiIntent.SelectCleanupDrive -> {
                cancelCleanupScan(CleanupMode.EMPTY_FOLDERS, announce = false)
                _uiState.update { state ->
                    val previousEmptyIds = state.cleanup.emptyFolderItems.map { it.id }.toSet()
                    state.copy(
                        cleanup = state.cleanup.copy(
                            selectedDriveRoot = intent.root,
                            emptyFolderItems = emptyList(),
                            selectedIds = state.cleanup.selectedIds - previousEmptyIds,
                            safetyFilter = null,
                            modeScans = state.cleanup.modeScans - CleanupMode.EMPTY_FOLDERS,
                            resultMessage = null,
                            resultIsError = false
                        )
                    )
                }
            }
            is MainUiIntent.ScanCleanup -> scanCleanup()
            is MainUiIntent.CancelCleanupScan -> cancelCleanupScan(announce = true)
            is MainUiIntent.UpdateCleanupFilter -> {
                _uiState.update { state ->
                    state.copy(cleanup = state.cleanup.copy(filterQuery = intent.query))
                }
            }
            is MainUiIntent.FilterCleanupBySafety -> {
                _uiState.update { state ->
                    val next = if (state.cleanup.safetyFilter == intent.safety) null else intent.safety
                    state.copy(cleanup = state.cleanup.copy(safetyFilter = next))
                }
            }
            is MainUiIntent.ToggleCleanupItem -> {
                _uiState.update { state ->
                    val selected = state.cleanup.selectedIds.toMutableSet()
                    if (!selected.add(intent.itemId)) {
                        selected.remove(intent.itemId)
                    }
                    state.copy(cleanup = state.cleanup.copy(selectedIds = selected))
                }
            }
            is MainUiIntent.SelectAllCleanupItems -> {
                _uiState.update { state ->
                    val visibleIds = state.cleanup.visibleItems.map { it.id }.toSet()
                    state.copy(
                        cleanup = state.cleanup.copy(
                            selectedIds = state.cleanup.selectedIds + visibleIds
                        )
                    )
                }
            }
            is MainUiIntent.SelectSafeCleanupItems -> {
                _uiState.update { state ->
                    val safeIds = state.cleanup.visibleItems
                        .filter { it.safety == CleanupSafety.SAFE }
                        .map { it.id }
                        .toSet()
                    state.copy(
                        cleanup = state.cleanup.copy(
                            selectedIds = state.cleanup.selectedIds + safeIds
                        )
                    )
                }
            }
            is MainUiIntent.ClearCleanupSelection -> {
                _uiState.update { state ->
                    state.copy(cleanup = state.cleanup.copy(selectedIds = emptySet()))
                }
            }
            is MainUiIntent.RevealCleanupItem -> {
                revealCleanupItem(intent.item)
            }
            is MainUiIntent.RequestCleanupDelete -> {
                _uiState.update { state ->
                    if (state.cleanup.selectedCount == 0) state
                    else state.copy(cleanup = state.cleanup.copy(showDeleteConfirm = true))
                }
            }
            is MainUiIntent.ConfirmCleanupDelete -> {
                _uiState.update { state ->
                    state.copy(cleanup = state.cleanup.copy(showDeleteConfirm = false))
                }
                deleteCleanupItems()
            }
            is MainUiIntent.DismissCleanupDelete -> {
                _uiState.update { state ->
                    state.copy(cleanup = state.cleanup.copy(showDeleteConfirm = false))
                }
            }
            is MainUiIntent.ClearCleanupResult -> {
                _uiState.update { state ->
                    state.copy(
                        cleanup = state.cleanup.copy(
                            resultMessage = null,
                            resultIsError = false
                        )
                    )
                }
            }
        }
    }

    private fun startTelemetryPolling() {
        telemetryJob?.cancel()
        telemetryJob = viewModelScope.launch {
            while (true) {
                refreshSystemStats()
                delay(2000)
            }
        }
    }

    private fun ensureCleanupDrive() {
        _uiState.update { state ->
            if (!state.cleanup.selectedDriveRoot.isNullOrBlank()) return@update state
            val drive = state.systemStats.drives.firstOrNull()?.root
                ?: File.listRoots().firstOrNull()?.absolutePath
                ?: "C:\\"
            state.copy(cleanup = state.cleanup.copy(selectedDriveRoot = drive))
        }
    }

    private fun cancelCleanupScan(announce: Boolean) {
        cancelCleanupScan(_uiState.value.cleanup.mode, announce)
    }

    private fun cancelCleanupScan(mode: CleanupMode, announce: Boolean) {
        val job = cleanupJobs[mode]
        val wasScanning = job?.isActive == true
        job?.cancel()
        cleanupJobs.remove(mode)
        if (!wasScanning) return

        _uiState.update { state ->
            val scan = state.cleanup.modeScan(mode)
            state.copy(
                cleanup = state.cleanup.copy(
                    modeScans = state.cleanup.modeScans + (
                        mode to scan.copy(
                            isScanning = false,
                            percent = null,
                            status = if (announce) "Scan cancelled." else "Scan stopped."
                        )
                        ),
                    resultMessage = if (announce && state.cleanup.mode == mode) {
                        "Cleanup scan cancelled."
                    } else {
                        state.cleanup.resultMessage
                    },
                    resultIsError = if (announce && state.cleanup.mode == mode) false else state.cleanup.resultIsError
                )
            )
        }
    }

    private fun scanCleanup() {
        val current = _uiState.value.cleanup
        if (current.isDeleting) return

        val mode = current.mode
        if (cleanupJobs[mode]?.isActive == true) return

        ensureCleanupDrive()
        val drive = _uiState.value.cleanup.selectedDriveRoot ?: "C:\\"

        if ((mode == CleanupMode.LEFTOVER_APPDATA || mode == CleanupMode.LEFTOVER_DRIVERS) &&
            _uiState.value.allPackages.isEmpty()
        ) {
            _uiState.update { state ->
                state.copy(
                    cleanup = state.cleanup.copy(
                        resultMessage = "Installed applications are still loading. Wait a moment, then scan again.",
                        resultIsError = false
                    )
                )
            }
            return
        }

        _uiState.update { state ->
            val scan = state.cleanup.modeScan(mode)
            state.copy(
                cleanup = state.cleanup.copy(
                    modeScans = state.cleanup.modeScans + (
                        mode to scan.copy(
                            isScanning = true,
                            percent = 0,
                            status = cleanupScanStartStatus(mode, drive)
                        )
                        ),
                    selectedIds = emptySet(),
                    resultMessage = null,
                    resultIsError = false
                )
            )
        }

        cleanupJobs[mode] = viewModelScope.launch {
            try {
                val items = when (mode) {
                    CleanupMode.LEFTOVER_APPDATA -> cleanupUseCase.findLeftoverAppData(
                        packages = _uiState.value.allPackages,
                        driverProviders = _uiState.value.drivers.mapNotNull { driver ->
                            driver.providerName.takeIf { it.isNotBlank() }
                        },
                        onProgress = { progress -> updateCleanupStatus(mode, progress) }
                    )
                    CleanupMode.EMPTY_FOLDERS -> cleanupUseCase.findEmptyFolderChains(
                        driveRoot = drive,
                        onProgress = { progress -> updateCleanupStatus(mode, progress) }
                    )
                    CleanupMode.REGISTRY_CLEANING -> cleanupUseCase.findRegistryIssues(
                        onProgress = { progress -> updateCleanupStatus(mode, progress) }
                    )
                    CleanupMode.LEFTOVER_DRIVERS -> cleanupUseCase.findDriverLeftovers(
                        packages = _uiState.value.allPackages,
                        onProgress = { progress -> updateCleanupStatus(mode, progress) }
                    )
                }

                _uiState.update { state ->
                    val safeCount = items.count { it.safety == CleanupSafety.SAFE }
                    val summary = if (items.isEmpty()) {
                        "No cleanup candidates found."
                    } else {
                        "Found ${items.size} cleanup candidate${if (items.size == 1) "" else "s"}; " +
                            "$safeCount marked safe to remove."
                    }
                    state.copy(
                        cleanup = state.cleanup
                            .withItems(mode, items)
                            .copy(
                                modeScans = state.cleanup.modeScans + (
                                    mode to CleanupModeScan(
                                        isScanning = false,
                                        status = summary,
                                        percent = 100,
                                        hasScanned = true
                                    )
                                    )
                            )
                    )
                }
            } catch (e: CancellationException) {
                _uiState.update { state ->
                    val scan = state.cleanup.modeScan(mode)
                    state.copy(
                        cleanup = state.cleanup.copy(
                            modeScans = state.cleanup.modeScans + (
                                mode to scan.copy(isScanning = false, percent = null)
                                )
                        )
                    )
                }
                throw e
            } catch (e: Exception) {
                _uiState.update { state ->
                    val scan = state.cleanup.modeScan(mode)
                    val isActiveMode = state.cleanup.mode == mode
                    state.copy(
                        cleanup = state.cleanup.copy(
                            modeScans = state.cleanup.modeScans + (
                                mode to scan.copy(isScanning = false, percent = null)
                                ),
                            resultMessage = if (isActiveMode) {
                                "Cleanup scan failed: ${e.message ?: "Unknown error"}"
                            } else {
                                state.cleanup.resultMessage
                            },
                            resultIsError = if (isActiveMode) true else state.cleanup.resultIsError
                        )
                    )
                }
            }
        }
    }

    private fun cleanupScanStartStatus(mode: CleanupMode, drive: String): String = when (mode) {
        CleanupMode.LEFTOVER_APPDATA -> "Looking for leftover app data..."
        CleanupMode.EMPTY_FOLDERS -> "Searching $drive for empty folder chains..."
        CleanupMode.REGISTRY_CLEANING -> "Scanning registry references..."
        CleanupMode.LEFTOVER_DRIVERS -> "Scanning driver packages and services..."
    }

    private fun updateCleanupStatus(mode: CleanupMode, progress: CleanupScanProgress) {
        _uiState.update { state ->
            val scan = state.cleanup.modeScan(mode)
            if (!scan.isScanning) return@update state

            state.copy(
                cleanup = state.cleanup.copy(
                    modeScans = state.cleanup.modeScans + (
                        mode to scan.copy(status = progress.status, percent = progress.percent)
                        )
                )
            )
        }
    }

    private fun deleteCleanupItems() {
        val selected = _uiState.value.cleanup.selectedItems
        if (selected.isEmpty()) return

        _uiState.update { state ->
            state.copy(
                cleanup = state.cleanup.copy(
                    isDeleting = true,
                    resultMessage = null,
                    resultIsError = false
                )
            )
        }

        viewModelScope.launch {
            try {
                val report = cleanupUseCase.deleteItems(selected) { status ->
                    _uiState.update { state ->
                        if (state.cleanup.isDeleting) {
                            state.copy(cleanup = state.cleanup.copy(deleteStatus = status))
                        } else {
                            state
                        }
                    }
                }

                _uiState.update { state ->
                    val deletedIds = report.deleted.map { it.id }.toSet()
                    val message = buildString {
                        when (state.cleanup.mode) {
                            CleanupMode.REGISTRY_CLEANING -> {
                                append("Removed ${report.deleted.size} of ${selected.size} registry item(s)")
                                if (report.backupLocation != null) {
                                    append(". A backup was saved to ${report.backupLocation} — double-click a .reg file there to restore")
                                }
                            }
                            CleanupMode.LEFTOVER_DRIVERS -> {
                                append("Removed ${report.deleted.size} of ${selected.size} leftover driver item(s)")
                                if (report.reclaimedBytes > 0L) {
                                    append(" and reclaimed ${Formatting.bytes(report.reclaimedBytes)}")
                                }
                                if (report.backupLocation != null) {
                                    append(". Driver service backups were saved to ${report.backupLocation}")
                                }
                            }
                            else -> {
                                append("Moved ${report.deleted.size} of ${selected.size} item(s) to the Recycle Bin")
                                if (report.reclaimedBytes > 0L) {
                                    append(" and reclaimed ${Formatting.bytes(report.reclaimedBytes)}")
                                }
                            }
                        }
                        if (report.failed.isNotEmpty()) {
                            append(". ${report.failed.size} item(s) could not be removed.")
                        } else {
                            append(".")
                        }
                    }

                    state.copy(
                        cleanup = state.cleanup.copy(
                            leftoverItems = state.cleanup.leftoverItems.filterNot { it.id in deletedIds },
                            emptyFolderItems = state.cleanup.emptyFolderItems.filterNot { it.id in deletedIds },
                            registryItems = state.cleanup.registryItems.filterNot { it.id in deletedIds },
                            driverItems = state.cleanup.driverItems.filterNot { it.id in deletedIds },
                            selectedIds = state.cleanup.selectedIds - deletedIds,
                            isDeleting = false,
                            deleteStatus = "",
                            resultMessage = message,
                            resultIsError = report.failed.isNotEmpty()
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { state ->
                    state.copy(
                        cleanup = state.cleanup.copy(
                            isDeleting = false,
                            resultMessage = "Cleanup failed: ${e.message ?: "Unknown error"}",
                            resultIsError = true
                        )
                    )
                }
            }
        }
    }

    private fun revealCleanupItem(item: CleanupItem) {
        viewModelScope.launch {
            val opened = withContext(Dispatchers.IO) {
                cleanupUseCase.revealInExplorer(item)
            }
            if (!opened) {
                _uiState.update { state ->
                    state.copy(
                        cleanup = state.cleanup.copy(
                            resultMessage = "Could not open ${item.path}.",
                            resultIsError = true
                        )
                    )
                }
            }
        }
    }

    private fun checkAppUpdate() {
        val state = _uiState.value
        if (state.isCheckingAppUpdate || state.isDownloadingAppUpdate) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isCheckingAppUpdate = true,
                    appUpdateError = null
                )
            }
            val info = appUpdateUseCase.checkForUpdate(BuildConfig.APP_VERSION)
            _uiState.update {
                it.copy(
                    isCheckingAppUpdate = false,
                    appUpdateInfo = info,
                    appUpdateError = info.error
                )
            }
        }
    }

    private fun downloadAppUpdate() {
        val state = _uiState.value
        val info = state.appUpdateInfo ?: return
        if (!info.isUpdateAvailable || info.downloadUrl.isNullOrBlank() || state.isDownloadingAppUpdate) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDownloadingAppUpdate = true,
                    appUpdateProgress = 0f,
                    appUpdateError = null
                )
            }
            try {
                val path = appUpdateUseCase.downloadInstaller(info) { progress ->
                    _uiState.update { current ->
                        current.copy(appUpdateProgress = progress)
                    }
                }
                if (appUpdateUseCase.launchInstaller(path)) {
                    _uiState.update {
                        it.copy(
                            isDownloadingAppUpdate = false,
                            appUpdateInstallerLaunched = true
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isDownloadingAppUpdate = false,
                            appUpdateError = "The downloaded installer could not be started."
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isDownloadingAppUpdate = false,
                        appUpdateError = "Update download failed: ${e.message ?: "unknown error"}"
                    )
                }
            }
        }
    }

    private fun loadData(forceRefresh: Boolean) {
        if (forceRefresh) {
            knownUpgradeMap.clear()
        }

        _uiState.update {
            it.copy(
                isRefreshing = true,
                isCheckingUpdates = true,
                packageLoadProgress = 0f,
                packageLoadStage = "Preparing package scan",
                updateScanProgress = 0f,
                updateScanStage = "Preparing update check",
                driverLoadProgress = 0f,
                driverLoadStage = "Preparing driver scan"
            )
        }

        packagesJob?.cancel()
        packagesJob = viewModelScope.launch {
            val progressJob = launch {
                getPackagesUseCase.loadProgress.collect { progress ->
                    _uiState.update { state ->
                        val updatePhaseActive = state.isCheckingUpdates && state.updateScanProgress < 0.4f
                        state.copy(
                            packageLoadProgress = progress.fraction,
                            packageLoadStage = progress.stage,
                            updateScanProgress = if (updatePhaseActive) {
                                (progress.fraction * 0.4f).coerceIn(0f, 0.4f)
                            } else {
                                state.updateScanProgress
                            },
                            updateScanStage = if (updatePhaseActive) {
                                progress.stage
                            } else {
                                state.updateScanStage
                            }
                        )
                    }
                }
            }
            try {
                getPackagesUseCase.execute(
                    showUpgradesOnly = false,
                    forceRefresh = forceRefresh
                ).collect { packages ->
                    val annotated = packages.map { pkg ->
                        val updateVer = knownUpgradeMap[pkg.id]
                        if (!updateVer.isNullOrBlank() && pkg.availableVersion != updateVer) {
                            pkg.copy(availableVersion = updateVer)
                        } else {
                            pkg
                        }
                    }
                    val deduplicated = PackageDeduplicator.deduplicate(annotated)
                    _uiState.update { state ->
                        state.copy(allPackages = deduplicated)
                    }
                    updateDisplayedPackages()
                    refreshSystemStats()
                }
                _uiState.update {
                    it.copy(
                        isRefreshing = false,
                        packageLoadProgress = 1f,
                        packageLoadStage = "Packages ready"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isRefreshing = false,
                        packageLoadProgress = 1f,
                        packageLoadStage = "Package scan failed",
                        operationResult = OperationResult.Error("Failed to load packages: ${e.message}")
                    )
                }
            } finally {
                progressJob.cancel()
            }
        }

        upgradesJob?.cancel()
        upgradesJob = viewModelScope.launch {
            try {
                packagesJob?.join()
                _uiState.update {
                    it.copy(
                        updateScanProgress = 0.4f,
                        updateScanStage = "Building the WinGet update list"
                    )
                }

                val baselineUpdates = _uiState.value.allPackages.filter { it.hasUpdate }
                baselineUpdates.forEach { upg ->
                    if (!upg.availableVersion.isNullOrBlank()) {
                        knownUpgradeMap[upg.id] = upg.availableVersion
                    }
                }

                publishUpdateState(baselineUpdates, emptyList(), checking = true)
                refreshSystemStats()

                val currentPackages = _uiState.value.allPackages
                _uiState.update {
                    it.copy(
                        updateScanProgress = 0.5f,
                        updateScanStage = "Checking local applications"
                    )
                }
                val resolvedLocalApps = resolveLocalAppUpdates(currentPackages, forceRefresh) { processed, total ->
                    val fraction = if (total > 0) {
                        0.5f + 0.5f * (processed.toFloat() / total)
                    } else {
                        1f
                    }
                    _uiState.update {
                        it.copy(
                            updateScanProgress = fraction.coerceIn(0f, 1f),
                            updateScanStage = if (total > 0) {
                                "Matching local applications ($processed/$total)"
                            } else {
                                "Local application check complete"
                            }
                        )
                    }
                }
                val newlyUpgradedLocal = resolvedLocalApps.filter { it.hasUpdate }
                newlyUpgradedLocal.forEach { pkg ->
                    if (!pkg.availableVersion.isNullOrBlank()) {
                        knownUpgradeMap[pkg.id] = pkg.availableVersion
                    }
                }

                publishUpdateState(baselineUpdates, newlyUpgradedLocal, checking = false)
                _uiState.update {
                    it.copy(
                        updateScanProgress = 1f,
                        updateScanStage = "Updates ready"
                    )
                }
                refreshSystemStats()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isCheckingUpdates = false,
                        updateScanProgress = 1f,
                        updateScanStage = "Update check failed"
                    )
                }
            }
        }

        driversJob?.cancel()
        driversJob = viewModelScope.launch {
            try {
                _uiState.update {
                    it.copy(
                        driverLoadProgress = 0.1f,
                        driverLoadStage = "Enumerating the Windows Driver Store"
                    )
                }

                getDriversUseCase.execute(
                    forceRefresh = forceRefresh
                ).collect { rawDrivers ->
                    _uiState.update { state ->
                        state.copy(
                            drivers = rawDrivers,
                            driverLoadProgress = 0.5f,
                            driverLoadStage = if (rawDrivers.isEmpty()) {
                                "No driver packages found"
                            } else {
                                "Searching Windows Update for driver updates"
                            }
                        )
                    }
                    updateDisplayedDrivers()
                    refreshSystemStats()
                }

                val currentDrivers = _uiState.value.drivers
                if (currentDrivers.isNotEmpty()) {
                    _uiState.update {
                        it.copy(
                            driverLoadProgress = 0.65f,
                            driverLoadStage = "Matching Windows Update driver packages"
                        )
                    }
                    val resolvedDrivers = getDriversUseCase.resolveDriverUpdates(currentDrivers)
                    _uiState.update { state ->
                        state.copy(
                            drivers = resolvedDrivers,
                            driverLoadProgress = 1f,
                            driverLoadStage = "Drivers ready"
                        )
                    }
                    updateDisplayedDrivers()
                    refreshSystemStats()
                } else {
                    _uiState.update {
                        it.copy(
                            driverLoadProgress = 1f,
                            driverLoadStage = "Drivers ready"
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        driverLoadProgress = 1f,
                        driverLoadStage = "Driver scan failed"
                    )
                }
            }
        }
    }

    private fun publishUpdateState(
        baselineUpdates: List<Package>,
        resolvedLocalApps: List<Package>,
        checking: Boolean
    ) {
        _uiState.update { state ->
            val resolvedMap = resolvedLocalApps.associateBy { it.id }
            val updatedAll = state.allPackages.map { pkg ->
                val resolved = resolvedMap[pkg.id]
                if (resolved != null) {
                    pkg.copy(
                        availableVersion = resolved.availableVersion,
                        matchedWingetId = resolved.matchedWingetId,
                        updatePlan = resolved.updatePlan ?: pkg.updatePlan
                    )
                } else {
                    val updateVer = knownUpgradeMap[pkg.id]
                    if (!updateVer.isNullOrBlank() && pkg.availableVersion != updateVer) {
                        pkg.copy(availableVersion = updateVer)
                    } else {
                        pkg
                    }
                }
            }
            val dedupAll = PackageDeduplicator.deduplicate(updatedAll)
            val allUpdates = PackageDeduplicator.deduplicate(
                baselineUpdates +
                        resolvedLocalApps.filter { it.hasUpdate } +
                        dedupAll.filter { it.hasUpdate }
            )
            state.copy(
                allPackages = dedupAll,
                upgradablePackages = allUpdates,
                isCheckingUpdates = checking
            )
        }
        updateDisplayedPackages()
    }

    private suspend fun resolveLocalAppUpdates(
        currentPackages: List<Package>,
        forceRefresh: Boolean,
        onProgress: ((processed: Int, total: Int) -> Unit)? = null
    ): List<Package> {
        val localApps = currentPackages.filter { it.isLocal && !knownUpgradeMap.containsKey(it.id) }
        if (localApps.isEmpty()) {
            onProgress?.invoke(0, 0)
            return emptyList()
        }

        return try {
            getPackagesUseCase.resolveUpdatesForLocalPackages(localApps, forceRefresh, onProgress)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun updateDisplayedPackages() {
        _uiState.update { state ->
            val sourceList = when (state.activeTab) {
                NavigationTab.ALL_PACKAGES -> state.allPackages
                NavigationTab.UPGRADES_AVAILABLE -> state.upgradablePackages
                NavigationTab.SYSTEM_TOOLS, NavigationTab.DRIVERS, NavigationTab.CLEANUP -> emptyList()
            }

            val query = state.searchQuery.trim().lowercase()
            val filtered = sourceList.filter { pkg ->
                val matchesQuery = if (query.isBlank()) {
                    true
                } else {
                    pkg.name.lowercase().contains(query) ||
                            pkg.id.lowercase().contains(query) ||
                            (pkg.publisher?.lowercase()?.contains(query) == true)
                }

                val matchesSource = when (state.sourceFilter) {
                    SourceFilterOption.ALL -> true
                    SourceFilterOption.WINGET_ONLY -> pkg.source == PackageSource.WINGET
                    SourceFilterOption.MSSTORE_ONLY -> pkg.source == PackageSource.MSSTORE
                    SourceFilterOption.LOCAL_ONLY -> pkg.source == PackageSource.LOCAL
                }

                matchesQuery && matchesSource
            }

            val sorted = when (state.sortOption) {
                PackageSortOption.NAME_ASC -> filtered.sortedBy { it.name.lowercase() }
                PackageSortOption.NAME_DESC -> filtered.sortedByDescending { it.name.lowercase() }
                PackageSortOption.UPDATES_FIRST -> filtered.sortedWith(
                    compareByDescending<Package> { it.hasUpdate }
                        .thenBy { it.name.lowercase() }
                )
                PackageSortOption.SOURCE -> filtered.sortedWith(
                    compareBy<Package> { it.source.name }
                        .thenBy { it.name.lowercase() }
                )
            }

            state.copy(displayedPackages = PackageDeduplicator.deduplicate(sorted))
        }
    }

    private fun updateDisplayedDrivers() {
        _uiState.update { state ->
            val query = state.searchQuery.trim().lowercase()
            val classFilter = state.driverClassFilter

            val filtered = state.drivers.filter { driver ->
                val matchesQuery = if (query.isBlank()) true else {
                    driver.displayName.lowercase().contains(query) ||
                            driver.providerName.lowercase().contains(query) ||
                            driver.originalName.lowercase().contains(query) ||
                            driver.publishedName.lowercase().contains(query) ||
                            (driver.signerName?.lowercase()?.contains(query) == true)
                }

                val matchesClass = if (classFilter == null) true else driver.driverClass == classFilter

                matchesQuery && matchesClass
            }.sortedWith(
                compareByDescending<DriverPackage> { it.hasUpdate }
                    .thenBy { it.driverClass.ordinal }
                    .thenBy { it.displayName.lowercase() }
            )

            state.copy(displayedDrivers = filtered)
        }
    }

    private fun enqueueBackgroundUpdates(packages: List<Package>) {
        val newTasks = packages.map { UpdateTask(pkg = it) }
        _uiState.update { state ->
            val combinedTasks = state.backgroundQueue.tasks + newTasks
            state.copy(
                backgroundQueue = state.backgroundQueue.copy(
                    tasks = combinedTasks,
                    isRunning = true
                )
            )
        }
        processBackgroundQueue()
    }

    private fun processBackgroundQueue() {
        if (queueWorkerJob?.isActive == true) return

        queueWorkerJob = viewModelScope.launch {
            while (true) {
                val nextTask = _uiState.value.backgroundQueue.tasks.firstOrNull { it.status == TaskStatus.QUEUED }
                if (nextTask == null) {
                    _uiState.update {
                        it.copy(
                            backgroundQueue = it.backgroundQueue.copy(isRunning = false)
                        )
                    }
                    loadData(forceRefresh = true)
                    break
                }

                _uiState.update { state ->
                    val updated = state.backgroundQueue.tasks.map {
                        if (it.id == nextTask.id) {
                            it.copy(status = TaskStatus.IN_PROGRESS, message = "Downloading & Installing...")
                        } else it
                    }
                    state.copy(backgroundQueue = state.backgroundQueue.copy(tasks = updated, isRunning = true))
                }

                var isTaskSuccess = false
                var taskLogs = ""

                try {
                    upgradePackageUseCase.execute(nextTask.pkg).collect { result ->
                        when (result) {
                            is OperationResult.Loading -> {
                                if (result.logOutput.isNotBlank()) taskLogs = result.logOutput
                                _uiState.update { state ->
                                    val updated = state.backgroundQueue.tasks.map {
                                        if (it.id == nextTask.id) {
                                            it.copy(
                                                progress = result.currentProgress ?: 0.5f,
                                                message = result.message,
                                                logs = taskLogs
                                            )
                                        } else it
                                    }
                                    state.copy(backgroundQueue = state.backgroundQueue.copy(tasks = updated))
                                }
                            }
                            is OperationResult.Success -> {
                                isTaskSuccess = true
                                if (result.logOutput.isNotBlank()) taskLogs = result.logOutput
                            }
                            is OperationResult.Error -> {
                                isTaskSuccess = false
                                if (result.logOutput.isNotBlank()) taskLogs = result.logOutput
                            }
                            else -> {}
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    isTaskSuccess = false
                }

                _uiState.update { state ->
                    val updated = state.backgroundQueue.tasks.map {
                        if (it.id == nextTask.id) {
                            it.copy(
                                status = if (isTaskSuccess) TaskStatus.COMPLETED else TaskStatus.FAILED,
                                message = if (isTaskSuccess) "Updated successfully" else "Failed to update",
                                progress = 1f
                            )
                        } else it
                    }
                    state.copy(backgroundQueue = state.backgroundQueue.copy(tasks = updated))
                }
            }
        }
    }

    private fun refreshSystemStats() {
        viewModelScope.launch {
            val count = _uiState.value.totalInstalledCount
            val updates = _uiState.value.updatesCount
            val stats = systemToolsUseCase.getSystemStats(count, updates)
            _uiState.update { it.copy(systemStats = stats) }
        }
    }

    private fun upgradeSingle(pkg: Package) {
        viewModelScope.launch {
            try {
                upgradePackageUseCase.execute(pkg).collect { result ->
                    _uiState.update { it.copy(operationResult = result) }
                    if (result is OperationResult.Success) {
                        loadData(forceRefresh = true)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(operationResult = OperationResult.Error("Update failed: ${e.message ?: "Unknown error"}"))
                }
            }
        }
    }

    private fun uninstallSingle(pkg: Package, options: UninstallOptions) {
        viewModelScope.launch {
            try {
                uninstallPackageUseCase.execute(pkg, options).collect { result ->
                    _uiState.update { it.copy(operationResult = result) }
                    if (result is OperationResult.Success) {
                        loadData(forceRefresh = true)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(operationResult = OperationResult.Error("Uninstall failed: ${e.message ?: "Unknown error"}"))
                }
            }
        }
    }

    private fun deleteSingleDriver(driver: DriverPackage) {
        viewModelScope.launch {
            try {
                updateDriverUseCase.deleteDriver(driver).collect { result ->
                    _uiState.update { it.copy(operationResult = result) }
                    if (result is OperationResult.Success) {
                        loadData(forceRefresh = true)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(operationResult = OperationResult.Error("Driver deletion failed: ${e.message ?: "Unknown error"}"))
                }
            }
        }
    }

    private fun uninstallBatch(options: UninstallOptions) {
        val selectedIds = _uiState.value.selectedPackageIds
        val packagesToUninstall = _uiState.value.allPackages.filter { selectedIds.contains(it.id) }
        if (packagesToUninstall.isEmpty()) return

        viewModelScope.launch {
            try {
                batchOperationUseCase.uninstallMultiple(packagesToUninstall, options).collect { result ->
                    _uiState.update { it.copy(operationResult = result) }
                    if (result is OperationResult.Success) {
                        _uiState.update { it.copy(selectedPackageIds = emptySet(), isMultiSelectMode = false) }
                        loadData(forceRefresh = true)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(operationResult = OperationResult.Error("Batch uninstall failed: ${e.message ?: "Unknown error"}"))
                }
            }
        }
    }

    private fun inspectPackage(pkg: Package) {
        detailsJob?.cancel()
        _uiState.update {
            it.copy(
                inspectingPackage = pkg,
                packageDetails = null,
                isLoadingDetails = true
            )
        }
        detailsJob = viewModelScope.launch {
            val details = getPackageDetailsUseCase.execute(pkg)
            _uiState.update { state ->
                if (state.inspectingPackage?.id == pkg.id) {
                    state.copy(
                        packageDetails = details,
                        isLoadingDetails = false
                    )
                } else {
                    state
                }
            }
        }
    }
}
