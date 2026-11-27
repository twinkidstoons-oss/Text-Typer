package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.repository.ProgressionRules
import com.example.domain.model.GameType
import com.example.ui.components.ChartPoint
import com.example.ui.components.DailyPracticeBarChart
import com.example.ui.components.WpmTrendChart
import com.example.ui.theme.AmberStreak
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldCorrect
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.VioletSecondary
import com.example.ui.viewmodel.TypingMasterUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StatsScreen(
    state: TypingMasterUiState,
    modifier: Modifier = Modifier
) {
    val todayEpoch = ProgressionRules.currentEpochDay()
    val dailyMap = state.dailyPractice.associateBy { it.epochDay }
    val sevenDayBars = (6L downTo 0L).map { offset ->
        val day = todayEpoch - offset
        val minutes = ((dailyMap[day]?.practiceSeconds ?: 0) / 60f)
        ChartPoint(label = ProgressionRules.shortDayLabel(day), value = minutes)
    }

    val trendPoints = state.testHistory
        .take(10)
        .reversed()
        .mapIndexed { idx, test ->
            ChartPoint(label = "#${idx + 1}", value = test.wpm.toFloat())
        }

    val dateFormatter = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Progress & Statistics",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "All typing speeds, accuracy, streaks, and scores saved locally on device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // KPI Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiTile("Best Speed", "${state.bestWpm} WPM", IndigoPrimary, Modifier.weight(1f))
                        KpiTile("Avg Speed", "${state.averageWpm} WPM", VioletSecondary, Modifier.weight(1f))
                        KpiTile("Accuracy", "${state.averageAccuracy}%", EmeraldCorrect, Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiTile("Streak", "${state.currentStreakDays} days", AmberStreak, Modifier.weight(1f))
                        KpiTile("Practice", "${state.totalPracticeMinutes} min", CyanAccent, Modifier.weight(1f))
                        KpiTile("Chapters", "${state.completedChaptersCount}/${state.totalChapters}", IndigoPrimary, Modifier.weight(1f))
                    }
                }
            }

            // WPM Trend Chart
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("WPM Speed Trend", style = MaterialTheme.typography.titleMedium)
                        WpmTrendChart(points = trendPoints)
                    }
                }
            }

            // 7-Day Activity Chart
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Last 7 Days Practice", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Goal: ${state.settings.dailyGoalMinutes}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanAccent
                            )
                        }
                        DailyPracticeBarChart(
                            bars = sevenDayBars,
                            goalMinutes = state.settings.dailyGoalMinutes
                        )
                    }
                }
            }

            // Game High Scores
            item {
                Text("Game High Scores", style = MaterialTheme.typography.titleMedium)
            }
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GameType.entries.forEach { game ->
                            val best = state.highScoreByGame[game.id] ?: 0
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(game.title, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = if (best > 0) "$best pts" else "—",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (best > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Test History
            item {
                Text("Timed Test History", style = MaterialTheme.typography.titleMedium)
            }
            if (state.testHistory.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Text(
                            text = "No timed tests recorded yet. Visit the Tests tab to benchmark your typing speed!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(state.testHistory.take(12), key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${item.durationSeconds / 60}m ${item.difficulty}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = dateFormatter.format(Date(item.timestamp)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${item.wpm} WPM",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${item.accuracy}% · ${item.correctChars}/${item.correctChars + item.incorrectChars}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldCorrect
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun KpiTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
