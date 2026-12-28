package com.velocity.kmpwinget.ui.components

import com.velocity.kmpwinget.theme.AppIcons

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.velocity.kmpwinget.core.Formatting
import com.velocity.kmpwinget.domain.model.CleanupItem
import com.velocity.kmpwinget.domain.model.Package
import com.velocity.kmpwinget.domain.model.UninstallAssessment
import com.velocity.kmpwinget.domain.model.UninstallOptions
import com.velocity.kmpwinget.domain.model.UninstallSupport
import com.velocity.kmpwinget.theme.AppColors
import com.velocity.kmpwinget.theme.IslandRoundedCheckbox
import com.velocity.kmpwinget.theme.subtleIslandControl

@Composable
fun ConfirmUninstallDialog(
    pkg: Package?,
    isBatch: Boolean,
    batchCount: Int = 0,
    isDarkMode: Boolean,
    assessment: UninstallAssessment? = null,
    appDataPreview: List<CleanupItem> = emptyList(),
    isScanningAppData: Boolean = false,
    appDataScanError: String? = null,
    onConfirm: (UninstallOptions) -> Unit,
    onDismiss: () -> Unit
) {
    if (!isBatch && pkg == null) return
    if (isBatch && batchCount <= 0) return

    var removeAppData by remember(pkg?.id, isBatch) { mutableStateOf(false) }
    var forceRemove by remember(pkg?.id, isBatch) { mutableStateOf(false) }

    val title = if (isBatch) "Uninstall $batchCount Packages?" else "Uninstall ${pkg?.name}?"
    val versionSuffix = pkg?.version
        ?.takeIf { it.isNotBlank() && it != "?" }
        ?.let { " (v$it)" }
        ?: ""
    val specialAssessment = assessment
        ?.takeIf { it.support != UninstallSupport.REGISTERED && it.summary.isNotBlank() }
    val message = if (isBatch) {
        "This will uninstall the $batchCount selected applications and their components from your Windows system."
    } else if (specialAssessment != null) {
        specialAssessment.summary
    } else {
        "Are you sure you want to uninstall '${pkg?.name}'$versionSuffix? This will run the Windows Package uninstaller in silent mode."
    }

    val forceRemoveEnabled = isBatch || (assessment?.canForceRemove ?: true)
    val forceRemoveRecommended = !isBatch && assessment?.forceRemoveRecommended == true
    val forceRemoveTitle = when {
        isBatch -> "Force-remove packages that fail"
        forceRemoveRecommended -> "Force-remove this app"
        else -> "Force-remove if the uninstaller fails"
    }
    val forceRemoveSubtitle = when {
        !forceRemoveEnabled -> "Force-remove is only available for apps with a Windows uninstall entry."
        forceRemoveRecommended ->
            "Required to remove this app's uninstall entries and move its install folder to the Recycle Bin. " +
                "Supports .reg backups; machine-wide entries need administrator approval."
        else ->
            "Backs up and deletes the uninstall entry and moves the install folder to the Recycle Bin. " +
                "Requires administrator rights for machine-wide entries; use only for packages that refuse to uninstall."
    }

    val canRemoveAppData = !isBatch && !isScanningAppData && appDataScanError == null && appDataPreview.isNotEmpty()
    val totalAppDataBytes = appDataPreview.sumOf { it.sizeBytes }
    val appDataSubtitle = when {
        isBatch -> "Available after uninstalling a single application."
        isScanningAppData -> "Scanning for matching app data folders..."
        appDataScanError != null -> "Could not scan app data: $appDataScanError"
        appDataPreview.isEmpty() -> "No matching app data folders were found."
        else -> "${appDataPreview.size} folder(s), ${Formatting.bytes(totalAppDataBytes)}, will be moved to the Recycle Bin."
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .width(420.dp)
                .wrapContentHeight(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isDarkMode) AppColors.islandSurfaceDark else MaterialTheme.colorScheme.surface
            ),
            border = BorderStroke(
                1.dp,
                if (isDarkMode) AppColors.islandStrokeDark else AppColors.islandStrokeLight
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(
                            if (isDarkMode) AppColors.dangerBadgeBgDark else AppColors.dangerBadgeBgLight
                        )
                        .border(
                            1.dp,
                            if (isDarkMode) AppColors.dangerRedDark.copy(alpha = 0.5f) else AppColors.dangerRedLight.copy(alpha = 0.4f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.Delete,
                        contentDescription = "Warning",
                        modifier = Modifier.size(26.dp),
                        tint = if (isDarkMode) AppColors.dangerRedDark else AppColors.dangerRedLight
                    )
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                )

                Spacer(Modifier.height(8.dp))

                if (!isBatch && specialAssessment != null && specialAssessment.headline.isNotBlank()) {
                    Text(
                        text = specialAssessment.headline,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                    )
                    Spacer(Modifier.height(4.dp))
                }

                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        fontSize = 13.sp
                    )
                )

                if (!isBatch) {
                    Spacer(Modifier.height(18.dp))
                    UninstallOptionRow(
                        checked = removeAppData,
                        onCheckedChange = { removeAppData = it },
                        title = "Also remove app data",
                        subtitle = appDataSubtitle,
                        enabled = canRemoveAppData,
                        isDarkMode = isDarkMode,
                        showProgress = isScanningAppData
                    )
                }

                Spacer(Modifier.height(10.dp))

                UninstallOptionRow(
                    checked = forceRemove,
                    onCheckedChange = { forceRemove = it },
                    title = forceRemoveTitle,
                    subtitle = forceRemoveSubtitle,
                    enabled = forceRemoveEnabled,
                    isDarkMode = isDarkMode,
                    showProgress = false
                )

                Spacer(Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .subtleIslandControl(shape = RoundedCornerShape(8.dp), isDarkMode = isDarkMode)
                            .clickable { onDismiss() }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Cancel",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(AppColors.dangerSolid)
                            .clickable {
                                onConfirm(
                                    UninstallOptions(
                                        removeAppData = removeAppData && canRemoveAppData,
                                        forceRemoveOnFailure = forceRemove && forceRemoveEnabled
                                    )
                                )
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Uninstall",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = AppColors.onDangerSolid
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UninstallOptionRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    title: String,
    subtitle: String,
    enabled: Boolean,
    isDarkMode: Boolean,
    showProgress: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .subtleIslandControl(
                shape = RoundedCornerShape(10.dp),
                isDarkMode = isDarkMode,
                selected = checked && enabled
            )
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IslandRoundedCheckbox(
            checked = checked && enabled,
            onCheckedChange = { if (enabled) onCheckedChange(it) },
            isDarkMode = isDarkMode,
            size = 18.dp
        )

        Spacer(Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp
                )
            )
        }

        if (showProgress) {
            Spacer(Modifier.width(8.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                strokeWidth = 2.dp,
                color = if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight
            )
        }
    }
}
