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

/**
 * Thin WinGet-specific facade over [ProcessRunner]. All process lifetime,
 * draining and cancellation semantics live in the runner; this object only
 * knows where `winget.exe` is and what its exit codes mean.
 */
object WinGetExecutor {

    /** `winget` reports "no applicable upgrade/update found" with this code. */
    const val EXIT_NO_APPLICABLE_UPDATE = -1978335189

    private val wingetExecutable: String by lazy {
        findWinGetPath()
    }

    private fun findWinGetPath(): String {
        try {
            val process = ProcessBuilder("winget", "--version")
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().use { it.readText() }
            process.waitFor()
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

    /**
     * Executes a winget command and returns the full output with its real
     * exit code. [CommandExecutionResult.isSuccess] is true for exit code 0
     * and for the documented "no applicable update found" code, which
     * callers that need a state change (upgrade/uninstall) must still
     * verify against the installed package list.
     */
    suspend fun execute(vararg args: String): CommandExecutionResult = withContext(Dispatchers.IO) {
        val result = ProcessRunner.runCapture(
            command = listOf(wingetExecutable) + args,
            timeoutMs = 10 * 60 * 1000L,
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

    /**
     * Streams a mutating winget command (upgrade/install/uninstall) line by
     * line and returns its real exit code once the whole process tree —
     * including any installer wizard the command spawned — has finished.
     */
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
