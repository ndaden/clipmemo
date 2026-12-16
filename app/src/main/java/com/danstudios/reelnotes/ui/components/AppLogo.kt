package com.danstudios.reelnotes.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.danstudios.reelnotes.ui.theme.EditorialIndigo
import com.danstudios.reelnotes.ui.theme.EditorialTealDark

@Composable
fun AppLogo(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(
                Brush.linearGradient(
                    colors = listOf(EditorialIndigo, EditorialTealDark),
                    start = Offset(0f, 0f),
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(size * 0.22f)
        ) {
            val w = this.size.width
            val h = this.size.height
            val corner = w * 0.30f

            // Clean editorial note card silhouette
            drawRoundRect(
                color = Color.White.copy(alpha = 0.22f),
                cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
            )

            // Folded top-right bookmark ribbon
            val tabPath = Path().apply {
                moveTo(w - corner, 0f)
                lineTo(w - corner, corner)
                lineTo(w, corner)
                close()
            }
            drawPath(tabPath, color = Color.White.copy(alpha = 0.45f))

            // Play glyph centered inside the note
            val playPath = Path().apply {
                val cx = w * 0.50f
                val cy = h * 0.53f
                val pw = w * 0.30f
                val ph = h * 0.34f
                moveTo(cx - pw * 0.42f, cy - ph * 0.5f)
                lineTo(cx + pw * 0.58f, cy)
                lineTo(cx - pw * 0.42f, cy + ph * 0.5f)
                close()
            }
            drawPath(playPath, color = Color.White)
        }
    }
}
