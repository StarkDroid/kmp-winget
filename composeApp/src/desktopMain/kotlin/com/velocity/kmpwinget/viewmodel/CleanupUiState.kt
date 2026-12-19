package com.velocity.kmpwinget.viewmodel

import com.velocity.kmpwinget.domain.model.CleanupItem
import com.velocity.kmpwinget.domain.model.CleanupMode
import com.velocity.kmpwinget.domain.model.CleanupSafety
import java.util.Locale

data class CleanupUiState(
    val mode: CleanupMode = CleanupMode.LEFTOVER_APPDATA,
    val leftoverItems: List<CleanupItem> = emptyList(),
    val emptyFolderItems: List<CleanupItem> = emptyList(),
    val registryItems: List<CleanupItem> = emptyList(),
    val driverItems: List<CleanupItem> = emptyList(),
    val selectedIds: Set<String> = emptySet(),
    val filterQuery: String = "",
    val safetyFilter: CleanupSafety? = null,
    val isScanning: Boolean = false,
    val isDeleting: Boolean = false,
    val scanStatus: String = "",
    val scanPercent: Int? = null,
    val selectedDriveRoot: String? = null,
    val hasScannedLeftovers: Boolean = false,
    val hasScannedEmptyFolders: Boolean = false,
    val hasScannedRegistry: Boolean = false,
    val hasScannedDrivers: Boolean = false,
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
        get() = when (mode) {
            CleanupMode.LEFTOVER_APPDATA -> hasScannedLeftovers
            CleanupMode.EMPTY_FOLDERS -> hasScannedEmptyFolders
            CleanupMode.REGISTRY_CLEANING -> hasScannedRegistry
            CleanupMode.LEFTOVER_DRIVERS -> hasScannedDrivers
        }

    val badgeCount: Int?
        get() = if (hasScannedLeftovers || hasScannedEmptyFolders || hasScannedRegistry || hasScannedDrivers) {
            leftoverItems.size + emptyFolderItems.size + registryItems.size + driverItems.size
        } else {
            null
        }
}
