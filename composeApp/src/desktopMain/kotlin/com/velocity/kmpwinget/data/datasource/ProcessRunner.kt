package com.velocity.kmpwinget.data.datasource

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

data class ProcessRunResult(
    val exitCode: Int?,
    val stdout: String,
    val stderr: String,
    val timedOut: Boolean
) {
    val isSuccess: Boolean
        get() = exitCode == 0 && !timedOut

    val output: String
        get() = if (stderr.isBlank()) stdout else stdout + "\n" + stderr
}

object ProcessRunner {

    const val DEFAULT_TIMEOUT_MS: Long = 10 * 60 * 1000L
    const val INSTALL_TIMEOUT_MS: Long = 30 * 60 * 1000L

    private const val DESCENDANT_POLL_MS = 50L
    private const val STREAM_POLL_MS = 25L

    suspend fun runCapture(
        command: List<String>,
        timeoutMs: Long = DEFAULT_TIMEOUT_MS,
        charset: Charset = StandardCharsets.UTF_8,
        waitForProcessTree: Boolean = false
    ): ProcessRunResult = execute(
        command = command,
        merged = false,
        charset = charset,
        waitForProcessTree = waitForProcessTree,
        timeoutMs = timeoutMs,
        onLine = null
    )

    suspend fun runStreaming(
        command: List<String>,
        timeoutMs: Long = INSTALL_TIMEOUT_MS,
        waitForProcessTree: Boolean = true,
        charset: Charset = StandardCharsets.UTF_8,
        onLine: suspend (String) -> Unit
    ): ProcessRunResult = execute(
        command = command,
        merged = true,
        charset = charset,
        waitForProcessTree = waitForProcessTree,
        timeoutMs = timeoutMs,
        onLine = onLine
    )

    private suspend fun execute(
        command: List<String>,
        merged: Boolean,
        charset: Charset,
        waitForProcessTree: Boolean,
        timeoutMs: Long,
        onLine: (suspend (String) -> Unit)?
    ): ProcessRunResult = withContext(Dispatchers.IO) {
        val process = ProcessBuilder(command)
            .apply {
                if (merged) redirectErrorStream(true)
                environment()["PYTHONIOENCODING"] = "utf-8"
            }
            .start()

        val descendantPids = ConcurrentHashMap.newKeySet<Long>()
        var killRequested = false

        fun killTree() {
            killRequested = true
            descendantPids.forEach { pid ->
                runCatching { ProcessHandle.of(pid).ifPresent { it.destroyForcibly() } }
            }
            runCatching { process.destroyForcibly() }
        }

        fun recordDescendants() {
            runCatching {
                process.toHandle().descendants().forEach { descendantPids += it.pid() }
            }
        }

        fun anyDescendantAlive(): Boolean = descendantPids.any { pid ->
            runCatching { ProcessHandle.of(pid).map { it.isAlive }.orElse(false) }.getOrDefault(false)
        }

        val stdout = StringBuilder()
        val stderr = StringBuilder()
        val lineQueue = LinkedBlockingQueue<String>()
        val readerThreads = mutableListOf<Thread>()

        fun startReader(reader: BufferedReader, target: StringBuilder, streamLines: Boolean) {
            val thread = Thread {
                try {
                    while (true) {
                        val line = reader.readLine() ?: break
                        synchronized(target) { target.appendLine(line) }
                        if (streamLines) lineQueue.offer(line)
                    }
                } catch (_: Throwable) {
                }
            }.apply {
                isDaemon = true
                start()
            }
            readerThreads += thread
        }

        fun joinReaders() {
            readerThreads.forEach { thread ->
                runCatching { thread.join(2000L) }
            }
        }

        val stdoutReader = BufferedReader(InputStreamReader(process.inputStream, charset))
        if (merged) {
            startReader(stdoutReader, stdout, streamLines = true)
        } else {
            val stderrReader = BufferedReader(InputStreamReader(process.errorStream, charset))
            startReader(stdoutReader, stdout, streamLines = false)
            startReader(stderrReader, stderr, streamLines = false)
        }

        var timedOut = false
        val deadlineNanos = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs)

        suspend fun drainAvailableLines() {
            if (onLine == null) return
            while (true) {
                val line = lineQueue.poll(STREAM_POLL_MS, TimeUnit.MILLISECONDS) ?: break
                if (!currentCoroutineContext().isActive) throw CancellationException()
                if (line.isNotBlank()) onLine(line)
            }
        }

        try {
            while (process.isAlive) {
                recordDescendants()
                drainAvailableLines()
                if (System.nanoTime() > deadlineNanos) {
                    timedOut = true
                    killTree()
                    break
                }
                if (!currentCoroutineContext().isActive) throw CancellationException()
                delay(DESCENDANT_POLL_MS)
            }
            recordDescendants()

            if (waitForProcessTree && !timedOut && currentCoroutineContext().isActive) {
                while (anyDescendantAlive()) {
                    if (System.nanoTime() > deadlineNanos) {
                        timedOut = true
                        killTree()
                        break
                    }
                    if (!currentCoroutineContext().isActive) throw CancellationException()
                    drainAvailableLines()
                    delay(DESCENDANT_POLL_MS)
                }
            }

            joinReaders()

            if (onLine != null) {
                val drainDeadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2)
                while (System.nanoTime() < drainDeadline) {
                    val line = lineQueue.poll(STREAM_POLL_MS, TimeUnit.MILLISECONDS) ?: break
                    if (!currentCoroutineContext().isActive) throw CancellationException()
                    if (line.isNotBlank()) onLine(line)
                }
            }

            val exitCode = if (killRequested || process.isAlive) {
                null
            } else {
                runCatching { process.exitValue() }.getOrNull()
            }

            ProcessRunResult(
                exitCode = exitCode,
                stdout = synchronized(stdout) { stdout.toString().trim() },
                stderr = synchronized(stderr) { stderr.toString().trim() },
                timedOut = timedOut
            )
        } catch (e: CancellationException) {
            killTree()
            throw e
        } finally {
            if (process.isAlive) runCatching { process.destroyForcibly() }
        }
    }
}
