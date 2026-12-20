package com.danstudios.reelnotes.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.danstudios.reelnotes.R
import com.danstudios.reelnotes.ui.theme.ClipMemoTheme

private data class OnboardingBubble(
    val badgeRes: Int,
    val titleRes: Int,
    val descRes: Int,
    val icon: ImageVector,
    val useAccent: Boolean = false
)

private val onboardingBubbles = listOf(
    OnboardingBubble(
        badgeRes = R.string.onboarding_bubble1_badge,
        titleRes = R.string.onboarding_bubble1_title,
        descRes = R.string.onboarding_bubble1_desc,
        icon = Icons.Outlined.HourglassBottom,
        useAccent = false
    ),
    OnboardingBubble(
        badgeRes = R.string.onboarding_bubble2_badge,
        titleRes = R.string.onboarding_bubble2_title,
        descRes = R.string.onboarding_bubble2_desc,
        icon = Icons.Outlined.Share,
        useAccent = true
    ),
    OnboardingBubble(
        badgeRes = R.string.onboarding_bubble3_badge,
        titleRes = R.string.onboarding_bubble3_title,
        descRes = R.string.onboarding_bubble3_desc,
        icon = Icons.Outlined.Timer,
        useAccent = false
    ),
    OnboardingBubble(
        badgeRes = R.string.onboarding_bubble4_badge,
        titleRes = R.string.onboarding_bubble4_title,
        descRes = R.string.onboarding_bubble4_desc,
        icon = Icons.Outlined.RestaurantMenu,
        useAccent = true
    )
)

@Composable
fun OnboardingDialog(
    onDismiss: () -> Unit,
    onTrySampleReel: () -> Unit,
    onConnectInstagram: () -> Unit
) {
    val colors = ClipMemoTheme.colors
    val withLocalized = rememberLocalizedDialogProviders()
    var currentStep by remember { mutableIntStateOf(0) }
    val totalSteps = onboardingBubbles.size
    val isLastStep = currentStep == totalSteps - 1

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        withLocalized {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(28.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // Header row: Logo + Step Counter + Skip button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AppLogo(size = 34.dp)
                            Text(
                                text = stringResource(
                                    R.string.onboarding_step_counter,
                                    currentStep + 1,
                                    totalSteps
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textTertiary,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        TextButton(
                            onClick = onDismiss,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = colors.textSecondary
                            )
                        ) {
                            Text(
                                text = stringResource(R.string.onboarding_skip),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    // Progress dots
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(totalSteps) { index ->
                            val active = index == currentStep
                            val completed = index < currentStep
                            Box(
                                modifier = Modifier
                                    .height(5.dp)
                                    .weight(if (active) 2.2f else 1f)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            active -> colors.primary
                                            completed -> colors.primary.copy(alpha = 0.45f)
                                            else -> colors.borderStrong
                                        }
                                    )
                            )
                        }
                    }

                    // Animated speech-bubble card content
                    AnimatedContent(
                        targetState = currentStep,
                        transitionSpec = {
                            val forward = targetState > initialState
                            (slideInHorizontally(
                                animationSpec = tween(260),
                                initialOffsetX = { if (forward) it / 3 else -it / 3 }
                            ) + fadeIn(tween(220))).togetherWith(
                                slideOutHorizontally(
                                    animationSpec = tween(220),
                                    targetOffsetX = { if (forward) -it / 3 else it / 3 }
                                ) + fadeOut(tween(180))
                            )
                        },
                        label = "onboardingBubble"
                    ) { step ->
                        val bubble = onboardingBubbles[step]
                        val badgeBg = if (bubble.useAccent) colors.accentSoft else colors.primarySoft
                        val badgeBorder = if (bubble.useAccent) colors.accentBorder else colors.primaryBorder
                        val badgeTint = if (bubble.useAccent) colors.accentText else colors.primaryText

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(colors.background)
                                .border(1.dp, colors.border, RoundedCornerShape(22.dp))
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(badgeBg)
                                        .border(1.dp, badgeBorder, RoundedCornerShape(12.dp))
                                ) {
                                    Icon(
                                        imageVector = bubble.icon,
                                        contentDescription = null,
                                        tint = badgeTint,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(badgeBg)
                                        .border(1.dp, badgeBorder, RoundedCornerShape(999.dp))
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = stringResource(bubble.badgeRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = badgeTint,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Text(
                                text = stringResource(bubble.titleRes),
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                text = stringResource(bubble.descRes),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                        }
                    }

                    // Action buttons
                    if (!isLastStep) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (currentStep > 0) {
                                OutlinedButton(
                                    onClick = { currentStep -= 1 },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp),
                                    border = BorderStroke(1.dp, colors.borderStrong),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = colors.textPrimary
                                    ),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.onboarding_back),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }

                            Button(
                                onClick = { currentStep += 1 },
                                modifier = Modifier
                                    .weight(if (currentStep > 0) 1.4f else 1f)
                                    .defaultMinSize(minHeight = 48.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.primary,
                                    contentColor = colors.onPrimary
                                ),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.onboarding_next),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.primary,
                                    contentColor = colors.onPrimary
                                ),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.onboarding_btn_start),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            OutlinedButton(
                                onClick = onTrySampleReel,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp),
                                border = BorderStroke(1.dp, colors.primaryBorder),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = colors.primarySoft,
                                    contentColor = colors.primaryText
                                ),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.onboarding_btn_try_sample),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }

                            TextButton(
                                onClick = onConnectInstagram,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 42.dp),
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = colors.textSecondary
                                )
                            ) {
                                Text(
                                    text = stringResource(R.string.onboarding_btn_connect_insta),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
