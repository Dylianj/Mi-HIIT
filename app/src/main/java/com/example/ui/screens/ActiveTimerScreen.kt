package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.service.TimerSnapshot
import com.example.ui.components.HiitDangerTextButton
import com.example.ui.components.HiitPrimaryButton
import com.example.ui.components.HiitSecondaryButton
import com.example.ui.components.HiitStatusBanner
import com.example.ui.components.HiitSurfaceCard
import com.example.ui.components.HiitTopBar
import com.example.ui.components.MetricStepper
import com.example.ui.components.TimerDisplayCard
import com.example.ui.theme.LocalHiitColors
import com.example.ui.util.formatMmSs

@Composable
fun ActiveTimerScreen(
    snapshot: TimerSnapshot,
    audioFocusLost: Boolean,
    audioWarning: String?,
    onTogglePause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onCompleteReps: () -> Unit,
    onPendingRepsChange: (Int) -> Unit,
    onPendingWeightChange: (String) -> Unit,
    onAcknowledgeHardware: () -> Unit,
    onRequestAudioResume: () -> Unit,
    onFinishToRpe: () -> Unit,
    onDiscardAndExit: () -> Unit,
    onBackToTabs: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showExitDialog by remember { mutableStateOf(false) }

    BackHandler {
        showExitDialog = true
    }

    val hiitColors = LocalHiitColors.current
    val step = snapshot.currentStep
    val remainingSec = ((snapshot.stepRemainingMs + 999L) / 1000L).toInt()
    val elapsedStepSec = (snapshot.stepElapsedMs / 1000L).toInt()
    val totalElapsedSec = (snapshot.totalElapsedMs / 1000L).toInt()
    val phaseColor = hiitColors.colorFor(snapshot.displayPhase)

    val displayTime = if (step?.isRepBased == true) {
        "Serie: ${formatMmSs(elapsedStepSec)}"
    } else {
        formatMmSs(remainingSec)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp)) {
            HiitTopBar(
                title = snapshot.displayRoutineTitle,
                subtitle = step?.blockTitle ?: "",
                onBack = onBackToTabs,
                trailing = {
                    HiitDangerTextButton(
                        text = stringResource(R.string.action_finish),
                        onClick = { showExitDialog = true },
                        leadingIcon = Icons.Rounded.Stop,
                        modifier = Modifier.testTag("timer_finish_button")
                    )
                }
            )
            LinearProgressIndicator(
                progress = { snapshot.overallProgressFraction },
                color = phaseColor,
                trackColor = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AnimatedVisibility(visible = audioFocusLost) {
                HiitStatusBanner(
                    icon = Icons.Rounded.VolumeOff,
                    message = stringResource(R.string.audio_focus_lost_banner),
                    accentColor = hiitColors.warmup,
                    containerColor = hiitColors.warmup.copy(alpha = 0.14f),
                    onClick = onRequestAudioResume
                )
            }

            if (!audioWarning.isNullOrBlank()) {
                HiitStatusBanner(
                    icon = Icons.Rounded.VolumeOff,
                    message = audioWarning,
                    accentColor = hiitColors.workEffort,
                    containerColor = hiitColors.workEffort.copy(alpha = 0.14f)
                )
            }

            if (step?.isHardwareSwap == true && !snapshot.hardwareAlertAcknowledged) {
                HiitSurfaceCard(
                    containerColor = hiitColors.workEffort.copy(alpha = 0.16f),
                    borderColor = hiitColors.workEffort
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        HiitSecondaryButton(
                            text = "OK",
                            onClick = onAcknowledgeHardware,
                            leadingIcon = Icons.Rounded.SwapVert,
                            borderColor = hiitColors.workEffort,
                            contentColor = hiitColors.workEffort,
                            modifier = Modifier.testTag("ack_hardware_swap_button")
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.timer_hardware_alert_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = hiitColors.workEffort
                            )
                            Text(
                                text = stringResource(R.string.timer_hardware_alert_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            TimerDisplayCard(
                phase = snapshot.displayPhase,
                exerciseName = step?.exerciseName ?: "",
                progressBadge = step?.progressBadge ?: "",
                timeLabel = displayTime,
                progressFraction = snapshot.stepProgressFraction,
                isRepBased = step?.isRepBased == true,
                targetRepsHint = step?.targetRepsHint,
                nextLabel = snapshot.nextStep?.let { "${stringResource(R.string.timer_next_prefix)} ${it.exerciseName}" },
                elapsedTotalLabel = "${stringResource(R.string.timer_elapsed_label)} ${formatMmSs(totalElapsedSec)}"
            )

            if (step != null) {
                HiitSurfaceCard {
                    Text(
                        text = step.instruction,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!step.isRepBased && remainingSec > 0) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Restante: ${remainingSec}s · Fase: ${snapshot.displayPhase.shortLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (step?.isRepBased == true) {
                HiitSurfaceCard {
                    Text(
                        text = stringResource(R.string.timer_reps_log_title),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        MetricStepper(
                            label = stringResource(R.string.timer_reps_label),
                            value = snapshot.pendingRepsInput,
                            onValueChange = onPendingRepsChange,
                            minValue = 0,
                            maxValue = 100,
                            modifier = Modifier.weight(1.2f)
                        )
                        OutlinedTextField(
                            value = snapshot.pendingWeightKgInput,
                            onValueChange = onPendingWeightChange,
                            label = { Text(stringResource(R.string.timer_weight_label)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    val restPreview = snapshot.nextStep?.takeIf { it.phase == com.example.data.model.TimerPhase.REST }?.durationSec ?: 60
                    HiitPrimaryButton(
                        text = "${stringResource(R.string.action_done_reps)} → ${restPreview}s desc.",
                        onClick = onCompleteReps,
                        leadingIcon = Icons.Rounded.CheckCircle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rep_done_button")
                    )
                }
            }
        }

        // Centered circular transport controls matching Earthy Green mockup
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(22.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onSkipPrevious,
                    enabled = snapshot.currentStepIndex > 0,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("timer_prev_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = stringResource(R.string.action_previous),
                        tint = if (snapshot.currentStepIndex > 0) MaterialTheme.colorScheme.onSurface
                        else hiitColors.mutedText,
                        modifier = Modifier.padding(14.dp)
                    )
                }

                Surface(
                    onClick = onTogglePause,
                    shape = CircleShape,
                    color = if (snapshot.isPaused) MaterialTheme.colorScheme.primary else phaseColor,
                    modifier = Modifier
                        .size(72.dp)
                        .testTag("timer_pause_resume_button")
                ) {
                    Icon(
                        imageVector = if (snapshot.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = if (snapshot.isPaused) stringResource(R.string.action_resume)
                        else stringResource(R.string.action_pause),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(18.dp)
                    )
                }

                Surface(
                    onClick = onSkipNext,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("timer_next_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.action_skip),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            HiitSecondaryButton(
                text = if (snapshot.isPaused) stringResource(R.string.action_resume)
                else stringResource(R.string.action_pause),
                onClick = onTogglePause,
                leadingIcon = if (snapshot.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                modifier = Modifier.widthIn(min = 190.dp)
            )
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    text = stringResource(R.string.timer_exit_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.timer_exit_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                HiitPrimaryButton(
                    text = stringResource(R.string.timer_save_partial),
                    onClick = {
                        showExitDialog = false
                        onFinishToRpe()
                    },
                    modifier = Modifier.testTag("exit_save_partial_button")
                )
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HiitDangerTextButton(
                        text = stringResource(R.string.action_discard),
                        onClick = {
                            showExitDialog = false
                            onDiscardAndExit()
                        }
                    )
                    HiitSecondaryButton(
                        text = stringResource(R.string.action_cancel),
                        onClick = { showExitDialog = false }
                    )
                }
            }
        )
    }
}
