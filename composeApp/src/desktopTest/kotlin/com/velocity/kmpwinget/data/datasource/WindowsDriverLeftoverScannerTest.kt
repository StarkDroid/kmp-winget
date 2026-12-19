package com.velocity.kmpwinget.data.datasource

import com.velocity.kmpwinget.domain.model.CleanupSafety
import com.velocity.kmpwinget.domain.model.DriverPackage
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WindowsDriverLeftoverScannerTest {

    private fun device(
        instanceId: String,
        status: String,
        driverName: String = "oem70.inf"
    ) = WindowsDriverLeftoverScanner.BoundDevice(
        instanceId = instanceId,
        description = "Test device",
        status = status,
        driverName = driverName
    )

    @Test
    fun `parseDeviceDrivers reads the bound driver and ignores the matching driver list`() {
        val lines = listOf(
            "Microsoft PnP Utility",
            "",
            "Instance ID:                ROOT\\MEDIA\\0001",
            "Device Description:         VB-Audio Virtual Cable",
            "Class Name:                 MEDIA",
            "Manufacturer Name:          VB-Audio Software",
            "Status:                     Started",
            "Driver Name:                oem70.inf",
            "Matching Drivers:",
            "    Driver Name:            oem70.inf",
            "    Provider Name:          VB-Audio Software",
            "",
            "Instance ID:                USB\\VID_1532&PID_008A\\7&de77905&0&0001",
            "Device Description:         Razer Viper Mini",
            "Status:                     Disconnected",
            "Driver Name:                oem8.inf",
            "Matching Drivers:",
            "    Driver Name:            input.inf",
            "",
            "Instance ID:                ACPI\\PNP0A08\\1",
            "Device Description:         PCI Express Root Port",
            "Status:                     Started"
        )

        val devices = WindowsDriverLeftoverScanner.parseDeviceDrivers(lines)

        assertEquals(2, devices.size)
        assertEquals("ROOT\\MEDIA\\0001", devices[0].instanceId)
        assertEquals("Started", devices[0].status)
        assertEquals("oem70.inf", devices[0].driverName)
        assertTrue(devices[0].isVirtual)
        assertTrue(devices[0].isPresent)
        assertEquals("oem8.inf", devices[1].driverName)
        assertFalse(devices[1].isPresent)
    }

    @Test
    fun `groupDevicesByDriver keeps only Driver Store packages`() {
        val grouped = WindowsDriverLeftoverScanner.groupDevicesByDriver(
            listOf(
                device("ROOT\\MEDIA\\0001", "Started", "oem70.inf"),
                device("ROOT\\MEDIA\\0002", "Started", "OEM70.INF"),
                device("HID\\VID_1532", "Started", "oem125.inf"),
                device("PCI\\VEN_8086", "Started", "display.inf")
            )
        )

        assertEquals(2, grouped.size)
        assertEquals(2, grouped["oem70.inf"]?.size)
        assertEquals(1, grouped["oem125.inf"]?.size)
        assertNull(grouped["display.inf"])
    }

    @Test
    fun `provider matcher ignores unrelated apps and generic audio tokens`() {
        val matcher = WindowsDriverLeftoverScanner.ProviderOwnershipMatcher(
            listOf("Realtek Audio Console", "Realtek Semiconductor Corp.")
        )

        assertFalse(matcher.isOwned("VB-Audio Software"))
        assertTrue(matcher.isOwned("Realtek Semiconductor Corp."))
    }

    @Test
    fun `provider matcher recognises vendor brands`() {
        val matcher = WindowsDriverLeftoverScanner.ProviderOwnershipMatcher(
            listOf("Razer Synapse", "NVIDIA app", "AMD Ryzen Master", "Microsoft Corporation")
        )

        assertTrue(matcher.isOwned("Razer Inc"))
        assertTrue(matcher.isOwned("NVIDIA"))
        assertTrue(matcher.isOwned("AMD"))
        assertFalse(matcher.isOwned("Elgato Systems"))
    }

    @Test
    fun `assessDriverLeftover skips Microsoft and owned providers`() {
        assertNull(
            WindowsDriverLeftoverScanner.assessDriverLeftover(
                providerName = "Microsoft",
                signerName = "Microsoft Windows",
                devices = listOf(device("ROOT\\MEDIA\\0001", "Started")),
                isProviderOwned = { false }
            )
        )
        assertNull(
            WindowsDriverLeftoverScanner.assessDriverLeftover(
                providerName = "Razer Inc",
                signerName = "Microsoft Windows Hardware Compatibility Publisher",
                devices = listOf(device("ROOT\\MEDIA\\0001", "Started")),
                isProviderOwned = { true }
            )
        )
    }

    @Test
    fun `assessDriverLeftover scores unused old packages safe`() {
        val assessment = WindowsDriverLeftoverScanner.assessDriverLeftover(
            providerName = "VB-Audio Software",
            signerName = "Microsoft Windows Hardware Compatibility Publisher",
            devices = emptyList(),
            isProviderOwned = { false },
            packageAgeDays = 120L
        )

        assertEquals(CleanupSafety.SAFE, assessment?.safety)
    }

    @Test
    fun `assessDriverLeftover asks for review when an unused package is recent`() {
        val assessment = WindowsDriverLeftoverScanner.assessDriverLeftover(
            providerName = "VB-Audio Software",
            signerName = null,
            devices = emptyList(),
            isProviderOwned = { false },
            packageAgeDays = 5L
        )

        assertEquals(CleanupSafety.RECENTLY_USED, assessment?.safety)
    }

    @Test
    fun `buildDriverItems merges oem packages that share one repository folder`() {
        val sharedFolder = File("C:\\Windows\\System32\\DriverStore\\FileRepository\\android_winusb.inf_amd64_test")
        fun candidate(publishedName: String, provider: String, device: String) =
            WindowsDriverLeftoverScanner.DriverCandidate(
                driver = DriverPackage(
                    publishedName = publishedName,
                    originalName = "android_winusb.inf",
                    providerName = provider,
                    className = "AndroidUsbDeviceClass",
                    driverDate = "08/28/2016",
                    driverVersion = "11.0.0.0"
                ),
                assessment = WindowsDriverLeftoverScanner.DriverAssessment(
                    safety = CleanupSafety.SAFE,
                    reason = "No device instance or installed application references this driver package."
                ),
                folder = sharedFolder,
                deviceInstanceIds = listOf(device),
                residualRegistryKeys = emptyList()
            )

        val items = WindowsDriverLeftoverScanner.buildDriverItems(
            listOf(
                candidate("oem81.inf", "Xiaomi Technology, Inc.", "USB\\VID_2717&PID_FF48\\1"),
                candidate("oem95.inf", "LeMobile", "USB\\VID_2B4C&PID_FF48\\2"),
                candidate("oem84.inf", "MediaTek", "USB\\VID_0E8D&PID_201D\\3")
            )
        )

        assertEquals(1, items.size)
        assertEquals(listOf("oem81.inf", "oem95.inf", "oem84.inf"), items.single().driverTarget?.publishedNames)
        assertEquals(3, items.single().driverTarget?.deviceInstanceIds?.size)
        assertEquals(sharedFolder.absolutePath, items.single().path)
    }

    @Test
    fun `assessDriverLeftover scores active virtual devices as in use`() {
        val assessment = WindowsDriverLeftoverScanner.assessDriverLeftover(
            providerName = "VB-Audio Software",
            signerName = null,
            devices = listOf(device("ROOT\\MEDIA\\0001", "Started")),
            isProviderOwned = { false }
        )

        assertEquals(CleanupSafety.IN_USE, assessment?.safety)
    }

    @Test
    fun `assessDriverLeftover scores disconnected devices as recently used`() {
        val assessment = WindowsDriverLeftoverScanner.assessDriverLeftover(
            providerName = "VB-Audio Software",
            signerName = null,
            devices = listOf(device("USB\\VID_1532&PID_008A\\1", "Disconnected")),
            isProviderOwned = { false }
        )

        assertEquals(CleanupSafety.RECENTLY_USED, assessment?.safety)
    }

    @Test
    fun `assessDriverLeftover skips drivers attached to real hardware`() {
        assertNull(
            WindowsDriverLeftoverScanner.assessDriverLeftover(
                providerName = "VB-Audio Software",
                signerName = null,
                devices = listOf(device("PCI\\VEN_8086&DEV_1234", "Started")),
                isProviderOwned = { false }
            )
        )
    }

    @Test
    fun `isMicrosoftProvider does not treat WHQL signing as a Microsoft driver`() {
        assertTrue(
            WindowsDriverLeftoverScanner.isMicrosoftProvider(
                "Microsoft Corporation", "Microsoft Windows"
            )
        )
        assertFalse(
            WindowsDriverLeftoverScanner.isMicrosoftProvider(
                "VB-Audio Software", "Microsoft Windows Hardware Compatibility Publisher"
            )
        )
    }

    @Test
    fun `resolveDriverImagePath normalises service image paths`() {
        val systemRoot = "C:\\Windows"

        assertEquals(
            "C:\\Windows\\System32\\DriverStore\\FileRepository\\vbmmecable64_win10.inf_amd64_9ed1e8995f3f9e21\\vbaudio_cable64_win10.sys",
            WindowsDriverLeftoverScanner.resolveDriverImagePath(
                "\\SystemRoot\\System32\\DriverStore\\FileRepository\\vbmmecable64_win10.inf_amd64_9ed1e8995f3f9e21\\vbaudio_cable64_win10.sys",
                systemRoot
            )
        )
        assertEquals(
            "C:\\Windows\\System32\\drivers\\legacy.sys",
            WindowsDriverLeftoverScanner.resolveDriverImagePath(
                "\\??\\C:\\Windows\\System32\\drivers\\legacy.sys", systemRoot
            )
        )
        assertNull(
            WindowsDriverLeftoverScanner.resolveDriverImagePath(
                "C:\\Windows\\System32\\svchost.exe -k netsvcs", systemRoot
            )
        )
    }

    @Test
    fun `isStaleDriverService only flags missing sys files`() {
        val imagePath = "\\SystemRoot\\System32\\drivers\\orphan.sys"

        assertTrue(
            WindowsDriverLeftoverScanner.isStaleDriverService(
                imagePath, "C:\\Windows", fileExists = { false }
            )
        )
        assertFalse(
            WindowsDriverLeftoverScanner.isStaleDriverService(
                imagePath, "C:\\Windows", fileExists = { true }
            )
        )
        assertFalse(
            WindowsDriverLeftoverScanner.isStaleDriverService(
                "C:\\Windows\\System32\\svchost.exe -k netsvcs", "C:\\Windows", fileExists = { false }
            )
        )
    }

    @Test
    fun `findRepositoryFolder matches the published INF folder`() {
        val root = File(System.getProperty("java.io.tmpdir"), "kmpwinget-driver-test-${System.nanoTime()}")
        val folder = File(root, "vbmmecable64_win10.inf_amd64_9ed1e8995f3f9e21")
        assertTrue(folder.mkdirs())
        try {
            assertEquals(
                folder.absolutePath,
                WindowsDriverLeftoverScanner.findRepositoryFolder(
                    root, "vbmmecable64_win10.inf"
                )?.absolutePath
            )
            assertNull(WindowsDriverLeftoverScanner.findRepositoryFolder(root, "other.inf"))
        } finally {
            root.deleteRecursively()
        }
    }
}
