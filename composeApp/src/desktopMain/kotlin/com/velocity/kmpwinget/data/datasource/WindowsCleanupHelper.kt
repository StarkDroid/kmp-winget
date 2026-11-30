package com.velocity.kmpwinget.data.datasource

import com.velocity.kmpwinget.domain.model.CleanupCategory
import com.velocity.kmpwinget.domain.model.CleanupItem
import com.velocity.kmpwinget.domain.model.CleanupSafety
import com.velocity.kmpwinget.domain.model.CleanupScanProgress
import com.velocity.kmpwinget.platform.WindowsHelper
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.nio.charset.StandardCharsets
import java.nio.file.Files

/**
 * Cleanup scanner backed by the Rust helper.
 *
 * The helper streams newline-delimited JSON events so progress and partial results
 * never block the UI thread. If the helper is unavailable, callers fall back to the
 * in-process scanner.
 */
object WindowsCleanupHelper {

    suspend fun scanLeftoverAppData(
        activeAppNames: List<String>,
        onProgress: (CleanupScanProgress) -> Unit
    ): List<CleanupItem>? {
        if (!WindowsHelper.isAvailable) return null

        val namesFile = Files.createTempFile("kmpwinget-active-names-", ".txt")
        return try {
            Files.writeString(
                namesFile,
                activeAppNames.joinToString("\n"),
                StandardCharsets.UTF_8
            )
            scan(
                arguments = listOf(
                    "cleanup-scan",
                    "--mode", "leftover",
                    "--active-names", namesFile.toAbsolutePath().toString()
                ),
                onProgress = onProgress
            )
        } finally {
            Files.deleteIfExists(namesFile)
        }
    }

    suspend fun scanEmptyFolderChains(
        driveRoot: String,
        onProgress: (CleanupScanProgress) -> Unit
    ): List<CleanupItem>? {
        if (!WindowsHelper.isAvailable) return null
        return scan(
            arguments = listOf(
                "cleanup-scan",
                "--mode", "empty",
                "--drive", driveRoot
            ),
            onProgress = onProgress
        )
    }

    private suspend fun scan(
        arguments: List<String>,
        onProgress: (CleanupScanProgress) -> Unit
    ): List<CleanupItem> {
        val items = mutableListOf<CleanupItem>()
        var reportedError: String? = null

        val exitCode = WindowsHelper.run(arguments) { line ->
            val event = try {
                Json.parseToJsonElement(line).jsonObject
            } catch (_: Exception) {
                return@run
            }

            when (event["event"]?.jsonPrimitive?.contentOrNull) {
                "progress" -> {
                    val percent = event["percent"]?.jsonPrimitive?.intOrNull ?: 0
                    val status = event["status"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    onProgress(CleanupScanProgress(percent = percent, status = status))
                }
                "item" -> {
                    event["item"]?.jsonObject?.let { item ->
                        parseItem(item)?.let(items::add)
                    }
                }
                "error" -> {
                    reportedError = event["message"]?.jsonPrimitive?.contentOrNull
                        ?: "The cleanup helper reported an error."
                }
            }
        }

        reportedError?.let { throw IllegalStateException(it) }
        if (exitCode != 0) {
            throw IllegalStateException("The cleanup helper exited with code $exitCode.")
        }
        return items
    }

    private fun parseItem(item: kotlinx.serialization.json.JsonObject): CleanupItem? {
        val path = item["path"]?.jsonPrimitive?.contentOrNull ?: return null
        val name = item["name"]?.jsonPrimitive?.contentOrNull ?: return null
        val category = when (item["category"]?.jsonPrimitive?.contentOrNull) {
            "TEMP" -> CleanupCategory.TEMP
            "EMPTY_FOLDER" -> CleanupCategory.EMPTY_FOLDER
            else -> CleanupCategory.APP_DATA
        }
        val safety = when (item["safety"]?.jsonPrimitive?.contentOrNull) {
            "SAFE" -> CleanupSafety.SAFE
            "IN_USE" -> CleanupSafety.IN_USE
            else -> CleanupSafety.RECENTLY_USED
        }

        return CleanupItem(
            path = path,
            name = name,
            category = category,
            rootLabel = item["rootLabel"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            sizeBytes = item["sizeBytes"]?.jsonPrimitive?.longOrNull ?: 0L,
            fileCount = item["fileCount"]?.jsonPrimitive?.intOrNull ?: 0,
            folderCount = item["folderCount"]?.jsonPrimitive?.intOrNull ?: 0,
            lastModifiedEpochMs = item["lastModifiedEpochMs"]?.jsonPrimitive?.longOrNull,
            isDirectory = item["isDirectory"]?.jsonPrimitive?.booleanOrNull == true,
            reason = item["reason"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            safety = safety,
            safetyReason = item["safetyReason"]?.jsonPrimitive?.contentOrNull.orEmpty()
        )
    }
}
