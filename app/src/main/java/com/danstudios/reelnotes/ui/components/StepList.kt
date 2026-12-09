package com.danstudios.reelnotes.ui.components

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
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danstudios.reelnotes.R
import com.danstudios.reelnotes.domain.model.StepItem
import com.danstudios.reelnotes.domain.util.StepTimerDetector
import com.danstudios.reelnotes.ui.theme.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StepList(
    title: String,
    steps: List<StepItem>,
    onToggleStep: (Int, Boolean) -> Unit,
    onStartTimer: ((totalSeconds: Int, stepLabel: String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )

        Spacer(modifier = Modifier.height(12.dp))

        steps.forEachIndexed { index, step ->
            val isLast = index == steps.size - 1
            val detectedTimers = remember(step.instruction) {
                StepTimerDetector.detectTimers(step.instruction)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onToggleStep(step.stepNumber, !step.isDone) }
                    ),
                verticalAlignment = Alignment.Top
            ) {
                // Timeline Column: Circle Badge + Dynamic Connecting Line
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(32.dp)
                        .fillMaxHeight()
                ) {
                    val circleBg by animateColorAsState(
                        targetValue = if (step.isDone) EmeraldSuccess else DarkSurfaceElevated,
                        animationSpec = tween(durationMillis = 200),
                        label = "stepCircleBg"
                    )
                    val circleBorder by animateColorAsState(
                        targetValue = if (step.isDone) EmeraldSuccess else DarkBorder,
                        animationSpec = tween(durationMillis = 200),
                        label = "stepCircleBorder"
                    )

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(circleBg)
                            .border(1.dp, circleBorder, CircleShape)
                    ) {
                        Text(
                            text = "${step.stepNumber}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (step.isDone) Color.White else TextSecondary
                        )
                    }

                    if (!isLast) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .weight(1f)
                                .defaultMinSize(minHeight = 20.dp)
                                .background(DarkBorder)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Step Instruction Text + Optional Inline Detected Timer Chips
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 3.dp, bottom = if (isLast) 0.dp else 20.dp)
                ) {
                    Text(
                        text = step.instruction,
                        fontSize = 14.sp,
                        color = if (step.isDone) TextTertiary else TextPrimary,
                        textDecoration = if (step.isDone) TextDecoration.LineThrough else TextDecoration.None,
                        lineHeight = 20.sp
                    )

                    if (onStartTimer != null && detectedTimers.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            detectedTimers.forEach { timer ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(NeonViolet.copy(alpha = 0.14f))
                                        .border(1.dp, NeonViolet.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                        .clickable {
                                            onStartTimer(timer.totalSeconds, "#${step.stepNumber}")
                                        }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Timer,
                                        contentDescription = null,
                                        tint = NeonVioletLight,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = stringResource(R.string.timer_start_format, timer.displayLabel),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = NeonVioletLight
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
