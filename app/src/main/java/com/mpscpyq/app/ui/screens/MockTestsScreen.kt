package com.mpscpyq.app.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mpscpyq.app.R
import com.mpscpyq.app.data.local.PaperWithAttemptSummary
import com.mpscpyq.app.data.model.PracticeFilterConfig
import com.mpscpyq.app.data.repository.QuestionBankRepository
import com.mpscpyq.app.data.repository.TestRepository
import com.mpscpyq.app.domain.ScoringEngine
import com.mpscpyq.app.ui.components.EmptyQuestionBankCard
import com.mpscpyq.app.ui.components.SectionCard
import com.mpscpyq.app.ui.components.StatusPill
import com.mpscpyq.app.ui.theme.MpscTheme
import kotlinx.coroutines.launch

@Composable
fun MockTestsScreen(
    initialGroup: String?,
    questionBankRepository: QuestionBankRepository,
    testRepository: TestRepository,
    onStartAttempt: (Long) -> Unit,
    onTriggerImport: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedGroup by remember(initialGroup) { mutableStateOf(initialGroup ?: "GROUP_B") }
    var selectedYear by remember { mutableStateOf<Int?>(null) }
    var showCustomDialog by remember { mutableStateOf(false) }

    val papers by questionBankRepository.observePapersWithStats(selectedGroup, selectedYear)
        .collectAsState(initial = emptyList())
    val allPaperCount by questionBankRepository.observePublishedPaperCount().collectAsState(initial = 0)
    val availableYears by questionBankRepository.observeAvailableYears().collectAsState(initial = emptyList())
    val availableSubjects by questionBankRepository.observeAvailableSubjects().collectAsState(initial = emptyList())

    val yearChips = remember(availableYears) {
        if (availableYears.isNotEmpty()) availableYears else (2024 downTo 2017).toList()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.nav_mock_tests),
                    style = MaterialTheme.typography.headlineSmall
                )
                if (availableSubjects.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { showCustomDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.custom_mock_test), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Group B / Group C segmented switcher
        item {
            val groups = listOf("GROUP_B" to stringResource(R.string.group_b), "GROUP_C" to stringResource(R.string.group_c))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                groups.forEachIndexed { idx, (code, label) ->
                    SegmentedButton(
                        selected = selectedGroup == code,
                        onClick = { selectedGroup = code },
                        shape = SegmentedButtonDefaults.itemShape(idx, groups.size)
                    ) {
                        Text(label)
                    }
                }
            }
        }

        // Year filter row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedYear == null,
                    onClick = { selectedYear = null },
                    label = { Text(stringResource(R.string.all_years)) }
                )
                yearChips.forEach { yr ->
                    FilterChip(
                        selected = selectedYear == yr,
                        onClick = { selectedYear = if (selectedYear == yr) null else yr },
                        label = { Text(yr.toString()) }
                    )
                }
            }
        }

        if (allPaperCount == 0) {
            item {
                EmptyQuestionBankCard(onImportClick = onTriggerImport)
            }
        } else if (papers.isEmpty()) {
            item {
                SectionCard {
                    Text(
                        text = stringResource(R.string.no_papers_found),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        } else {
            items(papers, key = { it.paper.id }) { summary ->
                PaperCard(
                    summary = summary,
                    onStartOrResume = { forceNew ->
                        scope.launch {
                            val attemptId = testRepository.startOrResumePaperMockTest(
                                paperId = summary.paper.id,
                                forceNew = forceNew
                            )
                            if (attemptId != null) onStartAttempt(attemptId)
                        }
                    }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showCustomDialog) {
        CustomMockTestDialog(
            subjects = availableSubjects,
            onDismiss = { showCustomDialog = false },
            onCreate = { selectedSubjects, count, minutes, negMark ->
                showCustomDialog = false
                scope.launch {
                    val qs = questionBankRepository.getPracticeQuestions(
                        groupType = null,
                        year = selectedYear,
                        subject = null,
                        subjects = selectedSubjects,
                        difficulty = null,
                        attemptFilter = "ALL"
                    ).shuffled().take(count)
                    if (qs.isNotEmpty()) {
                        val config = PracticeFilterConfig(
                            subjects = selectedSubjects,
                            year = selectedYear,
                            maxQuestions = qs.size,
                            durationMinutes = minutes,
                            positiveMarks = 1.0,
                            negativeMarks = negMark,
                            title = "Custom Mock (${qs.size} Qs)"
                        )
                        val attemptId = testRepository.createCustomOrPracticeExamAttempt(
                            config = config,
                            questionIds = qs.map { it.question.id }
                        )
                        if (attemptId != null) onStartAttempt(attemptId)
                    }
                }
            }
        )
    }
}

@Composable
private fun PaperCard(
    summary: PaperWithAttemptSummary,
    onStartOrResume: (forceNew: Boolean) -> Unit
) {
    val p = summary.paper
    val semantic = MpscTheme.semantic

    SectionCard {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        text = p.year.toString(),
                        textColor = MaterialTheme.colorScheme.primary,
                        backgroundColor = semantic.accentSoft
                    )
                    if (p.paperCode.isNotBlank()) {
                        StatusPill(
                            text = p.paperCode,
                            textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            backgroundColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
                when {
                    summary.hasInProgress -> StatusPill(
                        text = stringResource(R.string.in_progress),
                        textColor = semantic.review,
                        backgroundColor = semantic.reviewBg
                    )
                    summary.attemptCount > 0 -> StatusPill(
                        text = "${stringResource(R.string.attempted)} (${summary.attemptCount})",
                        textColor = semantic.correct,
                        backgroundColor = semantic.correctBg,
                        icon = Icons.Outlined.CheckCircle
                    )
                    else -> StatusPill(
                        text = stringResource(R.string.not_attempted),
                        textColor = semantic.textTertiary,
                        backgroundColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = p.titleEn,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (p.titleMr.isNotBlank() && p.titleMr != p.titleEn) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = p.titleMr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PaperSpecChip(Icons.Outlined.Quiz, "${summary.questionCountInDb} Qs")
                PaperSpecChip(Icons.Outlined.AccessTime, "${p.durationMinutes} min")
                PaperSpecChip(Icons.Outlined.CheckCircle, "${ScoringEngine.formatMarks(p.maxMarks)} m")
                PaperSpecChip(Icons.Outlined.RemoveCircleOutline, "-${ScoringEngine.formatMarks(p.negativeMarks)}")
            }

            if (summary.bestScore != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${stringResource(R.string.best_score)}: ${ScoringEngine.formatMarks(summary.bestScore)} / ${ScoringEngine.formatMarks(p.maxMarks)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = semantic.correct
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (summary.hasInProgress) {
                    OutlinedButton(
                        onClick = { onStartOrResume(true) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(0.45f)
                    ) {
                        Text(stringResource(R.string.retake_test))
                    }
                    Button(
                        onClick = { onStartOrResume(false) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(0.55f)
                    ) {
                        Text(stringResource(R.string.resume))
                    }
                } else {
                    Button(
                        onClick = { onStartOrResume(true) },
                        enabled = summary.questionCountInDb > 0,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (summary.attemptCount > 0) stringResource(R.string.retake_test) else stringResource(R.string.start_test))
                    }
                }
            }
        }
    }
}

@Composable
private fun PaperSpecChip(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CustomMockTestDialog(
    subjects: List<String>,
    onDismiss: () -> Unit,
    onCreate: (Set<String>, Int, Int, Double) -> Unit
) {
    var selected by remember { mutableStateOf(subjects.toSet()) }
    var countFloat by remember { mutableFloatStateOf(25f) }
    var durationFloat by remember { mutableFloatStateOf(20f) }
    var negMark by remember { mutableStateOf(0.25) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.custom_mock_test)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Select Subjects", style = MaterialTheme.typography.labelLarge)
                Column(modifier = Modifier.height(140.dp)) {
                    LazyColumn {
                        items(subjects) { subj ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Checkbox(
                                    checked = subj in selected,
                                    onCheckedChange = { checked ->
                                        selected = if (checked) selected + subj else selected - subj
                                    }
                                )
                                Text(subj, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                Text("Questions: ${countFloat.toInt()}", style = MaterialTheme.typography.labelMedium)
                Slider(value = countFloat, onValueChange = { countFloat = it }, valueRange = 5f..100f)
                Text("Duration: ${durationFloat.toInt()} min", style = MaterialTheme.typography.labelMedium)
                Slider(value = durationFloat, onValueChange = { durationFloat = it }, valueRange = 5f..120f)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0.0, 0.25, 0.33).forEach { nm ->
                        FilterChip(
                            selected = negMark == nm,
                            onClick = { negMark = nm },
                            label = { Text(if (nm == 0.0) "No Neg" else "-$nm") }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(selected, countFloat.toInt(), durationFloat.toInt(), negMark) },
                enabled = selected.isNotEmpty()
            ) {
                Text(stringResource(R.string.start_test))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}
