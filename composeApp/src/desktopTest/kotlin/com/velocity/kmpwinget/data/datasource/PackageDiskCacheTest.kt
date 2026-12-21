package com.velocity.kmpwinget.data.datasource

import com.velocity.kmpwinget.domain.model.Package
import com.velocity.kmpwinget.domain.model.PackageSource
import com.velocity.kmpwinget.domain.model.PackageUpdatePlan
import com.velocity.kmpwinget.domain.model.PackageUpdateSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PackageDiskCacheTest {

    private val sample = Package(
        id = "MSIX\\4DF9E0F8.Netflix_7.0.8.0_neutral__mcm4njqhnhss8",
        name = "Netflix",
        version = "7.0.8.0",
        availableVersion = "7.1.0.0",
        source = PackageSource.MSSTORE,
        publisher = "Netflix, Inc.",
        description = "Streaming",
        installDate = "20260101",
        estimatedSize = "120 MB",
        matchedWingetId = "9WZDNCRFJ3TJ",
        iconPath = """C:\Program Files\WindowsApps\Netflix\logo.png""",
        uninstallString = "MsiExec.exe /X{0000}",
        quietUninstallString = "MsiExec.exe /X{0000} /qn",
        installLocation = """C:\Program Files\Netflix""",
        updatePlan = PackageUpdatePlan(
            source = PackageUpdateSource.WINGET_SILENT,
            targetId = "9WZDNCRFJ3TJ",
            wingetVerb = "upgrade",
            executablePath = null,
            scoopAppName = null,
            reason = "Prepared WinGet upgrade"
        )
    )

    @Test
    fun `payload round-trips every cached package field`() {
        val decoded = PackageDiskCache.decodePayload(
            PackageDiskCache.encodePayload(listOf(sample))
        )

        assertEquals(1, decoded.size)
        assertEquals(sample, decoded.single())
    }

    @Test
    fun `payload rejects stale or foreign caches`() {
        val now = System.currentTimeMillis()
        val text = PackageDiskCache.encodePayload(listOf(sample), savedAt = now)

        assertTrue(PackageDiskCache.decodePayload(text, now = now + 25L * 60 * 60 * 1000).isEmpty())
        assertTrue(PackageDiskCache.decodePayload("not json").isEmpty())
        assertTrue(
            PackageDiskCache.decodePayload(
                text.replace("\"schema\":1", "\"schema\":2"),
                now = now
            ).isEmpty()
        )
    }
}
