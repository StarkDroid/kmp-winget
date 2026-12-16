package com.velocity.kmpwinget.platform

import com.velocity.kmpwinget.data.datasource.ProcessRunner
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths

object WindowsHelper {

    private const val EXECUTABLE_NAME = "kmpwinget-helper.exe"

    val executable: Path? by lazy { resolveExecutable() }

    val isAvailable: Boolean
        get() = executable != null

    suspend fun run(
        arguments: List<String>,
        onLine: (String) -> Unit
    ): Int {
        val path = executable
            ?: error("The kmpwinget helper executable was not found. Build tools/kmpwinget-helper first.")
        val result = ProcessRunner.runStreaming(
            command = listOf(path.toString()) + arguments,
            timeoutMs = ProcessRunner.INSTALL_TIMEOUT_MS,
            waitForProcessTree = true,
            onLine = { line ->
                if (line.isNotBlank()) onLine(line)
            }
        )
        return result.exitCode ?: -1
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
