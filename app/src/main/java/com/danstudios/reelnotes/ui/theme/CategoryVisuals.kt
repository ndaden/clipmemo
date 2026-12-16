package com.danstudios.reelnotes.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.danstudios.reelnotes.domain.model.NoteCategory

@Immutable
data class CategoryVisualStyle(
    val icon: ImageVector,
    val contentColor: Color,
    val containerColor: Color,
    val borderColor: Color
)

fun NoteCategory.vectorIcon(): ImageVector = when (this) {
    NoteCategory.RECIPE -> Icons.Outlined.Restaurant
    NoteCategory.TUTORIAL -> Icons.Outlined.Build
    NoteCategory.WORKOUT -> Icons.Outlined.FitnessCenter
    NoteCategory.TIPS_INFO -> Icons.Outlined.Lightbulb
    NoteCategory.TRAVEL -> Icons.Outlined.Explore
    NoteCategory.PRODUCT -> Icons.Outlined.ShoppingBag
    NoteCategory.GENERAL -> Icons.Outlined.BookmarkBorder
}

@Composable
fun NoteCategory.visualStyle(): CategoryVisualStyle {
    val isDark = ClipMemoTheme.colors.isDark
    return when (this) {
        NoteCategory.RECIPE -> if (isDark) {
            CategoryVisualStyle(
                icon = vectorIcon(),
                contentColor = Color(0xFFFBBF24),
                containerColor = Color(0xFF2B2111),
                borderColor = Color(0xFFF59E0B).copy(alpha = 0.45f)
            )
        } else {
            CategoryVisualStyle(
                icon = vectorIcon(),
                contentColor = Color(0xFFB45309),
                containerColor = Color(0xFFFFFBEB),
                borderColor = Color(0xFFFDE68A)
            )
        }

        NoteCategory.WORKOUT -> if (isDark) {
            CategoryVisualStyle(
                icon = vectorIcon(),
                contentColor = Color(0xFF34D399),
                containerColor = Color(0xFF0F2922),
                borderColor = Color(0xFF10B981).copy(alpha = 0.45f)
            )
        } else {
            CategoryVisualStyle(
                icon = vectorIcon(),
                contentColor = Color(0xFF047857),
                containerColor = Color(0xFFECFDF5),
                borderColor = Color(0xFFA7F3D0)
            )
        }

        NoteCategory.TUTORIAL -> if (isDark) {
            CategoryVisualStyle(
                icon = vectorIcon(),
                contentColor = Color(0xFF2DD4BF),
                containerColor = Color(0xFF112E2E),
                borderColor = Color(0xFF14B8A6).copy(alpha = 0.45f)
            )
        } else {
            CategoryVisualStyle(
                icon = vectorIcon(),
                contentColor = Color(0xFF0F766E),
                containerColor = Color(0xFFF0FDFA),
                borderColor = Color(0xFF99F6E4)
            )
        }

        NoteCategory.TIPS_INFO -> if (isDark) {
            CategoryVisualStyle(
                icon = vectorIcon(),
                contentColor = Color(0xFFA5B4FC),
                containerColor = Color(0xFF1E2243),
                borderColor = Color(0xFF6366F1).copy(alpha = 0.45f)
            )
        } else {
            CategoryVisualStyle(
                icon = vectorIcon(),
                contentColor = Color(0xFF4338CA),
                containerColor = Color(0xFFEEF2FF),
                borderColor = Color(0xFFC7D2FE)
            )
        }

        NoteCategory.TRAVEL -> if (isDark) {
            CategoryVisualStyle(
                icon = vectorIcon(),
                contentColor = Color(0xFF60A5FA),
                containerColor = Color(0xFF15253E),
                borderColor = Color(0xFF3B82F6).copy(alpha = 0.45f)
            )
        } else {
            CategoryVisualStyle(
                icon = vectorIcon(),
                contentColor = Color(0xFF1D4ED8),
                containerColor = Color(0xFFEFF6FF),
                borderColor = Color(0xFFBFDBFE)
            )
        }

        NoteCategory.PRODUCT -> if (isDark) {
            CategoryVisualStyle(
                icon = vectorIcon(),
                contentColor = Color(0xFFF472B6),
                containerColor = Color(0xFF2F1829),
                borderColor = Color(0xFFEC4899).copy(alpha = 0.45f)
            )
        } else {
            CategoryVisualStyle(
                icon = vectorIcon(),
                contentColor = Color(0xFFBE185D),
                containerColor = Color(0xFFFDF2F8),
                borderColor = Color(0xFFFBCFE8)
            )
        }

        NoteCategory.GENERAL -> if (isDark) {
            CategoryVisualStyle(
                icon = vectorIcon(),
                contentColor = Color(0xFFCBD5E1),
                containerColor = Color(0xFF1C202E),
                borderColor = Color(0xFF384057)
            )
        } else {
            CategoryVisualStyle(
                icon = vectorIcon(),
                contentColor = Color(0xFF334155),
                containerColor = Color(0xFFF1F5F9),
                borderColor = Color(0xFFCBD5E1)
            )
        }
    }
}
