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
    ),
    LEFTOVER_DRIVERS(
        title = "Leftover Drivers",
        description = "Driver packages, virtual devices and driver services left behind by uninstalled software. Removed through Windows PnP."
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
    REGISTRY_APP_PATH("Registry · App Path"),
    DRIVER_PACKAGE("Driver Package"),
    DRIVER_SERVICE("Driver Service")
}

enum class CleanupSafety(val label: String) {
    SAFE("Safe to Remove"),
    RECENTLY_USED("Recently Used"),
    IN_USE("In Use")
}

data class CleanupScanProgress(
    val percent: Int,
    val status: String
)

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

data class DriverCleanupTarget(
    val publishedNames: List<String>,
    val originalName: String,
    val providerName: String,
    val deviceInstanceIds: List<String> = emptyList(),
    val residualRegistryKeys: List<RegistryCleanupTarget> = emptyList()
)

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
    val registryTarget: RegistryCleanupTarget? = null,
    val driverTarget: DriverCleanupTarget? = null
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
