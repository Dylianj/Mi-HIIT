# AGENTS.md — Mi HIIT

## Arquitectura y Stack
- **Lenguaje / UI:** Kotlin + Jetpack Compose + Material 3 (**Tema Earthy Green**: fondo `#2F3E46`, cards `#354F52`, chips `#52796F`, acento `#84A98C` con texto `#1B262C`).
- **Tipografía:** `Inter` en toda la app; `JetBrains Mono` (`tnum`) exclusivamente para dígitos del cronómetro.
- **Versiones base:** `compileSdk = 37`, `targetSdk = 37`, `minSdk = 24`, Compose BOM `2026.06.01`, Room `2.7.0` (schema v2 con `MIGRATION_1_2`), DataStore Preferences `1.1.7`, KSP `2.3.14`, Coil `2.7.0`.
- **Estado:** MVVM unidireccional (`MainViewModel` + `StateFlow` inmutable).
- **Persistencia:** 100% offline-first con Room (`WorkoutSessionEntity`, `ExerciseLogEntity`, `CustomRoutineEntity`, `CustomExerciseEntity`) + DataStore Preferences (`AudioPreferencesRepository` y `UpdatePreferencesRepository`).
- **Temporización y Audio:** `WorkoutTimerEngine` (`SystemClock.elapsedRealtime()`), `TtsTextNormalizer`, `AudioHapticEngine` (prioridad `"com.google.android.tts"` con fallback, voces ordenadas por `Voice.quality`, `AudioFocus` con ducking, `ToneGenerator`, `VibrationEffect`), `FLAG_KEEP_SCREEN_ON` y `WorkoutTimerService` (`foregroundServiceType="mediaPlayback"`).
- **Actualizador in-app:** `AppUpdateManager` + `AppUpdateLogic` (SemVer real, snooze 7 días, ignorar tag) vía GitHub Releases (`Dylianj/Mi-HIIT`) usando `HttpURLConnection` y `FileProvider` (`${applicationId}.fileprovider`).

## Reglas de UI y Componentes
- Usa únicamente componentes de `ui/components/`: `HiitPrimaryButton`, `HiitSecondaryButton`, `HiitDangerTextButton`, `TimerDisplayCard`, `VariantSelectorChip`, `ExerciseVariantCard`, `HiitSurfaceCard`, `RoutineHeroCard`, `BlockSummaryRow`, `HiitStatusBanner`, `HiitTopBar`, `HiitSectionHeader`, `HiitToggleRow`, `MetricStepper`, `RpeScaleSelector`, `AudioSettingsCard`, `AppUpdateDialog`.
- Prohibido hardcodear colores hex dentro de composables; usa `MaterialTheme.colorScheme` y `LocalHiitColors.current`. Overlays con `#2F3E46` alpha (nunca negro puro).
- Área táctil mínima de `48.dp` en todos los controles interactivos.

## Reglas de Calidad
- Cero `TODO`, placeholders o `catch (e: Exception) {}` silenciosos.
- Propaga `CancellationException` en bloques `try/catch` de corrutinas.
- Errores de SQLite, validación, Audio/TTS y descargas se muestran de forma accionable en UI.
