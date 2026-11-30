package com.velocity.kmpwinget.platform

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import kotlin.coroutines.coroutineContext

/**
 * Bridge to the bundled Rust helper (`kmpwinget-helper.exe`).
 *
 * The helper owns Windows-specific work that is either COM-heavy (Windows Update
 * Agent) or I/O-heavy (cleanup scanning). Running it out of process keeps the UI
 * responsive and removes the previous PowerShell dependency.
 */
object WindowsHelper {

    private const val EXECUTABLE_NAME = "kmpwinget-helper.exe"

    val executable: Path? by lazy { resolveExecutable() }

    val isAvailable: Boolean
        get() = executable != null

    suspend fun run(
        arguments: List<String>,
        onLine: (String) -> Unit
    ): Int = withContext(Dispatchers.IO) {
        val path = executable
            ?: error("The kmpwinget helper executable was not found. Build tools/kmpwinget-helper first.")

        val process = ProcessBuilder(listOf(path.toString()) + arguments)
            .redirectErrorStream(true)
            .start()

        try {
            process.inputStream.bufferedReader(StandardCharsets.UTF_8).useLines { lines ->
                lines.forEach { line ->
                    coroutineContext.ensureActive()
                    if (line.isNotBlank()) onLine(line)
                }
            }
            process.waitFor()
        } finally {
            if (process.isAlive) {
                process.destroyForcibly()
            }
        }
    }

    private fun resolveExecutable(): Path? {
        val candidates = buildList {
            System.getProperty("compose.application.resources.dir")?.let { resources ->
                add(Paths.get(resources, "bin", EXECUTABLE_NAME))
                add(Paths.get(resources, EXECUTABLE_NAME))
            }

            var directory = Paths.get("").toAbsolutePath()
            repeat(4) {
                add(directory.resolve("tools").resolve("kmpwinget-helper").resolve("target").resolve("release").resolve(EXECUTABLE_NAME))
                add(directory.resolve("build").resolve("appResources").resolve("bin").resolve(EXECUTABLE_NAME))
                add(
                    directory.resolve("composeApp").resolve("build").resolve("appResources")
                        .resolve("bin").resolve(EXECUTABLE_NAME)
                )
                directory = directory.parent ?: return@repeat
            }
        }

        return candidates.firstOrNull { candidate ->
            try {
                Files.isRegularFile(candidate)
            } catch (_: Exception) {
                false
            }
        }
    }
}
