package com.velocity.kmpwinget.data.datasource

import com.velocity.kmpwinget.domain.model.DriverPackage
import com.velocity.kmpwinget.platform.WindowsNativeBridge
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.charset.Charset

object WindowsDriverStoreScanner {

    suspend fun scanInstalledDrivers(): List<DriverPackage> = withContext(Dispatchers.IO) {
        if (!WindowsNativeBridge.isWindows) return@withContext emptyList()

        try {
            val result = ProcessRunner.runCapture(
                command = listOf("pnputil.exe", "/enum-drivers"),
                timeoutMs = 60_000L,
                charset = Charset.defaultCharset(),
                waitForProcessTree = false
            )
            if (result.exitCode == 0) parsePnpUtilOutput(result.output.lines()) else emptyList()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun parsePnpUtilOutput(lines: List<String>): List<DriverPackage> {
        val drivers = mutableListOf<DriverPackage>()
        var currentPublishedName = ""
        var currentOriginalName = ""
        var currentProviderName = ""
        var currentClassName = ""
        var currentDriverDate = ""
        var currentDriverVersion = ""
        var currentSignerName: String? = null

        fun flushBlock() {
            if (currentPublishedName.isNotEmpty() && currentOriginalName.isNotEmpty()) {
                drivers.add(
                    DriverPackage(
                        publishedName = currentPublishedName,
                        originalName = currentOriginalName,
                        providerName = currentProviderName.ifBlank { "System" },
                        className = currentClassName.ifBlank { "Component" },
                        driverDate = currentDriverDate,
                        driverVersion = currentDriverVersion,
                        signerName = currentSignerName
                    )
                )
            }
            currentPublishedName = ""
            currentOriginalName = ""
            currentProviderName = ""
            currentClassName = ""
            currentDriverDate = ""
            currentDriverVersion = ""
            currentSignerName = null
        }

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isBlank() || line.startsWith("---") || line.startsWith("Microsoft PnP Utility")) {
                if (currentPublishedName.isNotEmpty()) {
                    flushBlock()
                }
                continue
            }

            val key = line.substringBefore(":").trim().lowercase()
            val value = line.substringAfter(":").trim()

            when {
                key.contains("published name") -> currentPublishedName = value
                key.contains("original name") -> currentOriginalName = value
                key.contains("provider name") -> currentProviderName = value
                key.contains("class name") -> currentClassName = value
                key.contains("driver version") -> {
                    if (value.contains(" ")) {
                        currentDriverDate = value.substringBefore(" ").trim()
                        currentDriverVersion = value.substringAfter(" ").trim()
                    } else {
                        currentDriverVersion = value
                    }
                }
                key.contains("signer name") -> currentSignerName = value
            }
        }

        if (currentPublishedName.isNotEmpty()) {
            flushBlock()
        }

        return drivers
    }
}
