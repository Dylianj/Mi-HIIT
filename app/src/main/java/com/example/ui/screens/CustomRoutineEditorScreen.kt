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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.CustomExerciseModel
import com.example.data.model.CustomRoutineModel
import com.example.ui.components.HiitPrimaryButton
import com.example.ui.components.HiitSecondaryButton
import com.example.ui.components.HiitSectionHeader
import com.example.ui.components.HiitStatusBanner
import com.example.ui.components.HiitSurfaceCard
import com.example.ui.components.HiitTopBar
import com.example.ui.components.MetricStepper
import com.example.ui.components.VariantSelectorChip
import com.example.ui.theme.LocalHiitColors
import com.example.ui.util.formatDurationCompact

@Composable
fun CustomRoutineEditorScreen(
    initialRoutine: CustomRoutineModel?,
    isSaving: Boolean,
    errorMessage: String?,
    onSave: (CustomRoutineModel) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val hiitColors = LocalHiitColors.current
    var name by remember(initialRoutine?.id) { mutableStateOf(initialRoutine?.name.orEmpty()) }
    var description by remember(initialRoutine?.id) { mutableStateOf(initialRoutine?.description.orEmpty()) }
    var localValidationError by remember { mutableStateOf<String?>(null) }

    val exercises = remember(initialRoutine?.id) {
        mutableStateListOf<CustomExerciseModel>().apply {
            if (!initialRoutine?.exercises.isNullOrEmpty()) {
                addAll(initialRoutine.exercises)
            } else {
                add(
                    CustomExerciseModel(
                        name = "",
                        workSec = 35,
                        restSec = 25,
                        rounds = 2,
                        isRepBased = false,
                        targetReps = 10
                    )
                )
            }
        }
    }

    val totalEstimatedSec = exercises.sumOf { it.estimatedDurationSec }
    val activeError = localValidationError ?: errorMessage

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp)) {
            HiitTopBar(
                title = if (initialRoutine == null) "Nueva rutina" else "Editar rutina",
                subtitle = "Duración estimada: ${formatDurationCompact(totalEstimatedSec)}",
                onBack = onBack
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!activeError.isNullOrBlank()) {
                item(key = "editor_error") {
                    HiitStatusBanner(
                        icon = Icons.Rounded.ErrorOutline,
                        message = activeError,
                        accentColor = hiitColors.danger,
                        containerColor = hiitColors.dangerBg,
                        onDismiss = { localValidationError = null }
                    )
                }
            }

            item(key = "routine_meta") {
                HiitSurfaceCard {
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it.take(60)
                            localValidationError = null
                        },
                        label = { Text("Nombre de la rutina") },
                        placeholder = { Text("Ej: Core y cardio expres") },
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
                            .testTag("custom_routine_name_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it.take(160) },
                        label = { Text("Descripción (opcional)") },
                        placeholder = { Text("Objetivo, material o notas") },
                        maxLines = 2,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item(key = "exercises_header") {
                HiitSectionHeader(
                    title = "Ejercicios",
                    badge = "${exercises.size} · ${formatDurationCompact(totalEstimatedSec)}"
                )
            }

            itemsIndexed(exercises) { index, ex ->
                HiitSurfaceCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Ejercicio ${index + 1}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row {
                            IconButton(
                                onClick = {
                                    if (index > 0) {
                                        val item = exercises.removeAt(index)
                                        exercises.add(index - 1, item)
                                    }
                                },
                                enabled = index > 0
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowUpward,
                                    contentDescription = "Subir ejercicio",
                                    tint = if (index > 0) MaterialTheme.colorScheme.onSurfaceVariant
                                    else hiitColors.mutedText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (index < exercises.lastIndex) {
                                        val item = exercises.removeAt(index)
                                        exercises.add(index + 1, item)
                                    }
                                },
                                enabled = index < exercises.lastIndex
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = "Bajar ejercicio",
                                    tint = if (index < exercises.lastIndex) MaterialTheme.colorScheme.onSurfaceVariant
                                    else hiitColors.mutedText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (exercises.size > 1) {
                                        exercises.removeAt(index)
                                    }
                                },
                                enabled = exercises.size > 1
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Eliminar ejercicio",
                                    tint = if (exercises.size > 1) hiitColors.danger
                                    else hiitColors.mutedText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = ex.name,
                        onValueChange = { newVal ->
                            exercises[index] = ex.copy(name = newVal.take(60))
                            localValidationError = null
                        },
                        label = { Text("Nombre del ejercicio") },
                        placeholder = { Text("Ej: Sentadilla sumo") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VariantSelectorChip(
                            label = "Por tiempo",
                            selected = !ex.isRepBased,
                            onClick = { exercises[index] = ex.copy(isRepBased = false) },
                            modifier = Modifier.weight(1f)
                        )
                        VariantSelectorChip(
                            label = "Por reps",
                            selected = ex.isRepBased,
                            onClick = { exercises[index] = ex.copy(isRepBased = true) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (ex.isRepBased) {
                            MetricStepper(
                                label = "Objetivo reps",
                                value = ex.targetReps,
                                onValueChange = { exercises[index] = ex.copy(targetReps = it) },
                                minValue = 1,
                                maxValue = 100,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            MetricStepper(
                                label = "Trabajo",
                                value = ex.workSec,
                                onValueChange = { exercises[index] = ex.copy(workSec = it) },
                                minValue = 5,
                                maxValue = 600,
                                step = 5,
                                suffix = "s",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        MetricStepper(
                            label = "Descanso",
                            value = ex.restSec,
                            onValueChange = { exercises[index] = ex.copy(restSec = it) },
                            minValue = 0,
                            maxValue = 300,
                            step = 5,
                            suffix = "s",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    MetricStepper(
                        label = "Rondas",
                        value = ex.rounds,
                        onValueChange = { exercises[index] = ex.copy(rounds = it) },
                        minValue = 1,
                        maxValue = 12,
                        modifier = Modifier.fillMaxWidth(0.5f)
                    )
                }
            }

            item(key = "add_exercise") {
                HiitSecondaryButton(
                    text = "Añadir ejercicio",
                    onClick = {
                        exercises.add(
                            CustomExerciseModel(
                                name = "",
                                workSec = 35,
                                restSec = 25,
                                rounds = 2,
                                isRepBased = false,
                                targetReps = 10
                            )
                        )
                    },
                    leadingIcon = Icons.Rounded.Add,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_custom_exercise_button")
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
                    text = if (isSaving) "Guardando..." else "Guardar rutina (${formatDurationCompact(totalEstimatedSec)})",
                    onClick = {
                        val trimmedName = name.trim()
                        if (trimmedName.isEmpty()) {
                            localValidationError = "Escribe un nombre para la rutina."
                            return@HiitPrimaryButton
                        }
                        val emptyIdx = exercises.indexOfFirst { it.name.trim().isEmpty() }
                        if (emptyIdx >= 0) {
                            localValidationError = "El ejercicio #${emptyIdx + 1} necesita un nombre."
                            return@HiitPrimaryButton
                        }
                        val invalidWork = exercises.indexOfFirst { !it.isRepBased && it.workSec <= 0 }
                        if (invalidWork >= 0) {
                            localValidationError = "El tiempo de trabajo debe ser mayor a 0s en el ejercicio #${invalidWork + 1}."
                            return@HiitPrimaryButton
                        }
                        localValidationError = null
                        onSave(
                            CustomRoutineModel(
                                id = initialRoutine?.id ?: 0L,
                                name = trimmedName,
                                description = description.trim(),
                                createdAt = initialRoutine?.createdAt ?: System.currentTimeMillis(),
                                exercises = exercises.mapIndexed { idx, ex -> ex.copy(orderIndex = idx) }
                            )
                        )
                    },
                    enabled = !isSaving,
                    leadingIcon = Icons.Rounded.Check,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_custom_routine_button")
                )
            }
        }
    }
}
