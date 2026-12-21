package com.velocity.kmpwinget.data.datasource

import com.velocity.kmpwinget.platform.WindowsIconLoader
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PackageIconResolverTest {

    @Test
    fun `cleanIconPath strips quotes and icon indexes`() {
        assertEquals(
            """C:\Program Files\Vendor\App\app.exe""",
            WindowsIconLoader.cleanIconPath("\"C:\\Program Files\\Vendor\\App\\app.exe\",0")
        )
        assertEquals(
            """C:\Vendor\app.exe""",
            WindowsIconLoader.cleanIconPath("""C:\Vendor\app.exe,-1""")
        )
        assertEquals(
            """C:\Vendor\app.exe""",
            WindowsIconLoader.cleanIconPath("""  C:\Vendor\app.exe  """)
        )
        assertNull(WindowsIconLoader.cleanIconPath(""))
        assertNull(WindowsIconLoader.cleanIconPath(null))
        assertNull(WindowsIconLoader.cleanIconPath("\"\""))
    }

    @Test
    fun `cleanIconPath expands environment variables`() {
        val programFiles = System.getenv("ProgramFiles")
        val cleaned = WindowsIconLoader.cleanIconPath("""%ProgramFiles%\Vendor\app.exe""")
        if (programFiles != null) {
            assertEquals("""$programFiles\Vendor\app.exe""", cleaned)
        } else {
            assertEquals("""%ProgramFiles%\Vendor\app.exe""", cleaned)
        }
        assertEquals(
            """%NO_SUCH_VARIABLE%\app.exe""",
            WindowsIconLoader.cleanIconPath("""%NO_SUCH_VARIABLE%\app.exe""")
        )
    }

    @Test
    fun `resolveMsixLogo picks the largest unplated logo variant`() {
        val dir = Files.createTempDirectory("msix-logo-test").toFile()
        try {
            File(dir, "Square44x44Logo.targetsize-32.png").createNewFile()
            File(dir, "Square44x44Logo.altform-unplated_targetsize-48.png").createNewFile()
            File(dir, "Square44x44Logo.altform-unplated_targetsize-256.png").createNewFile()
            File(dir, "AppxManifest.xml").writeText(
                "<Package><Properties><Logo>Square44x44Logo.png</Logo></Properties></Package>"
            )

            assertEquals(
                File(dir, "Square44x44Logo.altform-unplated_targetsize-256.png").absolutePath,
                PackageIconResolver.resolveMsixLogo(dir.absolutePath)
            )
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `tokenize drops versions architectures and stopwords`() {
        assertEquals(setOf("git"), PackageIconResolver.tokenize("Git version 2.47.1 (x64)"))
        assertEquals(setOf("zip"), PackageIconResolver.tokenize("7-Zip 26.06 (x64)"))
        assertEquals(
            setOf("microsoft", "visual"),
            PackageIconResolver.tokenize("Microsoft Visual C++ 2015 - 2022")
        )
        assertTrue(PackageIconResolver.tokenize("").isEmpty())
    }

    @Test
    fun `tokenize splits camel case identifiers`() {
        assertEquals(
            setOf("visual", "studio", "code"),
            PackageIconResolver.tokenize("VisualStudioCode")
        )
        assertEquals(
            PackageIconResolver.tokenize("Microsoft Visual Studio Code"),
            PackageIconResolver.tokenize("Microsoft.VisualStudioCode")
        )
    }

    @Test
    fun `tokenOverlap matches glued executable names`() {
        assertTrue(PackageIconResolver.tokenOverlap(setOf("zapfast"), setOf("zap", "fast")))
        assertTrue(PackageIconResolver.tokenOverlap(setOf("nearby", "share"), setOf("quick", "share")))
        assertFalse(PackageIconResolver.tokenOverlap(setOf("unins000"), setOf("zap", "fast")))
    }

    @Test
    fun `tokenize drops hash fragments and neutral architecture`() {
        assertEquals(setOf("netflix"), PackageIconResolver.tokenize("4DF9E0F8.Netflix_neutral"))
        assertEquals(setOf("microsoft", "gaming", "app"), PackageIconResolver.tokenize("Microsoft.GamingApp_x64"))
    }

    @Test
    fun `matchScore rewards subset names and rejects unrelated ones`() {
        val git = PackageIconResolver.tokenize("Git")
        val gitVersioned = PackageIconResolver.tokenize("Git version 2.47.1 (x64)")
        assertTrue(PackageIconResolver.matchScore(git, gitVersioned) >= 0.85)

        assertEquals(0.0, PackageIconResolver.matchScore(git, setOf("zoom")))
        assertEquals(0.0, PackageIconResolver.matchScore(emptySet(), git))
        assertEquals(0.0, PackageIconResolver.matchScore(git, emptySet()))

        val services = PackageIconResolver.tokenize("services")
        val epicOnlineServices = PackageIconResolver.tokenize("Epic Online Services")
        assertTrue(PackageIconResolver.matchScore(services, epicOnlineServices) < 0.6)
    }

    @Test
    fun `findExeInInstallDir picks the executable matching the package tokens`() {
        val dir = Files.createTempDirectory("icon-resolver-test").toFile()
        try {
            File(dir, "unins000.exe").createNewFile()
            File(dir, "GitHubDesktop.exe").createNewFile()
            File(dir, "git.exe").createNewFile()

            val tokens = PackageIconResolver.tokenize("Git")
            assertEquals(
                File(dir, "git.exe").absolutePath,
                PackageIconResolver.findExeInInstallDir(dir, tokens)
            )
            assertNull(
                PackageIconResolver.findExeInInstallDir(dir, PackageIconResolver.tokenize("Zoom"))
            )

            val singleDir = Files.createTempDirectory("icon-resolver-single").toFile()
            try {
                File(singleDir, "gh.exe").createNewFile()
                assertEquals(
                    File(singleDir, "gh.exe").absolutePath,
                    PackageIconResolver.findExeInInstallDir(
                        singleDir,
                        PackageIconResolver.tokenize("GitHub CLI")
                    )
                )
            } finally {
                singleDir.deleteRecursively()
            }
        } finally {
            dir.deleteRecursively()
        }

        assertNull(
            PackageIconResolver.findExeInInstallDir(
                File("does-not-exist-icon-resolver-test"),
                setOf("git")
            )
        )
    }
}
