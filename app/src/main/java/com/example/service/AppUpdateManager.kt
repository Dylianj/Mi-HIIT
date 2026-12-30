package com.example.service

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.data.local.UpdatePreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val tagName: String,
    val releaseNotes: String,
    val apkName: String,
    val apkDownloadUrl: String
)

sealed interface UpdateDownloadState {
    data object Idle : UpdateDownloadState
    data class Downloading(val progress: Float, val bytesRead: Long, val totalBytes: Long) : UpdateDownloadState
    data object ReadyOrLaunched : UpdateDownloadState
    data class NeedsInstallPermission(val message: String) : UpdateDownloadState
    data class Error(val message: String) : UpdateDownloadState
}

data class UpdateUiState(
    val isChecking: Boolean = false,
    val availableRelease: ReleaseInfo? = null,
    val showDialog: Boolean = false,
    val downloadState: UpdateDownloadState = UpdateDownloadState.Idle,
    val manualFeedbackMessage: String? = null
)

class AppUpdateManager(
    context: Context,
    private val preferencesRepository: UpdatePreferencesRepository
) {
    private val appContext = context.applicationContext

    private val _uiState = MutableStateFlow(UpdateUiState())
    val uiState: StateFlow<UpdateUiState> = _uiState.asStateFlow()

    suspend fun checkForUpdates(manual: Boolean) {
        if (_uiState.value.isChecking) return
        _uiState.update {
            it.copy(
                isChecking = true,
                manualFeedbackMessage = if (manual) null else it.manualFeedbackMessage
            )
        }

        val fetched = withContext(Dispatchers.IO) { fetchLatestRelease() }

        fetched.fold(
            onSuccess = { release ->
                if (release == null) {
                    _uiState.update {
                        it.copy(
                            isChecking = false,
                            manualFeedbackMessage = if (manual) {
                                "No se encontró un archivo APK publicado en GitHub Releases."
                            } else null
                        )
                    }
                    return@fold
                }

                val isNewer = AppUpdateLogic.isNewerVersion(BuildConfig.VERSION_NAME, release.tagName)
                if (!isNewer) {
                    _uiState.update {
                        it.copy(
                            isChecking = false,
                            manualFeedbackMessage = if (manual) {
                                "Ya tienes la última versión (v${BuildConfig.VERSION_NAME})."
                            } else null
                        )
                    }
                    return@fold
                }

                val prefs = preferencesRepository.preferencesFlow.first()
                val now = System.currentTimeMillis()
                val shouldShow = manual || AppUpdateLogic.shouldPromptForUpdate(
                    currentVersion = BuildConfig.VERSION_NAME,
                    latestTag = release.tagName,
                    snoozeUntilEpochMs = prefs.snoozeUntilEpochMs,
                    ignoredVersionTag = prefs.ignoredVersionTag,
                    nowEpochMs = now
                )

                _uiState.update {
                    it.copy(
                        isChecking = false,
                        availableRelease = release,
                        showDialog = shouldShow,
                        downloadState = UpdateDownloadState.Idle
                    )
                }
            },
            onFailure = { error ->
                _uiState.update {
                    it.copy(
                        isChecking = false,
                        // Silent when triggered automatically offline; explicit when user tapped manually
                        manualFeedbackMessage = if (manual) {
                            "No se pudo buscar actualizaciones: ${error.localizedMessage ?: "sin conexión"}"
                        } else null
                    )
                }
            }
        )
    }

    suspend fun snoozeUpdate() {
        val until = AppUpdateLogic.computeSnoozeUntil(System.currentTimeMillis())
        preferencesRepository.setSnoozeUntil(until)
        _uiState.update { it.copy(showDialog = false, downloadState = UpdateDownloadState.Idle) }
    }

    suspend fun ignoreCurrentRelease() {
        val tag = _uiState.value.availableRelease?.tagName ?: return
        preferencesRepository.setIgnoredVersionTag(tag)
        _uiState.update { it.copy(showDialog = false, downloadState = UpdateDownloadState.Idle) }
    }

    fun dismissDialog() {
        _uiState.update { it.copy(showDialog = false) }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(manualFeedbackMessage = null) }
    }

    suspend fun downloadAndInstallRelease() {
        val release = _uiState.value.availableRelease ?: return
        if (_uiState.value.downloadState is UpdateDownloadState.Downloading) return

        if (!release.apkDownloadUrl.startsWith("https://", ignoreCase = true)) {
            _uiState.update {
                it.copy(downloadState = UpdateDownloadState.Error("URL de descarga no segura (se requiere HTTPS)."))
            }
            return
        }

        _uiState.update {
            it.copy(downloadState = UpdateDownloadState.Downloading(progress = 0f, bytesRead = 0L, totalBytes = -1L))
        }

        val downloadResult = withContext(Dispatchers.IO) { downloadApk(release) }
        downloadResult.fold(
            onSuccess = { apkFile -> launchApkInstaller(apkFile) },
            onFailure = { error ->
                _uiState.update {
                    it.copy(
                        downloadState = UpdateDownloadState.Error(
                            error.localizedMessage ?: "Error al descargar la actualización."
                        )
                    )
                }
            }
        )
    }

    private fun fetchLatestRelease(): Result<ReleaseInfo?> = try {
        val url = URL("https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "MiHIIT-Android/${BuildConfig.VERSION_NAME}")
        }
        try {
            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                return Result.success(null)
            }
            if (code !in 200..299) {
                return Result.failure(IOException("HTTP $code desde GitHub Releases"))
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tagName = json.optString("tag_name").trim()
            if (tagName.isEmpty()) {
                return Result.failure(IOException("La release no incluye tag_name."))
            }
            val notes = json.optString("body").trim().ifEmpty { "Mejoras generales y correcciones." }
            val assets = json.optJSONArray("assets")
            var apkName: String? = null
            var apkUrl: String? = null
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name")
                    val downloadUrl = asset.optString("browser_download_url")
                    if (name.endsWith(".apk", ignoreCase = true) && downloadUrl.isNotBlank()) {
                        apkName = File(name).name
                        apkUrl = downloadUrl
                        break
                    }
                }
            }
            if (apkName == null || apkUrl == null) {
                Result.success(null)
            } else {
                Result.success(ReleaseInfo(tagName, notes, apkName, apkUrl))
            }
        } finally {
            conn.disconnect()
        }
    } catch (ce: CancellationException) {
        throw ce
    } catch (io: IOException) {
        Result.failure(io)
    } catch (je: JSONException) {
        Result.failure(IOException("Respuesta JSON inválida de GitHub.", je))
    }

    private fun downloadApk(release: ReleaseInfo): Result<File> = try {
        val updatesDir = File(appContext.cacheDir, "updates").apply { mkdirs() }
        // Clean previous APKs in cache to keep storage tidy
        updatesDir.listFiles()?.forEach { old -> if (old.isFile) old.delete() }

        val safeName = File(release.apkName).name.ifBlank { "mi_hiit_update.apk" }
        val targetFile = File(updatesDir, safeName)

        val conn = (URL(release.apkDownloadUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 15_000
            readTimeout = 30_000
            setRequestProperty("User-Agent", "MiHIIT-Android/${BuildConfig.VERSION_NAME}")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                return Result.failure(IOException("No se pudo descargar el APK (HTTP $code)."))
            }
            val totalBytes = conn.contentLengthLong
            var readTotal = 0L
            conn.inputStream.use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var lastEmitted = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        readTotal += read
                        if (readTotal - lastEmitted >= 64 * 1024 || readTotal == totalBytes) {
                            lastEmitted = readTotal
                            val progress = if (totalBytes > 0) (readTotal.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
                            _uiState.update {
                                it.copy(
                                    downloadState = UpdateDownloadState.Downloading(progress, readTotal, totalBytes)
                                )
                            }
                        }
                    }
                }
            }
            Result.success(targetFile)
        } finally {
            conn.disconnect()
        }
    } catch (ce: CancellationException) {
        throw ce
    } catch (io: IOException) {
        Result.failure(io)
    }

    private fun launchApkInstaller(apkFile: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !appContext.packageManager.canRequestPackageInstalls()) {
            _uiState.update {
                it.copy(
                    downloadState = UpdateDownloadState.NeedsInstallPermission(
                        "Activa «Permitir desde esta fuente» en Ajustes para instalar la actualización y vuelve a intentarlo."
                    )
                )
            }
            try {
                val settingsIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${appContext.packageName}")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                appContext.startActivity(settingsIntent)
            } catch (anf: ActivityNotFoundException) {
                _uiState.update {
                    it.copy(downloadState = UpdateDownloadState.Error("No se pudo abrir la pantalla de permisos de instalación."))
                }
            }
            return
        }

        try {
            val contentUri = FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(installIntent)
            _uiState.update { it.copy(downloadState = UpdateDownloadState.ReadyOrLaunched) }
        } catch (anf: ActivityNotFoundException) {
            _uiState.update {
                it.copy(downloadState = UpdateDownloadState.Error("No hay instalador de APK disponible en este dispositivo."))
            }
        } catch (iae: IllegalArgumentException) {
            _uiState.update {
                it.copy(downloadState = UpdateDownloadState.Error("Error preparando FileProvider para el APK."))
            }
        }
    }

    companion object {
        const val GITHUB_OWNER = "Dylianj"
        const val GITHUB_REPO = "Mi-HIIT"
    }
}
