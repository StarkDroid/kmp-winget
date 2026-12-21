package com.velocity.kmpwinget.ui.components

import com.velocity.kmpwinget.theme.AppIcons

import androidx.compose.foundation.ScrollbarStyle
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velocity.kmpwinget.domain.model.CleanupMode
import com.velocity.kmpwinget.domain.model.CleanupSafety
import com.velocity.kmpwinget.domain.model.DriveInfo
import com.velocity.kmpwinget.theme.AppColors
import com.velocity.kmpwinget.theme.DeleteUnderglowButton
import com.velocity.kmpwinget.theme.IslandRoundedCheckbox
import com.velocity.kmpwinget.theme.UpdateUnderglowButton
import com.velocity.kmpwinget.theme.islandContainer
import com.velocity.kmpwinget.theme.subtleIslandControl
import com.velocity.kmpwinget.viewmodel.CleanupUiState

@Composable
fun CleanupIsland(
    state: CleanupUiState,
    drives: List<DriveInfo>,
    isDarkMode: Boolean,
    onModeChange: (CleanupMode) -> Unit,
    onDriveChange: (String) -> Unit,
    onScan: () -> Unit,
    onCancelScan: () -> Unit,
    onFilterChange: (String) -> Unit,
    onToggleItem: (String) -> Unit,
    onSelectAll: () -> Unit,
    onSelectSafe: () -> Unit,
    onClearSelection: () -> Unit,
    onSafetyFilterChange: (com.velocity.kmpwinget.domain.model.CleanupSafety?) -> Unit,
    onRevealItem: (com.velocity.kmpwinget.domain.model.CleanupItem) -> Unit,
    onRequestDelete: () -> Unit,
    onDismissResult: () -> Unit
) {
    val listState = rememberLazyListState()
    val accent = if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight

    Box(
        modifier = Modifier
            .fillMaxSize()
            .islandContainer(shape = RoundedCornerShape(18.dp), isDarkMode = isDarkMode)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            CleanupToolbar(
                state = state,
                drives = drives,
                isDarkMode = isDarkMode,
                onModeChange = onModeChange,
                onDriveChange = onDriveChange,
                onScan = onScan,
                onCancelScan = onCancelScan,
                onFilterChange = onFilterChange,
                onSelectSafe = onSelectSafe,
                onSafetyFilterChange = onSafetyFilterChange
            )

            if (state.resultMessage != null) {
                CleanupResultBanner(
                    message = state.resultMessage,
                    isError = state.resultIsError,
                    isDarkMode = isDarkMode,
                    onDismiss = onDismissResult
                )
            }

            if (state.isScanning || state.isDeleting) {
                CleanupProgressStrip(
                    status = if (state.isDeleting) state.deleteStatus else state.scanStatus,
                    percent = state.scanPercent,
                    isDeleting = state.isDeleting,
                    isDarkMode = isDarkMode
                )
            }

            CleanupTableHeader(
                isRegistryMode = state.mode == CleanupMode.REGISTRY_CLEANING,
                isDriverMode = state.mode == CleanupMode.LEFTOVER_DRIVERS,
                isDarkMode = isDarkMode
            )

            HorizontalDivider(
                thickness = 1.dp,
                color = if (isDarkMode) AppColors.islandStrokeDark else AppColors.islandStrokeLight
            )

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    state.visibleItems.isNotEmpty() -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize().padding(end = 6.dp),
                            contentPadding = PaddingValues(bottom = 8.dp)
                        ) {
                            items(
                                items = state.visibleItems,
                                key = { it.id }
                            ) { item ->
                                CleanupTableRow(
                                    item = item,
                                    isSelected = item.id in state.selectedIds,
                                    isDarkMode = isDarkMode,
                                    onToggle = { onToggleItem(item.id) },
                                    onReveal = { onRevealItem(item) }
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
                                hoverColor = accent.copy(alpha = 0.8f),
                                hoverDurationMillis = 150
                            )
                        )
                    }

                    state.isScanning -> CleanupLoadingState(
                        title = when (state.mode) {
                            CleanupMode.LEFTOVER_APPDATA -> "Scanning application data folders"
                            CleanupMode.EMPTY_FOLDERS -> "Walking the selected drive"
                            CleanupMode.REGISTRY_CLEANING -> "Scanning registry references"
                            CleanupMode.LEFTOVER_DRIVERS -> "Scanning driver packages and services"
                        },
                        subtitle = buildString {
                            if (state.scanPercent != null) append("${state.scanPercent}% • ")
                            append(state.scanStatus.ifBlank { "This can take a moment on larger drives." })
                        },
                        isDarkMode = isDarkMode
                    )

                    state.hasScannedCurrentMode -> CleanupEmptyResultState(
                        mode = state.mode,
                        filterQuery = state.filterQuery,
                        safetyFilter = state.safetyFilter,
                        hasItems = when (state.mode) {
                            CleanupMode.LEFTOVER_APPDATA -> state.leftoverItems.isNotEmpty()
                            CleanupMode.EMPTY_FOLDERS -> state.emptyFolderItems.isNotEmpty()
                            CleanupMode.REGISTRY_CLEANING -> state.registryItems.isNotEmpty()
                            CleanupMode.LEFTOVER_DRIVERS -> state.driverItems.isNotEmpty()
                        },
                        isDarkMode = isDarkMode
                    )

                    else -> CleanupPromptState(
                        mode = state.mode,
                        isDarkMode = isDarkMode,
                        onScan = onScan
                    )
                }
            }

            if (state.visibleItems.isNotEmpty() || state.selectedCount > 0) {
                CleanupFooterBar(
                    state = state,
                    isDarkMode = isDarkMode,
                    onSelectAll = onSelectAll,
                    onClearSelection = onClearSelection,
                    onRequestDelete = onRequestDelete
                )
            }
        }
    }
}

@Composable
private fun CleanupToolbar(
    state: CleanupUiState,
    drives: List<DriveInfo>,
    isDarkMode: Boolean,
    onModeChange: (CleanupMode) -> Unit,
    onDriveChange: (String) -> Unit,
    onScan: () -> Unit,
    onCancelScan: () -> Unit,
    onFilterChange: (String) -> Unit,
    onSelectSafe: () -> Unit,
    onSafetyFilterChange: (com.velocity.kmpwinget.domain.model.CleanupSafety?) -> Unit
) {
    val busy = state.isDeleting

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (isDarkMode) AppColors.primaryContainerDark else AppColors.primaryContainerLight
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.AiWiper,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Cleanup",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
                Text(
                    text = when (state.mode) {
                        CleanupMode.REGISTRY_CLEANING ->
                            "Remove broken registry references. Every entry is backed up before removal."
                        CleanupMode.LEFTOVER_DRIVERS ->
                            "Remove driver packages, virtual devices and services left behind by uninstalled software."
                        else ->
                            "Find orphaned application data and empty folder chains, then move them to the Recycle Bin."
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(12.dp))

            if (state.isScanning) {
                Box(
                    modifier = Modifier
                        .subtleIslandControl(shape = RoundedCornerShape(8.dp), isDarkMode = isDarkMode)
                        .clickable { onCancelScan() }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = AppIcons.Clear,
                            contentDescription = "Cancel scan",
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Stop",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
            }

            UpdateUnderglowButton(
                text = when {
                    state.isScanning -> "Scanning..."
                    state.hasScannedCurrentMode -> "Rescan"
                    else -> "Scan"
                },
                icon = AppIcons.Search,
                onClick = onScan,
                isDarkMode = isDarkMode
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CleanupMode.entries.forEach { mode ->
                CleanupModeChip(
                    mode = mode,
                    isSelected = state.mode == mode,
                    isScanning = state.modeScan(mode).isScanning,
                    isDarkMode = isDarkMode,
                    onClick = { if (!busy) onModeChange(mode) }
                )
            }

            if (state.mode == CleanupMode.EMPTY_FOLDERS) {
                CleanupDrivePicker(
                    drives = drives,
                    selectedRoot = state.selectedDriveRoot,
                    enabled = !busy,
                    isDarkMode = isDarkMode,
                    onDriveChange = onDriveChange
                )
            }

            Spacer(Modifier.weight(1f))
        }

        if (!busy && state.currentItemCount > 0) {
            CleanupFilterField(
                query = state.filterQuery,
                placeholder = when (state.mode) {
                    CleanupMode.REGISTRY_CLEANING -> "Filter by application, key or value..."
                    CleanupMode.LEFTOVER_DRIVERS -> "Filter by provider, driver or INF..."
                    else -> "Filter by folder name, path, or drive..."
                },
                isDarkMode = isDarkMode,
                onQueryChange = onFilterChange
            )
        }

        if (!busy && state.currentItemCount > 0) {
            CleanupSafetySummary(
                safeCount = state.safeCount,
                recentlyUsedCount = state.recentlyUsedCount,
                inUseCount = state.inUseCount,
                selectedSafety = state.safetyFilter,
                isDarkMode = isDarkMode,
                onSafetyFilterChange = onSafetyFilterChange,
                onSelectSafe = onSelectSafe
            )
        }
    }
}

@Composable
private fun CleanupSafetySummary(
    safeCount: Int,
    recentlyUsedCount: Int,
    inUseCount: Int,
    selectedSafety: CleanupSafety?,
    isDarkMode: Boolean,
    onSafetyFilterChange: (CleanupSafety?) -> Unit,
    onSelectSafe: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SafetyFilterToggle(
            label = "Safe",
            count = safeCount,
            dotColor = if (isDarkMode) AppColors.upgradeAvailableDark else AppColors.upgradeAvailableLight,
            selected = selectedSafety == CleanupSafety.SAFE,
            onClick = { onSafetyFilterChange(CleanupSafety.SAFE) }
        )
        if (recentlyUsedCount > 0 || selectedSafety == CleanupSafety.RECENTLY_USED) {
            SafetyFilterToggle(
                label = "Recently used",
                count = recentlyUsedCount,
                dotColor = if (isDarkMode) Color(0xFFFBBF24) else Color(0xFFB45309),
                selected = selectedSafety == CleanupSafety.RECENTLY_USED,
                onClick = { onSafetyFilterChange(CleanupSafety.RECENTLY_USED) }
            )
        }
        if (inUseCount > 0 || selectedSafety == CleanupSafety.IN_USE) {
            SafetyFilterToggle(
                label = "In use",
                count = inUseCount,
                dotColor = if (isDarkMode) AppColors.dangerRedDark else AppColors.dangerRedLight,
                selected = selectedSafety == CleanupSafety.IN_USE,
                onClick = { onSafetyFilterChange(CleanupSafety.IN_USE) }
            )
        }

        Spacer(Modifier.weight(1f))

        if (safeCount > 0) {
            Box(
                modifier = Modifier
                    .subtleIslandControl(shape = RoundedCornerShape(8.dp), isDarkMode = isDarkMode)
                    .clickable(onClick = onSelectSafe)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "Select safe ($safeCount)",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
        }
    }
}

@Composable
private fun SafetyFilterToggle(
    label: String,
    count: Int,
    dotColor: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val textColor = if (selected) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor.copy(alpha = if (selected) 1f else 0.55f))
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = textColor
            )
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
    }
}

@Composable
private fun CleanupModeChip(
    mode: CleanupMode,
    isSelected: Boolean,
    isScanning: Boolean,
    isDarkMode: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .subtleIslandControl(
                shape = RoundedCornerShape(8.dp),
                isDarkMode = isDarkMode,
                selected = isSelected
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isScanning) {
                CircularProgressIndicator(
                    modifier = Modifier.size(10.dp),
                    strokeWidth = 1.5.dp,
                    color = if (isSelected) {
                        if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = mode.title,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) {
                        if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            )
        }
    }
}

@Composable
private fun CleanupDrivePicker(
    drives: List<DriveInfo>,
    selectedRoot: String?,
    enabled: Boolean,
    isDarkMode: Boolean,
    onDriveChange: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = drives.firstOrNull { it.root == selectedRoot }?.name
        ?: selectedRoot
        ?: "Select drive"

    Box {
        Box(
            modifier = Modifier
                .subtleIslandControl(shape = RoundedCornerShape(8.dp), isDarkMode = isDarkMode)
                .clickable(enabled = enabled) { expanded = true }
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = AppIcons.Storage,
                    contentDescription = "Drive",
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = selectedLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = AppIcons.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(
                if (isDarkMode) AppColors.islandSurfaceDark else MaterialTheme.colorScheme.surface
            )
        ) {
            drives.forEach { drive ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "${drive.name}  •  ${drive.freeSpaceGb} GB free",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (drive.root == selectedRoot) FontWeight.Bold else FontWeight.Normal,
                                color = if (drive.root == selectedRoot) {
                                    if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        )
                    },
                    onClick = {
                        onDriveChange(drive.root)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun CleanupFilterField(
    query: String,
    placeholder: String,
    isDarkMode: Boolean,
    onQueryChange: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isDarkMode) Color(0x33000000) else Color(0x08000000))
            .border(
                1.dp,
                if (isDarkMode) Color(0x22FFFFFF) else Color(0x14000000),
                RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = AppIcons.Search,
                contentDescription = "Filter",
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(8.dp))

            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f)
                        )
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 12.sp
                    ),
                    cursorBrush = SolidColor(if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (query.isNotEmpty()) {
                Icon(
                    imageVector = AppIcons.Clear,
                    contentDescription = "Clear filter",
                    modifier = Modifier
                        .size(15.dp)
                        .clickable { onQueryChange("") },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CleanupResultBanner(
    message: String,
    isError: Boolean,
    isDarkMode: Boolean,
    onDismiss: () -> Unit
) {
    val background = when {
        isError -> if (isDarkMode) AppColors.dangerBadgeBgDark else AppColors.dangerBadgeBgLight
        else -> if (isDarkMode) AppColors.upgradeBadgeBgDark else AppColors.upgradeBadgeBgLight
    }
    val foreground = when {
        isError -> if (isDarkMode) AppColors.dangerRedDark else AppColors.dangerRedLight
        else -> if (isDarkMode) AppColors.upgradeAvailableDark else AppColors.upgradeAvailableLight
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (isError) AppIcons.Warning else AppIcons.CheckCircle,
            contentDescription = null,
            modifier = Modifier.size(15.dp),
            tint = foreground
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = message,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 11.5.sp,
                color = foreground
            )
        )
        Icon(
            imageVector = AppIcons.Clear,
            contentDescription = "Dismiss",
            modifier = Modifier
                .size(15.dp)
                .clickable { onDismiss() },
            tint = foreground
        )
    }
}

@Composable
private fun CleanupProgressStrip(
    status: String,
    percent: Int?,
    isDeleting: Boolean,
    isDarkMode: Boolean
) {
    val progressPercent = if (isDeleting) null else percent

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(
                modifier = Modifier.size(13.dp),
                color = if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight,
                strokeWidth = 2.dp
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = status.ifBlank { if (isDeleting) "Working..." else "Scanning..." },
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (progressPercent != null) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "$progressPercent%",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight
                    )
                )
            }
        }

        if (progressPercent != null) {
            LinearProgressIndicator(
                progress = { progressPercent / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight,
                trackColor = if (isDarkMode) Color(0x22FFFFFF) else Color(0x14000000)
            )
        } else {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight,
                trackColor = if (isDarkMode) Color(0x22FFFFFF) else Color(0x14000000)
            )
        }
    }
}

@Composable
private fun CleanupFooterBar(
    state: CleanupUiState,
    isDarkMode: Boolean,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onRequestDelete: () -> Unit
) {
    HorizontalDivider(
        thickness = 1.dp,
        color = if (isDarkMode) AppColors.islandStrokeDark else AppColors.islandStrokeLight
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IslandRoundedCheckbox(
            checked = state.isAllVisibleSelected,
            onCheckedChange = { checked ->
                if (checked) onSelectAll() else onClearSelection()
            },
            isDarkMode = isDarkMode
        )

        Spacer(Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (state.selectedCount == 0) {
                    "Select items to clean up"
                } else {
                    "${state.selectedCount} selected • ${com.velocity.kmpwinget.core.Formatting.bytes(state.selectedSizeBytes)}"
                },
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
            if (state.selectedUnsafeCount > 0) {
                Text(
                    text = "${state.selectedUnsafeCount} recently used or in-use item(s) need review",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        color = if (isDarkMode) Color(0xFFFCD34D) else Color(0xFFB45309)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (state.selectedCount > 0) {
            DeleteUnderglowButton(
                text = when (state.mode) {
                    CleanupMode.REGISTRY_CLEANING -> "Clean Registry"
                    CleanupMode.LEFTOVER_DRIVERS -> "Remove Drivers"
                    else -> "Move to Recycle Bin"
                },
                onClick = onRequestDelete,
                isDarkMode = isDarkMode
            )
        }
    }
}

@Composable
private fun CleanupPromptState(
    mode: CleanupMode,
    isDarkMode: Boolean,
    onScan: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (isDarkMode) AppColors.primaryContainerDark else AppColors.primaryContainerLight
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = AppIcons.AiWiper,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight
            )
        }

        Spacer(Modifier.height(12.dp))

        Text(
            text = mode.title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = mode.description,
            modifier = Modifier.widthIn(max = 440.dp),
            style = MaterialTheme.typography.bodySmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.5.sp,
                lineHeight = 15.sp
            ),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )

        Spacer(Modifier.height(14.dp))

        UpdateUnderglowButton(
            text = "Start Scan",
            icon = AppIcons.Search,
            onClick = onScan,
            isDarkMode = isDarkMode
        )
    }
}

@Composable
private fun CleanupLoadingState(
    title: String,
    subtitle: String,
    isDarkMode: Boolean
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(36.dp),
                color = if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight,
                strokeWidth = 3.dp
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 460.dp).padding(horizontal = 16.dp)
            )
        }
    }
}

@Composable
private fun CleanupEmptyResultState(
    mode: CleanupMode,
    filterQuery: String,
    safetyFilter: CleanupSafety?,
    hasItems: Boolean,
    isDarkMode: Boolean
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = if (hasItems) AppIcons.Search else AppIcons.FolderOff,
                contentDescription = null,
                modifier = Modifier.size(38.dp),
                tint = if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight
            )

            Spacer(Modifier.height(14.dp))

            Text(
                text = when {
                    safetyFilter != null -> "No items tagged ${safetyFilter.label}"
                    hasItems && filterQuery.isNotBlank() -> "No matches for your filter"
                    mode == CleanupMode.LEFTOVER_APPDATA -> "Nothing left behind"
                    mode == CleanupMode.LEFTOVER_DRIVERS -> "No leftover drivers found"
                    mode == CleanupMode.REGISTRY_CLEANING -> "No broken registry entries found"
                    else -> "No empty folder chains found"
                },
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = when {
                    safetyFilter != null ->
                        "Choose another safety category or click the active tag again to see all items."
                    hasItems && filterQuery.isNotBlank() -> "Try a different search term or clear the filter."
                    mode == CleanupMode.LEFTOVER_APPDATA ->
                        "Every detected app-data folder matches an installed application or driver."
                    mode == CleanupMode.LEFTOVER_DRIVERS ->
                        "Every driver package belongs to an installed application or active hardware, and no driver service points to a missing file."
                    mode == CleanupMode.REGISTRY_CLEANING ->
                        "The scanned registry roots contain no references to missing files."
                    else ->
                        "The selected drive contains no folder chains made entirely of empty folders."
                },
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                ),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}
