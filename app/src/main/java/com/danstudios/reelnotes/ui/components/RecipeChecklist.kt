package com.danstudios.reelnotes.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.*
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.danstudios.reelnotes.R
import com.danstudios.reelnotes.domain.model.IngredientItem
import com.danstudios.reelnotes.ui.theme.ClipMemoTheme

@Composable
fun RecipeChecklist(
    ingredients: List<IngredientItem>,
    onToggleIngredient: (Int, Boolean) -> Unit,
    baseServings: Int = 1,
    currentServings: Int = baseServings,
    onServingsChange: ((Int) -> Unit)? = null,
    onAddToShoppingList: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = ClipMemoTheme.colors
    val totalCount = ingredients.size
    val checkedCount = ingredients.count { it.isChecked }
    val allChecked = checkedCount == totalCount && totalCount > 0
    val progress = if (totalCount > 0) checkedCount.toFloat() / totalCount.toFloat() else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 250),
        label = "recipeProgress"
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.border),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (colors.isDark) 0.dp else 1.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Section Header with count badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.section_ingredients),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (allChecked) colors.successSoft else colors.accentSoft)
                        .border(
                            1.dp,
                            if (allChecked) colors.successBorder else colors.accentBorder,
                            RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.items_checked_format, checkedCount, totalCount),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (allChecked) colors.successText else colors.accentText
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Slim Progress Bar
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = colors.success,
                trackColor = colors.surfaceElevated,
                gapSize = 0.dp,
                drawStopIndicator = {}
            )

            // Dynamic Portion Scaler Row (48dp touch targets)
            if (onServingsChange != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                        .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Group,
                            contentDescription = null,
                            tint = colors.accentText,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (currentServings <= 1)
                                stringResource(R.string.portion_singular, currentServings)
                            else
                                stringResource(R.string.portion_plural, currentServings),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        if (currentServings != baseServings) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.portions_reset),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.primaryText,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(
                                        role = Role.Button,
                                        onClick = { onServingsChange(baseServings) }
                                    )
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        PortionStepButton(
                            icon = Icons.Default.Remove,
                            contentDescription = stringResource(R.string.content_desc_decrease_servings),
                            enabled = currentServings > 1,
                            onClick = { onServingsChange((currentServings - 1).coerceAtLeast(1)) }
                        )
                        PortionStepButton(
                            icon = Icons.Default.Add,
                            contentDescription = stringResource(R.string.content_desc_increase_servings),
                            enabled = currentServings < 24,
                            onClick = { onServingsChange((currentServings + 1).coerceAtMost(24)) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Checklist Items
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ingredients.forEachIndexed { index, item ->
                    IngredientRow(
                        item = item,
                        onToggle = { isChecked -> onToggleIngredient(index, isChecked) }
                    )
                }
            }

            // One-Tap Add Unchecked Ingredients to Shopping List
            if (onAddToShoppingList != null && totalCount > 0) {
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedButton(
                    onClick = onAddToShoppingList,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.accentBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = colors.accentSoft,
                        contentColor = colors.accentText
                    )
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ShoppingCart,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.btn_add_to_shopping_list),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun PortionStepButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = ClipMemoTheme.colors
    // Full 48x48dp touch target around a crisp 34dp visual stepper circle
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, radius = 20.dp),
                onClick = onClick
            )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (enabled) colors.surface else Color.Transparent)
                .border(1.dp, if (enabled) colors.borderStrong else colors.border, CircleShape)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) colors.textPrimary else colors.textPlaceholder.copy(alpha = 0.5f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun IngredientRow(
    item: IngredientItem,
    onToggle: (Boolean) -> Unit
) {
    val colors = ClipMemoTheme.colors
    val borderColor by animateColorAsState(
        targetValue = if (item.isChecked) colors.successBorder else colors.border,
        animationSpec = tween(durationMillis = 180),
        label = "ingBorder"
    )
    val bgColor by animateColorAsState(
        targetValue = if (item.isChecked) colors.successSoft else colors.background,
        animationSpec = tween(durationMillis = 180),
        label = "ingBg"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .toggleable(
                value = item.isChecked,
                role = Role.Checkbox,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = colors.success),
                onValueChange = onToggle
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (item.isChecked) colors.success else colors.surface)
                .border(
                    1.5.dp,
                    if (item.isChecked) colors.success else colors.borderStrong,
                    RoundedCornerShape(6.dp)
                )
        ) {
            if (item.isChecked) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = item.name,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None,
            color = if (item.isChecked) colors.textTertiary else colors.textPrimary,
            modifier = Modifier.weight(1f)
        )

        val quantity = listOfNotNull(item.amount, item.unit).filter { it.isNotBlank() }.joinToString(" ")
        if (quantity.isNotBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (item.isChecked) colors.surfaceElevated else colors.accentSoft)
                    .border(
                        1.dp,
                        if (item.isChecked) colors.border else colors.accentBorder,
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = quantity,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (item.isChecked) colors.textTertiary else colors.accentText
                )
            }
        }
    }
}
