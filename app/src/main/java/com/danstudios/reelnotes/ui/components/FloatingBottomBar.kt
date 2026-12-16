package com.danstudios.reelnotes.ui.components

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.danstudios.reelnotes.R
import com.danstudios.reelnotes.ui.theme.ClipMemoTheme

enum class BottomBarTab(val label: String, @StringRes val labelRes: Int = R.string.tab_notes) {
    NOTES("Notes", R.string.tab_notes),
    FAVORITES("Favoris", R.string.tab_favorites),
    SETTINGS("Paramètres", R.string.tab_settings)
}

@Composable
fun FloatingBottomBar(
    selectedTab: BottomBarTab,
    onTabSelected: (BottomBarTab) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ClipMemoTheme.colors
    val dockShape = RoundedCornerShape(28.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .shadow(
                    elevation = if (colors.isDark) 18.dp else 12.dp,
                    shape = dockShape,
                    ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.45f else 0.12f),
                    spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.55f else 0.16f)
                )
                .clip(dockShape)
                .background(colors.surfaceOverlay)
                .border(1.dp, colors.border, dockShape)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NavItem(
                label = stringResource(BottomBarTab.NOTES.labelRes),
                icon = if (selectedTab == BottomBarTab.NOTES) Icons.Filled.GridView else Icons.Outlined.GridView,
                isSelected = selectedTab == BottomBarTab.NOTES,
                onClick = { onTabSelected(BottomBarTab.NOTES) }
            )

            NavItem(
                label = stringResource(BottomBarTab.FAVORITES.labelRes),
                icon = if (selectedTab == BottomBarTab.FAVORITES) Icons.Filled.Star else Icons.Outlined.StarOutline,
                isSelected = selectedTab == BottomBarTab.FAVORITES,
                onClick = { onTabSelected(BottomBarTab.FAVORITES) }
            )

            // Primary Capture Reel Action (>= 48dp touch target, high-contrast primary fill)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .shadow(
                        elevation = if (colors.isDark) 6.dp else 4.dp,
                        shape = CircleShape,
                        spotColor = colors.primary.copy(alpha = 0.35f)
                    )
                    .clip(CircleShape)
                    .background(colors.primary)
                    .clickable(
                        role = Role.Button,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = colors.onPrimary),
                        onClick = onAddClick
                    )
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.add_reel_title),
                    tint = colors.onPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }

            NavItem(
                label = stringResource(BottomBarTab.SETTINGS.labelRes),
                icon = if (selectedTab == BottomBarTab.SETTINGS) Icons.Filled.Settings else Icons.Outlined.Settings,
                isSelected = selectedTab == BottomBarTab.SETTINGS,
                onClick = { onTabSelected(BottomBarTab.SETTINGS) }
            )
        }
    }
}

@Composable
private fun NavItem(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colors = ClipMemoTheme.colors
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) colors.primaryText else colors.textSecondary,
        animationSpec = tween(durationMillis = 180),
        label = "navContentColor"
    )
    val pillBg by animateColorAsState(
        targetValue = if (isSelected) colors.primarySoft else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "navPillBg"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .defaultMinSize(minWidth = 68.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(pillBg)
            .semantics {
                role = Role.Tab
                selected = isSelected
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = colors.primary),
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1
        )
    }
}
