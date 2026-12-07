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
    ),
    REGISTRY_CLEANING(
        title = "Registry Cleaning",
        description = "Broken uninstall, startup and stale application references. Backed up before removal."
    )
}

enum class CleanupCategory(val displayName: String) {
    APP_DATA("App Data"),
    TEMP("Temp Files"),
    EMPTY_FOLDER("Empty Folder"),
    REGISTRY_UNINSTALL("Registry · Uninstall"),
    REGISTRY_STARTUP("Registry · Startup"),
    REGISTRY_SHARED_DLL("Registry · Shared DLL"),
    REGISTRY_MUICACHE("Registry · MuiCache"),
    REGISTRY_APP_PATH("Registry · App Path")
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
 * Identifies a registry key or value targeted by a registry cleanup item.
 *
 * [hive] uses the long hive name accepted by `reg.exe` (for example
 * `HKEY_LOCAL_MACHINE`). A null [valueName] means the whole key is removed;
 * otherwise only that value inside [keyPath] is removed.
 */
data class RegistryCleanupTarget(
    val hive: String,
    val keyPath: String,
    val valueName: String? = null
) {
    val fullPath: String
        get() = if (valueName == null) {
            "$hive\\$keyPath"
        } else {
            "$hive\\$keyPath::$valueName"
        }
}

/**
 * A single folder, file or registry entry discovered by a cleanup scan.
 *
 * [path] is the absolute path shown to the user and used for reveal/delete actions.
 * The UI identity is [id], which is case-insensitive to match Windows path semantics.
 * Registry items carry a [registryTarget] and are backed up before removal instead
 * of being moved to the Recycle Bin.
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
    val safetyReason: String,
    val registryTarget: RegistryCleanupTarget? = null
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
    val reclaimedBytes: Long,
    val backupLocation: String? = null
)
