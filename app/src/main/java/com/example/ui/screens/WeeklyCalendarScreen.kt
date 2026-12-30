package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.WorkoutSessionModel
import com.example.ui.components.HiitSectionHeader
import com.example.ui.components.HiitSurfaceCard
import com.example.ui.components.HiitTopBar
import com.example.ui.theme.LocalHiitColors
import java.util.Calendar

private data class WeekDayStatus(
    val dayLabel: String,
    val dayNumber: Int,
    val isToday: Boolean,
    val sessions: List<WorkoutSessionModel>,
    val isSuggestedNonConsecutive: Boolean
)

@Composable
fun WeeklyCalendarScreen(
    sessions: List<WorkoutSessionModel>,
    modifier: Modifier = Modifier
) {
    val hiitColors = LocalHiitColors.current

    val weekData = remember(sessions) { buildCurrentWeek(sessions) }
    val trainedDaysCount = weekData.count { it.sessions.isNotEmpty() }
    val nextSuggestedDay = weekData.firstOrNull { it.isSuggestedNonConsecutive }?.dayLabel ?: "Mañana"

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp)) {
            HiitTopBar(
                title = stringResource(R.string.calendar_title),
                subtitle = stringResource(R.string.calendar_subtitle)
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "stats") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HiitSurfaceCard(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.calendar_streak_label).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$trainedDaysCount / 3–4",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    HiitSurfaceCard(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.calendar_next_recommended).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = nextSuggestedDay,
                            style = MaterialTheme.typography.headlineMedium,
                            color = hiitColors.recovery
                        )
                    }
                }
            }

            item(key = "week_strip") {
                HiitSectionHeader(title = "Semana actual")
                Spacer(modifier = Modifier.height(8.dp))
                HiitSurfaceCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        weekData.forEach { day ->
                            val hasSession = day.sessions.isNotEmpty()
                            val circleColor = when {
                                hasSession -> MaterialTheme.colorScheme.primary
                                day.isSuggestedNonConsecutive -> hiitColors.recovery.copy(alpha = 0.2f)
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                            val textColor = when {
                                hasSession -> MaterialTheme.colorScheme.onPrimary
                                day.isSuggestedNonConsecutive -> hiitColors.recovery
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            val border = when {
                                day.isToday -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                day.isSuggestedNonConsecutive -> BorderStroke(1.dp, hiitColors.recovery.copy(alpha = 0.6f))
                                else -> null
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = day.dayLabel.take(3).uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (day.isToday) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    shape = CircleShape,
                                    color = circleColor,
                                    border = border,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = day.dayNumber.toString(),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = textColor
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        LegendDot(color = MaterialTheme.colorScheme.primary, label = stringResource(R.string.calendar_legend_done))
                        LegendDot(color = hiitColors.recovery, label = stringResource(R.string.calendar_legend_suggested))
                        LegendDot(color = MaterialTheme.colorScheme.outlineVariant, label = stringResource(R.string.calendar_legend_rest))
                    }
                }
            }

            item(key = "schedule_cards_header") {
                HiitSectionHeader(title = "Plan recomendado (días alternos)")
            }

            item(key = "schedule_list") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    weekData.forEach { day ->
                        val trained = day.sessions.isNotEmpty()
                        val icon = when {
                            trained -> Icons.Rounded.CheckCircle
                            day.isSuggestedNonConsecutive -> Icons.Rounded.EventAvailable
                            else -> Icons.Rounded.SelfImprovement
                        }
                        val tint = when {
                            trained -> MaterialTheme.colorScheme.primary
                            day.isSuggestedNonConsecutive -> hiitColors.recovery
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        val statusText = when {
                            trained -> day.sessions.joinToString(" · ") { "${it.displayShortTitle} (RPE ${it.rpeScore})" }
                            day.isSuggestedNonConsecutive -> "Día sugerido · Alterna Equipo Mixto / Casa / Barra"
                            else -> "Recuperación activa o movilidad suave"
                        }
                        HiitSurfaceCard(
                            borderColor = if (day.isToday) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.outlineVariant
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "${day.dayLabel} ${day.dayNumber}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (day.isToday) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Text(
                                                    text = "HOY",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = statusText,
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
}

@Composable
private fun LegendDot(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun buildCurrentWeek(sessions: List<WorkoutSessionModel>): List<WeekDayStatus> {
    val tz = java.util.TimeZone.getDefault()
    val todayCal = Calendar.getInstance(tz)
    val todayKey = com.example.ui.util.localDayKey(todayCal.timeInMillis, tz)

    val weekStart = Calendar.getInstance(tz).apply {
        firstDayOfWeek = Calendar.MONDAY
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        while (get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) {
            add(Calendar.DAY_OF_MONTH, -1)
        }
    }

    val labels = listOf("Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo")
    val days = mutableListOf<WeekDayStatus>()
    val trainedIndices = mutableSetOf<Int>()

    for (offset in 0..6) {
        val cal = (weekStart.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, offset) }
        val key = com.example.ui.util.localDayKey(cal.timeInMillis, tz)
        val matching = sessions.filter { session ->
            com.example.ui.util.localDayKey(session.dateTimestamp, tz) == key
        }
        if (matching.isNotEmpty()) trainedIndices.add(offset)
        days.add(
            WeekDayStatus(
                dayLabel = labels[offset],
                dayNumber = cal.get(Calendar.DAY_OF_MONTH),
                isToday = key == todayKey,
                sessions = matching,
                isSuggestedNonConsecutive = false
            )
        )
    }

    // Recommend non-consecutive days (Mon/Wed/Fri or spaced away from already trained days)
    val suggested = mutableSetOf<Int>()
    if (trainedIndices.isEmpty()) {
        suggested.addAll(listOf(0, 2, 4)) // Lunes, Miércoles, Viernes
    } else {
        for (idx in 0..6) {
            if (idx in trainedIndices) continue
            val adjacentTrained = (idx - 1 in trainedIndices) || (idx + 1 in trainedIndices)
            val adjacentSuggested = (idx - 1 in suggested) || (idx + 1 in suggested)
            if (!adjacentTrained && !adjacentSuggested) {
                suggested.add(idx)
            }
        }
    }

    return days.mapIndexed { idx, item ->
        item.copy(isSuggestedNonConsecutive = idx in suggested)
    }
}
