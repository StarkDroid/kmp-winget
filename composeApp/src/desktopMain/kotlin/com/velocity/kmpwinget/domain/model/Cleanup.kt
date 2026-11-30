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
    val reason: String
) {
    val id: String
        get() = path.lowercase()

    val searchText: String
        get() = "$name $path $rootLabel $reason".lowercase()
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
