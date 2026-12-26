package com.mpscpyq.app.ui.screens

import android.content.Intent
import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mpscpyq.app.R
import com.mpscpyq.app.data.export.PdfReportExporter
import com.mpscpyq.app.data.local.TestAttemptEntity
import com.mpscpyq.app.data.model.ScoreEvaluation
import com.mpscpyq.app.data.prefs.UserPreferences
import com.mpscpyq.app.data.prefs.UserPreferencesRepository
import com.mpscpyq.app.data.repository.TestRepository
import com.mpscpyq.app.domain.ScoringEngine
import com.mpscpyq.app.domain.TimerUtils
import com.mpscpyq.app.ui.components.BreakdownDonutChart
import com.mpscpyq.app.ui.components.MetricTile
import com.mpscpyq.app.ui.components.SectionCard
import com.mpscpyq.app.ui.components.SubjectBarRow
import com.mpscpyq.app.ui.theme.MpscTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultScreen(
    attemptId: Long,
    testRepository: TestRepository,
    preferencesRepository: UserPreferencesRepository,
    onBack: () -> Unit,
    onReviewQuestions: (Long) -> Unit,
    onRetakePaper: (Long) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs by preferencesRepository.preferencesFlow.collectAsState(initial = UserPreferences())
    var loaded by remember(attemptId) { mutableStateOf<Pair<TestAttemptEntity, ScoreEvaluation>?>(null) }

    LaunchedEffect(attemptId) {
        loaded = testRepository.evaluateAttemptDetails(attemptId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.result_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        val data = loaded
        if (data == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val (attempt, eval) = data
        val semantic = MpscTheme.semantic

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Scorecard
            item {
                SectionCard {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = attempt.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.total_score),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${ScoringEngine.formatMarks(eval.score)}",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "out of ${ScoringEngine.formatMarks(eval.maxMarks)} marks",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Marking: +${ScoringEngine.formatMarks(attempt.positiveMarks)} / -${ScoringEngine.formatMarks(attempt.negativeMarks)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = semantic.textTertiary
                                )
                                if (eval.negativeDeducted > 0) {
                                    Text(
                                        text = "Negative deducted: -${ScoringEngine.formatMarks(eval.negativeDeducted)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = semantic.incorrect
                                    )
                                }
                            }
                            BreakdownDonutChart(
                                correct = eval.correctCount,
                                incorrect = eval.incorrectCount,
                                unattempted = eval.unattemptedCount,
                                centerTitle = "${ScoringEngine.formatMarks(eval.accuracyPercent)}%",
                                centerSubtitle = stringResource(R.string.accuracy)
                            )
                        }
                    }
                }
            }

            // Key counts grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile(stringResource(R.string.correct), eval.correctCount.toString(), Modifier.weight(1f), valueColor = semantic.correct)
                        MetricTile(stringResource(R.string.incorrect), eval.incorrectCount.toString(), Modifier.weight(1f), valueColor = semantic.incorrect)
                        MetricTile(stringResource(R.string.unattempted), eval.unattemptedCount.toString(), Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile(stringResource(R.string.attempt_rate), "${ScoringEngine.formatMarks(eval.attemptPercent)}%", Modifier.weight(1f))
                        MetricTile(stringResource(R.string.time_consumed), TimerUtils.formatDurationReadable(attempt.elapsedSeconds), Modifier.weight(1f))
                        MetricTile(stringResource(R.string.avg_time_q), "${ScoringEngine.formatMarks(eval.avgTimePerQuestionSec)}s", Modifier.weight(1f))
                    }
                }
            }

            if (eval.unverifiedCount > 0) {
                item {
                    SectionCard(containerColor = semantic.reviewBg, borderColor = semantic.review.copy(alpha = 0.28f)) {
                        Text(
                            text = "${eval.unverifiedCount} question(s) have no verified answer key in the imported source and were excluded from negative marking and score calculation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            // Action CTAs
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onReviewQuestions(attemptId) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 13.dp)
                    ) {
                        Icon(Icons.Outlined.RateReview, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.review_questions))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    runCatching {
                                        val uri = PdfReportExporter.exportScorecard(
                                            context = context,
                                            attempt = attempt,
                                            evaluation = eval,
                                            candidateName = prefs.userName
                                        )
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/pdf"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(share, "Share Scorecard PDF"))
                                    }.onFailure {
                                        Toast.makeText(context, "Export failed: ${it.message}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("PDF")
                        }

                        if (attempt.paperId != null) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        val newId = testRepository.startOrResumePaperMockTest(attempt.paperId, forceNew = true)
                                        if (newId != null) onRetakePaper(newId)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Outlined.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.retake_test))
                            }
                        }
                    }
                }
            }

            // Subject-wise Performance
            if (eval.subjectBreakdown.isNotEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.subject_performance),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(eval.subjectBreakdown, key = { it.subject }) { perf ->
                    SectionCard {
                        SubjectBarRow(perf = perf, modifier = Modifier.padding(14.dp))
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }
}
