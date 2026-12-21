package com.velocity.kmpwinget.platform

import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WindowsIconLoaderTest {

    private fun isWindows(): Boolean =
        System.getProperty("os.name").orEmpty().startsWith("Windows", ignoreCase = true)

    @Test
    fun `loads a native icon for a system executable`() = runBlocking {
        if (!isWindows()) return@runBlocking
        val notepad = File(System.getenv("SystemRoot") ?: "C:\\Windows", "System32\\notepad.exe")
        if (!notepad.exists()) return@runBlocking

        val icon = WindowsIconLoader.loadIcon(notepad.absolutePath)

        assertNotNull(icon)
        assertTrue(icon.width >= 32 && icon.height >= 32)
    }

    @Test
    fun `parseIconReference keeps the resource index`() {
        assertEquals(
            WindowsIconLoader.IconReference("""C:\Vendor\app.exe""", 0),
            WindowsIconLoader.parseIconReference("""C:\Vendor\app.exe""")
        )
        assertEquals(
            WindowsIconLoader.IconReference("""C:\Vendor\app.dll""", -5),
            WindowsIconLoader.parseIconReference("""C:\Vendor\app.dll,-5""")
        )
        assertEquals(
            WindowsIconLoader.IconReference("""C:\Program Files\Vendor\App\app.exe""", 2),
            WindowsIconLoader.parseIconReference("\"C:\\Program Files\\Vendor\\App\\app.exe\",2")
        )
        assertNull(WindowsIconLoader.parseIconReference(""))
    }

    @Test
    fun `reads product name from an executable`() {
        if (!isWindows()) return
        val notepad = File(System.getenv("SystemRoot") ?: "C:\\Windows", "System32\\notepad.exe")
        if (!notepad.exists()) return

        assertTrue(WindowsFileVersionInfo.readProductNames(notepad).isNotEmpty())
    }

    @Test
    fun `returns null for a missing icon path`() = runBlocking {
        assertNull(WindowsIconLoader.loadIcon(File("missing-icon-loader-test.exe").absolutePath))
        assertNull(WindowsIconLoader.loadIcon(null))
    }
}
