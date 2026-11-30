package com.velocity.kmpwinget.data.datasource

import com.velocity.kmpwinget.platform.WindowsHelper
import com.velocity.kmpwinget.platform.WindowsNativeBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * A driver update published by the Windows Update Agent (WUA).
 *
 * [updateId] and [revisionNumber] identify the exact WUA update so it can be
 * downloaded and installed later without relying on an ambiguous title match.
 */
data class WindowsUpdateDriver(
    val title: String,
    val version: String?,
    val date: String?,
    val updateId: String? = null,
    val revisionNumber: Int? = null
)

data class WindowsUpdateSearchResult(
    val updates: List<WindowsUpdateDriver>,
    val error: String? = null
) {
    val isSuccess: Boolean
        get() = error == null
}

object WindowsUpdateDriverScanner {

    suspend fun searchDriverUpdates(): List<WindowsUpdateDriver> {
        return searchDriverUpdatesResult().updates
    }

    suspend fun searchDriverUpdatesResult(): WindowsUpdateSearchResult = withContext(Dispatchers.IO) {
        if (!WindowsNativeBridge.isWindows) {
            return@withContext WindowsUpdateSearchResult(
                updates = emptyList(),
                error = "Windows Update is only available on Windows."
            )
        }
        if (!WindowsHelper.isAvailable) {
            return@withContext WindowsUpdateSearchResult(
                updates = emptyList(),
                error = "The kmpwinget helper is missing. Build the Rust helper to enable driver updates."
            )
        }

        val output = StringBuilder()
        val exitCode = try {
            WindowsHelper.run(listOf("wua-search")) { line -> output.appendLine(line) }
        } catch (e: Exception) {
            return@withContext WindowsUpdateSearchResult(
                updates = emptyList(),
                error = "Windows Update search failed: ${e.message ?: "Could not start the helper."}"
            )
        }

        val text = output.toString().trim()
        if (text.isBlank()) {
            return@withContext WindowsUpdateSearchResult(
                updates = emptyList(),
                error = "The Windows Update helper returned no data (exit code $exitCode)."
            )
        }

        try {
            val root = Json.parseToJsonElement(text).jsonObject
            root["error"]?.jsonPrimitive?.contentOrNull?.let { message ->
                return@withContext WindowsUpdateSearchResult(updates = emptyList(), error = message)
            }
            val updates = root["updates"]?.jsonArray?.mapNotNull { element ->
                val update = element.jsonObject
                val title = update["title"]?.jsonPrimitive?.contentOrNull?.trim()
                if (title.isNullOrBlank()) return@mapNotNull null
                WindowsUpdateDriver(
                    title = title,
                    version = update["version"]?.jsonPrimitive?.contentOrNull?.ifBlank { null },
                    date = update["date"]?.jsonPrimitive?.contentOrNull?.ifBlank { null },
                    updateId = update["updateId"]?.jsonPrimitive?.contentOrNull?.ifBlank { null },
                    revisionNumber = update["revision"]?.jsonPrimitive?.intOrNull
                )
            }.orEmpty()

            WindowsUpdateSearchResult(updates = updates)
        } catch (e: Exception) {
            WindowsUpdateSearchResult(
                updates = emptyList(),
                error = "Could not read the Windows Update helper response: ${e.message}"
            )
        }
    }
}
