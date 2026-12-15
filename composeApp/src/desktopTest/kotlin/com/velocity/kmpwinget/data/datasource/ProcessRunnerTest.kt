package com.velocity.kmpwinget.data.datasource

import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProcessRunnerTest {

    private fun hasCmd(): Boolean =
        File(System.getenv("SystemRoot") ?: "C:\\Windows", "System32\\cmd.exe").isFile

    @Test
    fun `runStreaming returns real exit code and ordered lines`() = runBlocking {
        if (!hasCmd()) return@runBlocking

        val lines = mutableListOf<String>()
        val result = ProcessRunner.runStreaming(
            command = listOf("cmd.exe", "/c", "echo first & echo second & exit /b 7"),
            timeoutMs = 30_000,
            waitForProcessTree = false
        ) { line -> lines += line }

        assertEquals(7, result.exitCode)
        assertEquals(listOf("first", "second"), lines.map { it.trim() })
        assertTrue(result.stdout.contains("first"))
    }

    @Test
    fun `runCapture separates stdout and stderr`() = runBlocking {
        if (!hasCmd()) return@runBlocking

        val result = ProcessRunner.runCapture(
            command = listOf("cmd.exe", "/c", "echo out & echo err 1>&2"),
            timeoutMs = 30_000
        )

        assertEquals(0, result.exitCode)
        assertTrue(result.stdout.contains("out"))
        assertTrue(result.stderr.contains("err"))
    }

    @Test
    fun `runStreaming waits for spawned descendants after the launcher exits`() = runBlocking {
        if (!hasCmd()) return@runBlocking

        val startedAt = System.nanoTime()
        val result = ProcessRunner.runStreaming(
            command = listOf("cmd.exe", "/c", "start /b ping -n 5 127.0.0.1 >nul & echo spawned"),
            timeoutMs = 60_000,
            waitForProcessTree = true
        ) { }
        val elapsedMs = (System.nanoTime() - startedAt) / 1_000_000

        assertEquals(0, result.exitCode)
        assertTrue(
            elapsedMs >= 2_500,
            "expected the ping descendant to be awaited, elapsed=${elapsedMs}ms"
        )
    }

    @Test
    fun `runCapture times out and kills the process`() = runBlocking {
        if (!hasCmd()) return@runBlocking

        val result = ProcessRunner.runCapture(
            command = listOf("cmd.exe", "/c", "ping -n 60 127.0.0.1 >nul"),
            timeoutMs = 800
        )

        assertTrue(result.timedOut)
        assertNull(result.exitCode)
    }
}
