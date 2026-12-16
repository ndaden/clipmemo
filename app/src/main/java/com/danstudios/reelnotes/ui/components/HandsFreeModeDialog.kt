package com.danstudios.reelnotes.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.danstudios.reelnotes.R
import com.danstudios.reelnotes.domain.model.IngredientItem
import com.danstudios.reelnotes.domain.model.StepItem
import com.danstudios.reelnotes.domain.util.StepTimerDetector
import com.danstudios.reelnotes.ui.theme.ClipMemoTheme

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
    val colors = ClipMemoTheme.colors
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
        color = colors.background
    ) {
        withLocalized {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    // Top Bar: 48dp Close Button + Screen Awake Pill
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(colors.surface)
                                    .border(1.dp, colors.border, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.btn_close),
                                    tint = colors.textPrimary
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(colors.successSoft)
                                    .border(1.dp, colors.successBorder, RoundedCornerShape(999.dp))
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LightMode,
                                    contentDescription = null,
                                    tint = colors.successText,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.hands_free_screen_stays_on),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.successText
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.hands_free_step_progress, safeIndex + 1, steps.size),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.primaryText
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { (safeIndex + 1).toFloat() / steps.size.toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = colors.primary,
                            trackColor = colors.surfaceElevated,
                            gapSize = 0.dp,
                            drawStopIndicator = {}
                        )
                    }

                    // Center High-Legibility Editorial Step Card
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = 20.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = colors.surface),
                            border = BorderStroke(1.dp, colors.border),
                            elevation = CardDefaults.cardElevation(
                                defaultElevation = if (colors.isDark) 0.dp else 2.dp
                            )
                        ) {
                            Column(modifier = Modifier.padding(24.dp)) {
                                Text(
                                    text = currentStep.instruction,
                                    style = MaterialTheme.typography.headlineLarge.copy(lineHeight = 36.sp),
                                    color = colors.textPrimary
                                )

                                if (relevantIngredients.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(20.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        relevantIngredients.forEach { ing ->
                                            val qty = listOfNotNull(ing.amount, ing.unit)
                                                .filter { it.isNotBlank() }
                                                .joinToString(" ")
                                            val label = if (qty.isNotBlank()) "$qty ${ing.name}" else ing.name
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(colors.accentSoft)
                                                    .border(1.dp, colors.accentBorder, RoundedCornerShape(10.dp))
                                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = colors.accentText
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
                                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = colors.primarySoft,
                                                    contentColor = colors.primaryText
                                                ),
                                                border = BorderStroke(1.dp, colors.primaryBorder)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Timer,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = stringResource(R.string.timer_start_format, t.displayLabel),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Active Timer + Large 56dp Prev / Next Navigation Buttons
                    Column(
                        modifier = Modifier.padding(bottom = 8.dp),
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
                                border = BorderStroke(1.dp, colors.borderStrong),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = colors.surface,
                                    contentColor = colors.textPrimary
                                )
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.hands_free_prev),
                                    style = MaterialTheme.typography.titleSmall
                                )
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
                                    .weight(1.35f)
                                    .height(56.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isLastStep) colors.success else colors.primary,
                                    contentColor = Color.White
                                )
                            ) {
                                Text(
                                    text = if (isLastStep)
                                        stringResource(R.string.hands_free_finish)
                                    else
                                        stringResource(R.string.hands_free_next),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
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
    val colors = ClipMemoTheme.colors
    val isFinished = remainingSeconds <= 0

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.5.dp, if (isFinished) colors.success else colors.primary),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (colors.isDark) 0.dp else 4.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = if (isFinished)
                        stringResource(R.string.timer_finished_label)
                    else
                        stringResource(R.string.timer_active_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isFinished) colors.successText else colors.primaryText
                )
                Text(
                    text = StepTimerDetector.formatCountdown(remainingSeconds),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textPrimary
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!isFinished) {
                    TextButton(
                        onClick = onTogglePause,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(
                            text = if (isRunning) stringResource(R.string.timer_pause) else stringResource(R.string.timer_resume),
                            color = colors.primaryText,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                TextButton(
                    onClick = onAddOneMin,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.timer_plus_one_min),
                        color = colors.accentText,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                TextButton(
                    onClick = onStop,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.timer_stop),
                        color = colors.dangerText,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
