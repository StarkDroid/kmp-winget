package com.velocity.kmpwinget.ui.components

import com.velocity.kmpwinget.theme.AppIcons

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.velocity.kmpwinget.core.Formatting
import com.velocity.kmpwinget.theme.AppColors
import com.velocity.kmpwinget.theme.subtleIslandControl

@Composable
fun ConfirmCleanupDialog(
    itemCount: Int,
    totalBytes: Long,
    unsafeCount: Int,
    isRegistryCleaning: Boolean,
    isDriverCleaning: Boolean,
    isDarkMode: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .width(460.dp)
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
                        imageVector = AppIcons.Warning,
                        contentDescription = "Warning",
                        modifier = Modifier.size(26.dp),
                        tint = if (isDarkMode) AppColors.dangerRedDark else AppColors.dangerRedLight
                    )
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    text = when {
                        isRegistryCleaning -> "Clean Registry Items?"
                        isDriverCleaning -> "Remove Leftover Drivers?"
                        else -> "Move Items to the Recycle Bin?"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                )

                Spacer(Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isDarkMode) Color(0x22FFFFFF) else Color(0x0A000000)
                        )
                        .border(
                            1.dp,
                            if (isDarkMode) Color(0x1AFFFFFF) else Color(0x12000000),
                            RoundedCornerShape(10.dp)
                        )
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "$itemCount selected ${if (itemCount == 1) "item" else "items"}",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                            Text(
                                text = "Cleanup scope",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }

                        Text(
                            text = Formatting.bytes(totalBytes),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight
                            )
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                if (unsafeCount > 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isDarkMode) Color(0xFF3B2A0A) else Color(0xFFFEF3C7))
                            .border(
                                1.dp,
                                if (isDarkMode) Color(0x66FCD34D) else Color(0x33B45309),
                                RoundedCornerShape(10.dp)
                            )
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = AppIcons.Warning,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (isDarkMode) Color(0xFFFCD34D) else Color(0xFFB45309)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = when {
                                isRegistryCleaning ->
                                    "$unsafeCount selected item(s) have weaker evidence or uncertainty. " +
                                        "Review them before continuing."
                                isDriverCleaning ->
                                    "$unsafeCount selected item(s) are still referenced by an active or " +
                                        "disconnected device. Remove them only if the device or its software is gone."
                                else ->
                                    "$unsafeCount selected item(s) were recently used or are currently in use. " +
                                        "Review them before continuing."
                            },
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                                color = if (isDarkMode) Color(0xFFFCD34D) else Color(0xFF92400E)
                            )
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                }

                Text(
                    text = when {
                        isRegistryCleaning ->
                            "Each selected entry is first exported to a .reg backup under " +
                                "KMPWinGet\\registry-backups in your local app data. Double-click a backup " +
                                "file to restore an entry later. Machine-wide entries may require " +
                                "administrator rights."
                        isDriverCleaning ->
                            "Each selected driver package is removed through Windows PnP: its device " +
                                "instances are removed first, then the package is deleted from the Driver Store. " +
                                "Driver service keys that referenced it are exported to a .reg backup before " +
                                "removal. Administrator rights are required."
                        else ->
                            "The selected folders and files will be moved to the Recycle Bin. " +
                                "Nothing is permanently deleted, so you can restore an item later if it was still needed."
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp
                    )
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
                            .clickable { onConfirm() }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = AppIcons.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = AppColors.onDangerSolid
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = when {
                                    isRegistryCleaning -> "Clean Registry"
                                    isDriverCleaning -> "Remove Drivers"
                                    else -> "Move to Recycle Bin"
                                },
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
}
