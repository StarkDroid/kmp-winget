package com.velocity.kmpwinget.data.datasource

import com.velocity.kmpwinget.domain.model.CleanupCategory
import com.velocity.kmpwinget.domain.model.CleanupItem
import com.velocity.kmpwinget.domain.model.CleanupSafety
import com.velocity.kmpwinget.domain.model.DriverCleanupTarget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.charset.Charset

object WindowsDriverCleaner {

    data class RemovalOutcome(
        val success: Boolean,
        val message: String,
        val log: String,
        val backupDir: File?
    )

    suspend fun remove(
        target: DriverCleanupTarget,
        onProgress: (String) -> Unit
    ): RemovalOutcome = withContext(Dispatchers.IO) {
        val log = StringBuilder()

        target.deviceInstanceIds.forEach { instanceId ->
            onProgress("Removing device $instanceId...")
            val result = runPnPUtil("/remove-device", instanceId)
            log.appendLine("pnputil /remove-device $instanceId -> exit ${result.exitCode}")
            if (result.output.isNotBlank()) log.appendLine(result.output.trim())
            if (result.exitCode != 0) {
                log.appendLine("The device could not be removed; continuing with the driver package.")
            }
        }

        var removedPackages = 0
        var lastErrorOutput = ""
        target.publishedNames.forEach { publishedName ->
            onProgress("Deleting driver package $publishedName...")
            val delete = runPnPUtil("/delete-driver", publishedName, "/uninstall")
            log.appendLine("pnputil /delete-driver $publishedName /uninstall -> exit ${delete.exitCode}")
            if (delete.output.isNotBlank()) log.appendLine(delete.output.trim())
            when {
                delete.exitCode == 0 -> removedPackages++
                isAlreadyGone(delete.output) -> removedPackages++
                else -> lastErrorOutput = delete.output
            }
        }

        if (removedPackages == 0) {
            val message = when {
                lastErrorOutput.contains("access is denied", ignoreCase = true) ||
                    lastErrorOutput.contains("elevation", ignoreCase = true) ||
                    lastErrorOutput.contains("elevated", ignoreCase = true) ->
                    "Administrator rights are required to remove ${target.publishedNames.firstOrNull().orEmpty()}."
                else -> "Windows could not delete driver package ${target.publishedNames.firstOrNull().orEmpty()}."
            }
            return@withContext RemovalOutcome(false, message, log.toString(), null)
        }

        var backupDir: File? = null
        if (target.residualRegistryKeys.isNotEmpty()) {
            val registryItems = target.residualRegistryKeys.map { registryTarget ->
                CleanupItem(
                    path = "${registryTarget.hive}\\${registryTarget.keyPath}",
                    name = registryTarget.keyPath.substringAfterLast('\\'),
                    category = CleanupCategory.DRIVER_SERVICE,
                    rootLabel = "HKLM · Driver Services",
                    sizeBytes = 128L,
                    fileCount = 0,
                    folderCount = 0,
                    lastModifiedEpochMs = null,
                    isDirectory = true,
                    reason = "Driver service key that still referenced ${target.publishedNames.joinToString()}.",
                    safety = CleanupSafety.SAFE,
                    safetyReason = "Backed up before removal.",
                    registryTarget = registryTarget
                )
            }
            val outcome = WindowsRegistryCleaner.backupAndDelete(registryItems) { status ->
                onProgress(status)
            }
            backupDir = outcome.backupDir
            if (outcome.failed.isNotEmpty()) {
                log.appendLine(
                    "Some driver service keys could not be removed: " +
                        outcome.failed.joinToString("; ") { failure -> failure.message }
                )
            }
        }

        RemovalOutcome(
            success = true,
            message = "Removed driver package ${target.originalName} (${target.publishedNames.joinToString()}).",
            log = log.toString(),
            backupDir = backupDir
        )
    }

    private fun isAlreadyGone(output: String): Boolean =
        output.contains("not found", ignoreCase = true) ||
            output.contains("does not exist", ignoreCase = true) ||
            output.contains("no matching", ignoreCase = true)

    private data class PnpUtilResult(val exitCode: Int, val output: String)

    private suspend fun runPnPUtil(vararg arguments: String): PnpUtilResult = try {
        val result = ProcessRunner.runCapture(
            command = listOf("pnputil.exe") + arguments,
            timeoutMs = 2 * 60 * 1000L,
            charset = Charset.defaultCharset(),
            waitForProcessTree = true
        )
        PnpUtilResult(result.exitCode ?: -1, result.output)
    } catch (e: CancellationException) {
        throw e
    } catch (error: Exception) {
        PnpUtilResult(-1, error.message.orEmpty())
    }
}
