package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.TimerPhase

@Immutable
data class HiitExtendedColors(
    val warmup: Color = PhaseWarmup,
    val work: Color = PhaseWork,
    val workEffort: Color = PhaseWorkEffort,
    val rest: Color = PhaseRest,
    val recovery: Color = PhaseRecovery,
    val transition: Color = PhaseTransition,
    val cooldown: Color = PhaseCooldown,
    val paused: Color = PhasePaused,
    val completed: Color = PhaseCompleted,
    val danger: Color = DangerSoft,
    val dangerBg: Color = DangerSoftBg,
    val mutedText: Color = MistTextMuted,
    val subtleBorder: Color = SoftOutlineSubtle,
    val elevatedSurface: Color = PineSurfaceElevated
) {
    fun colorFor(phase: TimerPhase): Color = when (phase) {
        TimerPhase.WARMUP -> warmup
        TimerPhase.WORK -> work
        TimerPhase.REST -> rest
        TimerPhase.ACTIVE_RECOVERY -> recovery
        TimerPhase.BLOCK_TRANSITION -> transition
        TimerPhase.COOLDOWN -> cooldown
        TimerPhase.PAUSED -> paused
        TimerPhase.COMPLETED -> completed
    }
}

val LocalHiitColors = staticCompositionLocalOf { HiitExtendedColors() }

private val EarthyGreenColorScheme = darkColorScheme(
    primary = SagePrimary,
    onPrimary = DarkInk,
    primaryContainer = SageContainer,
    onPrimaryContainer = MistTextPrimary,
    secondary = PhaseWorkEffort,
    onSecondary = DarkInk,
    secondaryContainer = PineSurfaceElevated,
    onSecondaryContainer = MistTextPrimary,
    tertiary = PhaseRecovery,
    onTertiary = DarkInk,
    background = DeepSlateBg,
    onBackground = MistTextPrimary,
    surface = PineSurface,
    onSurface = MistTextPrimary,
    surfaceVariant = SageContainer,
    onSurfaceVariant = MistTextSecondary,
    surfaceContainerLowest = DeepSlateBg,
    surfaceContainerLow = PineSurface,
    surfaceContainer = PineSurface,
    surfaceContainerHigh = PineSurfaceElevated,
    surfaceContainerHighest = SageContainer,
    outline = SoftOutline,
    outlineVariant = SoftOutlineSubtle,
    error = DangerSoft,
    onError = DarkInk,
    errorContainer = DangerSoftBg,
    onErrorContainer = DangerSoft
)

private val PulsoShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PulsoTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalHiitColors provides HiitExtendedColors()) {
        MaterialTheme(
            colorScheme = EarthyGreenColorScheme,
            typography = PulsoTypography,
            shapes = PulsoShapes,
            content = content
        )
    }
}
