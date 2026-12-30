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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CustomRoutineModel
import com.example.data.model.RoutineCatalog
import com.example.data.model.RoutineType
import com.example.service.TimerSnapshot
import com.example.ui.components.HiitDangerTextButton
import com.example.ui.components.HiitPrimaryButton
import com.example.ui.components.HiitSecondaryButton
import com.example.ui.components.HiitSectionHeader
import com.example.ui.components.HiitStatusBanner
import com.example.ui.components.HiitSurfaceCard
import com.example.ui.components.HiitTopBar
import com.example.ui.components.RoutineHeroCard
import com.example.ui.theme.LocalHiitColors
import com.example.ui.util.formatDurationCompact
import com.example.ui.util.formatMmSs

@Composable
fun HomeScreen(
    activeTimer: TimerSnapshot,
    customRoutines: List<CustomRoutineModel>,
    sessionsCount: Int,
    audioWarning: String?,
    onSelectRoutine: (RoutineType) -> Unit,
    onSelectCustomRoutine: (Long) -> Unit,
    onCreateCustomRoutine: () -> Unit,
    onEditCustomRoutine: (CustomRoutineModel) -> Unit,
    onDeleteCustomRoutine: (Long) -> Unit,
    onResumeActiveTimer: () -> Unit,
    onDismissAudioWarning: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hiitColors = LocalHiitColors.current
    val totalRoutines = RoutineCatalog.allRoutines.size + customRoutines.size
    var pendingDelete by remember { mutableStateOf<CustomRoutineModel?>(null) }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp)) {
            HiitTopBar(
                title = stringResource(R.string.app_name),
                subtitle = "$totalRoutines rutinas · $sessionsCount sesiones realizadas"
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!audioWarning.isNullOrBlank()) {
                item(key = "audio_warning") {
                    HiitStatusBanner(
                        icon = Icons.Rounded.WarningAmber,
                        message = audioWarning,
                        accentColor = hiitColors.warmup,
                        containerColor = hiitColors.warmup.copy(alpha = 0.14f),
                        onDismiss = onDismissAudioWarning
                    )
                }
            }

            if (activeTimer.isActive) {
                item(key = "resume_banner") {
                    val remaining = ((activeTimer.stepRemainingMs + 999L) / 1000L).toInt()
                    HiitStatusBanner(
                        icon = if (activeTimer.isPaused) Icons.Rounded.Timer else Icons.Rounded.PlayArrow,
                        message = "Sesión en curso: ${activeTimer.displayRoutineTitle} · ${activeTimer.displayPhase.shortLabel} (${formatMmSs(remaining)}). Toca para volver.",
                        accentColor = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        onClick = onResumeActiveTimer,
                        modifier = Modifier.testTag("resume_active_timer_banner")
                    )
                }
            }

            item(key = "create_routine_cta") {
                HiitPrimaryButton(
                    text = "+ Crear rutina",
                    onClick = onCreateCustomRoutine,
                    leadingIcon = Icons.Rounded.Add,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_custom_routine_button")
                )
            }

            item(key = "my_routines_header") {
                Spacer(modifier = Modifier.height(4.dp))
                HiitSectionHeader(
                    title = "Mis rutinas",
                    badge = if (customRoutines.isNotEmpty()) "${customRoutines.size}" else null
                )
            }

            if (customRoutines.isEmpty()) {
                item(key = "my_routines_empty") {
                    HiitSurfaceCard(onClick = onCreateCustomRoutine) {
                        Text(
                            text = "Aún no tienes rutinas propias",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Diseña tus bloques por tiempo o repeticiones con descansos automáticos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(
                    items = customRoutines,
                    key = { "custom_${it.id}" }
                ) { custom ->
                    HiitSurfaceCard(
                        onClick = { onSelectCustomRoutine(custom.id) },
                        modifier = Modifier.testTag("custom_routine_card_${custom.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = custom.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${formatDurationCompact(custom.totalEstimatedSec)} · ${custom.totalBlockCount} ejercicios",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (custom.description.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = custom.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(onClick = { onEditCustomRoutine(custom) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Editar ${custom.name}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = { pendingDelete = custom }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Eliminar ${custom.name}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                        }
                    }
                }
            }

            item(key = "predefined_header") {
                Spacer(modifier = Modifier.height(6.dp))
                HiitSectionHeader(title = "Rutinas predefinidas")
            }

            items(
                items = RoutineCatalog.allRoutines,
                key = { it.type.id }
            ) { routine ->
                val accent = when (routine.type) {
                    RoutineType.MIXED_EQUIPMENT -> MaterialTheme.colorScheme.primary
                    RoutineType.BODYWEIGHT_HOME -> hiitColors.recovery
                    RoutineType.MULTIFUNCTION_BAR -> hiitColors.workEffort
                    RoutineType.CUSTOM -> MaterialTheme.colorScheme.primary
                }
                RoutineHeroCard(
                    title = routine.type.title,
                    subtitle = routine.type.subtitle,
                    equipmentLabel = routine.type.equipmentLabel,
                    durationLabel = "30 min",
                    bannerRes = routine.bannerRes,
                    accentColor = accent,
                    onClick = { onSelectRoutine(routine.type) },
                    modifier = Modifier.testTag("routine_card_${routine.type.id}")
                )
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    text = "¿Eliminar rutina?",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = "Se eliminará «${target.name}». Tu historial de sesiones pasadas se conservará.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                HiitDangerTextButton(
                    text = "Eliminar",
                    onClick = {
                        onDeleteCustomRoutine(target.id)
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
