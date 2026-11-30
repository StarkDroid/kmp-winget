package com.velocity.kmpwinget.data.datasource

import com.velocity.kmpwinget.platform.WindowsNativeBridge
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets
import java.util.Base64
import java.util.concurrent.TimeUnit

/**
 * A driver update published by the Windows Update Agent (WUA).
 *
 * [updateId] and [revisionNumber] identify the exact WUA update so it can be
 * downloaded and installed later without relying on an ambiguous title match.
 */
data class WindowsUpdateDriver(
    val title: String,
    val version: String?,
    val date: String?,
    val updateId: String? = null,
    val revisionNumber: Int? = null
)

data class WindowsUpdateSearchResult(
    val updates: List<WindowsUpdateDriver>,
    val error: String? = null
) {
    val isSuccess: Boolean
        get() = error == null
}

object WindowsUpdateDriverScanner {

    private const val SEARCH_TIMEOUT_SECONDS = 120L

    private val searchScript = """
        ${'$'}ErrorActionPreference = 'Stop'
        ${'$'}ProgressPreference = 'SilentlyContinue'
        [Console]::OutputEncoding = [System.Text.Encoding]::UTF8
        try {
            ${'$'}session = New-Object -ComObject Microsoft.Update.Session
            ${'$'}searcher = ${'$'}session.CreateUpdateSearcher()
            ${'$'}result = ${'$'}searcher.Search("IsInstalled=0 and Type='Driver'")
            foreach (${'$'}update in ${'$'}result.Updates) {
                try {
                    ${'$'}title = (${'$'}update.Title -replace '\s+', ' ').Replace([char]9, ' ')
                    ${'$'}version = ''
                    ${'$'}date = ''
                    ${'$'}updateId = ''
                    ${'$'}revision = ''
                    try { ${'$'}version = [string]${'$'}update.DriverVerString } catch { }
                    try { ${'$'}date = ${'$'}update.DriverVerDate.ToString('yyyy-MM-dd') } catch { }
                    try { ${'$'}updateId = [string]${'$'}update.Identity.UpdateID } catch { }
                    try { ${'$'}revision = [string]${'$'}update.Identity.RevisionNumber } catch { }
                    Write-Output (${'$'}title + "`t" + ${'$'}version + "`t" + ${'$'}date + "`t" + ${'$'}updateId + "`t" + ${'$'}revision)
                } catch { }
            }
        } catch {
            Write-Output ("ERROR=" + ${'$'}_.Exception.Message)
            exit 1
        }
    """.trimIndent()

    suspend fun searchDriverUpdates(): List<WindowsUpdateDriver> {
        return searchDriverUpdatesResult().updates
    }

    suspend fun searchDriverUpdatesResult(): WindowsUpdateSearchResult = withContext(Dispatchers.IO) {
        if (!WindowsNativeBridge.isWindows) {
            return@withContext WindowsUpdateSearchResult(
                updates = emptyList(),
                error = "Windows Update is only available on Windows."
            )
        }

        var process: Process? = null
        try {
            // -EncodedCommand avoids Windows command-line quote mangling for multi-line scripts.
            val encodedCommand = Base64.getEncoder()
                .encodeToString(searchScript.toByteArray(Charsets.UTF_16LE))

            process = ProcessBuilder(
                "powershell.exe",
                "-NoProfile",
                "-NonInteractive",
                "-ExecutionPolicy", "Bypass",
                "-WindowStyle", "Hidden",
                "-EncodedCommand", encodedCommand
            ).redirectErrorStream(true).start()

            val output = StringBuilder()
            val readerThread = Thread {
                try {
                    process.inputStream.bufferedReader(StandardCharsets.UTF_8).use { reader ->
                        var line: String?
                        while (reader.readLine().also { line = it } != null) {
                            output.appendLine(line)
                        }
                    }
                } catch (_: Throwable) {
                }
            }.apply {
                isDaemon = true
                start()
            }

            val finished = runInterruptible {
                process.waitFor(SEARCH_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            }
            if (!finished) {
                process.destroyForcibly()
                return@withContext WindowsUpdateSearchResult(
                    updates = emptyList(),
                    error = "The Windows Update search timed out."
                )
            }
            readerThread.join(5_000)

            val text = output.toString()
            if (process.exitValue() != 0) {
                return@withContext WindowsUpdateSearchResult(
                    updates = emptyList(),
                    error = parseError(text) ?: "Windows Update could not search for driver updates."
                )
            }

            WindowsUpdateSearchResult(updates = parseSearchOutput(text))
        } catch (e: CancellationException) {
            process?.destroyForcibly()
            throw e
        } catch (e: Throwable) {
            process?.destroyForcibly()
            WindowsUpdateSearchResult(
                updates = emptyList(),
                error = "Windows Update search failed: ${e.message ?: "Unknown error"}"
            )
        }
    }

    fun parseSearchOutput(output: String): List<WindowsUpdateDriver> {
        return output.lines()
            .mapNotNull { line ->
                if (line.startsWith("ERROR=", ignoreCase = true)) return@mapNotNull null
                val parts = line.split('\t')
                if (parts.size < 2) return@mapNotNull null
                val title = parts[0].trim()
                if (title.isBlank()) return@mapNotNull null
                WindowsUpdateDriver(
                    title = title,
                    version = parts.getOrNull(1)?.trim()?.ifBlank { extractVersion(title) },
                    date = parts.getOrNull(2)?.trim()?.ifBlank { null },
                    updateId = parts.getOrNull(3)?.trim()?.ifBlank { null },
                    revisionNumber = parts.getOrNull(4)?.trim()?.toIntOrNull()
                )
            }
            .distinctBy { it.updateId ?: it.title }
    }

    private fun parseError(output: String): String? {
        return output.lines()
            .firstOrNull { it.startsWith("ERROR=", ignoreCase = true) }
            ?.substringAfter('=')
            ?.trim()
            ?.ifBlank { null }
    }

    private fun extractVersion(title: String): String? {
        return Regex("\\d+(?:\\.\\d+){1,3}")
            .findAll(title)
            .lastOrNull()
            ?.value
    }
}
