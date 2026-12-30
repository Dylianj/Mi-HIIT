package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.AudioPreferences
import com.example.data.model.TtsVoiceOption
import com.example.ui.theme.LocalHiitColors

@Composable
fun AudioSettingsCard(
    audioPreferences: AudioPreferences,
    availableVoices: List<TtsVoiceOption>,
    suggestGoogleVoiceUpdate: Boolean,
    isCheckingUpdates: Boolean,
    onUpdateAudioPreferences: ((AudioPreferences) -> AudioPreferences) -> Unit,
    onTestVoice: () -> Unit,
    onCheckUpdates: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hiitColors = LocalHiitColors.current
    var voiceMenuExpanded by remember { mutableStateOf(false) }

    val selectedVoiceOption = remember(audioPreferences.ttsVoiceName, availableVoices) {
        availableVoices.firstOrNull { it.name == audioPreferences.ttsVoiceName }
            ?: availableVoices.firstOrNull()
    }

    HiitSurfaceCard(modifier = modifier) {
        HiitToggleRow(
            icon = Icons.AutoMirrored.Rounded.VolumeUp,
            label = "Beeps 3-2-1",
            checked = audioPreferences.beepsEnabled,
            onCheckedChange = { checked ->
                onUpdateAudioPreferences { it.copy(beepsEnabled = checked) }
            }
        )
        HorizontalDivider(color = hiitColors.subtleBorder)
        HiitToggleRow(
            icon = Icons.Rounded.RecordVoiceOver,
            label = "Voz guía (TTS)",
            checked = audioPreferences.ttsEnabled,
            onCheckedChange = { checked ->
                onUpdateAudioPreferences { it.copy(ttsEnabled = checked) }
            }
        )
        HorizontalDivider(color = hiitColors.subtleBorder)
        HiitToggleRow(
            icon = Icons.Rounded.Vibration,
            label = "Vibración háptica",
            checked = audioPreferences.hapticsEnabled,
            onCheckedChange = { checked ->
                onUpdateAudioPreferences { it.copy(hapticsEnabled = checked) }
            }
        )

        if (audioPreferences.ttsEnabled) {
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = hiitColors.subtleBorder)
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Voz en español",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))

            if (availableVoices.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, hiitColors.subtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No se detectaron voces en español instaladas. Se usará la voz predeterminada o solo beeps.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { voiceMenuExpanded = true }
                        .testTag("tts_voice_selector")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedVoiceOption?.displayLabel ?: "Voz predeterminada",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = selectedVoiceOption?.let {
                                    "${if (it.isOffline) "Offline" else "Online"} · Calidad ${it.qualityLabel} · ${it.localeTag}"
                                } ?: "Voz del sistema",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selectedVoiceOption?.isHighQuality == true) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = "Seleccionar voz",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    DropdownMenu(
                        expanded = voiceMenuExpanded,
                        onDismissRequest = { voiceMenuExpanded = false }
                    ) {
                        availableVoices.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = option.displayLabel,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            text = "${if (option.isOffline) "Offline" else "Online"} · Calidad ${option.qualityLabel} · ${option.localeTag}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                },
                                onClick = {
                                    onUpdateAudioPreferences { it.copy(ttsVoiceName = option.name) }
                                    voiceMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            if (suggestGoogleVoiceUpdate) {
                Spacer(modifier = Modifier.height(10.dp))
                HiitStatusBanner(
                    icon = Icons.Rounded.Info,
                    message = "Instalar o actualizar Servicios de voz de Google mejora la naturalidad y disponibilidad offline.",
                    accentColor = hiitColors.warmup,
                    containerColor = hiitColors.warmup.copy(alpha = 0.12f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Velocidad de voz",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "%.2fx".format(audioPreferences.ttsSpeechRate),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = audioPreferences.ttsSpeechRate.coerceIn(0.8f, 1.3f),
                onValueChange = { value ->
                    val rounded = (Math.round(value * 20f) / 20f).coerceIn(0.8f, 1.3f)
                    onUpdateAudioPreferences { it.copy(ttsSpeechRate = rounded) }
                },
                valueRange = 0.8f..1.3f,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                modifier = Modifier.testTag("tts_rate_slider")
            )

            Spacer(modifier = Modifier.height(6.dp))
            HiitSecondaryButton(
                text = "Probar voz",
                onClick = onTestVoice,
                leadingIcon = Icons.Rounded.GraphicEq,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tts_test_voice_button")
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = hiitColors.subtleBorder)
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Versión de la app",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        HiitSecondaryButton(
            text = if (isCheckingUpdates) "Buscando..." else "Buscar actualizaciones",
            onClick = onCheckUpdates,
            enabled = !isCheckingUpdates,
            leadingIcon = Icons.Rounded.SystemUpdate,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("check_updates_button")
        )
    }
}
