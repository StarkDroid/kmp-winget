package com.velocity.kmpwinget.platform

import com.velocity.kmpwinget.data.datasource.WindowsUpdateDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class DriverUpdateInstallResult(
    val success: Boolean,
    val message: String,
    val details: String? = null,
    val rebootRequired: Boolean = false,
    val logOutput: String = ""
)

/**
 * Downloads and installs a specific Windows Update driver package through the
 * Rust helper. The helper performs the WUA COM calls and self-elevates with the
 * standard Windows UAC prompt when administrator rights are required.
 */
object WindowsDriverUpdateInstaller {

    suspend fun install(update: WindowsUpdateDriver): DriverUpdateInstallResult =
        withContext(Dispatchers.IO) {
            if (!WindowsNativeBridge.isWindows) {
                return@withContext DriverUpdateInstallResult(
                    success = false,
                    message = "Driver installation is only available on Windows."
                )
            }
            if (!WindowsHelper.isAvailable) {
                return@withContext DriverUpdateInstallResult(
                    success = false,
                    message = "The kmpwinget helper is missing.",
                    details = "Build the Rust helper to enable in-app driver installation."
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

            val output = StringBuilder()
            val exitCode = try {
                WindowsHelper.run(
                    listOf(
                        "wua-install",
                        "--id", updateId,
                        "--revision", (update.revisionNumber ?: 0).toString()
                    )
                ) { line -> output.appendLine(line) }
            } catch (e: Exception) {
                return@withContext DriverUpdateInstallResult(
                    success = false,
                    message = "Driver installation failed: ${e.message ?: "Could not start the helper."}"
                )
            }

            val text = output.toString().trim()
            if (text.isBlank()) {
                return@withContext DriverUpdateInstallResult(
                    success = false,
                    message = "The driver installation helper returned no result.",
                    details = "Helper exit code: $exitCode"
                )
            }

            try {
                val root = Json.parseToJsonElement(text).jsonObject
                DriverUpdateInstallResult(
                    success = root["success"]?.jsonPrimitive?.booleanOrNull == true,
                    message = root["message"]?.jsonPrimitive?.contentOrNull
                        ?: "Driver installation failed.",
                    details = root["details"]?.jsonPrimitive?.contentOrNull?.ifBlank { null },
                    rebootRequired = root["rebootRequired"]?.jsonPrimitive?.booleanOrNull == true,
                    logOutput = root["logOutput"]?.jsonPrimitive?.contentOrNull.orEmpty()
                )
            } catch (e: Exception) {
                DriverUpdateInstallResult(
                    success = false,
                    message = "Could not read the driver installation result.",
                    details = e.message,
                    logOutput = text
                )
            }
        }
}
