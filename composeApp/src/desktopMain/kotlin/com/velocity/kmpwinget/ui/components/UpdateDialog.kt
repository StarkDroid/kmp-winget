package com.velocity.kmpwinget.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.CheckCircle
import androidx.compose.material.icons.twotone.CloudDownload
import androidx.compose.material.icons.twotone.Error
import androidx.compose.material.icons.twotone.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.window.Dialog
import com.velocity.kmpwinget.domain.model.AppUpdateInfo
import com.velocity.kmpwinget.theme.AppColors
import com.velocity.kmpwinget.theme.UpdateUnderglowButton
import com.velocity.kmpwinget.theme.islandContainer
import com.velocity.kmpwinget.theme.subtleIslandControl

@Composable
fun UpdateDialog(
    info: AppUpdateInfo?,
    isChecking: Boolean,
    isDownloading: Boolean,
    progress: Float?,
    error: String?,
    isDarkMode: Boolean,
    onCheckAgain: () -> Unit,
    onDownload: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = { if (!isDownloading) onDismiss() }) {
        Card(
            modifier = Modifier
                .width(640.dp)
                .heightIn(min = 360.dp, max = 600.dp),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isDarkMode) AppColors.islandSurfaceDark else MaterialTheme.colorScheme.surface
            ),
            border = BorderStroke(
                1.dp,
                if (isDarkMode) AppColors.islandStrokeDark else AppColors.islandStrokeLight
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(
                                if (isDarkMode) AppColors.primaryContainerDark else AppColors.primaryContainerLight
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.TwoTone.CloudDownload,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "App Update",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Text(
                            text = "Current version: v${info?.currentVersion ?: "..."}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                    if (info?.isUpdateAvailable == true) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isDarkMode) AppColors.upgradeBadgeBgDark else AppColors.upgradeBadgeBgLight)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "v${info.latestVersion} available",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDarkMode) AppColors.upgradeAvailableDark else AppColors.upgradeAvailableLight
                                )
                            )
                        }
                    } else if (!isChecking && error == null && info != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.TwoTone.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = if (isDarkMode) AppColors.upgradeAvailableDark else AppColors.upgradeAvailableLight
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Up to date",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDarkMode) AppColors.upgradeAvailableDark else AppColors.upgradeAvailableLight
                                )
                            )
                        }
                    }
                }

                if (error != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isDarkMode) AppColors.dangerBadgeBgDark else AppColors.dangerBadgeBgLight)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.TwoTone.Error,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (isDarkMode) AppColors.dangerRedDark else AppColors.dangerRedLight
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = error,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.5.sp,
                                color = if (isDarkMode) AppColors.dangerRedDark else AppColors.dangerRedLight
                            )
                        )
                    }
                }

                if (isChecking) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(230.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(30.dp),
                                color = if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight,
                                strokeWidth = 3.dp
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Checking GitHub releases...",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Changelog",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    ChangelogBox(
                        markdown = info?.changelogMarkdown.orEmpty(),
                        isDarkMode = isDarkMode,
                        modifier = Modifier.weight(1f, fill = false).heightIn(min = 140.dp, max = 360.dp)
                    )
                }

                if (isDownloading) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { progress ?: 0f },
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                            color = if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight,
                            trackColor = if (isDarkMode) Color(0x22FFFFFF) else Color(0x14000000)
                        )
                        Text(
                            text = "Downloading installer... ${((progress ?: 0f) * 100).toInt()}%",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .subtleIslandControl(shape = RoundedCornerShape(8.dp), isDarkMode = isDarkMode)
                            .clickable(enabled = !isDownloading) { onCheckAgain() }
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.TwoTone.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Check Again",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    if (info?.isUpdateAvailable == true && !isDownloading) {
                        UpdateUnderglowButton(
                            text = "Update to v${info.latestVersion}",
                            icon = Icons.TwoTone.CloudDownload,
                            onClick = onDownload,
                            isDarkMode = isDarkMode
                        )
                    }

                    if (!isDownloading) {
                        Box(
                            modifier = Modifier
                                .subtleIslandControl(shape = RoundedCornerShape(8.dp), isDarkMode = isDarkMode)
                                .clickable { onDismiss() }
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = "Close",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChangelogBox(
    markdown: String,
    isDarkMode: Boolean,
    modifier: Modifier = Modifier
) {
    val lines = rememberChangelogLines(markdown)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .islandContainer(shape = RoundedCornerShape(10.dp), isDarkMode = isDarkMode)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(lines) { line ->
                when {
                    line.startsWith("### ") -> {
                        Text(
                            text = line.removePrefix("### ").replace("**", ""),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight
                            ),
                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                        )
                    }
                    line.startsWith("## ") -> {
                        Text(
                            text = line.removePrefix("## ").replace("**", ""),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                    line.startsWith("- ") || line.startsWith("* ") -> {
                        Row(modifier = Modifier.padding(vertical = 2.dp)) {
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = line.drop(2).replace("**", ""),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                    line.isBlank() -> Spacer(Modifier.height(6.dp))
                    else -> {
                        Text(
                            text = line.replace("**", ""),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    }
}

private fun rememberChangelogLines(markdown: String): List<String> {
    return if (markdown.isBlank()) {
        listOf("No changelog is available for this build yet.")
    } else {
        markdown.lines()
    }
}
