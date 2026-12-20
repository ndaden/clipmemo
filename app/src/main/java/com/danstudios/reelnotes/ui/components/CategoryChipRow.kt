package com.danstudios.reelnotes.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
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
import com.danstudios.reelnotes.domain.model.NoteCategory
import com.danstudios.reelnotes.ui.theme.ClipMemoTheme
import com.danstudios.reelnotes.ui.theme.visualStyle

internal fun visibleCategories(
    counts: Map<NoteCategory?, Int>,
    selectedCategory: NoteCategory?
): List<NoteCategory> {
    return NoteCategory.activeCategories.filter { category ->
        (counts[category] ?: 0) > 0 || selectedCategory == category
    }
}

@Composable
fun CategoryChipRow(
    selectedCategory: NoteCategory?,
    onlyFavorites: Boolean,
    onCategorySelected: (NoteCategory?) -> Unit,
    onToggleFavorites: () -> Unit,
    categoryCounts: Map<NoteCategory?, Int> = emptyMap(),
    totalNotesCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val colors = ClipMemoTheme.colors
    val categoriesToShow = remember(categoryCounts, selectedCategory) {
        visibleCategories(categoryCounts, selectedCategory)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val isAllSelected = selectedCategory == null && !onlyFavorites
        EditorialFilterChip(
            label = stringResource(R.string.category_all),
            icon = Icons.Outlined.Apps,
            count = if (totalNotesCount > 0) totalNotesCount else categoryCounts[null],
            isSelected = isAllSelected,
            activeBg = colors.primarySoft,
            activeBorder = colors.primaryBorder,
            activeText = colors.primaryText,
            onClick = {
                if (onlyFavorites) onToggleFavorites()
                onCategorySelected(null)
            }
        )

        for (category in categoriesToShow) {
            val isSelected = selectedCategory == category && !onlyFavorites
            val count = categoryCounts[category]
            val style = category.visualStyle()
            EditorialFilterChip(
                label = stringResource(category.labelRes),
                icon = style.icon,
                count = count,
                isSelected = isSelected,
                activeBg = style.containerColor,
                activeBorder = style.borderColor,
                activeText = style.contentColor,
                onClick = {
                    if (onlyFavorites) onToggleFavorites()
                    if (selectedCategory == category) {
                        onCategorySelected(null)
                    } else {
                        onCategorySelected(category)
                    }
                }
            )
        }
    }
}

@Composable
private fun EditorialFilterChip(
    label: String,
    icon: ImageVector,
    count: Int?,
    isSelected: Boolean,
    activeBg: Color,
    activeBorder: Color,
    activeText: Color,
    onClick: () -> Unit
) {
    val colors = ClipMemoTheme.colors
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) activeBg else colors.surface,
        animationSpec = tween(durationMillis = 180),
        label = "chipBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) activeBorder else colors.border,
        animationSpec = tween(durationMillis = 180),
        label = "chipBorder"
    )
    val textColor by animateColorAsState(
        targetValue = if (isSelected) activeText else colors.textSecondary,
        animationSpec = tween(durationMillis = 180),
        label = "chipText"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .semantics {
                role = Role.Tab
                selected = isSelected
            }
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = activeText),
                onClick = onClick
            )
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(bgColor)
                .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(16.dp)
            )

            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = textColor,
                maxLines = 1
            )

            count?.let { cnt ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isSelected) activeText.copy(alpha = 0.14f)
                            else colors.surfaceElevated
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = cnt.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) activeText else colors.textTertiary
                    )
                }
            }
        }
    }
}
