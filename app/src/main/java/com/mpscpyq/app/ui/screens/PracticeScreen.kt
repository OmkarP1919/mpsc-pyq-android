package com.mpscpyq.app.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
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
import com.mpscpyq.app.data.model.PracticeFilterConfig
import com.mpscpyq.app.data.repository.QuestionBankRepository
import com.mpscpyq.app.data.repository.TestRepository
import com.mpscpyq.app.ui.components.EmptyQuestionBankCard
import com.mpscpyq.app.ui.components.SectionCard
import com.mpscpyq.app.ui.components.StatusPill
import com.mpscpyq.app.ui.theme.MpscTheme
import kotlinx.coroutines.launch

@Composable
fun PracticeScreen(
    questionBankRepository: QuestionBankRepository,
    testRepository: TestRepository,
    onStartInstantPractice: (PracticeFilterConfig) -> Unit,
    onStartExamPractice: (Long) -> Unit,
    onTriggerImport: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val totalQuestions by questionBankRepository.observeTotalQuestionCount().collectAsState(initial = 0)
    val subjectCounts by questionBankRepository.observeSubjectCounts().collectAsState(initial = emptyList())
    val availableYears by questionBankRepository.observeAvailableYears().collectAsState(initial = emptyList())
    val availableDifficulties by questionBankRepository.observeAvailableDifficulties().collectAsState(initial = emptyList())
    val bookmarkCount by questionBankRepository.observeBookmarkCount().collectAsState(initial = 0)
    val incorrectCount by questionBankRepository.observeIncorrectCount().collectAsState(initial = 0)

    var examMode by remember { mutableStateOf(false) }
    var selectedGroup by remember { mutableStateOf<String?>(null) }
    var selectedYear by remember { mutableStateOf<Int?>(null) }
    var selectedDifficulty by remember { mutableStateOf<String?>(null) }
    var attemptFilter by remember { mutableStateOf("ALL") }
    var countFloat by remember { mutableFloatStateOf(20f) }

    val semantic = MpscTheme.semantic

    fun launchSession(title: String, subject: String?, overrideAttemptFilter: String? = null) {
        val effFilter = overrideAttemptFilter ?: attemptFilter
        val count = countFloat.toInt()
        val config = PracticeFilterConfig(
            subject = subject,
            year = selectedYear,
            groupType = selectedGroup,
            difficulty = selectedDifficulty,
            attemptFilter = effFilter,
            maxQuestions = count,
            durationMinutes = (count * 0.75).toInt().coerceAtLeast(5),
            positiveMarks = 1.0,
            negativeMarks = 0.25,
            randomize = true,
            title = title
        )
        if (!examMode) {
            onStartInstantPractice(config)
        } else {
            scope.launch {
                val qs = questionBankRepository.getPracticeQuestions(
                    groupType = config.groupType,
                    year = config.year,
                    subject = config.subject,
                    difficulty = config.difficulty,
                    attemptFilter = config.attemptFilter
                ).shuffled().take(count)
                if (qs.isNotEmpty()) {
                    val attemptId = testRepository.createCustomOrPracticeExamAttempt(
                        config = config.copy(maxQuestions = qs.size),
                        questionIds = qs.map { it.question.id }
                    )
                    if (attemptId != null) onStartExamPractice(attemptId)
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.practice_title),
                style = MaterialTheme.typography.headlineSmall
            )
        }

        if (totalQuestions == 0) {
            item { EmptyQuestionBankCard(onImportClick = onTriggerImport) }
        } else {
            // Mode selector card
            item {
                SectionCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = !examMode,
                                onClick = { examMode = false },
                                shape = SegmentedButtonDefaults.itemShape(0, 2)
                            ) { Text(stringResource(R.string.practice_mode)) }
                            SegmentedButton(
                                selected = examMode,
                                onClick = { examMode = true },
                                shape = SegmentedButtonDefaults.itemShape(1, 2)
                            ) { Text(stringResource(R.string.exam_mode)) }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (!examMode) stringResource(R.string.practice_mode_desc) else stringResource(R.string.exam_mode_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Session size", style = MaterialTheme.typography.labelMedium)
                            Text("${countFloat.toInt()} questions", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = countFloat,
                            onValueChange = { countFloat = it },
                            valueRange = 5f..50f,
                            steps = 8
                        )
                    }
                }
            }

            // Quick filters
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(selected = selectedGroup == null, onClick = { selectedGroup = null }, label = { Text("All Groups") })
                        FilterChip(selected = selectedGroup == "GROUP_B", onClick = { selectedGroup = "GROUP_B" }, label = { Text(stringResource(R.string.group_b)) })
                        FilterChip(selected = selectedGroup == "GROUP_C", onClick = { selectedGroup = "GROUP_C" }, label = { Text(stringResource(R.string.group_c)) })
                        FilterChip(selected = attemptFilter == "ALL", onClick = { attemptFilter = "ALL" }, label = { Text("All Status") })
                        FilterChip(selected = attemptFilter == "UNATTEMPTED", onClick = { attemptFilter = "UNATTEMPTED" }, label = { Text("Unattempted") })
                        FilterChip(selected = attemptFilter == "ATTEMPTED", onClick = { attemptFilter = "ATTEMPTED" }, label = { Text("Attempted") })
                    }
                    if (availableYears.isNotEmpty() || availableDifficulties.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(selected = selectedYear == null, onClick = { selectedYear = null }, label = { Text(stringResource(R.string.all_years)) })
                            availableYears.forEach { yr ->
                                FilterChip(selected = selectedYear == yr, onClick = { selectedYear = if (selectedYear == yr) null else yr }, label = { Text(yr.toString()) })
                            }
                            availableDifficulties.forEach { diff ->
                                FilterChip(selected = selectedDifficulty == diff, onClick = { selectedDifficulty = if (selectedDifficulty == diff) null else diff }, label = { Text(diff) })
                            }
                        }
                    }
                }
            }

            // Quick smart drills
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { launchSession("Random Practice", null) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.random_practice), maxLines = 1)
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { launchSession("Bookmarked Practice", null, "BOOKMARKED") },
                        enabled = bookmarkCount > 0,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.Bookmarks, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Bookmarks ($bookmarkCount)", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { launchSession("Mistake Notebook", null, "INCORRECT") },
                        enabled = incorrectCount > 0,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.ErrorOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Mistakes ($incorrectCount)", maxLines = 1)
                    }
                }
            }

            // Subject cards extracted dynamically from the real imported question bank
            item {
                Text(
                    text = "Subjects",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(subjectCounts, key = { it.subject }) { tuple ->
                SectionCard(
                    modifier = Modifier.clickable {
                        launchSession("${tuple.subject} Practice", tuple.subject)
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tuple.subject,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${tuple.count} questions available",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            text = if (examMode) "Timed" else "Instant",
                            textColor = MaterialTheme.colorScheme.primary,
                            backgroundColor = semantic.accentSoft
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
