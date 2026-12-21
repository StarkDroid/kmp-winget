package com.velocity.kmpwinget.viewmodel

import com.velocity.kmpwinget.domain.model.CleanupMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CleanupUiStateTest {

    @Test
    fun `scan progress is projected from the active mode`() {
        val state = CleanupUiState(
            mode = CleanupMode.LEFTOVER_APPDATA,
            modeScans = mapOf(
                CleanupMode.LEFTOVER_APPDATA to CleanupModeScan(
                    isScanning = true,
                    status = "app data",
                    percent = 10
                ),
                CleanupMode.EMPTY_FOLDERS to CleanupModeScan(
                    isScanning = true,
                    status = "empty folders",
                    percent = 20
                )
            )
        )

        assertTrue(state.isScanning)
        assertTrue(state.isAnyScanning)
        assertEquals("app data", state.scanStatus)
        assertEquals(10, state.scanPercent)

        val switched = state.copy(mode = CleanupMode.EMPTY_FOLDERS)
        assertTrue(switched.isScanning)
        assertEquals("empty folders", switched.scanStatus)
        assertEquals(20, switched.scanPercent)
    }

    @Test
    fun `switching mode does not clear other mode scans`() {
        val state = CleanupUiState(
            mode = CleanupMode.REGISTRY_CLEANING,
            modeScans = mapOf(
                CleanupMode.LEFTOVER_APPDATA to CleanupModeScan(isScanning = true, percent = 40)
            )
        )

        assertFalse(state.isScanning)
        assertNull(state.scanPercent)
        assertTrue(state.modeScan(CleanupMode.LEFTOVER_APPDATA).isScanning)
        assertEquals(40, state.modeScan(CleanupMode.LEFTOVER_APPDATA).percent)
    }

    @Test
    fun `scanned flags and badge count aggregate across modes`() {
        val state = CleanupUiState(
            modeScans = mapOf(
                CleanupMode.LEFTOVER_APPDATA to CleanupModeScan(hasScanned = true),
                CleanupMode.REGISTRY_CLEANING to CleanupModeScan(hasScanned = true)
            )
        )

        assertTrue(state.copy(mode = CleanupMode.LEFTOVER_APPDATA).hasScannedCurrentMode)
        assertTrue(state.copy(mode = CleanupMode.REGISTRY_CLEANING).hasScannedCurrentMode)
        assertFalse(state.copy(mode = CleanupMode.EMPTY_FOLDERS).hasScannedCurrentMode)
        assertEquals(0, state.badgeCount)

        val unscanned = CleanupUiState()
        assertNull(unscanned.badgeCount)
    }
}
