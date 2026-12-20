package com.danstudios.reelnotes.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.danstudios.reelnotes.R
import com.danstudios.reelnotes.domain.model.NoteCategory
import com.danstudios.reelnotes.domain.model.ReelNote
import com.danstudios.reelnotes.ui.theme.ClipMemoTheme
import com.danstudios.reelnotes.ui.theme.visualStyle
import com.danstudios.reelnotes.ui.util.NoteTextFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoteCard(
    note: ReelNote,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ClipMemoTheme.colors
    val hasThumbnail = !note.thumbnailUrl.isNullOrBlank()
    val cardShape = RoundedCornerShape(24.dp)

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = if (colors.isDark) null else BorderStroke(1.dp, colors.border.copy(alpha = 0.6f)),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (colors.isDark) 0.dp else 2.dp,
            pressedElevation = if (colors.isDark) 0.dp else 0.5.dp
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (hasThumbnail) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                ) {
                    AsyncImage(
                        model = note.thumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Subtle top scrim strictly for floating control contrast (keeps photo crisp & bright)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(72.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.48f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )

                    // Soft bottom gradient for clean editorial transition + Reel pill
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.52f)
                                    )
                                )
                            )
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CategoryBadge(
                            category = note.category,
                            overImage = true
                        )

                        FavoriteButton(
                            isFavorite = note.isFavorite,
                            onToggleFavorite = onToggleFavorite,
                            overImage = true
                        )
                    }

                    // Compact Reel indicator pill in bottom-right (keeps food photo unobstructed)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(colors.primary.copy(alpha = 0.94f))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = colors.onPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Reel",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.onPrimary
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryBadge(
                        category = note.category,
                        overImage = false
                    )

                    FavoriteButton(
                        isFavorite = note.isFavorite,
                        onToggleFavorite = onToggleFavorite,
                        overImage = false
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = if (hasThumbnail) 14.dp else 2.dp,
                        bottom = 16.dp
                    )
            ) {
                if (!note.author.isNullOrBlank()) {
                    Text(
                        text = "${note.author} · Instagram",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }

                Text(
                    text = note.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (note.summary.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = note.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val prepTime = note.structuredData.prepTime
                val ingCount = note.structuredData.ingredients.size
                val checkedIngCount = note.structuredData.ingredients.count { it.isChecked }
                val stepCount = note.structuredData.steps.size
                val placeCount = note.structuredData.places.size
                val servings = note.structuredData.servings
                val hasPersonalNotes = note.structuredData.personalNotes.isNotBlank()
                val isFrench = LocalConfiguration.current.locales[0].language.startsWith("fr", ignoreCase = true)

                val hasStats = prepTime != null || ingCount > 0 || stepCount > 0 || placeCount > 0 || servings != null || hasPersonalNotes
                if (hasStats) {
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        prepTime?.let {
                            MetadataPill(
                                icon = Icons.Outlined.Schedule,
                                text = it,
                                textColor = colors.warningText,
                                bgColor = colors.warningSoft,
                                borderColor = colors.warningBorder
                            )
                        }
                        servings?.let { raw ->
                            val numeric = raw.trim().toIntOrNull()
                            val text = when {
                                numeric == 1 && isFrench -> "1 personne"
                                numeric == 1 -> "1 serving"
                                else -> {
                                    val template = stringResource(R.string.servings_format, raw)
                                    NoteTextFormatter.formatServings(raw, isFrench) { count ->
                                        template.replace(raw, count)
                                    }
                                }
                            }
                            if (text.isNotBlank()) {
                                MetadataPill(
                                    icon = Icons.Outlined.Group,
                                    text = text,
                                    textColor = colors.accentText,
                                    bgColor = colors.accentSoft,
                                    borderColor = colors.accentBorder
                                )
                            }
                        }
                        if (ingCount > 0) {
                            val ingText = if (checkedIngCount > 0) {
                                stringResource(R.string.card_checklist_progress, checkedIngCount, ingCount)
                            } else {
                                stringResource(R.string.ing_count_format, ingCount)
                            }
                            MetadataPill(
                                icon = Icons.Outlined.Checklist,
                                text = ingText,
                                textColor = colors.successText,
                                bgColor = colors.successSoft,
                                borderColor = colors.successBorder
                            )
                        }
                        if (stepCount > 0) {
                            MetadataPill(
                                icon = Icons.Outlined.FormatListNumbered,
                                text = stringResource(R.string.steps_count_format, stepCount),
                                textColor = colors.textSecondary,
                                bgColor = colors.surfaceElevated,
                                borderColor = colors.border
                            )
                        }
                        if (placeCount > 0) {
                            val placeLabel = if (placeCount == 1) {
                                stringResource(R.string.places_count_singular, placeCount)
                            } else {
                                stringResource(R.string.places_count_format, placeCount)
                            }
                            MetadataPill(
                                icon = Icons.Outlined.Place,
                                text = placeLabel,
                                textColor = colors.successText,
                                bgColor = colors.successSoft,
                                borderColor = colors.successBorder
                            )
                        }
                        if (hasPersonalNotes) {
                            MetadataPill(
                                icon = Icons.Outlined.EditNote,
                                text = stringResource(R.string.card_personal_note_badge),
                                textColor = colors.primaryText,
                                bgColor = colors.primarySoft,
                                borderColor = colors.primaryBorder
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryBadge(
    category: NoteCategory,
    overImage: Boolean
) {
    val style = category.visualStyle()
    val colors = ClipMemoTheme.colors
    val containerColor = if (overImage) colors.surface.copy(alpha = 0.92f) else style.containerColor
    val borderColor = if (overImage) colors.border else style.borderColor

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(containerColor)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = style.icon,
            contentDescription = null,
            tint = style.contentColor,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = stringResource(category.labelRes),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (overImage) colors.textPrimary else style.contentColor
        )
    }
}

@Composable
private fun FavoriteButton(
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    overImage: Boolean
) {
    val colors = ClipMemoTheme.colors
    val circleBg = if (overImage) colors.surface.copy(alpha = 0.90f) else colors.surfaceElevated
    val circleBorder = if (isFavorite) colors.star.copy(alpha = 0.5f) else colors.border

    // Full 48x48dp Android touch target surrounding a crisp 34dp visual pill
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, radius = 20.dp),
                onClick = onToggleFavorite
            )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(circleBg)
                .border(1.dp, circleBorder, CircleShape)
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                contentDescription = stringResource(R.string.content_desc_favorite),
                tint = if (isFavorite) colors.star else colors.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun MetadataPill(
    icon: ImageVector,
    text: String,
    textColor: Color,
    bgColor: Color,
    borderColor: Color
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = textColor,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = textColor
        )
    }
}
