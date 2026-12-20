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
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingCart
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.danstudios.reelnotes.R
import com.danstudios.reelnotes.ui.theme.ClipMemoTheme

enum class BottomBarTab(val label: String, @StringRes val labelRes: Int = R.string.tab_notes) {
    NOTES("Recettes", R.string.tab_notes),
    FAVORITES("Carnet", R.string.tab_favorites),
    SHOPPING("Courses", R.string.tab_shopping),
    SETTINGS("Réglages", R.string.tab_settings)
}

@Composable
fun FloatingBottomBar(
    selectedTab: BottomBarTab,
    onTabSelected: (BottomBarTab) -> Unit,
    onAddClick: () -> Unit,
    shoppingBadgeCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val colors = ClipMemoTheme.colors
    val dockShape = RoundedCornerShape(30.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .shadow(
                    elevation = if (colors.isDark) 18.dp else 12.dp,
                    shape = dockShape,
                    ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.45f else 0.12f),
                    spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.55f else 0.16f)
                )
                .clip(dockShape)
                .background(colors.surfaceOverlay)
                .border(1.dp, colors.border.copy(alpha = 0.7f), dockShape)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavItem(
                label = stringResource(BottomBarTab.NOTES.labelRes),
                icon = if (selectedTab == BottomBarTab.NOTES) Icons.Filled.RestaurantMenu else Icons.Outlined.RestaurantMenu,
                isSelected = selectedTab == BottomBarTab.NOTES,
                onClick = { onTabSelected(BottomBarTab.NOTES) },
                modifier = Modifier.weight(1f)
            )

            NavItem(
                label = stringResource(BottomBarTab.FAVORITES.labelRes),
                icon = if (selectedTab == BottomBarTab.FAVORITES) Icons.AutoMirrored.Filled.MenuBook else Icons.AutoMirrored.Outlined.MenuBook,
                isSelected = selectedTab == BottomBarTab.FAVORITES,
                onClick = { onTabSelected(BottomBarTab.FAVORITES) },
                modifier = Modifier.weight(1f)
            )

            // Perfectly centered Primary Capture Action (2 tabs left, 2 tabs right)
            Box(
                modifier = Modifier.padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(50.dp)
                        .shadow(
                            elevation = if (colors.isDark) 8.dp else 5.dp,
                            shape = CircleShape,
                            spotColor = colors.primary.copy(alpha = 0.40f)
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
                        modifier = Modifier.size(25.dp)
                    )
                }
            }

            NavItem(
                label = stringResource(BottomBarTab.SHOPPING.labelRes),
                icon = if (selectedTab == BottomBarTab.SHOPPING) Icons.Filled.ShoppingCart else Icons.Outlined.ShoppingCart,
                isSelected = selectedTab == BottomBarTab.SHOPPING,
                badgeCount = shoppingBadgeCount,
                onClick = { onTabSelected(BottomBarTab.SHOPPING) },
                modifier = Modifier.weight(1f)
            )

            NavItem(
                label = stringResource(BottomBarTab.SETTINGS.labelRes),
                icon = if (selectedTab == BottomBarTab.SETTINGS) Icons.Filled.Settings else Icons.Outlined.Settings,
                isSelected = selectedTab == BottomBarTab.SETTINGS,
                onClick = { onTabSelected(BottomBarTab.SETTINGS) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun NavItem(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0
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
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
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
            .padding(horizontal = 4.dp, vertical = 6.dp)
    ) {
        Box {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            if (badgeCount > 0) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 7.dp, y = (-5).dp)
                        .defaultMinSize(minWidth = 15.dp, minHeight = 15.dp)
                        .clip(CircleShape)
                        .background(colors.accent)
                        .padding(horizontal = 3.dp)
                ) {
                    Text(
                        text = if (badgeCount > 9) "9+" else "$badgeCount",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (colors.isDark) Color(0xFF0E1D15) else Color.White
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
