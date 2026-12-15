package com.velocity.kmpwinget.data.repository

import com.velocity.kmpwinget.domain.model.Package
import com.velocity.kmpwinget.domain.model.PackageSource
import com.velocity.kmpwinget.domain.service.PackageUpdatePlanner
import com.velocity.kmpwinget.domain.service.PackageUpdateSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PackageUpdateVerificationTest {

    @Test
    fun `AMD Cloud Edition case is not reported as updated`() {
        // ARP "AMD Software" 19.10.36 paired with AMD.AMDSoftwareCloudEdition
        // 23.Q3: the Cloud Edition installer can exit cleanly without
        // changing the desktop installation, so verification must reject it.
        assertFalse(isUpgradeVerified("19.10.36", "23.Q3", "19.10.36"))
        assertTrue(isUpgradeVerified("23.Q3", "23.Q3", "19.10.36"))
        assertTrue(isUpgradeVerified("24.1", "23.Q3", "19.10.36"))
    }

    @Test
    fun `verification without an expected version requires an actual change`() {
        assertFalse(isUpgradeVerified("2.47.1", null, "2.47.1"))
        assertTrue(isUpgradeVerified("2.48.0", null, "2.47.1"))
        assertFalse(isUpgradeVerified(null, null, "2.47.1"))
        assertFalse(isUpgradeVerified("Unknown", null, "2.47.1"))
        assertTrue(isUpgradeVerified("1.0", null, ""))
    }

    @Test
    fun `confident match rejects product variants like Cloud Edition`() {
        assertFalse(isConfidentNameMatch("AMD Software", "AMD Software: Cloud Edition"))
        assertTrue(isConfidentNameMatch("Git", "Git"))
        assertTrue(isConfidentNameMatch("7-Zip 26.06 (x64)", "7-Zip"))
        assertTrue(isConfidentNameMatch("Python 3.11.0 (64-bit)", "Python 3.11.9"))
        assertFalse(isConfidentNameMatch("Python 3.11.0 (64-bit)", "Python 3.13.1"))
        assertFalse(isConfidentNameMatch("Discord", "Discord Canary"))
    }

    private fun pkg(
        id: String,
        source: PackageSource,
        matchedWingetId: String? = null,
        installLocation: String? = null
    ) = Package(
        id = id,
        name = "Sample",
        version = "1.0",
        source = source,
        matchedWingetId = matchedWingetId,
        installLocation = installLocation
    )

    @Test
    fun `planner chooses winget for exact identities`() {
        assertEquals(
            listOf(PackageUpdateSource.WINGET_SILENT, PackageUpdateSource.WINGET_INTERACTIVE),
            PackageUpdatePlanner.plan(pkg("Git.Git", PackageSource.WINGET)).sources
        )
        assertEquals(
            listOf(PackageUpdateSource.WINGET_SILENT, PackageUpdateSource.WINGET_INTERACTIVE),
            PackageUpdatePlanner.plan(pkg("9NBLGGH4NNS1", PackageSource.MSSTORE)).sources
        )
    }

    @Test
    fun `planner tries winget then vendor for confidently matched local packages`() {
        val plan = PackageUpdatePlanner.plan(
            pkg("ARP\\User\\Git", PackageSource.LOCAL, matchedWingetId = "Git.Git")
        )
        assertEquals(
            listOf(
                PackageUpdateSource.WINGET_SILENT,
                PackageUpdateSource.WINGET_INTERACTIVE,
                PackageUpdateSource.VENDOR_INTERACTIVE
            ),
            plan.sources
        )
    }

    @Test
    fun `planner tries vendor first for unmatched local packages`() {
        val plan = PackageUpdatePlanner.plan(pkg("ARP\\Machine\\X64\\AMD Software", PackageSource.LOCAL))
        assertEquals(
            listOf(PackageUpdateSource.VENDOR_INTERACTIVE, PackageUpdateSource.WINGET_INTERACTIVE),
            plan.sources
        )
    }

    @Test
    fun `planner uses scoop for scoop-managed installs`() {
        val plan = PackageUpdatePlanner.plan(
            pkg(
                "ARP\\User\\SomeApp",
                PackageSource.LOCAL,
                installLocation = """C:\Users\me\scoop\apps\someapp\1.0"""
            )
        )
        assertEquals(listOf(PackageUpdateSource.SCOOP), plan.sources)
    }
}
