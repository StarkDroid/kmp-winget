package com.velocity.kmpwinget.ui.components

import com.velocity.kmpwinget.theme.AppIcons

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velocity.kmpwinget.platform.WindowsIconLoader
import com.velocity.kmpwinget.domain.model.Package
import com.velocity.kmpwinget.domain.model.PackageSource
import com.velocity.kmpwinget.theme.AppColors
import com.velocity.kmpwinget.theme.DeleteUnderglowButton
import com.velocity.kmpwinget.theme.IslandRoundedCheckbox
import com.velocity.kmpwinget.theme.UpdateUnderglowButton

@Composable
fun PackageTableRow(
    pkg: Package,
    isSelected: Boolean,
    isMultiSelectMode: Boolean,
    isDarkMode: Boolean,
    onSelect: () -> Unit,
    onInspect: () -> Unit,
    onUpgrade: () -> Unit,
    onUninstall: () -> Unit,
    isPackagesLoading: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    var appIcon by remember(pkg.iconPath) { mutableStateOf<ImageBitmap?>(null) }
    var isLoadingIcon by remember(pkg.iconPath) { mutableStateOf(!pkg.iconPath.isNullOrBlank()) }
    LaunchedEffect(pkg.iconPath) {
        val path = pkg.iconPath
        if (!path.isNullOrBlank()) {
            appIcon = WindowsIconLoader.loadIcon(path)
        }
        isLoadingIcon = false
    }

    val showIconLoader = isLoadingIcon || (isPackagesLoading && appIcon == null)

    val initial = pkg.name.firstOrNull()?.uppercaseChar()?.toString() ?: "P"
    val avatarGradient = remember { getAvatarGradient() }

    val rowBg = when {
        isSelected -> if (isDarkMode) AppColors.rowSelectedDark else AppColors.rowSelectedLight
        isHovered -> if (isDarkMode) AppColors.rowHoverDark else AppColors.rowHoverLight
        else -> Color.Transparent
    }

    val animatedRowBg by animateColorAsState(
        targetValue = rowBg,
        animationSpec = tween(durationMillis = 120),
        label = "rowBg"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(animatedRowBg)
                .hoverable(interactionSource)
                .clickable {
                    if (isMultiSelectMode) {
                        onSelect()
                    } else {
                        onInspect()
                    }
                }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isMultiSelectMode) {
                IslandRoundedCheckbox(
                    checked = isSelected,
                    onCheckedChange = { onSelect() },
                    isDarkMode = isDarkMode,
                    modifier = Modifier.padding(end = 10.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .then(
                        if (appIcon != null) Modifier.background(Color.Transparent) else Modifier.background(avatarGradient)
                    ),
                contentAlignment = Alignment.Center
            ) {
                val icon = appIcon
                when {
                    icon != null -> {
                        Image(
                            bitmap = icon,
                            contentDescription = pkg.name,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    showIconLoader -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    }
                    else -> {
                        Text(
                            text = initial,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontSize = 14.sp
                            )
                        )
                    }
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = pkg.name,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    maxLines = 1
                )

                Spacer(Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val publisherName = when {
                        !pkg.publisher.isNullOrBlank() -> pkg.publisher
                        pkg.source == PackageSource.MSSTORE -> "Microsoft Store"
                        pkg.id.contains(".") -> pkg.id.substringBefore(".")
                        else -> null
                    }

                    if (!publisherName.isNullOrBlank()) {
                        Text(
                            text = publisherName,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    SourceBadge(source = pkg.source)

                    if (pkg.hasUpdate) {
                        Text(
                            text = "Update ready",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp,
                                color = if (isDarkMode) AppColors.upgradeAvailableDark else AppColors.upgradeAvailableLight
                            )
                        )
                    }

                    if (!pkg.estimatedSize.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(3.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f))
                            )
                            Text(
                                text = pkg.estimatedSize,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.padding(end = 12.dp)
            ) {
                if (pkg.hasUpdate) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = pkg.version.ifEmpty { "Current" },
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = AppIcons.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(11.dp),
                            tint = if (isDarkMode) AppColors.upgradeAvailableDark else AppColors.upgradeAvailableLight
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = pkg.availableVersion ?: "",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (isDarkMode) AppColors.upgradeAvailableDark else AppColors.upgradeAvailableLight
                            )
                        )
                    }
                } else {
                    Text(
                        text = if (pkg.version.isNotEmpty()) "v${pkg.version}" else "Installed",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }
            }

            if (!isMultiSelectMode) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (pkg.hasUpdate) {
                        UpdateUnderglowButton(
                            text = "Update",
                            onClick = onUpgrade,
                            isDarkMode = isDarkMode
                        )
                    }

                    DeleteUnderglowButton(
                        onClick = onUninstall,
                        isDarkMode = isDarkMode
                    )
                }
            }
        }

        HorizontalDivider(
            thickness = 0.5.dp,
            color = if (isDarkMode) AppColors.rowDividerDark else AppColors.rowDividerLight
        )
    }
}

@Composable
private fun SourceBadge(source: PackageSource) {
    Text(
        text = source.displayName,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    )
}

private fun getAvatarGradient(): Brush {
    return Brush.linearGradient(
        listOf(
            AppColors.avatarGradientStart,
            AppColors.avatarGradientEnd
        )
    )
}
