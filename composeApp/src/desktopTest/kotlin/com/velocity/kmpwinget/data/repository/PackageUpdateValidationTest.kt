package com.velocity.kmpwinget.data.repository

import com.velocity.kmpwinget.domain.model.Package
import com.velocity.kmpwinget.domain.model.PackageSource
import com.velocity.kmpwinget.domain.service.PackageUpdateValidator
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PackageUpdateValidationTest {

    private fun updatePackage(
        name: String = "Sample Launcher",
        version: String = "0.135.0",
        availableVersion: String = "1.3.210.0"
    ) = Package(
        id = "Sample.Launcher",
        name = name,
        version = version,
        availableVersion = availableVersion,
        source = PackageSource.WINGET
    )

    @Test
    fun `catalog false positive warning rejects update even with a vendor executable`() {
        val pkg = updatePackage()
        val result = PackageUpdateValidator.validate(
            pkg = pkg,
            catalogName = "Sample Launcher (Legacy)",
            catalogVersion = "1.3.210.0",
            catalogDescription = "Winget lists this legacy version as being an update for the new preview launcher. " +
                "Such a listing is a false positive.",
            vendorExecutable = """C:\Program Files\Sample\SampleSetup.exe"""
        )
        assertFalse(result.accepted)
    }

    @Test
    fun `false positive detector ignores ordinary descriptions`() {
        assertTrue(
            PackageUpdateValidator.isFalsePositiveListing(
                "As of today, the CLI lists this legacy build as an update. Such a listing is a false positive."
            )
        )
        assertTrue(PackageUpdateValidator.isFalsePositiveListing("This package is not a valid update for the preview."))
        assertFalse(PackageUpdateValidator.isFalsePositiveListing("Includes an update channel and automatic checks."))
        assertFalse(PackageUpdateValidator.isFalsePositiveListing(null))
    }

    @Test
    fun `catalog identity mismatch requires a vendor updater`() {
        val pkg = updatePackage()
        val withoutVendor = PackageUpdateValidator.validate(
            pkg = pkg,
            catalogName = "Sample Launcher (Legacy)",
            catalogVersion = "1.3.210.0",
            catalogDescription = null,
            vendorExecutable = null
        )
        assertFalse(withoutVendor.accepted)

        val withVendor = PackageUpdateValidator.validate(
            pkg = pkg,
            catalogName = "Sample Launcher (Legacy)",
            catalogVersion = "1.3.210.0",
            catalogDescription = null,
            vendorExecutable = """C:\Program Files\Sample\SampleUpdater.exe"""
        )
        assertTrue(withVendor.accepted)
        assertTrue(withVendor.usesVendorFallback)
    }

    @Test
    fun `catalog version must be newer than the installed version`() {
        val pkg = updatePackage(version = "2.0.0", availableVersion = "2.1.0")
        val stale = PackageUpdateValidator.validate(
            pkg = pkg,
            catalogName = "Sample Launcher",
            catalogVersion = "2.0.0",
            catalogDescription = null,
            vendorExecutable = null
        )
        assertFalse(stale.accepted)

        val current = PackageUpdateValidator.validate(
            pkg = pkg,
            catalogName = "Sample Launcher",
            catalogVersion = "2.1.0",
            catalogDescription = "Launcher for sample projects.",
            vendorExecutable = null
        )
        assertTrue(current.accepted)
        assertFalse(current.usesVendorFallback)
    }

    @Test
    fun `planner does not prepare a vendor plan without an executable`() {
        val pkg = updatePackage()
        val plan = com.velocity.kmpwinget.domain.service.PackageUpdatePlanner.plan(
            pkg = pkg.copy(availableVersion = "1.3.210.0"),
            catalogName = "Sample Launcher (Legacy)",
            vendorExecutable = null
        )
        assertFalse(plan.source == com.velocity.kmpwinget.domain.model.PackageUpdateSource.VENDOR_INTERACTIVE)
    }
}
