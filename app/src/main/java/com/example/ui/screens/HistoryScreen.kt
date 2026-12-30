package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BarExerciseProgress
import com.example.data.model.WorkoutSessionModel
import com.example.ui.components.HiitDangerTextButton
import com.example.ui.components.HiitSecondaryButton
import com.example.ui.components.HiitSectionHeader
import com.example.ui.components.HiitStatusBanner
import com.example.ui.components.HiitSurfaceCard
import com.example.ui.components.HiitTopBar
import com.example.ui.state.HistoryUiState
import com.example.ui.theme.LocalHiitColors
import com.example.ui.util.formatDurationCompact
import com.example.ui.util.formatSessionDate

@Composable
fun HistoryScreen(
    state: HistoryUiState,
    onDeleteSession: (Long) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hiitColors = LocalHiitColors.current
    var pendingDelete by remember { mutableStateOf<WorkoutSessionModel?>(null) }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp)) {
            HiitTopBar(title = stringResource(R.string.history_title))
        }

        when {
            state.isLoading -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            state.errorMessage != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    HiitStatusBanner(
                        icon = Icons.Rounded.ErrorOutline,
                        message = state.errorMessage,
                        accentColor = hiitColors.danger,
                        containerColor = hiitColors.dangerBg
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    HiitSecondaryButton(
                        text = stringResource(R.string.action_retry),
                        onClick = onRetry
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "sessions_header") {
                        HiitSectionHeader(
                            title = stringResource(R.string.history_sessions_section),
                            badge = if (state.sessions.isNotEmpty()) "${state.sessions.size}" else null
                        )
                    }

                    if (state.sessions.isEmpty()) {
                        item(key = "sessions_empty") {
                            HiitSurfaceCard {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = stringResource(R.string.history_empty_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = stringResource(R.string.history_empty_body),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        items(
                            items = state.sessions,
                            key = { it.id }
                        ) { session ->
                            SessionHistoryCard(
                                session = session,
                                onDeleteClick = { pendingDelete = session }
                            )
                        }
                    }

                    if (state.barProgress.isNotEmpty()) {
                        item(key = "bar_progress_header") {
                            Spacer(modifier = Modifier.height(8.dp))
                            HiitSectionHeader(
                                title = stringResource(R.string.history_bar_section),
                                badge = "${state.barProgress.size}"
                            )
                        }
                        items(
                            items = state.barProgress,
                            key = { "pr_${it.exerciseId}" }
                        ) { progress ->
                            BarProgressCard(progress = progress)
                        }
                    } else if (state.sessions.isNotEmpty()) {
                        item(key = "bar_progress_compact_empty") {
                            Spacer(modifier = Modifier.height(6.dp))
                            HiitSurfaceCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.FitnessCenter,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = stringResource(R.string.history_bar_empty),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    text = "¿Eliminar sesión?",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = "Se eliminará ${target.displayTitle} (${formatSessionDate(target.dateTimestamp)}) del dispositivo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                HiitDangerTextButton(
                    text = "Eliminar",
                    onClick = {
                        onDeleteSession(target.id)
                        pendingDelete = null
                    }
                )
            },
            dismissButton = {
                HiitSecondaryButton(
                    text = stringResource(R.string.action_cancel),
                    onClick = { pendingDelete = null }
                )
            }
        )
    }
}

@Composable
private fun BarProgressCard(progress: BarExerciseProgress) {
    HiitSurfaceCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = progress.exerciseName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Última variante: ${progress.latestVariant.label} · ${progress.sessionsCount} reg.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                if (progress.bestReps != null) {
                    Text(
                        text = "${progress.bestReps} reps",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (progress.bestDurationSec != null) {
                    Text(
                        text = "${progress.bestDurationSec} s máx",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionHistoryCard(
    session: WorkoutSessionModel,
    onDeleteClick: () -> Unit
) {
    val hiitColors = LocalHiitColors.current
    val rpeColor = when {
        session.rpeScore >= 9 -> hiitColors.danger
        session.rpeScore == 8 -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    HiitSurfaceCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = session.displayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formatSessionDate(session.dateTimestamp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "RPE ${session.rpeScore}",
                style = MaterialTheme.typography.labelLarge,
                color = rpeColor
            )
            IconButton(onClick = onDeleteClick) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.history_delete_cd),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = formatDurationCompact(session.totalDurationSec),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (session.completed) "Completa" else "Parcial",
                style = MaterialTheme.typography.labelMedium,
                color = if (session.completed) hiitColors.completed else hiitColors.warmup
            )
            if (session.logs.isNotEmpty()) {
                Text(
                    text = "${session.logs.size} ej.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (session.notes.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = session.notes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
