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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AudioPreferences
import com.example.data.model.BarBlockMode
import com.example.data.model.CustomRoutineModel
import com.example.data.model.RoutineCatalog
import com.example.data.model.RoutineType
import com.example.data.model.TtsVoiceOption
import com.example.data.model.VariantLevel
import com.example.ui.components.AudioSettingsCard
import com.example.ui.components.BlockSummaryRow
import com.example.ui.components.ExerciseVariantCard
import com.example.ui.components.HiitDangerTextButton
import com.example.ui.components.HiitPrimaryButton
import com.example.ui.components.HiitSecondaryButton
import com.example.ui.components.HiitSectionHeader
import com.example.ui.components.HiitSurfaceCard
import com.example.ui.components.HiitTopBar
import com.example.ui.components.VariantSelectorChip
import com.example.ui.theme.LocalHiitColors
import com.example.ui.util.formatDurationCompact

@Composable
fun RoutineDetailScreen(
    routineType: RoutineType,
    customRoutine: CustomRoutineModel? = null,
    variants: Map<String, VariantLevel>,
    barBlockMode: BarBlockMode,
    machineResistance: String,
    audioPreferences: AudioPreferences,
    availableSpanishVoices: List<TtsVoiceOption>,
    suggestGoogleVoiceUpdate: Boolean,
    isCheckingUpdates: Boolean,
    onSelectVariant: (String, VariantLevel) -> Unit,
    onSelectBarMode: (BarBlockMode) -> Unit,
    onMachineResistanceChange: (String) -> Unit,
    onUpdateAudioPreferences: ((AudioPreferences) -> AudioPreferences) -> Unit,
    onTestVoice: () -> Unit,
    onCheckUpdates: () -> Unit,
    onEditCustomRoutine: (() -> Unit)? = null,
    onDeleteCustomRoutine: (() -> Unit)? = null,
    onStartRoutine: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val hiitColors = LocalHiitColors.current
    var showDeleteDialog by remember { mutableStateOf(false) }

    val isCustom = customRoutine != null
    val predefined = remember(routineType) {
        if (routineType == RoutineType.CUSTOM) null else RoutineCatalog.getRoutine(routineType)
    }

    val title = customRoutine?.name ?: predefined?.type?.title.orEmpty()
    val subtitle = if (customRoutine != null) {
        "${formatDurationCompact(customRoutine.totalEstimatedSec)} · ${customRoutine.totalBlockCount} ejercicios"
    } else {
        "${predefined?.type?.equipmentLabel.orEmpty()} · 30 min exactos"
    }
    val blocks = remember(customRoutine, predefined) {
        customRoutine?.toBlockSummaries() ?: predefined?.blockSummaries.orEmpty()
    }
    val durationBadge = if (customRoutine != null) {
        formatDurationCompact(customRoutine.totalEstimatedSec)
    } else {
        "30:00"
    }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp)) {
            HiitTopBar(
                title = title,
                subtitle = subtitle,
                onBack = onBack,
                trailing = if (isCustom) {
                    {
                        Row {
                            if (onEditCustomRoutine != null) {
                                IconButton(onClick = onEditCustomRoutine) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Editar rutina",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            if (onDeleteCustomRoutine != null) {
                                IconButton(onClick = { showDeleteDialog = true }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Eliminar rutina",
                                        tint = hiitColors.danger,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                } else null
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
            if (!customRoutine?.description.isNullOrBlank()) {
                item(key = "custom_desc") {
                    HiitSurfaceCard {
                        Text(
                            text = customRoutine.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item(key = "structure") {
                HiitSectionHeader(
                    title = stringResource(R.string.routine_structure_title),
                    badge = durationBadge
                )
                Spacer(modifier = Modifier.height(8.dp))
                HiitSurfaceCard {
                    blocks.forEachIndexed { index, block ->
                        BlockSummaryRow(block = block)
                        if (index < blocks.lastIndex) {
                            HorizontalDivider(color = hiitColors.subtleBorder)
                        }
                    }
                }
            }

            if (predefined?.supportsBarMode == true) {
                item(key = "bar_mode") {
                    HiitSectionHeader(title = stringResource(R.string.routine_block_mode_label))
                    Spacer(modifier = Modifier.height(8.dp))
                    HiitSurfaceCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BarBlockMode.entries.forEach { mode ->
                                VariantSelectorChip(
                                    label = mode.label,
                                    selected = mode == barBlockMode,
                                    onClick = { onSelectBarMode(mode) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("bar_mode_${mode.name.lowercase()}")
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (barBlockMode == BarBlockMode.REPS_AUTO_REST) {
                                "Cada serie muestra objetivo de reps y botón «Listo» para activar 60s de descanso automático."
                            } else {
                                "Bloques cerrados a 35s trabajo / 25s descanso para completar los 30 minutos exactos."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (predefined?.supportsMachineResistance == true) {
                item(key = "machine_resistance") {
                    HiitSectionHeader(title = stringResource(R.string.machine_resistance_label))
                    Spacer(modifier = Modifier.height(8.dp))
                    HiitSurfaceCard {
                        OutlinedTextField(
                            value = machineResistance,
                            onValueChange = onMachineResistanceChange,
                            placeholder = { Text(stringResource(R.string.machine_resistance_hint)) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("machine_resistance_input")
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Opcional: se mostrará en el Bloque 2 (16 intervalos de 30s) y se guardará en tu sesión.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (predefined != null && predefined.customizableExercises.isNotEmpty()) {
                item(key = "variants_header") {
                    HiitSectionHeader(title = "Variantes de progresión")
                }
                items(
                    items = predefined.customizableExercises,
                    key = { it.id }
                ) { exercise ->
                    val desc = exercise.variants ?: return@items
                    val selected = variants[exercise.id] ?: VariantLevel.BASE
                    ExerciseVariantCard(
                        exerciseName = exercise.name,
                        variants = desc,
                        selectedLevel = selected,
                        onSelectLevel = { level -> onSelectVariant(exercise.id, level) },
                        modifier = Modifier.testTag("variant_card_${exercise.id}")
                    )
                }
            }

            item(key = "audio_settings") {
                HiitSectionHeader(title = stringResource(R.string.audio_settings_title))
                Spacer(modifier = Modifier.height(8.dp))
                AudioSettingsCard(
                    audioPreferences = audioPreferences,
                    availableVoices = availableSpanishVoices,
                    suggestGoogleVoiceUpdate = suggestGoogleVoiceUpdate,
                    isCheckingUpdates = isCheckingUpdates,
                    onUpdateAudioPreferences = onUpdateAudioPreferences,
                    onTestVoice = onTestVoice,
                    onCheckUpdates = onCheckUpdates
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                HiitPrimaryButton(
                    text = stringResource(R.string.action_start_routine),
                    onClick = onStartRoutine,
                    leadingIcon = Icons.Rounded.PlayArrow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("start_routine_button")
                )
            }
        }
    }

    if (showDeleteDialog && onDeleteCustomRoutine != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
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
                    text = "Se eliminará «$title». Tu historial previo se mantendrá intacto.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                HiitDangerTextButton(
                    text = "Eliminar",
                    onClick = {
                        showDeleteDialog = false
                        onDeleteCustomRoutine()
                    }
                )
            },
            dismissButton = {
                HiitSecondaryButton(
                    text = stringResource(R.string.action_cancel),
                    onClick = { showDeleteDialog = false }
                )
            }
        )
    }
}
