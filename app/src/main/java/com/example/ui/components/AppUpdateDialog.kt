package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.service.UpdateDownloadState
import com.example.service.UpdateUiState
import com.example.ui.theme.LocalHiitColors

@Composable
fun AppUpdateDialog(
    state: UpdateUiState,
    onUpdateNow: () -> Unit,
    onRemindLater: () -> Unit,
    onIgnoreVersion: () -> Unit,
    onDismiss: () -> Unit
) {
    val release = state.availableRelease ?: return
    if (!state.showDialog) return
    val hiitColors = LocalHiitColors.current
    val isDownloading = state.downloadState is UpdateDownloadState.Downloading

    AlertDialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Column {
                Text(
                    text = "Actualización disponible",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "v${BuildConfig.VERSION_NAME} → ${release.tagName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = release.releaseNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.heightIn(max = 180.dp)
                )

                when (val ds = state.downloadState) {
                    is UpdateDownloadState.Downloading -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val pct = if (ds.totalBytes > 0) (ds.progress * 100).toInt() else -1
                            Text(
                                text = if (pct >= 0) "Descargando actualización... $pct%" else "Descargando actualización...",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (ds.totalBytes > 0) {
                                LinearProgressIndicator(
                                    progress = { ds.progress },
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.outlineVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                )
                            } else {
                                LinearProgressIndicator(
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.outlineVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                )
                            }
                        }
                    }
                    is UpdateDownloadState.NeedsInstallPermission -> {
                        HiitStatusBanner(
                            icon = Icons.Rounded.Security,
                            message = ds.message,
                            accentColor = hiitColors.warmup,
                            containerColor = hiitColors.warmup.copy(alpha = 0.14f)
                        )
                    }
                    is UpdateDownloadState.Error -> {
                        HiitStatusBanner(
                            icon = Icons.Rounded.ErrorOutline,
                            message = ds.message,
                            accentColor = hiitColors.danger,
                            containerColor = hiitColors.dangerBg
                        )
                    }
                    UpdateDownloadState.ReadyOrLaunched -> {
                        Text(
                            text = "Instalador iniciado. Confirma la actualización en pantalla.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    UpdateDownloadState.Idle -> Unit
                }
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HiitPrimaryButton(
                    text = "Actualizar ahora",
                    onClick = onUpdateNow,
                    enabled = !isDownloading,
                    leadingIcon = Icons.Rounded.Download,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("update_now_button")
                )
                HiitSecondaryButton(
                    text = "Recuérdame más tarde",
                    onClick = onRemindLater,
                    enabled = !isDownloading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("update_remind_later_button")
                )
                HiitDangerTextButton(
                    text = "No actualizar",
                    onClick = onIgnoreVersion,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("update_ignore_version_button")
                )
            }
        }
    )
}
