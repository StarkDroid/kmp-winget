package com.velocity.kmpwinget.data.datasource

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class CommandExecutionResult(
    val exitCode: Int,
    val stdout: String,
    val stderr: String,
    val isSuccess: Boolean
)

object WinGetExecutor {

    const val EXIT_NO_APPLICABLE_UPDATE = -1978335189

    private val wingetExecutable: String by lazy {
        findWinGetPath()
    }

    private fun findWinGetPath(): String {
        try {
            val process = ProcessBuilder("winget", "--version")
                .redirectErrorStream(true)
                .start()
            if (!process.waitFor(5, java.util.concurrent.TimeUnit.SECONDS)) {
                process.destroyForcibly()
                return "winget"
            }
            val output = process.inputStream.bufferedReader().use { it.readText() }
            if (process.exitValue() == 0 && output.trim().isNotEmpty()) {
                return "winget"
            }
        } catch (_: Throwable) {}

        val localAppData = System.getenv("LOCALAPPDATA")
        if (localAppData != null) {
            val candidate = File(localAppData, "Microsoft\\WindowsApps\\winget.exe")
            if (candidate.exists() && candidate.canExecute()) {
                return candidate.absolutePath
            }
        }

        return "winget"
    }

    suspend fun execute(
        vararg args: String,
        timeoutMs: Long = 10 * 60 * 1000L
    ): CommandExecutionResult = withContext(Dispatchers.IO) {
        val result = ProcessRunner.runCapture(
            command = listOf(wingetExecutable) + args,
            timeoutMs = timeoutMs,
            waitForProcessTree = false
        )
        val exitCode = result.exitCode ?: -1
        CommandExecutionResult(
            exitCode = exitCode,
            stdout = result.stdout,
            stderr = result.stderr,
            isSuccess = exitCode == 0 || exitCode == EXIT_NO_APPLICABLE_UPDATE
        )
    }

    suspend fun streamExecutionResult(
        vararg args: String,
        onLine: suspend (String) -> Unit
    ): ProcessRunResult = ProcessRunner.runStreaming(
        command = listOf(wingetExecutable) + args,
        timeoutMs = ProcessRunner.INSTALL_TIMEOUT_MS,
        waitForProcessTree = true,
        onLine = onLine
    )
}
