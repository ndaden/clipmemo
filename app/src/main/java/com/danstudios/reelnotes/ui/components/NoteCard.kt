package com.danstudios.reelnotes.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.danstudios.reelnotes.R
import com.danstudios.reelnotes.domain.model.NoteCategory
import com.danstudios.reelnotes.domain.model.ReelNote
import com.danstudios.reelnotes.ui.theme.*
import com.danstudios.reelnotes.ui.util.NoteTextFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoteCard(
    note: ReelNote,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, DarkBorder, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Thumbnail Hero Section (if thumbnailUrl available)
            if (!note.thumbnailUrl.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                ) {
                    AsyncImage(
                        model = note.thumbnailUrl,
                        contentDescription = note.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Gradient overlay (transparent top to DarkSurface bottom)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        DarkSurface.copy(alpha = 0.4f),
                                        DarkSurface
                                    )
                                )
                            )
                    )

                    // Top row over thumbnail: Category badge & Favorite button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CategoryBadge(category = note.category)

                        FavoriteButton(
                            isFavorite = note.isFavorite,
                            onToggleFavorite = onToggleFavorite
                        )
                    }
                }
            } else {
                // Header when no thumbnail
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryBadge(category = note.category)

                    FavoriteButton(
                        isFavorite = note.isFavorite,
                        onToggleFavorite = onToggleFavorite
                    )
                }
            }

            // Content Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = if (note.thumbnailUrl.isNullOrBlank()) 0.dp else 6.dp)
            ) {
                // Author tag
                if (!note.author.isNullOrBlank()) {
                    Text(
                        text = "${note.author} • Instagram",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = NeonVioletLight
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }

                // Title
                Text(
                    text = note.title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 22.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Summary
                Text(
                    text = note.summary,
                    fontSize = 13.sp,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp
                )

                // Metadata Stats Chips
                val prepTime = note.structuredData.prepTime
                val ingCount = note.structuredData.ingredients.size
                val checkedIngCount = note.structuredData.ingredients.count { it.isChecked }
                val stepCount = note.structuredData.steps.size
                val placeCount = note.structuredData.places.size
                val servings = note.structuredData.servings
                val isFrench = LocalConfiguration.current.locales[0].language.startsWith("fr", ignoreCase = true)

                val hasStats = prepTime != null || ingCount > 0 || stepCount > 0 || placeCount > 0 || servings != null
                if (hasStats) {
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        prepTime?.let {
                            MetadataPill(text = it, color = EmeraldLight)
                        }
                        servings?.let { raw ->
                            val template = stringResource(R.string.servings_format, raw)
                            val text = NoteTextFormatter.formatServings(raw, isFrench) { count ->
                                template.replace(raw, count)
                            }
                            if (text.isNotBlank()) {
                                MetadataPill(text = text, color = CyanAccent)
                            }
                        }
                        if (ingCount > 0) {
                            val ingText = if (checkedIngCount > 0) {
                                stringResource(R.string.card_checklist_progress, checkedIngCount, ingCount)
                            } else {
                                stringResource(R.string.ing_count_format, ingCount)
                            }
                            MetadataPill(text = ingText, color = EmeraldLight)
                        }
                        if (stepCount > 0) {
                            MetadataPill(text = stringResource(R.string.steps_count_format, stepCount), color = TextSecondary)
                        }
                        if (placeCount > 0) {
                            MetadataPill(text = "📍 $placeCount", color = EmeraldLight)
                        }
                        if (note.structuredData.personalNotes.isNotBlank()) {
                            MetadataPill(text = "✏️", color = NeonVioletLight)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun CategoryBadge(category: NoteCategory) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(DarkSurface.copy(alpha = 0.85f))
            .border(1.dp, DarkBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = stringResource(category.labelRes),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary
        )
    }
}

@Composable
private fun FavoriteButton(
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(DarkSurface.copy(alpha = 0.85f))
            .border(1.dp, DarkBorder, CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggleFavorite
            )
    ) {
        Icon(
            imageVector = if (isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
            contentDescription = stringResource(R.string.content_desc_favorite),
            tint = if (isFavorite) GoldStar else TextSecondary,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun MetadataPill(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}
