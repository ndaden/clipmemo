package com.danstudios.reelnotes.ui.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.danstudios.reelnotes.R
import com.danstudios.reelnotes.domain.model.StepItem
import com.danstudios.reelnotes.domain.util.StepTimerDetector
import com.danstudios.reelnotes.ui.theme.ClipMemoTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StepList(
    title: String,
    steps: List<StepItem>,
    onToggleStep: (Int, Boolean) -> Unit,
    onStartTimer: ((totalSeconds: Int, stepLabel: String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = ClipMemoTheme.colors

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )

                val doneCount = steps.count { it.isDone }
                if (steps.isNotEmpty()) {
                    Text(
                        text = "$doneCount / ${steps.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (doneCount == steps.size) colors.successText else colors.textTertiary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            steps.forEachIndexed { index, step ->
                val isLast = index == steps.size - 1
                val detectedTimers = remember(step.instruction) {
                    StepTimerDetector.detectTimers(step.instruction)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.Top
                ) {
                    // Editorial Timeline Column: Number/Check Badge + Connecting Line
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(32.dp)
                            .fillMaxHeight()
                    ) {
                        val circleBg by animateColorAsState(
                            targetValue = if (step.isDone) colors.success else colors.primarySoft,
                            animationSpec = tween(durationMillis = 180),
                            label = "stepCircleBg"
                        )
                        val circleBorder by animateColorAsState(
                            targetValue = if (step.isDone) colors.success else colors.primaryBorder,
                            animationSpec = tween(durationMillis = 180),
                            label = "stepCircleBorder"
                        )

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(circleBg)
                                .border(1.dp, circleBorder, CircleShape)
                        ) {
                            if (step.isDone) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            } else {
                                Text(
                                    text = "${step.stepNumber}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.primaryText
                                )
                            }
                        }

                        if (!isLast) {
                            Box(
                                modifier = Modifier
                                    .width(1.5.dp)
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 18.dp)
                                    .background(if (step.isDone) colors.successBorder else colors.border)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // Interactive Step Content + Optional Detected Timers
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = if (isLast) 0.dp else 14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (step.isDone) colors.successSoft else colors.background)
                                .border(
                                    1.dp,
                                    if (step.isDone) colors.successBorder else colors.border,
                                    RoundedCornerShape(12.dp)
                                )
                                .toggleable(
                                    value = step.isDone,
                                    role = Role.Checkbox,
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(color = colors.primary),
                                    onValueChange = { isDone -> onToggleStep(step.stepNumber, isDone) }
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = step.instruction,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (step.isDone) colors.textTertiary else colors.textPrimary,
                                textDecoration = if (step.isDone) TextDecoration.LineThrough else TextDecoration.None
                            )
                        }

                        if (onStartTimer != null && detectedTimers.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                detectedTimers.forEach { timer ->
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(
                                                role = Role.Button,
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = ripple(color = colors.primary),
                                                onClick = {
                                                    onStartTimer(timer.totalSeconds, "#${step.stepNumber}")
                                                }
                                            )
                                            .padding(vertical = 2.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(colors.primarySoft)
                                                .border(1.dp, colors.primaryBorder, RoundedCornerShape(10.dp))
                                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Timer,
                                                contentDescription = null,
                                                tint = colors.primaryText,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = stringResource(R.string.timer_start_format, timer.displayLabel),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.primaryText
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
    }
}
