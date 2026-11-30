package com.velocity.kmpwinget.platform

import com.velocity.kmpwinget.data.datasource.WindowsUpdateDriver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.util.Base64
import java.util.concurrent.TimeUnit

data class DriverUpdateInstallResult(
    val success: Boolean,
    val message: String,
    val details: String? = null,
    val rebootRequired: Boolean = false,
    val logOutput: String = ""
)

/**
 * Downloads and installs a specific Windows Update driver package through the
 * Windows Update Agent.
 *
 * The installation runs in an elevated helper process because WUA driver installs
 * require administrator rights. The user sees the normal Windows UAC prompt, but no
 * Windows Update settings page is opened and the result is returned to the app.
 */
object WindowsDriverUpdateInstaller {

    private const val INSTALL_TIMEOUT_MINUTES = 20L

    suspend fun install(
        update: WindowsUpdateDriver
    ): DriverUpdateInstallResult = withContext(Dispatchers.IO) {
        if (!WindowsNativeBridge.isWindows) {
            return@withContext DriverUpdateInstallResult(
                success = false,
                message = "Driver installation is only available on Windows."
            )
        }

        val updateId = update.updateId
        if (updateId.isNullOrBlank()) {
            return@withContext DriverUpdateInstallResult(
                success = false,
                message = "This driver update is missing its Windows Update identity.",
                details = "Refresh the driver list and try again."
            )
        }

        val resultFile = try {
            Files.createTempFile("kmpwinget-driver-update-", ".log")
        } catch (e: Exception) {
            return@withContext DriverUpdateInstallResult(
                success = false,
                message = "Could not prepare the driver installation helper.",
                details = e.message
            )
        }
        Files.deleteIfExists(resultFile)

        try {
            val installScript = buildInstallScript(
                updateId = updateId,
                revisionNumber = update.revisionNumber ?: 0,
                resultPath = resultFile.toAbsolutePath().toString()
            )
            val encodedInstall = encode(installScript)
            val wrapperScript = buildElevationWrapper(encodedInstall)
            val encodedWrapper = encode(wrapperScript)

            val process = ProcessBuilder(
                "powershell.exe",
                "-NoProfile",
                "-NonInteractive",
                "-ExecutionPolicy", "Bypass",
                "-WindowStyle", "Hidden",
                "-EncodedCommand", encodedWrapper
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
                process.waitFor(INSTALL_TIMEOUT_MINUTES, TimeUnit.MINUTES)
            }
            if (!finished) {
                process.destroyForcibly()
                return@withContext DriverUpdateInstallResult(
                    success = false,
                    message = "The driver installation timed out.",
                    details = "Windows Update may still be installing the driver in the background.",
                    logOutput = output.toString()
                )
            }
            readerThread.join(5_000)

            val helperOutput = output.toString().trim()
            if (!Files.exists(resultFile)) {
                val elevationError = helperOutput.lineSequence()
                    .firstOrNull { it.startsWith("ELEVATION_ERROR=", ignoreCase = true) }
                    ?.substringAfter('=')
                    ?.trim()
                return@withContext DriverUpdateInstallResult(
                    success = false,
                    message = if (elevationError != null) {
                        "Administrator approval was cancelled or unavailable."
                    } else {
                        "The driver installation helper did not return a result."
                    },
                    details = elevationError
                        ?: helperOutput.lines().firstOrNull { it.isNotBlank() }
                        ?: "The elevated Windows Update helper exited unexpectedly.",
                    logOutput = helperOutput
                )
            }

            val values = Files.readAllLines(resultFile, StandardCharsets.UTF_8)
                .mapNotNull { line ->
                    val key = line.substringBefore('=', "")
                    if (key.isBlank() || !line.contains('=')) null
                    else key.trim() to line.substringAfter('=')
                }
                .toMap()

            val log = helperOutput.ifBlank { values.entries.joinToString("\n") { "${it.key}=${it.value}" } }
            when (values["STATUS"]?.uppercase()) {
                "SUCCESS" -> DriverUpdateInstallResult(
                    success = true,
                    message = values["MESSAGE"].orEmpty().ifBlank { "Driver update installed successfully." },
                    details = values["DETAILS"]?.ifBlank { null },
                    rebootRequired = values["REBOOT"]?.equals("true", ignoreCase = true) == true,
                    logOutput = log
                )
                else -> DriverUpdateInstallResult(
                    success = false,
                    message = values["MESSAGE"].orEmpty().ifBlank { "Driver installation failed." },
                    details = values["DETAILS"]?.ifBlank { null },
                    logOutput = log
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            DriverUpdateInstallResult(
                success = false,
                message = "Driver installation failed: ${e.message ?: "Unknown error"}",
                logOutput = ""
            )
        } finally {
            Files.deleteIfExists(resultFile)
        }
    }

    private fun encode(script: String): String {
        return Base64.getEncoder().encodeToString(script.toByteArray(Charsets.UTF_16LE))
    }

    private fun buildElevationWrapper(encodedInstallScript: String): String {
        return """
            ${'$'}ErrorActionPreference = 'Stop'
            try {
                ${'$'}process = Start-Process -FilePath 'powershell.exe' -Verb RunAs -Wait -PassThru -ArgumentList @(
                    '-NoProfile',
                    '-NonInteractive',
                    '-ExecutionPolicy', 'Bypass',
                    '-WindowStyle', 'Hidden',
                    '-EncodedCommand', '$encodedInstallScript'
                )
                exit ${'$'}process.ExitCode
            } catch {
                Write-Output ('ELEVATION_ERROR=' + ${'$'}_.Exception.Message)
                exit 1
            }
        """.trimIndent()
    }

    private fun buildInstallScript(
        updateId: String,
        revisionNumber: Int,
        resultPath: String
    ): String {
        val escapedResultPath = resultPath.replace("'", "''")
        val escapedUpdateId = updateId.replace("'", "''")

        return """
            ${'$'}ErrorActionPreference = 'Stop'
            ${'$'}ProgressPreference = 'SilentlyContinue'
            [Console]::OutputEncoding = [System.Text.Encoding]::UTF8
            ${'$'}resultFile = '$escapedResultPath'
            function Write-Result {
                param([string]${'$'}Status, [string]${'$'}Message, [bool]${'$'}Reboot, [string]${'$'}Details)
                ${'$'}cleanMessage = (${'$'}Message -replace "`r?`n", ' ')
                ${'$'}cleanDetails = (${'$'}Details -replace "`r?`n", ' ')
                ${'$'}text = "STATUS=${'$'}Status`nMESSAGE=${'$'}cleanMessage`nREBOOT=${'$'}Reboot`nDETAILS=${'$'}cleanDetails"
                [System.IO.File]::WriteAllText(${'$'}resultFile, ${'$'}text, (New-Object System.Text.UTF8Encoding(${'$'}false)))
            }
            try {
                ${'$'}session = New-Object -ComObject Microsoft.Update.Session
                ${'$'}searcher = ${'$'}session.CreateUpdateSearcher()
                ${'$'}searchResult = ${'$'}searcher.Search("IsInstalled=0 and Type='Driver'")
                ${'$'}target = ${'$'}null
                foreach (${'$'}update in ${'$'}searchResult.Updates) {
                    try {
                        if (([string]${'$'}update.Identity.UpdateID -eq '$escapedUpdateId') -and ([int]${'$'}update.Identity.RevisionNumber -eq $revisionNumber)) {
                            ${'$'}target = ${'$'}update
                            break
                        }
                    } catch { }
                }

                if (${'$'}null -eq ${'$'}target) {
                    ${'$'}installedResult = ${'$'}searcher.Search("IsInstalled=1 and Type='Driver'")
                    foreach (${'$'}update in ${'$'}installedResult.Updates) {
                        try {
                            if (([string]${'$'}update.Identity.UpdateID -eq '$escapedUpdateId') -and ([int]${'$'}update.Identity.RevisionNumber -eq $revisionNumber)) {
                                Write-Result 'SUCCESS' 'The driver update is already installed.' ${'$'}false 'AlreadyInstalled'
                                exit 0
                            }
                        } catch { }
                    }
                    throw 'The selected driver update is no longer offered by Windows Update. Refresh the driver list and try again.'
                }

                ${'$'}collection = New-Object -ComObject Microsoft.Update.UpdateColl
                ${'$'}collection.Add(${'$'}target) | Out-Null

                if (-not ${'$'}target.IsDownloaded) {
                    ${'$'}downloader = ${'$'}session.CreateUpdateDownloader()
                    ${'$'}downloader.Updates = ${'$'}collection
                    ${'$'}downloadResult = ${'$'}downloader.Download()
                    if (([int]${'$'}downloadResult.ResultCode -ne 2) -and ([int]${'$'}downloadResult.ResultCode -ne 3)) {
                        throw ('Driver update download failed (code ' + ${'$'}downloadResult.ResultCode + ', HRESULT 0x' + ('{0:X8}' -f [int64]${'$'}downloadResult.HResult) + ').')
                    }
                }

                ${'$'}installer = ${'$'}session.CreateUpdateInstaller()
                ${'$'}installer.Updates = ${'$'}collection
                try { ${'$'}installer.ForceQuiet = ${'$'}true } catch { }
                ${'$'}installResult = ${'$'}installer.Install()
                ${'$'}code = [int]${'$'}installResult.ResultCode
                if ((${'$'}code -eq 2) -or (${'$'}code -eq 3)) {
                    ${'$'}reboot = ${'$'}false
                    try { ${'$'}reboot = [bool]${'$'}installResult.RebootRequired } catch { }
                    ${'$'}suffix = if (${'$'}reboot) { ' A system restart is required to finish the installation.' } else { '' }
                    Write-Result 'SUCCESS' ('Driver update installed: ' + ${'$'}target.Title + '.' + ${'$'}suffix) ${'$'}reboot ('ResultCode=' + ${'$'}code)
                    exit 0
                }

                throw ('Driver update installation failed (code ' + ${'$'}code + ', HRESULT 0x' + ('{0:X8}' -f [int64]${'$'}installResult.HResult) + ').')
            } catch {
                Write-Result 'ERROR' ${'$'}_.Exception.Message ${'$'}false ''
                exit 1
            }
        """.trimIndent()
    }
}
