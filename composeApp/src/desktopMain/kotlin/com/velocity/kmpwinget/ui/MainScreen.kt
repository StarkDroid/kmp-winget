package com.velocity.kmpwinget.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ScrollbarStyle
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velocity.kmpwinget.domain.model.CleanupMode
import com.velocity.kmpwinget.domain.model.NavigationTab
import com.velocity.kmpwinget.domain.model.OperationResult
import com.velocity.kmpwinget.theme.AppColors
import com.velocity.kmpwinget.theme.ResponsiveAppTheme
import com.velocity.kmpwinget.theme.ThemeState
import com.velocity.kmpwinget.theme.islandContainer
import com.velocity.kmpwinget.ui.components.*
import com.velocity.kmpwinget.viewmodel.MainUiIntent
import com.velocity.kmpwinget.viewmodel.MainViewModel
import org.koin.compose.koinInject

@Composable
fun MainScreen(
    viewModel: MainViewModel = koinInject(),
    onExit: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    val isDarkMode = ThemeState.isDarkMode.value
    val listState = rememberLazyListState()

    LaunchedEffect(uiState.appUpdateInstallerLaunched) {
        if (uiState.appUpdateInstallerLaunched) {
            onExit()
        }
    }

    ResponsiveAppTheme(isDarkTheme = isDarkMode) {
        if (uiState.operationResult !is OperationResult.Idle) {
            OperationDialog(
                result = uiState.operationResult,
                isDarkMode = isDarkMode,
                onDismiss = { viewModel.onIntent(MainUiIntent.ClearOperationResult) }
            )
        }

        if (uiState.packageToConfirmUninstall != null) {
            ConfirmUninstallDialog(
                pkg = uiState.packageToConfirmUninstall,
                isBatch = false,
                isDarkMode = isDarkMode,
                assessment = uiState.uninstallAssessment,
                appDataPreview = uiState.uninstallAppDataPreview,
                isScanningAppData = uiState.isScanningUninstallAppData,
                appDataScanError = uiState.uninstallAppDataScanError,
                onConfirm = { options ->
                    uiState.packageToConfirmUninstall?.let {
                        viewModel.onIntent(MainUiIntent.ConfirmUninstall(it, options))
                    }
                },
                onDismiss = { viewModel.onIntent(MainUiIntent.DismissUninstallConfirm) }
            )
        }

        if (uiState.driverToConfirmDelete != null) {
            ConfirmDriverDeleteDialog(
                driver = uiState.driverToConfirmDelete,
                isDarkMode = isDarkMode,
                onConfirm = {
                    uiState.driverToConfirmDelete?.let {
                        viewModel.onIntent(MainUiIntent.ConfirmDriverDelete(it))
                    }
                },
                onDismiss = { viewModel.onIntent(MainUiIntent.DismissDriverDeleteConfirm) }
            )
        }

        if (uiState.batchUninstallConfirm && uiState.selectedCount > 0) {
            ConfirmUninstallDialog(
                pkg = null,
                isBatch = true,
                batchCount = uiState.selectedCount,
                isDarkMode = isDarkMode,
                onConfirm = { options -> viewModel.onIntent(MainUiIntent.ConfirmBatchUninstall(options)) },
                onDismiss = { viewModel.onIntent(MainUiIntent.DismissBatchUninstallConfirm) }
            )
        }

        if (uiState.cleanup.showDeleteConfirm && uiState.cleanup.selectedCount > 0) {
            ConfirmCleanupDialog(
                itemCount = uiState.cleanup.selectedCount,
                totalBytes = uiState.cleanup.selectedSizeBytes,
                unsafeCount = uiState.cleanup.selectedUnsafeCount,
                isRegistryCleaning = uiState.cleanup.mode == CleanupMode.REGISTRY_CLEANING,
                isDriverCleaning = uiState.cleanup.mode == CleanupMode.LEFTOVER_DRIVERS,
                isDarkMode = isDarkMode,
                onConfirm = { viewModel.onIntent(MainUiIntent.ConfirmCleanupDelete) },
                onDismiss = { viewModel.onIntent(MainUiIntent.DismissCleanupDelete) }
            )
        }

        if (uiState.showAppUpdateDialog) {
            UpdateDialog(
                info = uiState.appUpdateInfo,
                isChecking = uiState.isCheckingAppUpdate,
                isDownloading = uiState.isDownloadingAppUpdate,
                progress = uiState.appUpdateProgress,
                error = uiState.appUpdateError,
                isDarkMode = isDarkMode,
                onCheckAgain = { viewModel.onIntent(MainUiIntent.CheckAppUpdate) },
                onDownload = { viewModel.onIntent(MainUiIntent.DownloadAppUpdate) },
                onDismiss = { viewModel.onIntent(MainUiIntent.DismissAppUpdateDialog) }
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            if (isDarkMode) AppColors.canvasTopDark else AppColors.canvasTopLight,
                            if (isDarkMode) AppColors.canvasBottomDark else AppColors.canvasBottomLight
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AppHeaderIsland(
                    isDarkMode = isDarkMode,
                    wingetVersion = uiState.systemStats.wingetVersion,
                    isWingetAvailable = uiState.systemStats.isWingetAvailable,
                    onOpenUpdate = { viewModel.onIntent(MainUiIntent.OpenAppUpdateDialog) }
                )

                NavControlsIsland(
                    activeTab = uiState.activeTab,
                    query = uiState.searchQuery,
                    onQueryChange = { viewModel.onIntent(MainUiIntent.UpdateSearchQuery(it)) },
                    sourceFilter = uiState.sourceFilter,
                    onSourceFilterChange = { viewModel.onIntent(MainUiIntent.ChangeSourceFilter(it)) },
                    sortOption = uiState.sortOption,
                    onSortOptionChange = { viewModel.onIntent(MainUiIntent.ChangeSortOption(it)) },
                    isMultiSelectMode = uiState.isMultiSelectMode,
                    onToggleMultiSelect = { viewModel.onIntent(MainUiIntent.ToggleMultiSelectMode) },
                    isRefreshing = uiState.isRefreshing,
                    isDarkMode = isDarkMode,
                    onTabSelected = { viewModel.onIntent(MainUiIntent.ChangeTab(it)) },
                    onRefresh = { viewModel.onIntent(MainUiIntent.Refresh(force = true)) }
                )

                AnimatedContent(
                    targetState = uiState.activeTab,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "mainIslandContent",
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) { targetTab ->
                    when (targetTab) {
                        NavigationTab.SYSTEM_TOOLS -> {
                            SystemToolsIsland(
                                stats = uiState.systemStats,
                                isDarkMode = isDarkMode,
                                onLaunchDiskCleanup = { viewModel.onIntent(MainUiIntent.LaunchDiskCleanup) },
                                onOptimizeWinget = { viewModel.onIntent(MainUiIntent.OptimizeSystem) }
                            )
                        }
                        NavigationTab.DRIVERS -> {
                            DriversIsland(
                                displayedDrivers = uiState.displayedDrivers,
                                selectedClass = uiState.driverClassFilter,
                                searchQuery = uiState.searchQuery,
                                isScanning = uiState.isScanningDrivers,
                                isRefreshing = uiState.isRefreshing,
                                loadProgress = uiState.driverLoadProgress,
                                loadStage = uiState.driverLoadStage,
                                isDarkMode = isDarkMode,
                                onSearchQueryChange = { viewModel.onIntent(MainUiIntent.UpdateSearchQuery(it)) },
                                onClassFilterChange = { viewModel.onIntent(MainUiIntent.FilterDriversByClass(it)) },
                                onScanDevices = { viewModel.onIntent(MainUiIntent.RescanPnpDevices) },
                                onRefresh = { viewModel.onIntent(MainUiIntent.Refresh(force = true)) },
                                onUpdateDriver = { viewModel.onIntent(MainUiIntent.RequestDriverUpdate(it)) },
                                onDeleteDriver = { viewModel.onIntent(MainUiIntent.RequestDriverDelete(it)) }
                            )
                        }
                        NavigationTab.CLEANUP -> {
                            CleanupIsland(
                                state = uiState.cleanup,
                                drives = uiState.systemStats.drives,
                                isDarkMode = isDarkMode,
                                onModeChange = { viewModel.onIntent(MainUiIntent.ChangeCleanupMode(it)) },
                                onDriveChange = { viewModel.onIntent(MainUiIntent.SelectCleanupDrive(it)) },
                                onScan = { viewModel.onIntent(MainUiIntent.ScanCleanup) },
                                onCancelScan = { viewModel.onIntent(MainUiIntent.CancelCleanupScan) },
                                onFilterChange = { viewModel.onIntent(MainUiIntent.UpdateCleanupFilter(it)) },
                                onToggleItem = { viewModel.onIntent(MainUiIntent.ToggleCleanupItem(it)) },
                                onSelectAll = { viewModel.onIntent(MainUiIntent.SelectAllCleanupItems) },
                                onSelectSafe = { viewModel.onIntent(MainUiIntent.SelectSafeCleanupItems) },
                                onClearSelection = { viewModel.onIntent(MainUiIntent.ClearCleanupSelection) },
                                onSafetyFilterChange = { viewModel.onIntent(MainUiIntent.FilterCleanupBySafety(it)) },
                                onRevealItem = { viewModel.onIntent(MainUiIntent.RevealCleanupItem(it)) },
                                onRequestDelete = { viewModel.onIntent(MainUiIntent.RequestCleanupDelete) },
                                onDismissResult = { viewModel.onIntent(MainUiIntent.ClearCleanupResult) }
                            )
                        }
                        NavigationTab.ALL_PACKAGES, NavigationTab.UPGRADES_AVAILABLE -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .islandContainer(shape = RoundedCornerShape(18.dp), isDarkMode = isDarkMode)
                            ) {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "Package",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Box(
                                                modifier = Modifier
                                                    .background(
                                                        color = if (isDarkMode) Color(0x14FFFFFF) else Color(0x0D000000),
                                                        shape = RoundedCornerShape(10.dp)
                                                    )
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "${uiState.displayedPackages.size}",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 11.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                )
                                            }

                                            if (uiState.isRefreshing) {
                                                Spacer(Modifier.width(10.dp))
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(12.dp),
                                                    strokeWidth = 1.5.dp,
                                                    color = if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight
                                                )
                                                Spacer(Modifier.width(5.dp))
                                                Text(
                                                    text = "Loading packages and icons...",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 10.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                )
                                            }

                                            if (targetTab == NavigationTab.UPGRADES_AVAILABLE &&
                                                uiState.isCheckingUpdates &&
                                                uiState.upgradablePackages.isNotEmpty()
                                            ) {
                                                val localPercent = (uiState.updateScanProgress.coerceIn(0f, 1f) * 100).toInt()
                                                Spacer(Modifier.width(10.dp))
                                                CircularProgressIndicator(
                                                    progress = { uiState.updateScanProgress.coerceIn(0f, 1f) },
                                                    modifier = Modifier.size(12.dp),
                                                    strokeWidth = 1.5.dp,
                                                    color = if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight
                                                )
                                                Spacer(Modifier.width(5.dp))
                                                Text(
                                                    text = "Scanning local apps $localPercent%",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 10.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                )
                                            }
                                        }

                                        Text(
                                            text = if (targetTab == NavigationTab.UPGRADES_AVAILABLE) "Available Version" else "Installed Version",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            ),
                                            modifier = Modifier.padding(end = if (uiState.isMultiSelectMode) 12.dp else 80.dp)
                                        )
                                    }

                                    HorizontalDivider(
                                        thickness = 1.dp,
                                        color = if (isDarkMode) AppColors.islandStrokeDark else AppColors.islandStrokeLight
                                    )

                                    if (targetTab == NavigationTab.UPGRADES_AVAILABLE &&
                                        uiState.isCheckingUpdates &&
                                        uiState.upgradablePackages.isEmpty()
                                    ) {
                                        TabLoadingPanel(
                                            title = "Checking for available updates...",
                                            stage = uiState.updateScanStage.ifBlank {
                                                "Scanning WinGet and local applications"
                                            },
                                            progress = uiState.updateScanProgress,
                                            isDarkMode = isDarkMode
                                        )
                                    } else if (uiState.displayedPackages.isEmpty() && uiState.isRefreshing) {
                                        TabLoadingPanel(
                                            title = "Loading installed applications...",
                                            stage = uiState.packageLoadStage.ifBlank {
                                                "Discovering packages and software metadata"
                                            },
                                            progress = uiState.packageLoadProgress,
                                            isDarkMode = isDarkMode
                                        )
                                    } else if (uiState.displayedPackages.isEmpty()) {
                                        EmptyStateView(
                                            activeTab = targetTab,
                                            searchQuery = uiState.searchQuery,
                                            isDarkMode = isDarkMode,
                                            onClearSearch = { viewModel.onIntent(MainUiIntent.UpdateSearchQuery("")) },
                                            onRefresh = { viewModel.onIntent(MainUiIntent.Refresh(force = true)) }
                                        )
                                    } else {
                                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                            LazyColumn(
                                                state = listState,
                                                modifier = Modifier.fillMaxSize().padding(end = 6.dp),
                                                contentPadding = PaddingValues(bottom = if (uiState.isMultiSelectMode) 76.dp else 8.dp)
                                            ) {
                                                items(
                                                    items = uiState.displayedPackages,
                                                    key = { pkg -> pkg.id }
                                                ) { pkg ->
                                                    PackageTableRow(
                                                        pkg = pkg,
                                                        isSelected = uiState.selectedPackageIds.contains(pkg.id),
                                                        isMultiSelectMode = uiState.isMultiSelectMode,
                                                        isDarkMode = isDarkMode,
                                                        onSelect = {
                                                            viewModel.onIntent(
                                                                MainUiIntent.TogglePackageSelection(pkg.id)
                                                            )
                                                        },
                                                        onInspect = {
                                                            viewModel.onIntent(MainUiIntent.InspectPackage(pkg))
                                                        },
                                                        onUpgrade = {
                                                            viewModel.onIntent(MainUiIntent.RequestUpgrade(pkg))
                                                        },
                                                        onUninstall = {
                                                            viewModel.onIntent(MainUiIntent.RequestUninstall(pkg))
                                                        },
                                                        isPackagesLoading = uiState.isRefreshing
                                                    )
                                                }
                                            }

                                            VerticalScrollbar(
                                                modifier = Modifier
                                                    .align(Alignment.CenterEnd)
                                                    .fillMaxHeight()
                                                    .padding(end = 4.dp, top = 4.dp, bottom = 4.dp),
                                                adapter = rememberScrollbarAdapter(scrollState = listState),
                                                style = ScrollbarStyle(
                                                    shape = RoundedCornerShape(4.dp),
                                                    minimalHeight = 40.dp,
                                                    thickness = 6.dp,
                                                    unhoverColor = if (isDarkMode) Color(0x26FFFFFF) else Color(0x1F000000),
                                                    hoverColor = if (isDarkMode) AppColors.primaryDark.copy(alpha = 0.8f) else AppColors.primaryLight.copy(alpha = 0.8f),
                                                    hoverDurationMillis = 150
                                                )
                                            )
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                ) {
                                    SelectionBarIsland(
                                        isVisible = uiState.isMultiSelectMode,
                                        selectedCount = uiState.selectedCount,
                                        isAllSelected = uiState.isAllSelected,
                                        isDarkMode = isDarkMode,
                                        onSelectAllToggle = { viewModel.onIntent(MainUiIntent.SelectAllDisplayed) },
                                        onBatchUpgrade = { viewModel.onIntent(MainUiIntent.RequestBatchUpgrade) },
                                        onBatchUninstall = { viewModel.onIntent(MainUiIntent.RequestBatchUninstall) },
                                        onCancel = { viewModel.onIntent(MainUiIntent.ToggleMultiSelectMode) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 24.dp, bottom = 24.dp)
            ) {
                BackgroundQueueIsland(
                    queueState = uiState.backgroundQueue,
                    isDarkMode = isDarkMode,
                    onToggleExpand = { viewModel.onIntent(MainUiIntent.ToggleQueueExpanded) },
                    onDismiss = { viewModel.onIntent(MainUiIntent.DismissQueue) }
                )
            }

            PackageDetailsDrawer(
                pkg = uiState.inspectingPackage,
                details = uiState.packageDetails,
                isLoading = uiState.isLoadingDetails,
                isDarkMode = isDarkMode,
                onDismiss = { viewModel.onIntent(MainUiIntent.DismissPackageDetails) },
                onUpgrade = { pkgToUpgrade ->
                    viewModel.onIntent(MainUiIntent.RequestUpgrade(pkgToUpgrade))
                },
                onUninstall = { pkgToUninstall ->
                    viewModel.onIntent(MainUiIntent.RequestUninstall(pkgToUninstall))
                }
            )
        }
    }
}

@Composable
private fun TabLoadingPanel(
    title: String,
    stage: String,
    progress: Float,
    isDarkMode: Boolean
) {
    val clamped = progress.coerceIn(0f, 1f)
    val accent = if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                textAlign = TextAlign.Center
            )
            Text(
                text = stage,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                textAlign = TextAlign.Center
            )
            LinearProgressIndicator(
                progress = { clamped },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = accent,
                trackColor = if (isDarkMode) Color(0x22FFFFFF) else Color(0x14000000)
            )
            Text(
                text = "${(clamped * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            )
        }
    }
}
