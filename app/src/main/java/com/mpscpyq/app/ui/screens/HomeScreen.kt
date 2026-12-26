package com.mpscpyq.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mpscpyq.app.R
import com.mpscpyq.app.data.local.TestAttemptEntity
import com.mpscpyq.app.data.prefs.UserPreferencesRepository
import com.mpscpyq.app.data.repository.QuestionBankRepository
import com.mpscpyq.app.data.repository.TestRepository
import com.mpscpyq.app.domain.ScoringEngine
import com.mpscpyq.app.domain.TimerUtils
import com.mpscpyq.app.ui.components.EmptyQuestionBankCard
import com.mpscpyq.app.ui.components.MetricTile
import com.mpscpyq.app.ui.components.SectionCard
import com.mpscpyq.app.ui.components.StatusPill
import com.mpscpyq.app.ui.theme.MpscTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    questionBankRepository: QuestionBankRepository,
    testRepository: TestRepository,
    preferencesRepository: UserPreferencesRepository,
    onOpenMockTests: (String?) -> Unit,
    onOpenPractice: () -> Unit,
    onOpenResults: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenQuestionBank: (String) -> Unit,
    onResumeTest: (Long) -> Unit,
    onOpenAttemptResult: (Long) -> Unit,
    onTriggerImport: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val prefs by preferencesRepository.preferencesFlow.collectAsState(initial = com.mpscpyq.app.data.prefs.UserPreferences())
    val paperCount by questionBankRepository.observePublishedPaperCount().collectAsState(initial = 0)
    val totalQuestions by questionBankRepository.observeTotalQuestionCount().collectAsState(initial = 0)
    val needsVerification by questionBankRepository.observeNeedsVerificationCount().collectAsState(initial = 0)
    val bookmarkCount by questionBankRepository.observeBookmarkCount().collectAsState(initial = 0)
    val incorrectCount by questionBankRepository.observeIncorrectCount().collectAsState(initial = 0)
    val inProgress by testRepository.observeLastInProgressAttempt().collectAsState(initial = null)
    val submitted by testRepository.observeSubmittedAttempts().collectAsState(initial = emptyList())
    val recentResults = submitted.take(3)

    val totalPracticed = submitted.sumOf { it.correctCount + it.incorrectCount }
    val avgAccuracy = if (totalPracticed > 0) {
        (submitted.sumOf { it.correctCount }.toDouble() / totalPracticed) * 100.0
    } else 0.0
    val avgScorePct = if (submitted.isNotEmpty()) {
        submitted.mapNotNull { a -> if (a.maxMarks > 0) (a.score / a.maxMarks) * 100.0 else null }.average().takeIf { !it.isNaN() } ?: 0.0
    } else 0.0

    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val greeting = when {
        hour < 12 -> stringResource(R.string.greeting_morning)
        hour < 17 -> stringResource(R.string.greeting_afternoon)
        else -> stringResource(R.string.greeting_evening)
    }
    val displayName = prefs.userName.ifBlank { stringResource(R.string.default_aspirant_name) }
    val semantic = MpscTheme.semantic

    val navCards = listOf(
        NavCardData(stringResource(R.string.card_group_b), stringResource(R.string.card_group_b_sub), Icons.Outlined.School) { onOpenMockTests("GROUP_B") },
        NavCardData(stringResource(R.string.card_group_c), stringResource(R.string.card_group_c_sub), Icons.AutoMirrored.Outlined.Assignment) { onOpenMockTests("GROUP_C") },
        NavCardData(stringResource(R.string.card_subject_practice), stringResource(R.string.card_subject_practice_sub), Icons.AutoMirrored.Outlined.MenuBook) { onOpenPractice() },
        NavCardData(stringResource(R.string.card_results), stringResource(R.string.card_results_sub), Icons.Outlined.History) { onOpenResults() },
        NavCardData(stringResource(R.string.card_analytics), stringResource(R.string.card_analytics_sub), Icons.Outlined.Analytics) { onOpenAnalytics() },
        NavCardData(stringResource(R.string.card_bookmarks), if (bookmarkCount > 0) "$bookmarkCount saved" else stringResource(R.string.card_bookmarks_sub), Icons.Outlined.Bookmarks) { onOpenQuestionBank("BOOKMARKED") },
        NavCardData(stringResource(R.string.card_incorrect), if (incorrectCount > 0) "$incorrectCount to review" else stringResource(R.string.card_incorrect_sub), Icons.Outlined.Quiz) { onOpenQuestionBank("INCORRECT") },
        NavCardData(stringResource(R.string.card_question_bank), if (totalQuestions > 0) "$totalQuestions questions" else stringResource(R.string.card_question_bank_sub), Icons.AutoMirrored.Outlined.LibraryBooks) { onOpenQuestionBank("ALL") }
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$greeting, $displayName",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = prefs.targetExam.ifBlank { stringResource(R.string.dashboard_subtitle) },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable { onOpenProfile() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = displayName.first().uppercaseChar().toString(),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }
        }

        // Resume unfinished test banner
        inProgress?.let { active ->
            item {
                val remSec = TimerUtils.remainingSeconds(active.deadlineEpochMs)
                SectionCard(
                    containerColor = semantic.accentSoft,
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PlayCircle,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.continue_test),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = active.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Q ${active.currentQuestionIndex + 1}/${active.totalQuestions} • ${TimerUtils.formatCountdown(remSec)} left",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { onResumeTest(active.id) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text(stringResource(R.string.resume), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Honest empty question bank CTA (zero dummy questions)
        if (paperCount == 0 && totalQuestions == 0) {
            item {
                EmptyQuestionBankCard(onImportClick = onTriggerImport)
            }
        }

        // Performance summary metrics
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTile(
                        label = stringResource(R.string.stat_papers),
                        value = paperCount.toString(),
                        subtitle = "$totalQuestions Qs",
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = stringResource(R.string.stat_tests_taken),
                        value = submitted.size.toString(),
                        subtitle = "$totalPracticed ${stringResource(R.string.stat_practiced)}",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTile(
                        label = stringResource(R.string.stat_avg_accuracy),
                        value = if (totalPracticed > 0) "${ScoringEngine.formatMarks(avgAccuracy)}%" else "—",
                        valueColor = if (totalPracticed > 0 && avgAccuracy >= 65.0) semantic.correct else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = stringResource(R.string.stat_overall_score),
                        value = if (submitted.isNotEmpty()) "${ScoringEngine.formatMarks(avgScorePct)}%" else "—",
                        valueColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Verification notice if extracted questions need review
        if (needsVerification > 0) {
            item {
                SectionCard(
                    containerColor = semantic.reviewBg,
                    borderColor = semantic.review.copy(alpha = 0.28f),
                    modifier = Modifier.clickable { onOpenQuestionBank("NEEDS_VERIFICATION") }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = semantic.review,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "$needsVerification question(s) need answer-key verification",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = semantic.review,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // 8 Prominent Navigation Cards
        item {
            Text(
                text = stringResource(R.string.quick_access),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(navCards.chunked(2)) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { card ->
                    DashboardNavCard(data = card, modifier = Modifier.weight(1f))
                }
            }
        }

        // Recent test results
        if (recentResults.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.recent_results),
                        style = MaterialTheme.typography.titleMedium
                    )
                    TextButton(onClick = onOpenResults) {
                        Text(stringResource(R.string.see_all))
                    }
                }
            }
            items(recentResults, key = { it.id }) { attempt ->
                RecentResultRow(attempt = attempt, onClick = { onOpenAttemptResult(attempt.id) })
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

private data class NavCardData(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@Composable
private fun DashboardNavCard(data: NavCardData, modifier: Modifier = Modifier) {
    val semantic = MpscTheme.semantic
    SectionCard(modifier = modifier.clickable(onClick = data.onClick)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(semantic.accentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = data.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = data.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = data.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun RecentResultRow(
    attempt: TestAttemptEntity,
    onClick: () -> Unit
) {
    val semantic = MpscTheme.semantic
    val dateText = SimpleDateFormat("dd MMM, hh:mm a", Locale.US)
        .format(Date(attempt.submittedAtEpochMs ?: attempt.startedAtEpochMs))

    SectionCard(modifier = Modifier.clickable(onClick = onClick)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = attempt.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$dateText  •  ${TimerUtils.formatDurationReadable(attempt.elapsedSeconds)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        text = "${attempt.correctCount} ✓",
                        textColor = semantic.correct,
                        backgroundColor = semantic.correctBg
                    )
                    StatusPill(
                        text = "${attempt.incorrectCount} ✗",
                        textColor = semantic.incorrect,
                        backgroundColor = semantic.incorrectBg
                    )
                    StatusPill(
                        text = "${ScoringEngine.formatMarks(attempt.accuracyPercent)}%",
                        textColor = MaterialTheme.colorScheme.primary,
                        backgroundColor = semantic.accentSoft
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = ScoringEngine.formatMarks(attempt.score),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "/ ${ScoringEngine.formatMarks(attempt.maxMarks)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
