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
import androidx.compose.material.icons.automirrored.twotone.OpenInNew
import androidx.compose.material.icons.twotone.Description
import androidx.compose.material.icons.twotone.Folder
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velocity.kmpwinget.core.Formatting
import com.velocity.kmpwinget.domain.model.CleanupCategory
import com.velocity.kmpwinget.domain.model.CleanupItem
import com.velocity.kmpwinget.domain.model.CleanupSafety
import com.velocity.kmpwinget.theme.AppColors
import com.velocity.kmpwinget.theme.IslandRoundedCheckbox
import com.velocity.kmpwinget.theme.subtleIslandControl

@Composable
fun CleanupTableHeader(isDarkMode: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(Modifier.width(28.dp))
        Spacer(Modifier.width(42.dp))
        Spacer(Modifier.width(8.dp))

        HeaderText(
            text = "Folder / File",
            modifier = Modifier.weight(1f)
        )
        HeaderText(
            text = "Type",
            modifier = Modifier.width(92.dp)
        )
        HeaderText(
            text = "Safety",
            modifier = Modifier.width(112.dp)
        )
        HeaderText(
            text = "Size",
            modifier = Modifier.width(80.dp),
            textAlign = TextAlign.End
        )
        HeaderText(
            text = "Last Modified",
            modifier = Modifier.width(112.dp),
            textAlign = TextAlign.End
        )
        Spacer(Modifier.width(10.dp))
        Spacer(Modifier.width(28.dp))
    }
}

@Composable
fun CleanupTableRow(
    item: CleanupItem,
    isSelected: Boolean,
    isDarkMode: Boolean,
    onToggle: () -> Unit,
    onReveal: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val accent = if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight

    val animatedRowBg by animateColorAsState(
        targetValue = when {
            isHovered -> if (isDarkMode) AppColors.rowHoverDark else AppColors.rowHoverLight
            isSelected -> if (isDarkMode) AppColors.primaryContainerDark.copy(alpha = 0.35f) else AppColors.primaryContainerLight.copy(alpha = 0.45f)
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 120),
        label = "cleanupRowBg"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(animatedRowBg)
                .hoverable(interactionSource)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onToggle
                )
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IslandRoundedCheckbox(
                checked = isSelected,
                onCheckedChange = { onToggle() },
                isDarkMode = isDarkMode
            )

            Spacer(Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accent.copy(alpha = if (isDarkMode) 0.16f else 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (item.isDirectory) Icons.TwoTone.Folder else Icons.TwoTone.Description,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = accent
                )
            }

            Spacer(Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(2.dp))

                Text(
                    text = item.path,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(8.dp))

            Box(
                modifier = Modifier.width(92.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                CleanupCategoryBadge(category = item.category, isDarkMode = isDarkMode)
            }

            Box(
                modifier = Modifier.width(112.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                CleanupSafetyBadge(safety = item.safety, isDarkMode = isDarkMode)
            }

            Text(
                text = Formatting.bytes(item.sizeBytes),
                modifier = Modifier.width(80.dp),
                textAlign = TextAlign.End,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )

            Text(
                text = Formatting.date(item.lastModifiedEpochMs),
                modifier = Modifier.width(112.dp),
                textAlign = TextAlign.End,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )

            Spacer(Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .size(28.dp)
                    .subtleIslandControl(shape = RoundedCornerShape(6.dp), isDarkMode = isDarkMode)
                    .clickable(onClick = onReveal),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.TwoTone.OpenInNew,
                    contentDescription = "Open in Explorer",
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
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
private fun HeaderText(
    text: String,
    modifier: Modifier,
    textAlign: TextAlign = TextAlign.Start
) {
    Text(
        text = text,
        modifier = modifier,
        textAlign = textAlign,
        style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    )
}

@Composable
private fun CleanupSafetyBadge(
    safety: CleanupSafety,
    isDarkMode: Boolean
) {
    val (background, foreground) = when (safety) {
        CleanupSafety.SAFE -> Pair(
            if (isDarkMode) Color(0xFF064E3B) else Color(0xFFD1FAE5),
            if (isDarkMode) Color(0xFF6EE7B7) else Color(0xFF059669)
        )
        CleanupSafety.RECENTLY_USED -> Pair(
            if (isDarkMode) Color(0xFF78350F) else Color(0xFFFEF3C7),
            if (isDarkMode) Color(0xFFFCD34D) else Color(0xFFB45309)
        )
        CleanupSafety.IN_USE -> Pair(
            if (isDarkMode) AppColors.dangerBadgeBgDark else AppColors.dangerBadgeBgLight,
            if (isDarkMode) AppColors.dangerRedDark else AppColors.dangerRedLight
        )
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(background)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = safety.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = foreground
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CleanupCategoryBadge(
    category: CleanupCategory,
    isDarkMode: Boolean
) {
    val (background, foreground) = when (category) {
        CleanupCategory.APP_DATA -> Pair(
            if (isDarkMode) Color(0xFF1E3A8A) else Color(0xFFDBEAFE),
            if (isDarkMode) Color(0xFF93C5FD) else Color(0xFF2563EB)
        )
        CleanupCategory.TEMP -> Pair(
            if (isDarkMode) Color(0xFF7C2D12) else Color(0xFFFFEDD5),
            if (isDarkMode) Color(0xFFFDBA74) else Color(0xFFEA580C)
        )
        CleanupCategory.EMPTY_FOLDER -> Pair(
            if (isDarkMode) Color(0xFF064E3B) else Color(0xFFD1FAE5),
            if (isDarkMode) Color(0xFF6EE7B7) else Color(0xFF059669)
        )
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(background)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = category.displayName,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = foreground
            )
        )
    }
}
