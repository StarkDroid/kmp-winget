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
        val pkg = Package(
            id = "ARP\\Machine\\X86\\WebStorm 2024.3.5",
            name = "WebStorm 2024.3.5",
            version = "243.26053.12",
            source = PackageSource.LOCAL,
            publisher = "JetBrains s.r.o.",
            installLocation = "C:\\Program Files\\JetBrains\\WebStorm 2024.3.5",
            uninstallString = "C:\\Program Files\\JetBrains\\WebStorm 2024.3.5\\bin\\Uninstall.exe"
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
    fun `Toolbox entries without an uninstall command recommend force remove`() {
        val pkg = Package(
            id = "ARP\\User\\X64\\JetBrains Toolbox (IDEA-U) 71c3e366-6d9d-4738-8488-d6629bbba6b1",
            name = "IntelliJ IDEA",
            version = "2026.1.4",
            source = PackageSource.LOCAL,
            publisher = "JetBrains s.r.o.",
            installLocation = "C:\\Users\\gamer\\AppData\\Local\\Programs\\IntelliJ IDEA Ultimate"
        )

        val assessment = NativeUninstaller.assessPackage(pkg, listOf(pkg))
        assertEquals(UninstallSupport.TOOLBOX_MANAGED, assessment.support)
        assertTrue(assessment.forceRemoveRecommended)
        assertTrue(assessment.canForceRemove)
        assertTrue(assessment.summary.contains("JetBrains Toolbox"))
    }

    @Test
    fun `merged package with Toolbox and stale entries is Toolbox managed`() {
        val toolbox = Package(
            id = "ARP\\User\\JetBrains Toolbox (WebStorm) fbac2c5f-95a5-49e1-aed1-33cf0b901386",
            name = "WebStorm",
            version = "2026.1.4",
            source = PackageSource.LOCAL,
            publisher = "JetBrains s.r.o.",
            installLocation = "C:\\Users\\gamer\\AppData\\Local\\Programs\\WebStorm"
        )
        val ghost = Package(
            id = "ARP\\Machine\\X86\\WebStorm 2024.3.5",
            name = "WebStorm 2024.3.5",
            version = "243.26053.12",
            source = PackageSource.LOCAL,
            publisher = "JetBrains s.r.o.",
            installLocation = "C:\\Program Files\\JetBrains\\WebStorm 2024.3.5",
            uninstallString = "C:\\Program Files\\JetBrains\\WebStorm 2024.3.5\\bin\\Uninstall.exe"
        )
        val merged = Package(
            id = "JetBrains.WebStorm",
            name = "WebStorm 2024.3.5",
            version = "243.26053.12",
            source = PackageSource.WINGET,
            publisher = "JetBrains s.r.o.",
            installLocation = toolbox.installLocation,
            uninstallString = ghost.uninstallString
        )

        val assessment = NativeUninstaller.assessPackage(merged, listOf(toolbox, ghost))
        assertEquals(UninstallSupport.TOOLBOX_MANAGED, assessment.support)
        assertTrue(assessment.forceRemoveRecommended)
        assertTrue(assessment.canForceRemove)
        assertEquals(UninstallSupport.STALE_REGISTRATION, NativeUninstaller.assessSingle(ghost).support)
        assertEquals(UninstallSupport.TOOLBOX_MANAGED, NativeUninstaller.assessSingle(toolbox).support)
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
            "ARP\\User\\X64\\JetBrains Toolbox (IDEA-U) 71c3e366"
        )
        assertEquals("HKCU", userTarget?.hiveArgument)
        assertEquals(
            "Software\\Microsoft\\Windows\\CurrentVersion\\Uninstall",
            userTarget?.basePath
        )
        assertEquals("JetBrains Toolbox (IDEA-U) 71c3e366", userTarget?.subKey)

        val machineTarget = NativeUninstaller.registryTargetFor(
            "ARP\\Machine\\X86\\WebStorm 2024.3.5"
        )
        assertEquals("HKLM", machineTarget?.hiveArgument)
        assertEquals(
            "SOFTWARE\\WOW6432Node\\Microsoft\\Windows\\CurrentVersion\\Uninstall",
            machineTarget?.basePath
        )
        assertEquals("WebStorm 2024.3.5", machineTarget?.subKey)
    }
}
