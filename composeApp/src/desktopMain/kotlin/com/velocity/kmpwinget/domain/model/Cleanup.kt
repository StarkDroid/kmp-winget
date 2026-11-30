package com.velocity.kmpwinget.domain.model

enum class CleanupMode(
    val title: String,
    val description: String
) {
    LEFTOVER_APPDATA(
        title = "Leftover App Data",
        description = "App data, caches, and temporary files that no longer belong to an installed app."
    ),
    EMPTY_FOLDERS(
        title = "Empty Folder Chains",
        description = "Folders whose entire contents are empty, including nested subfolders."
    )
}

enum class CleanupCategory(val displayName: String) {
    APP_DATA("App Data"),
    TEMP("Temp Files"),
    EMPTY_FOLDER("Empty Folder")
}

/**
 * Safety assessment for a cleanup candidate.
 *
 * The assessment combines running-process usage with the newest modification and
 * access timestamps found inside the item. The thresholds are deliberately
 * conservative and differ per category: temp data becomes safe sooner than app
 * data, while empty folder chains are judged by the folder timestamp alone.
 */
enum class CleanupSafety(val label: String) {
    SAFE("Safe to Remove"),
    RECENTLY_USED("Recently Used"),
    IN_USE("In Use")
}

data class CleanupScanProgress(
    val percent: Int,
    val status: String
)

/**
 * A single folder or file discovered by a cleanup scan.
 *
 * [path] is the absolute path shown to the user and used for reveal/delete actions.
 * The UI identity is [id], which is case-insensitive to match Windows path semantics.
 */
data class CleanupItem(
    val path: String,
    val name: String,
    val category: CleanupCategory,
    val rootLabel: String,
    val sizeBytes: Long,
    val fileCount: Int,
    val folderCount: Int,
    val lastModifiedEpochMs: Long?,
    val isDirectory: Boolean,
    val reason: String,
    val safety: CleanupSafety,
    val safetyReason: String
) {
    val id: String
        get() = path.lowercase()

    val searchText: String
        get() = "$name $path $rootLabel $reason ${safety.label} $safetyReason".lowercase()
}

data class CleanupFailure(
    val item: CleanupItem,
    val message: String
)

data class CleanupDeleteReport(
    val deleted: List<CleanupItem>,
    val failed: List<CleanupFailure>,
    val reclaimedBytes: Long
)
