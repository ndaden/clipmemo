package com.danstudios.reelnotes.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.danstudios.reelnotes.ui.theme.BistroAmber
import com.danstudios.reelnotes.ui.theme.BistroDarkBackground
import com.danstudios.reelnotes.ui.theme.BistroDarkTextPrimary

@Composable
fun AppLogo(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp
) {
    val shape = RoundedCornerShape(size * 0.28f)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF2A2118), BistroDarkBackground),
                    center = Offset.Unspecified
                )
            )
            .border(
                width = (size * 0.035f).coerceAtLeast(1.dp),
                color = BistroAmber.copy(alpha = 0.35f),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height

            // Top knob of the chef's cloche (soft cream)
            drawCircle(
                color = BistroDarkTextPrimary,
                radius = w * 0.056f,
                center = Offset(w * 0.50f, h * 0.295f)
            )

            // Serving cloche dome (amber) with centered Play triangle cutout
            val domePath = Path().apply {
                fillType = PathFillType.EvenOdd
                val domeRect = Rect(
                    left = w * 0.22f,
                    top = h * 0.33f,
                    right = w * 0.78f,
                    bottom = h * 0.89f
                )
                arcTo(
                    rect = domeRect,
                    startAngleDegrees = 180f,
                    sweepAngleDegrees = 180f,
                    forceMoveTo = false
                )
                close()

                // Play cutout
                val cx = w * 0.50f
                val cy = h * 0.50f
                val pw = w * 0.145f
                val ph = h * 0.165f
                moveTo(cx - pw * 0.42f, cy - ph * 0.5f)
                lineTo(cx + pw * 0.58f, cy)
                lineTo(cx - pw * 0.42f, cy + ph * 0.5f)
                close()
            }
            drawPath(path = domePath, color = BistroAmber)

            // Serving platter bar (soft cream)
            val barWidth = w * 0.64f
            val barHeight = h * 0.055f
            drawRoundRect(
                color = BistroDarkTextPrimary,
                topLeft = Offset((w - barWidth) / 2f, h * 0.655f),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
            )
        }
    }
}
