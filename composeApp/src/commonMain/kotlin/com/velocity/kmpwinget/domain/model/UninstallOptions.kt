package com.velocity.kmpwinget.domain.model

/**
 * User consent captured by the uninstall confirmation dialog.
 *
 * [removeAppData] moves matched app-data folders to the Recycle Bin after a
 * successful uninstall. [forceRemoveOnFailure] allows the app to remove the
 * uninstall registry entry and move the install folder to the Recycle Bin when
 * the vendor uninstaller cannot complete.
 */
data class UninstallOptions(
    val removeAppData: Boolean = false,
    val forceRemoveOnFailure: Boolean = false
)
