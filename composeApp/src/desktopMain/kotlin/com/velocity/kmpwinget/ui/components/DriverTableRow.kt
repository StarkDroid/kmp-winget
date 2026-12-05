package com.velocity.kmpwinget.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.twotone.ArrowForward
import androidx.compose.material.icons.automirrored.twotone.VolumeUp
import androidx.compose.material.icons.twotone.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velocity.kmpwinget.domain.model.DriverClass
import com.velocity.kmpwinget.domain.model.DriverPackage
import com.velocity.kmpwinget.theme.AppColors
import com.velocity.kmpwinget.theme.DeleteUnderglowButton
import com.velocity.kmpwinget.theme.UpdateUnderglowButton
import com.velocity.kmpwinget.theme.subtleIslandControl

@Composable
fun DriverTableRow(
    driver: DriverPackage,
    isDarkMode: Boolean,
    onUpdate: () -> Unit,
    onDelete: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val rowBg = when {
        isHovered -> if (isDarkMode) AppColors.rowHoverDark else AppColors.rowHoverLight
        else -> Color.Transparent
    }

    val animatedRowBg by animateColorAsState(
        targetValue = rowBg,
        animationSpec = tween(durationMillis = 120),
        label = "driverRowBg"
    )

    val (categoryIcon, categoryGradient) = getDriverCategoryVisuals(driver.driverClass, isDarkMode)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(animatedRowBg)
                .hoverable(interactionSource)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Category Icon with Gradient Avatar
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(categoryGradient),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon,
                    contentDescription = driver.driverClass.displayName,
                    modifier = Modifier.size(20.dp),
                    tint = Color.White
                )
            }

            Spacer(Modifier.width(12.dp))

            // Center: Title & Metadata Tags
            Column(modifier = Modifier.weight(1f)) {
                // Line 1: Driver Title
                Text(
                    text = driver.displayName.ifBlank { driver.originalName },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(3.dp))

                // Line 2: Provider, Class Badge, Published Name (oemXX.inf), Signer
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (driver.providerName.isNotBlank()) {
                        Text(
                            text = driver.providerName,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            maxLines = 1
                        )
                    }

                    // Driver Class Badge
                    DriverClassBadge(driverClass = driver.driverClass, isDarkMode = isDarkMode)

                    // Published Name (e.g. oem12.inf)
                    if (driver.publishedName.isNotBlank()) {
                        Text(
                            text = driver.publishedName,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }

                    // Signer Name
                    if (!driver.signerName.isNullOrBlank()) {
                        Text(
                            text = "• ${driver.signerName}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 10.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.width(12.dp))

            // Right: Version Information & Update Indicator
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.padding(end = 12.dp)
            ) {
                if (driver.hasUpdate) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = driver.driverVersion.ifBlank { "Current" },
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.TwoTone.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(11.dp),
                            tint = if (isDarkMode) AppColors.upgradeAvailableDark else AppColors.upgradeAvailableLight
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = driver.availableVersion ?: "",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (isDarkMode) AppColors.upgradeAvailableDark else AppColors.upgradeAvailableLight
                            )
                        )
                    }
                } else {
                    Text(
                        text = if (driver.driverVersion.isNotBlank()) "v${driver.driverVersion}" else "Installed",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }

                if (driver.driverDate.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = driver.driverDate,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }

            // Action Buttons
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (driver.hasUpdate) {
                    UpdateUnderglowButton(
                        text = "Update Driver",
                        onClick = onUpdate,
                        isDarkMode = isDarkMode,
                        icon = Icons.TwoTone.Download
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .subtleIslandControl(shape = RoundedCornerShape(8.dp), isDarkMode = isDarkMode)
                            .clickable(onClick = onUpdate)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.TwoTone.Refresh,
                                contentDescription = "Scan for driver update",
                                modifier = Modifier.size(15.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Scan",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }
                }

                DeleteUnderglowButton(
                    onClick = onDelete,
                    isDarkMode = isDarkMode
                )
            }
        }

        HorizontalDivider(
            thickness = 0.5.dp,
            color = if (isDarkMode) AppColors.rowDividerDark else AppColors.rowDividerLight
        )
    }
}

@Composable
private fun DriverClassBadge(driverClass: DriverClass, isDarkMode: Boolean) {
    val palette = driverClassPalette(driverClass, isDarkMode)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(palette.badgeBackground)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = driverClass.displayName.substringBefore(" / "),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.badgeText
            )
        )
    }
}

private fun getDriverCategoryVisuals(driverClass: DriverClass, isDarkMode: Boolean): Pair<ImageVector, Brush> {
    val palette = driverClassPalette(driverClass, isDarkMode)
    val gradient = Brush.linearGradient(listOf(palette.gradientStart, palette.gradientEnd))
    return when (driverClass) {
        DriverClass.DISPLAY -> Pair(Icons.TwoTone.Monitor, gradient)
        DriverClass.NETWORK -> Pair(Icons.TwoTone.Wifi, gradient)
        DriverClass.AUDIO -> Pair(Icons.AutoMirrored.TwoTone.VolumeUp, gradient)
        DriverClass.BLUETOOTH -> Pair(Icons.TwoTone.Bluetooth, gradient)
        DriverClass.SYSTEM -> Pair(Icons.TwoTone.Memory, gradient)
        DriverClass.PERIPHERALS -> Pair(Icons.TwoTone.Keyboard, gradient)
        DriverClass.OTHER -> Pair(Icons.TwoTone.DeveloperBoard, gradient)
    }
}
