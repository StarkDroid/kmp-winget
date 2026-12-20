package com.velocity.kmpwinget.viewmodel

import com.velocity.kmpwinget.domain.model.CleanupItem
import com.velocity.kmpwinget.domain.model.CleanupMode
import com.velocity.kmpwinget.domain.model.CleanupSafety
import java.util.Locale

data class CleanupModeScan(
    val isScanning: Boolean = false,
    val status: String = "",
    val percent: Int? = null,
    val hasScanned: Boolean = false
)

data class CleanupUiState(
    val mode: CleanupMode = CleanupMode.LEFTOVER_APPDATA,
    val leftoverItems: List<CleanupItem> = emptyList(),
    val emptyFolderItems: List<CleanupItem> = emptyList(),
    val registryItems: List<CleanupItem> = emptyList(),
    val driverItems: List<CleanupItem> = emptyList(),
    val selectedIds: Set<String> = emptySet(),
    val filterQuery: String = "",
    val safetyFilter: CleanupSafety? = null,
    val modeScans: Map<CleanupMode, CleanupModeScan> = emptyMap(),
    val isDeleting: Boolean = false,
    val deleteStatus: String = "",
    val selectedDriveRoot: String? = null,
    val showDeleteConfirm: Boolean = false,
    val resultMessage: String? = null,
    val resultIsError: Boolean = false
) {
    private val currentItems: List<CleanupItem>
        get() = when (mode) {
            CleanupMode.LEFTOVER_APPDATA -> leftoverItems
            CleanupMode.EMPTY_FOLDERS -> emptyFolderItems
            CleanupMode.REGISTRY_CLEANING -> registryItems
            CleanupMode.LEFTOVER_DRIVERS -> driverItems
        }

    private val currentScan: CleanupModeScan
        get() = modeScans[mode] ?: CleanupModeScan()

    val isScanning: Boolean
        get() = currentScan.isScanning

    val scanStatus: String
        get() = currentScan.status

    val scanPercent: Int?
        get() = currentScan.percent

    val isAnyScanning: Boolean
        get() = modeScans.values.any { it.isScanning }

    fun modeScan(mode: CleanupMode): CleanupModeScan = modeScans[mode] ?: CleanupModeScan()

    fun itemsFor(mode: CleanupMode): List<CleanupItem> = when (mode) {
        CleanupMode.LEFTOVER_APPDATA -> leftoverItems
        CleanupMode.EMPTY_FOLDERS -> emptyFolderItems
        CleanupMode.REGISTRY_CLEANING -> registryItems
        CleanupMode.LEFTOVER_DRIVERS -> driverItems
    }

    fun withItems(mode: CleanupMode, items: List<CleanupItem>): CleanupUiState = when (mode) {
        CleanupMode.LEFTOVER_APPDATA -> copy(leftoverItems = items)
        CleanupMode.EMPTY_FOLDERS -> copy(emptyFolderItems = items)
        CleanupMode.REGISTRY_CLEANING -> copy(registryItems = items)
        CleanupMode.LEFTOVER_DRIVERS -> copy(driverItems = items)
    }

    val visibleItems: List<CleanupItem>
        get() {
            val tagFiltered = if (safetyFilter == null) {
                currentItems
            } else {
                currentItems.filter { it.safety == safetyFilter }
            }
            val query = filterQuery.trim().lowercase(Locale.ROOT)
            if (query.isBlank()) return tagFiltered
            return tagFiltered.filter { it.searchText.contains(query) }
        }

    val selectedItems: List<CleanupItem>
        get() = currentItems.filter { it.id in selectedIds }

    val selectedCount: Int
        get() = selectedItems.size

    val selectedSizeBytes: Long
        get() = selectedItems.sumOf { it.sizeBytes }

    val selectedUnsafeCount: Int
        get() = selectedItems.count { it.safety != CleanupSafety.SAFE }

    val currentItemCount: Int
        get() = currentItems.size

    val safeCount: Int
        get() = currentItems.count { it.safety == CleanupSafety.SAFE }

    val recentlyUsedCount: Int
        get() = currentItems.count { it.safety == CleanupSafety.RECENTLY_USED }

    val inUseCount: Int
        get() = currentItems.count { it.safety == CleanupSafety.IN_USE }

    val totalSizeBytes: Long
        get() = currentItems.sumOf { it.sizeBytes }

    val isAllVisibleSelected: Boolean
        get() = visibleItems.isNotEmpty() && visibleItems.all { it.id in selectedIds }

    val hasScannedCurrentMode: Boolean
        get() = currentScan.hasScanned

    val badgeCount: Int?
        get() = if (modeScans.values.any { it.hasScanned }) {
            leftoverItems.size + emptyFolderItems.size + registryItems.size + driverItems.size
        } else {
            null
        }
}
