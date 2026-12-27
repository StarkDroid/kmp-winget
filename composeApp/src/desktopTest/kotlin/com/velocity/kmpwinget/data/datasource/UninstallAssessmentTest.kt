package com.velocity.kmpwinget.data.datasource

import com.velocity.kmpwinget.domain.model.Package
import com.velocity.kmpwinget.domain.model.PackageSource
import com.velocity.kmpwinget.domain.model.UninstallSupport
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UninstallAssessmentTest {

    @Test
    fun `stale registration is detected when uninstaller and install folder are missing`() {
        val missing = File(System.getProperty("java.io.tmpdir"), "kmpwinget-missing-app-${System.nanoTime()}")
        val pkg = Package(
            id = "ARP\\Machine\\X86\\Example App 1.0",
            name = "Example App 1.0",
            version = "1.0",
            source = PackageSource.LOCAL,
            publisher = "Example Publisher",
            installLocation = missing.absolutePath,
            uninstallString = File(missing, "uninstall.exe").absolutePath
        )

        val single = NativeUninstaller.assessSingle(pkg)
        assertEquals(UninstallSupport.STALE_REGISTRATION, single.support)
        assertTrue(single.canForceRemove)
        assertFalse(single.forceRemoveRecommended)

        val combined = NativeUninstaller.assessPackage(pkg, listOf(pkg))
        assertEquals(UninstallSupport.STALE_REGISTRATION, combined.support)
        assertTrue(combined.canForceRemove)
    }

    @Test
    fun `entry without an uninstall command or existing folder is stale`() {
        val missing = File(System.getProperty("java.io.tmpdir"), "kmpwinget-missing-app-${System.nanoTime()}")
        val pkg = Package(
            id = "ARP\\User\\X64\\Example Suite",
            name = "Example Suite",
            version = "2026.1",
            source = PackageSource.LOCAL,
            publisher = "Example Publisher",
            installLocation = missing.absolutePath
        )

        val assessment = NativeUninstaller.assessPackage(pkg, listOf(pkg))
        assertEquals(UninstallSupport.STALE_REGISTRATION, assessment.support)
        assertFalse(assessment.forceRemoveRecommended)
        assertTrue(assessment.canForceRemove)
    }

    @Test
    fun `entry without an uninstall command and an existing folder recommends force remove`() {
        val tempDir = Files.createTempDirectory("kmpwinget-uninstall-test").toFile()
        try {
            val pkg = Package(
                id = "ARP\\User\\Example Suite",
                name = "Example Suite",
                version = "2026.1",
                source = PackageSource.LOCAL,
                publisher = "Example Publisher",
                installLocation = tempDir.absolutePath
            )

            val assessment = NativeUninstaller.assessPackage(pkg, listOf(pkg))
            assertEquals(UninstallSupport.NO_UNINSTALLER, assessment.support)
            assertTrue(assessment.forceRemoveRecommended)
            assertTrue(assessment.canForceRemove)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `merged package with a stale entry and a live folder is a broken uninstaller`() {
        val liveDir = Files.createTempDirectory("kmpwinget-uninstall-live").toFile()
        val missingDir = File(System.getProperty("java.io.tmpdir"), "kmpwinget-missing-app-${System.nanoTime()}")
        try {
            val liveEntry = Package(
                id = "ARP\\User\\Example Tool",
                name = "Example Suite",
                version = "2026.1",
                source = PackageSource.LOCAL,
                publisher = "Example Publisher",
                installLocation = liveDir.absolutePath
            )
            val ghost = Package(
                id = "ARP\\Machine\\X86\\Example Suite 1.0",
                name = "Example Suite 1.0",
                version = "1.0",
                source = PackageSource.LOCAL,
                publisher = "Example Publisher",
                installLocation = missingDir.absolutePath,
                uninstallString = File(missingDir, "uninstall.exe").absolutePath
            )
            val merged = Package(
                id = "Example.Suite",
                name = "Example Suite 1.0",
                version = "1.0",
                source = PackageSource.WINGET,
                publisher = "Example Publisher",
                installLocation = liveEntry.installLocation,
                uninstallString = ghost.uninstallString
            )

            val assessment = NativeUninstaller.assessPackage(merged, listOf(liveEntry, ghost))
            assertEquals(UninstallSupport.BROKEN_UNINSTALLER, assessment.support)
            assertTrue(assessment.forceRemoveRecommended)
            assertTrue(assessment.canForceRemove)
            assertEquals(UninstallSupport.STALE_REGISTRATION, NativeUninstaller.assessSingle(ghost).support)
            assertEquals(UninstallSupport.NO_UNINSTALLER, NativeUninstaller.assessSingle(liveEntry).support)
        } finally {
            liveDir.deleteRecursively()
        }
    }

    @Test
    fun `missing uninstaller with an existing install folder is a broken uninstaller`() {
        val tempDir = Files.createTempDirectory("kmpwinget-uninstall-test").toFile()
        try {
            val pkg = Package(
                id = "ARP\\User\\Broken App",
                name = "Broken App",
                version = "1.0",
                source = PackageSource.LOCAL,
                installLocation = tempDir.absolutePath,
                uninstallString = File(tempDir, "missing-uninstaller.exe").absolutePath
            )

            val assessment = NativeUninstaller.assessPackage(pkg, listOf(pkg))
            assertEquals(UninstallSupport.BROKEN_UNINSTALLER, assessment.support)
            assertTrue(assessment.forceRemoveRecommended)
            assertTrue(assessment.canForceRemove)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `registry targets support winget user x64 and machine x86 identifiers`() {
        val userTarget = NativeUninstaller.registryTargetFor(
            "ARP\\User\\X64\\Example Suite 71c3e366"
        )
        assertEquals("HKCU", userTarget?.hiveArgument)
        assertEquals(
            "Software\\Microsoft\\Windows\\CurrentVersion\\Uninstall",
            userTarget?.basePath
        )
        assertEquals("Example Suite 71c3e366", userTarget?.subKey)

        val machineTarget = NativeUninstaller.registryTargetFor(
            "ARP\\Machine\\X86\\Example Suite 1.0"
        )
        assertEquals("HKLM", machineTarget?.hiveArgument)
        assertEquals(
            "SOFTWARE\\WOW6432Node\\Microsoft\\Windows\\CurrentVersion\\Uninstall",
            machineTarget?.basePath
        )
        assertEquals("Example Suite 1.0", machineTarget?.subKey)
    }
}
