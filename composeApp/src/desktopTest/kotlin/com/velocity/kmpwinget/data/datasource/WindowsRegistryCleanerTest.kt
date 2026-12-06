package com.velocity.kmpwinget.data.datasource

import com.velocity.kmpwinget.domain.model.CleanupSafety
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WindowsRegistryCleanerTest {

    @Test
    fun `extractExecutablePath handles quoted paths with arguments`() {
        assertEquals(
            """C:\Program Files\Vendor\App\app.exe""",
            WindowsRegistryCleaner.extractExecutablePath(
                "\"C:\\Program Files\\Vendor\\App\\app.exe\" -background"
            )
        )
    }

    @Test
    fun `extractExecutablePath handles unquoted paths with spaces and arguments`() {
        assertEquals(
            """C:\Program Files\Vendor\App\app.exe""",
            WindowsRegistryCleaner.extractExecutablePath(
                """C:\Program Files\Vendor\App\app.exe -silent"""
            )
        )
    }

    @Test
    fun `extractExecutablePath rejects bare filenames and blank commands`() {
        assertNull(WindowsRegistryCleaner.extractExecutablePath("app.exe -silent"))
        assertNull(WindowsRegistryCleaner.extractExecutablePath(""))
        assertNull(WindowsRegistryCleaner.extractExecutablePath(null))
        assertNull(WindowsRegistryCleaner.extractExecutablePath("notepad"))
    }

    @Test
    fun `expandEnvironmentVariables resolves known variables case-insensitively`() {
        val env = mapOf("ProgramFiles" to """C:\Program Files""")
        assertEquals(
            """C:\Program Files\Vendor\app.exe""",
            WindowsRegistryCleaner.expandEnvironmentVariables(
                """%programfiles%\Vendor\app.exe""", env
            )
        )
        assertEquals(
            """%UNKNOWN_VAR%\app.exe""",
            WindowsRegistryCleaner.expandEnvironmentVariables(
                """%UNKNOWN_VAR%\app.exe""", env
            )
        )
    }

    @Test
    fun `isMsiExecCommand detects installer commands`() {
        assertTrue(
            WindowsRegistryCleaner.isMsiExecCommand(
                "MsiExec.exe /I{12345678-1234-1234-1234-1234567890AB}"
            )
        )
        assertFalse(WindowsRegistryCleaner.isMsiExecCommand("""C:\Vendor\app.exe /uninstall"""))
        assertFalse(WindowsRegistryCleaner.isMsiExecCommand(null))
    }

    @Test
    fun `classifyUninstall does not flag MSI entries with a blank install location`() {
        assertNull(
            WindowsRegistryCleaner.classifyUninstall(
                uninstallCommand = "MsiExec.exe /I{12345678-1234-1234-1234-1234567890AB}",
                installLocation = "",
                installLocationExists = false
            )
        )
        assertEquals(
            CleanupSafety.RECENTLY_USED,
            WindowsRegistryCleaner.classifyUninstall(
                uninstallCommand = "MsiExec.exe /I{12345678-1234-1234-1234-1234567890AB}",
                installLocation = """C:\Missing\Folder""",
                installLocationExists = false
            )?.first
        )
    }

    @Test
    fun `classifyUninstall flags missing uninstallers`() {
        assertEquals(
            CleanupSafety.SAFE,
            WindowsRegistryCleaner.classifyUninstall(
                uninstallCommand = """C:\Missing\Folder\uninstall.exe""",
                installLocation = "",
                installLocationExists = false
            )?.first
        )
        assertEquals(
            CleanupSafety.RECENTLY_USED,
            WindowsRegistryCleaner.classifyUninstall(
                uninstallCommand = """C:\Missing\Folder\uninstall.exe""",
                installLocation = """C:\Existing\Folder""",
                installLocationExists = true
            )?.first
        )
        assertNull(
            WindowsRegistryCleaner.classifyUninstall(
                uninstallCommand = "${System.getProperty("java.home")}\\bin\\java.exe",
                installLocation = "",
                installLocationExists = false
            )
        )
    }
}
