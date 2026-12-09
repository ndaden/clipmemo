package com.danstudios.reelnotes.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.danstudios.reelnotes.R
import com.danstudios.reelnotes.domain.model.IngredientItem
import com.danstudios.reelnotes.domain.model.StepItem
import com.danstudios.reelnotes.domain.util.StepTimerDetector
import com.danstudios.reelnotes.ui.theme.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HandsFreeModeDialog(
    title: String,
    steps: List<StepItem>,
    ingredients: List<IngredientItem>,
    activeTimerRemainingSec: Int?,
    isTimerRunning: Boolean,
    onStartTimer: (Int, String) -> Unit,
    onToggleTimerPause: () -> Unit,
    onAddOneMinute: () -> Unit,
    onStopTimer: () -> Unit,
    onToggleStepDone: (Int, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    if (steps.isEmpty()) return
    val withLocalized = rememberLocalizedDialogProviders()

    var currentIndex by remember {
        val firstUndone = steps.indexOfFirst { !it.isDone }
        mutableIntStateOf(if (firstUndone >= 0) firstUndone else 0)
    }
    val safeIndex = currentIndex.coerceIn(0, steps.lastIndex)
    val currentStep = steps[safeIndex]
    val detectedTimers = remember(currentStep.instruction) {
        StepTimerDetector.detectTimers(currentStep.instruction)
    }

    // Mentioned ingredients in current step for quick at-a-glance quantity check
    val relevantIngredients = remember(currentStep.instruction, ingredients) {
        val lowerInst = currentStep.instruction.lowercase()
        ingredients.filter { ing ->
            val words = ing.name.lowercase().split(" ").filter { it.length >= 3 }
            words.any { lowerInst.contains(it) }
        }
    }

    BackHandler(onBack = onDismiss)

    val view = LocalView.current
    DisposableEffect(view) {
        val prev = view.keepScreenOn
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = prev
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(10f),
        color = DarkBackground
    ) {
        withLocalized {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                    // Top Bar: Close + Step progress + Screen Awake Pill
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(DarkSurfaceElevated)
                                    .border(1.dp, DarkBorder, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.btn_close),
                                    tint = TextPrimary
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(EmeraldSuccess.copy(alpha = 0.14f))
                                    .border(1.dp, EmeraldSuccess.copy(alpha = 0.4f), RoundedCornerShape(999.dp))
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LightMode,
                                    contentDescription = null,
                                    tint = EmeraldLight,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.hands_free_screen_stays_on),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = EmeraldLight
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextSecondary,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.hands_free_step_progress, safeIndex + 1, steps.size),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = NeonVioletLight
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { (safeIndex + 1).toFloat() / steps.size.toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = NeonViolet,
                            trackColor = DarkSurfaceElevated,
                            gapSize = 0.dp,
                            drawStopIndicator = {}
                        )
                    }

                    // Center Huge Instruction Card
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = 20.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = currentStep.instruction,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            lineHeight = 34.sp
                        )

                        if (relevantIngredients.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(20.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                relevantIngredients.forEach { ing ->
                                    val qty = listOfNotNull(ing.amount, ing.unit).filter { it.isNotBlank() }.joinToString(" ")
                                    val label = if (qty.isNotBlank()) "$qty ${ing.name}" else ing.name
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(DarkSurfaceElevated)
                                            .border(1.dp, CyanAccent.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = CyanAccent
                                        )
                                    }
                                }
                            }
                        }

                        if (detectedTimers.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(20.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                detectedTimers.forEach { t ->
                                    Button(
                                        onClick = { onStartTimer(t.totalSeconds, "#${currentStep.stepNumber}") },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = NeonViolet.copy(alpha = 0.22f),
                                            contentColor = NeonVioletLight
                                        ),
                                        border = BorderStroke(1.dp, NeonViolet)
                                    ) {
                                        Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.timer_start_format, t.displayLabel),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Active Timer (if any) + Large Prev / Next Navigation Buttons
                    Column(
                        modifier = Modifier.padding(bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (activeTimerRemainingSec != null) {
                            ActiveTimerBar(
                                remainingSeconds = activeTimerRemainingSec,
                                isRunning = isTimerRunning,
                                onTogglePause = onToggleTimerPause,
                                onAddOneMin = onAddOneMinute,
                                onStop = onStopTimer
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = { if (safeIndex > 0) currentIndex = safeIndex - 1 },
                                enabled = safeIndex > 0,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, DarkBorderHover),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.hands_free_prev), fontWeight = FontWeight.SemiBold)
                            }

                            val isLastStep = safeIndex == steps.lastIndex
                            Button(
                                onClick = {
                                    onToggleStepDone(currentStep.stepNumber, true)
                                    if (isLastStep) {
                                        onDismiss()
                                    } else {
                                        currentIndex = safeIndex + 1
                                    }
                                },
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(56.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isLastStep) EmeraldSuccess else NeonViolet,
                                    contentColor = Color.White
                                )
                            ) {
                                Text(
                                    text = if (isLastStep)
                                        stringResource(R.string.hands_free_finish)
                                    else
                                        stringResource(R.string.hands_free_next),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = if (isLastStep) Icons.Default.Check else Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null
                                )
                            }
                        }
                    }
                }
        }
    }
}

@Composable
fun ActiveTimerBar(
    remainingSeconds: Int,
    isRunning: Boolean,
    onTogglePause: () -> Unit,
    onAddOneMin: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isFinished = remainingSeconds <= 0
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(
                1.dp,
                if (isFinished) EmeraldSuccess else NeonViolet,
                RoundedCornerShape(16.dp)
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = if (isFinished)
                        stringResource(R.string.timer_finished_label)
                    else
                        stringResource(R.string.timer_active_label),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isFinished) EmeraldLight else NeonVioletLight
                )
                Text(
                    text = StepTimerDetector.formatCountdown(remainingSeconds),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!isFinished) {
                    TextButton(onClick = onTogglePause) {
                        Text(
                            text = if (isRunning) stringResource(R.string.timer_pause) else stringResource(R.string.timer_resume),
                            color = NeonVioletLight,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
                TextButton(onClick = onAddOneMin) {
                    Text(
                        text = stringResource(R.string.timer_plus_one_min),
                        color = CyanAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
                TextButton(onClick = onStop) {
                    Text(
                        text = stringResource(R.string.timer_stop),
                        color = ErrorRed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}
