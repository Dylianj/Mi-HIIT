package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.HiitDangerTextButton
import com.example.ui.components.HiitPrimaryButton
import com.example.ui.components.HiitSectionHeader
import com.example.ui.components.HiitStatusBanner
import com.example.ui.components.HiitSurfaceCard
import com.example.ui.components.HiitTopBar
import com.example.ui.components.RpeScaleSelector
import com.example.ui.state.PendingRpeSession
import com.example.ui.theme.LocalHiitColors
import com.example.ui.util.formatMmSs

@Composable
fun RpeLogScreen(
    pending: PendingRpeSession,
    errorMessage: String?,
    onRpeChange: (Int) -> Unit,
    onNotesChange: (String) -> Unit,
    onSave: () -> Unit,
    onDiscard: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDiscard)
    val hiitColors = LocalHiitColors.current

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp)) {
            HiitTopBar(
                title = stringResource(R.string.rpe_title),
                subtitle = "${pending.displayTitle} · ${com.example.ui.util.formatSessionDate(pending.startedAtTimestamp)}",
                trailing = {
                    HiitDangerTextButton(
                        text = stringResource(R.string.action_discard),
                        onClick = onDiscard,
                        leadingIcon = Icons.Rounded.DeleteOutline
                    )
                }
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!errorMessage.isNullOrBlank()) {
                item(key = "save_error") {
                    HiitStatusBanner(
                        icon = Icons.Rounded.ErrorOutline,
                        message = errorMessage,
                        accentColor = hiitColors.danger,
                        containerColor = hiitColors.dangerBg
                    )
                }
            }

            item(key = "summary") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HiitSurfaceCard(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.rpe_summary_duration).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = com.example.ui.util.formatDurationCompact(pending.totalDurationSec),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    HiitSurfaceCard(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.rpe_summary_status).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (pending.completed) stringResource(R.string.rpe_status_complete)
                            else stringResource(R.string.rpe_status_partial),
                            style = MaterialTheme.typography.headlineMedium,
                            color = if (pending.completed) hiitColors.completed else hiitColors.warmup
                        )
                    }
                }
            }

            item(key = "rpe_picker") {
                HiitSectionHeader(
                    title = stringResource(R.string.rpe_score_label),
                    badge = stringResource(R.string.rpe_target_badge)
                )
                Spacer(modifier = Modifier.height(8.dp))
                HiitSurfaceCard {
                    Text(
                        text = rpeDescription(pending.rpeScore),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.rpe_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    RpeScaleSelector(
                        selectedScore = pending.rpeScore,
                        onSelect = onRpeChange,
                        modifier = Modifier.testTag("rpe_scale_selector")
                    )
                }
            }

            item(key = "notes") {
                HiitSectionHeader(title = stringResource(R.string.rpe_notes_label))
                Spacer(modifier = Modifier.height(8.dp))
                HiitSurfaceCard {
                    OutlinedTextField(
                        value = pending.notes,
                        onValueChange = onNotesChange,
                        placeholder = { Text(stringResource(R.string.rpe_notes_hint)) },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rpe_notes_input")
                    )
                }
            }

            if (pending.logs.isNotEmpty()) {
                item(key = "logs_header") {
                    HiitSectionHeader(
                        title = stringResource(R.string.rpe_logs_title),
                        badge = "${pending.logs.size}"
                    )
                }
                itemsIndexed(pending.logs) { index, log ->
                    HiitSurfaceCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = log.exerciseName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = log.variantUsed.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            val metricText = buildString {
                                if (log.repsCompleted != null) append("${log.repsCompleted} reps")
                                if (log.durationSec != null) {
                                    if (isNotEmpty()) append(" · ")
                                    append("${log.durationSec}s")
                                }
                                if (log.weightKg != null) {
                                    if (isNotEmpty()) append(" · ")
                                    append("${log.weightKg} kg")
                                }
                                if (!log.machineResistance.isNullOrBlank()) {
                                    if (isNotEmpty()) append(" · ")
                                    append(log.machineResistance)
                                }
                            }
                            Text(
                                text = metricText,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (index < pending.logs.lastIndex) {
                            Spacer(modifier = Modifier.height(2.dp))
                            HorizontalDivider(color = hiitColors.subtleBorder.copy(alpha = 0f))
                        }
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.background,
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                HiitPrimaryButton(
                    text = if (pending.isSaving) "Guardando..." else stringResource(R.string.action_save_session),
                    onClick = onSave,
                    enabled = !pending.isSaving,
                    leadingIcon = Icons.Rounded.Check,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_rpe_session_button")
                )
            }
        }
    }
}

private fun rpeDescription(score: Int): String = when (score) {
    in 1..3 -> "RPE $score · Muy suave / recuperación"
    in 4..6 -> "RPE $score · Esfuerzo moderado"
    7 -> "RPE 7 · Intenso, reserva amplia (3+ reps)"
    8 -> "RPE 8 · Meta ideal (controlado, 2 reps en recámara)"
    9 -> "RPE 9 · Muy exigente (casi al límite)"
    else -> "RPE 10 · Esfuerzo máximo absoluto"
}
