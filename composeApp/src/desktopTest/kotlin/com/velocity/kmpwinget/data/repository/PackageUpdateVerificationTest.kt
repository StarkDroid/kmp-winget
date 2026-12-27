package com.velocity.kmpwinget.data.repository

import com.velocity.kmpwinget.data.datasource.MsixInstallationDetector
import com.velocity.kmpwinget.domain.model.Package
import com.velocity.kmpwinget.domain.model.PackageSource
import com.velocity.kmpwinget.domain.model.PackageUpdatePlan
import com.velocity.kmpwinget.domain.model.PackageUpdateSource
import com.velocity.kmpwinget.domain.service.PackageDeduplicator
import com.velocity.kmpwinget.domain.service.PackageUpdatePlanner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PackageUpdateVerificationTest {

    @Test
    fun `AMD Cloud Edition case is not reported as updated`() {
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
    fun `installer technology mismatch is recognized in winget output`() {
        assertTrue(
            isInstallerTechnologyMismatch(
                "A newer version was found, but the install technology is different from the current version installed."
            )
        )
        assertFalse(isInstallerTechnologyMismatch("Successfully installed"))
    }

    @Test
    fun `confident match rejects product variants like Cloud Edition`() {
        assertFalse(isConfidentNameMatch("AMD Software", "AMD Software: Cloud Edition"))
        assertTrue(isConfidentNameMatch("Git", "Git"))
        assertTrue(isConfidentNameMatch("7-Zip 26.06 (x64)", "7-Zip"))
        assertTrue(isConfidentNameMatch("Python 3.11.0 (64-bit)", "Python 3.11.9"))
        assertTrue(isConfidentNameMatch("Go Programming Language amd64 go1.27.0", "Go Programming Language"))
        assertTrue(isConfidentNameMatch("Visual Studio Build Tools 2022", "Visual Studio BuildTools 2022"))
        assertTrue(isConfidentNameMatch("Inno Setup version 6.7.1", "Inno Setup 6"))
        assertTrue(isConfidentNameMatch("Shutter Encoder (64bit)", "Shutter Encoder"))
        assertFalse(isConfidentNameMatch("Python 3.11.0 (64-bit)", "Python 3.13.1"))
        assertFalse(isConfidentNameMatch("Discord", "Discord Canary"))
    }

    private fun pkg(
        id: String,
        source: PackageSource,
        matchedWingetId: String? = null,
        installLocation: String? = null,
        name: String = "Sample"
    ) = Package(
        id = id,
        name = name,
        version = "1.0",
        source = source,
        matchedWingetId = matchedWingetId,
        installLocation = installLocation
    )

    @Test
    fun `planner chooses winget upgrade for exact identities`() {
        val git = PackageUpdatePlanner.plan(
            pkg("Git.Git", PackageSource.WINGET, name = "Git"),
            catalogName = "Git"
        )
        assertEquals(PackageUpdateSource.WINGET_SILENT, git.source)
        assertEquals("Git.Git", git.targetId)
        assertEquals("upgrade", git.wingetVerb)

        val store = PackageUpdatePlanner.plan(pkg("9NBLGGH4NNS1", PackageSource.MSSTORE))
        assertEquals(PackageUpdateSource.WINGET_SILENT, store.source)
        assertEquals("9NBLGGH4NNS1", store.targetId)
        assertEquals("upgrade", store.wingetVerb)
    }

    @Test
    fun `planner switches mismatched winget identity to vendor installer`() {
        val vendorPath = """C:\Program Files\AMD\CIM\BIN64\RadeonInstaller.exe"""
        val amd = Package(
            id = "AMD.AMDSoftwareCloudEdition",
            name = "AMD Software",
            version = "19.10.36",
            availableVersion = "23.Q3",
            source = PackageSource.WINGET,
            installLocation = """C:\Program Files\AMD\CIM\BIN64""",
            uninstallString = """"$vendorPath" /EXPRESS_UNINSTALL"""
        )
        val plan = PackageUpdatePlanner.plan(
            pkg = amd,
            catalogName = "AMD Software: Cloud Edition",
            vendorExecutable = vendorPath
        )
        assertEquals(PackageUpdateSource.VENDOR_INTERACTIVE, plan.source)
        assertEquals(vendorPath, plan.executablePath)
        assertNull(plan.targetId)
        assertNull(plan.wingetVerb)
    }

    @Test
    fun `planner installs confident local winget matches directly`() {
        val plan = PackageUpdatePlanner.plan(
            pkg("ARP\\User\\Git", PackageSource.LOCAL, matchedWingetId = "Git.Git")
        )
        assertEquals(PackageUpdateSource.WINGET_SILENT, plan.source)
        assertEquals("Git.Git", plan.targetId)
        assertEquals("install", plan.wingetVerb)
    }

    @Test
    fun `planner prefers vendor installer for unmatched local packages`() {
        val plan = PackageUpdatePlanner.plan(
            pkg("ARP\\Machine\\X64\\AMD Software", PackageSource.LOCAL),
            vendorExecutable = """C:\Program Files\AMD\CIM\BIN64\RadeonInstaller.exe"""
        )
        assertEquals(PackageUpdateSource.VENDOR_INTERACTIVE, plan.source)
        assertEquals("""C:\Program Files\AMD\CIM\BIN64\RadeonInstaller.exe""", plan.executablePath)
    }

    @Test
    fun `planner falls back to interactive winget install without vendor installer`() {
        val plan = PackageUpdatePlanner.plan(pkg("ARP\\Machine\\X64\\AMD Software", PackageSource.LOCAL))
        assertEquals(PackageUpdateSource.WINGET_INTERACTIVE, plan.source)
        assertNull(plan.targetId)
        assertEquals("install", plan.wingetVerb)
    }

    @Test
    fun `deduplication preserves the prepared update plan`() {
        val plan = PackageUpdatePlan(
            source = PackageUpdateSource.VENDOR_INTERACTIVE,
            executablePath = """C:\Program Files\AMD\CIM\BIN64\RadeonInstaller.exe""",
            reason = "Prepared vendor method"
        )
        val winget = Package(
            id = "AMD.AMDSoftwareCloudEdition",
            name = "AMD Software",
            version = "19.10.36",
            availableVersion = "23.Q3",
            source = PackageSource.WINGET,
            updatePlan = plan
        )
        val local = Package(
            id = "ARP\\Machine\\X64\\AMD Catalyst Install Manager",
            name = "AMD Software",
            version = "19.10.36",
            source = PackageSource.LOCAL,
            uninstallString = """"C:\Program Files\AMD\CIM\BIN64\RadeonInstaller.exe" /EXPRESS_UNINSTALL"""
        )

        val merged = PackageDeduplicator.deduplicate(listOf(winget, local)).single()
        assertEquals(plan, merged.updatePlan)
        assertEquals("AMD.AMDSoftwareCloudEdition", merged.id)
    }

    @Test
    fun `planner replaces MSIX install when winget catalog uses a different installer`() {
        val localSend = pkg("LocalSend.LocalSend", PackageSource.WINGET, name = "LocalSend")
            .copy(availableVersion = "1.19.1")

        val replace = PackageUpdatePlanner.plan(
            pkg = localSend,
            catalogName = "LocalSend",
            installedAsMsix = true,
            catalogInstallerType = "inno"
        )
        assertEquals(PackageUpdateSource.WINGET_REPLACE, replace.source)
        assertEquals("LocalSend.LocalSend", replace.targetId)
        assertEquals("install", replace.wingetVerb)
        assertEquals("winget replace", replace.description)

        val sameTech = PackageUpdatePlanner.plan(
            pkg = localSend,
            catalogName = "LocalSend",
            installedAsMsix = true,
            catalogInstallerType = "msix"
        )
        assertEquals(PackageUpdateSource.WINGET_SILENT, sameTech.source)
        assertEquals("upgrade", sameTech.wingetVerb)

        val unknownTech = PackageUpdatePlanner.plan(
            pkg = localSend,
            catalogName = "LocalSend",
            installedAsMsix = true,
            catalogInstallerType = null
        )
        assertEquals(PackageUpdateSource.WINGET_SILENT, unknownTech.source)
    }

    @Test
    fun `MSIX detector ignores helper packages and matches the main package`() {
        assertFalse(
            MsixInstallationDetector.isInstalledAsMsix(
                installedNames = setOf("LocalSend MSIX Helper"),
                pkgName = "LocalSend",
                catalogName = "LocalSend"
            )
        )
        assertTrue(
            MsixInstallationDetector.isInstalledAsMsix(
                installedNames = setOf("LocalSend"),
                pkgName = "LocalSend",
                catalogName = "LocalSend"
            )
        )
        assertTrue(
            MsixInstallationDetector.isInstalledAsMsix(
                installedNames = setOf("LocalSend version 1.14.0.0"),
                pkgName = "LocalSend version 1.14.0.0",
                catalogName = "LocalSend"
            )
        )
        assertFalse(
            MsixInstallationDetector.isInstalledAsMsix(
                installedNames = emptySet(),
                pkgName = "LocalSend",
                catalogName = "LocalSend"
            )
        )
    }

    @Test
    fun `planner uses scoop for scoop-managed installs`() {
        val plan = PackageUpdatePlanner.plan(
            pkg(
                "ARP\\User\\SomeApp",
                PackageSource.LOCAL,
                installLocation = """C:\Users\me\scoop\apps\someapp\1.0"""
            ),
            scoopAppName = "someapp",
            scoopScript = """C:\Users\me\scoop\apps\scoop\current\bin\scoop.ps1"""
        )
        assertEquals(PackageUpdateSource.SCOOP, plan.source)
        assertEquals("someapp", plan.scoopAppName)
        assertEquals("""C:\Users\me\scoop\apps\scoop\current\bin\scoop.ps1""", plan.executablePath)
    }
}
