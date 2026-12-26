package com.mpscpyq.app.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mpscpyq.app.R
import com.mpscpyq.app.data.model.AnalyticsSummary
import com.mpscpyq.app.data.model.InsightType
import com.mpscpyq.app.data.repository.TestRepository
import com.mpscpyq.app.domain.ScoringEngine
import com.mpscpyq.app.ui.components.BreakdownDonutChart
import com.mpscpyq.app.ui.components.MetricTile
import com.mpscpyq.app.ui.components.SectionCard
import com.mpscpyq.app.ui.components.StatusPill
import com.mpscpyq.app.ui.components.SubjectBarRow
import com.mpscpyq.app.ui.components.TrendLineChart
import com.mpscpyq.app.ui.theme.MpscTheme

@Composable
fun AnalyticsScreen(testRepository: TestRepository) {
    val submitted by testRepository.observeSubmittedAttempts().collectAsState(initial = emptyList())
    var summary by remember { mutableStateOf<AnalyticsSummary?>(null) }
    var showAccuracyTrend by remember { mutableStateOf(false) }

    LaunchedEffect(submitted.size) {
        summary = testRepository.computeAnalytics()
    }

    val semantic = MpscTheme.semantic

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.analytics_title),
                style = MaterialTheme.typography.headlineSmall
            )
        }

        val data = summary
        if (data == null || data.totalAttempts == 0) {
            item {
                SectionCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Insights,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.no_analytics_yet),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            // Overview metrics
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile("Tests", data.totalAttempts.toString(), Modifier.weight(1f))
                    MetricTile(
                        "Accuracy",
                        "${ScoringEngine.formatMarks(data.averageAccuracy)}%",
                        Modifier.weight(1f),
                        valueColor = semantic.correct
                    )
                    MetricTile(
                        "Avg Time/Q",
                        "${ScoringEngine.formatMarks(data.averageTimePerQuestionSec)}s",
                        Modifier.weight(1f)
                    )
                }
            }

            // Overall Donut
            item {
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Overall Distribution", style = MaterialTheme.typography.titleSmall)
                            StatusPill("Correct: ${data.totalCorrect}", semantic.correct, semantic.correctBg)
                            StatusPill("Incorrect: ${data.totalIncorrect}", semantic.incorrect, semantic.incorrectBg)
                            StatusPill("Unattempted: ${data.totalUnattempted}", semantic.textTertiary, MaterialTheme.colorScheme.surfaceVariant)
                        }
                        BreakdownDonutChart(
                            correct = data.totalCorrect,
                            incorrect = data.totalIncorrect,
                            unattempted = data.totalUnattempted,
                            centerTitle = "${ScoringEngine.formatMarks(data.averageScorePercent)}%",
                            centerSubtitle = "Avg Score"
                        )
                    }
                }
            }

            // Score Progression / Accuracy Trend Chart
            item {
                SectionCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = !showAccuracyTrend,
                                onClick = { showAccuracyTrend = false },
                                shape = SegmentedButtonDefaults.itemShape(0, 2)
                            ) { Text(stringResource(R.string.score_progression)) }
                            SegmentedButton(
                                selected = showAccuracyTrend,
                                onClick = { showAccuracyTrend = true },
                                shape = SegmentedButtonDefaults.itemShape(1, 2)
                            ) { Text(stringResource(R.string.accuracy_trend)) }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        TrendLineChart(
                            points = data.scoreProgression,
                            useAccuracy = showAccuracyTrend,
                            lineColor = if (showAccuracyTrend) semantic.correct else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Actionable insights
            if (data.insights.isNotEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.actionable_insights),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                items(data.insights) { insight ->
                    val (icon, color, bg) = when (insight.type) {
                        InsightType.POSITIVE -> Triple(Icons.AutoMirrored.Outlined.TrendingUp, semantic.correct, semantic.correctBg)
                        InsightType.WARNING -> Triple(Icons.AutoMirrored.Outlined.TrendingDown, semantic.incorrect, semantic.incorrectBg)
                        InsightType.INFO -> Triple(Icons.Outlined.Lightbulb, MaterialTheme.colorScheme.primary, semantic.accentSoft)
                    }
                    SectionCard(containerColor = bg, borderColor = color.copy(alpha = 0.25f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(insight.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = color)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(insight.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }

            // Strongest & Weakest
            if (data.strongestSubjects.isNotEmpty() || data.weakestSubjects.isNotEmpty()) {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionCard(modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(stringResource(R.string.strongest_subjects), style = MaterialTheme.typography.labelLarge, color = semantic.correct)
                                if (data.strongestSubjects.isEmpty()) {
                                    Text("Keep practicing", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    data.strongestSubjects.forEach {
                                        Text("${it.subject} (${ScoringEngine.formatMarks(it.accuracyPercent)}%)", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                        SectionCard(modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(stringResource(R.string.weakest_subjects), style = MaterialTheme.typography.labelLarge, color = semantic.incorrect)
                                if (data.weakestSubjects.isEmpty()) {
                                    Text("None flagged", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    data.weakestSubjects.forEach {
                                        Text("${it.subject} (${ScoringEngine.formatMarks(it.accuracyPercent)}%)", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Subject-wise accuracy bars
            if (data.subjectPerformances.isNotEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.subject_performance),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                items(data.subjectPerformances, key = { it.subject }) { perf ->
                    SectionCard {
                        SubjectBarRow(perf = perf, modifier = Modifier.padding(14.dp))
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
