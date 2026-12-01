package com.velocity.kmpwinget.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.twotone.Sort
import androidx.compose.material.icons.twotone.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velocity.kmpwinget.domain.model.NavigationTab
import com.velocity.kmpwinget.domain.model.PackageSortOption
import com.velocity.kmpwinget.domain.model.SourceFilterOption
import com.velocity.kmpwinget.theme.AppColors
import com.velocity.kmpwinget.theme.islandContainer
import com.velocity.kmpwinget.theme.subtleIslandControl
import com.velocity.kmpwinget.theme.tabUnderglow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun NavControlsIsland(
    activeTab: NavigationTab,
    query: String,
    onQueryChange: (String) -> Unit,
    sourceFilter: SourceFilterOption,
    onSourceFilterChange: (SourceFilterOption) -> Unit,
    sortOption: PackageSortOption,
    onSortOptionChange: (PackageSortOption) -> Unit,
    isMultiSelectMode: Boolean,
    onToggleMultiSelect: () -> Unit,
    isRefreshing: Boolean,
    isDarkMode: Boolean,
    onTabSelected: (NavigationTab) -> Unit,
    onRefresh: () -> Unit
) {
    var isSortMenuOpen by remember { mutableStateOf(false) }
    var isFilterMenuOpen by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "refreshAnim")
    val refreshAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "refreshRotation"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .islandContainer(shape = RoundedCornerShape(18.dp), isDarkMode = isDarkMode)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Row 1: Navigation Tabs with Aesthetic Luminous Underglow
        val tabs = listOf(
            NavTabSpec(
                title = "All Apps",
                icon = Icons.TwoTone.Apps,
                isSelected = activeTab == NavigationTab.ALL_PACKAGES,
                onClick = { onTabSelected(NavigationTab.ALL_PACKAGES) }
            ),
            NavTabSpec(
                title = "Updates",
                icon = Icons.TwoTone.SystemUpdateAlt,
                isSelected = activeTab == NavigationTab.UPGRADES_AVAILABLE,
                onClick = { onTabSelected(NavigationTab.UPGRADES_AVAILABLE) }
            ),
            NavTabSpec(
                title = "Drivers",
                icon = Icons.TwoTone.Memory,
                isSelected = activeTab == NavigationTab.DRIVERS,
                onClick = { onTabSelected(NavigationTab.DRIVERS) }
            ),
            NavTabSpec(
                title = "Cleanup",
                icon = Icons.TwoTone.CleaningServices,
                isSelected = activeTab == NavigationTab.CLEANUP,
                onClick = { onTabSelected(NavigationTab.CLEANUP) }
            ),
            NavTabSpec(
                title = "System",
                icon = Icons.TwoTone.Build,
                isSelected = activeTab == NavigationTab.SYSTEM_TOOLS,
                onClick = { onTabSelected(NavigationTab.SYSTEM_TOOLS) }
            )
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (isDarkMode) Color(0x22000000) else Color(0x0A000000)
                )
                .border(
                    1.dp,
                    if (isDarkMode) Color(0x1FFFFFFF) else Color(0x0F000000),
                    RoundedCornerShape(12.dp)
                )
                .padding(3.dp)
        ) {
            val compactTabs = maxWidth < 700.dp
            NavTabStrip(
                tabs = tabs,
                isDarkMode = isDarkMode,
                showLabel = !compactTabs
            )
        }

        // Row 2: Search Box & Controls Bar (Only for Package Lists)
        if (activeTab == NavigationTab.ALL_PACKAGES || activeTab == NavigationTab.UPGRADES_AVAILABLE) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Search Input Box
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isDarkMode) Color(0x33000000) else Color(0x08000000)
                        )
                        .border(
                            1.dp,
                            if (isDarkMode) Color(0x22FFFFFF) else Color(0x14000000),
                            RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.TwoTone.Search,
                            contentDescription = "Search",
                            modifier = Modifier.size(17.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(Modifier.width(8.dp))

                        Box(modifier = Modifier.weight(1f)) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "Search installed packages by name, ID, or publisher...",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                        fontSize = 13.sp
                                    )
                                )
                            }

                            BasicTextField(
                                value = query,
                                onValueChange = onQueryChange,
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Normal
                                ),
                                cursorBrush = SolidColor(if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (query.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.TwoTone.Clear,
                                contentDescription = "Clear search",
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { onQueryChange("") },
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Source Filter Dropdown
                Box {
                    Box(
                        modifier = Modifier
                            .subtleIslandControl(
                                shape = RoundedCornerShape(8.dp),
                                isDarkMode = isDarkMode,
                                selected = sourceFilter != SourceFilterOption.ALL
                            )
                            .clickable { isFilterMenuOpen = true }
                            .padding(horizontal = 10.dp, vertical = 9.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.TwoTone.FilterList,
                                contentDescription = "Filter",
                                modifier = Modifier.size(15.dp),
                                tint = if (sourceFilter != SourceFilterOption.ALL) {
                                    if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight
                                } else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = sourceFilter.displayName,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    color = if (sourceFilter != SourceFilterOption.ALL) {
                                        if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight
                                    } else MaterialTheme.colorScheme.onSurface
                                )
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.TwoTone.ArrowDropDown,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = isFilterMenuOpen,
                        onDismissRequest = { isFilterMenuOpen = false },
                        modifier = Modifier.background(
                            if (isDarkMode) AppColors.islandSurfaceDark else MaterialTheme.colorScheme.surface
                        )
                    ) {
                        SourceFilterOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = option.displayName,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (sourceFilter == option) FontWeight.Bold else FontWeight.Normal,
                                            color = if (sourceFilter == option) {
                                                if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight
                                            } else MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                },
                                onClick = {
                                    onSourceFilterChange(option)
                                    isFilterMenuOpen = false
                                }
                            )
                        }
                    }
                }

                // Sort Options Dropdown
                Box {
                    Box(
                        modifier = Modifier
                            .subtleIslandControl(
                                shape = RoundedCornerShape(8.dp),
                                isDarkMode = isDarkMode
                            )
                            .clickable { isSortMenuOpen = true }
                            .padding(horizontal = 10.dp, vertical = 9.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.TwoTone.Sort,
                                contentDescription = "Sort",
                                modifier = Modifier.size(15.dp),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = sortOption.displayName,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.TwoTone.ArrowDropDown,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = isSortMenuOpen,
                        onDismissRequest = { isSortMenuOpen = false },
                        modifier = Modifier.background(
                            if (isDarkMode) AppColors.islandSurfaceDark else MaterialTheme.colorScheme.surface
                        )
                    ) {
                        PackageSortOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = option.displayName,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (sortOption == option) FontWeight.Bold else FontWeight.Normal,
                                            color = if (sortOption == option) {
                                                if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight
                                            } else MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                },
                                onClick = {
                                    onSortOptionChange(option)
                                    isSortMenuOpen = false
                                }
                            )
                        }
                    }
                }

                // Multi-Select Mode Toggle
                Box(
                    modifier = Modifier
                        .subtleIslandControl(
                            shape = RoundedCornerShape(8.dp),
                            isDarkMode = isDarkMode,
                            selected = isMultiSelectMode
                        )
                        .clickable { onToggleMultiSelect() }
                        .padding(horizontal = 10.dp, vertical = 9.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isMultiSelectMode) Icons.TwoTone.CheckCircle else Icons.TwoTone.Checklist,
                            contentDescription = "Select Mode",
                            modifier = Modifier.size(15.dp),
                            tint = if (isMultiSelectMode) {
                                if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight
                            } else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isMultiSelectMode) "Done" else "Select",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                                color = if (isMultiSelectMode) {
                                    if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight
                                } else MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                }

                // Refresh Button
                Box(
                    modifier = Modifier
                        .subtleIslandControl(shape = RoundedCornerShape(8.dp), isDarkMode = isDarkMode)
                        .clickable(enabled = !isRefreshing) { onRefresh() }
                        .padding(9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.TwoTone.Refresh,
                        contentDescription = "Refresh",
                        modifier = Modifier
                            .size(16.dp)
                            .let { if (isRefreshing) it.rotate(refreshAngle) else it },
                        tint = if (isRefreshing) {
                            if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight
                        } else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

private data class NavTabSpec(
    val title: String,
    val icon: ImageVector,
    val isSelected: Boolean,
    val onClick: () -> Unit
)

@Composable
private fun NavTabStrip(
    tabs: List<NavTabSpec>,
    isDarkMode: Boolean,
    showLabel: Boolean
) {
    val density = LocalDensity.current
    val bounds = remember { mutableStateMapOf<Int, Rect>() }
    val selectedIndex = tabs.indexOfFirst { it.isSelected }
    val targetBounds = bounds[selectedIndex]

    val slideLeft = remember { Animatable(0f) }
    val slideWidth = remember { Animatable(0f) }
    var positioned by remember { mutableStateOf(false) }

    LaunchedEffect(targetBounds) {
        val target = targetBounds ?: return@LaunchedEffect
        if (!positioned) {
            slideLeft.snapTo(target.left)
            slideWidth.snapTo(target.width)
            positioned = true
        } else {
            launch {
                slideLeft.animateTo(
                    targetValue = target.left,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                )
            }
            launch {
                slideWidth.animateTo(
                    targetValue = target.width,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        // Shared indicator that glides between the selected tabs.
        if (positioned) {
            Box(modifier = Modifier.matchParentSize()) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset(slideLeft.value.roundToInt(), 0) }
                        .width(with(density) { slideWidth.value.toDp() })
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isDarkMode) AppColors.islandSurfaceDark else Color.White)
                        .border(
                            1.dp,
                            if (isDarkMode) Color(0x33FFFFFF) else Color(0x1F000000),
                            RoundedCornerShape(10.dp)
                        )
                        .tabUnderglow(isSelected = true, isDarkMode = isDarkMode)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabs.forEachIndexed { index, tab ->
                NavTabItem(
                    tab = tab,
                    isDarkMode = isDarkMode,
                    showLabel = showLabel,
                    modifier = Modifier
                        .weight(1f)
                        .onGloballyPositioned { coordinates ->
                            val rect = coordinates.boundsInParent()
                            if (bounds[index] != rect) {
                                bounds[index] = rect
                            }
                        }
                )
            }
        }
    }
}

@Composable
private fun NavTabItem(
    tab: NavTabSpec,
    isDarkMode: Boolean,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val textColor by animateColorAsState(
        targetValue = if (tab.isSelected) {
            if (isDarkMode) AppColors.primaryDark else AppColors.primaryLight
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = 180),
        label = "tabTextColor"
    )

    val hoverBg by animateColorAsState(
        targetValue = if (isHovered && !tab.isSelected) {
            if (isDarkMode) Color(0x14FFFFFF) else Color(0x0A000000)
        } else {
            Color.Transparent
        },
        animationSpec = tween(durationMillis = 140),
        label = "tabHoverBg"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(hoverBg)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = tab.onClick
            )
            .padding(
                vertical = 9.dp,
                horizontal = if (showLabel) 14.dp else 10.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = tab.icon,
                contentDescription = tab.title,
                modifier = Modifier.size(16.dp),
                tint = textColor
            )

            if (showLabel) {
                Spacer(Modifier.width(8.dp))

                Text(
                    text = tab.title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (tab.isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = textColor
                    ),
                    maxLines = 1
                )
            }
        }
    }
}
