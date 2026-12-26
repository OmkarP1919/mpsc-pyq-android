package com.mpscpyq.app.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import com.mpscpyq.app.data.local.QuestionWithState
import com.mpscpyq.app.data.model.PracticeFilterConfig
import com.mpscpyq.app.data.repository.QuestionBankRepository
import com.mpscpyq.app.ui.components.BreakdownDonutChart
import com.mpscpyq.app.ui.components.OptionVisualState
import com.mpscpyq.app.ui.components.QuestionOptionCard
import com.mpscpyq.app.ui.components.SectionCard
import com.mpscpyq.app.ui.components.StatusPill
import com.mpscpyq.app.ui.theme.MpscTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstantPracticeScreen(
    config: PracticeFilterConfig,
    questionBankRepository: QuestionBankRepository,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var questions by remember { mutableStateOf<List<QuestionWithState>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }

    val selectedMap = remember { mutableStateMapOf<String, String>() }
    val revealedMap = remember { mutableStateMapOf<String, Boolean>() }
    val bookmarkedMap = remember { mutableStateMapOf<String, Boolean>() }

    LaunchedEffect(config) {
        isLoading = true
        val list = questionBankRepository.getPracticeQuestions(
            groupType = config.groupType,
            year = config.year,
            subject = config.subject,
            subjects = config.subjects,
            difficulty = config.difficulty,
            attemptFilter = config.attemptFilter
        )
        questions = (if (config.randomize) list.shuffled() else list).take(config.maxQuestions)
        questions.forEach { bookmarkedMap[it.question.id] = it.bookmarked }
        isLoading = false
    }

    val semantic = MpscTheme.semantic

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(config.title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        when {
            isLoading -> Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            questions.isEmpty() -> Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    Text("No questions match the selected filters.", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = onBack) { Text("Go Back") }
                }
            }
            finished -> {
                val correct = questions.count { item ->
                    val sel = selectedMap[item.question.id]
                    val key = item.question.correctOption
                    revealedMap[item.question.id] == true && key != null && sel.equals(key, ignoreCase = true)
                }
                val incorrect = questions.count { item ->
                    val sel = selectedMap[item.question.id]
                    val key = item.question.correctOption
                    revealedMap[item.question.id] == true && key != null && sel != null && !sel.equals(key, ignoreCase = true)
                }
                val skipped = questions.size - (correct + incorrect)
                val acc = if (correct + incorrect > 0) (correct * 100) / (correct + incorrect) else 0

                Column(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(stringResource(R.string.practice_summary), style = MaterialTheme.typography.headlineSmall)
                    Spacer(modifier = Modifier.height(20.dp))
                    BreakdownDonutChart(
                        correct = correct,
                        incorrect = incorrect,
                        unattempted = skipped,
                        centerTitle = "$acc%",
                        centerSubtitle = stringResource(R.string.accuracy),
                        size = 160.dp
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = "Correct: $correct  •  Incorrect: $incorrect  •  Skipped: $skipped",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(onClick = onBack, shape = RoundedCornerShape(12.dp)) {
                        Text("Done")
                    }
                }
            }
            else -> {
                val item = questions[currentIndex]
                val q = item.question
                val sel = selectedMap[q.id]
                val revealed = revealedMap[q.id] == true
                val isBookmarked = bookmarkedMap[q.id] == true

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { (currentIndex + 1).toFloat() / questions.size },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(
                                text = "Q ${currentIndex + 1} / ${questions.size}",
                                textColor = MaterialTheme.colorScheme.primary,
                                backgroundColor = semantic.accentSoft
                            )
                            StatusPill(
                                text = q.subject,
                                textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                backgroundColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                        IconButton(onClick = {
                            bookmarkedMap[q.id] = !isBookmarked
                            scope.launch { questionBankRepository.toggleBookmark(q.id) }
                        }) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkAdd,
                                contentDescription = stringResource(R.string.bookmark),
                                tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    SectionCard {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "${q.paperName} (${q.year})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = q.questionText,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
                            )
                        }
                    }

                    val options = listOf("A" to q.optionA, "B" to q.optionB, "C" to q.optionC, "D" to q.optionD)
                    options.forEach { (key, text) ->
                        val visual = when {
                            !revealed -> if (sel == key) OptionVisualState.SELECTED else OptionVisualState.DEFAULT
                            q.correctOption.equals(key, ignoreCase = true) && sel == key -> OptionVisualState.CORRECT
                            q.correctOption.equals(key, ignoreCase = true) -> OptionVisualState.CORRECT_UNSELECTED
                            sel == key && q.correctOption != null -> OptionVisualState.INCORRECT
                            else -> OptionVisualState.DEFAULT
                        }
                        QuestionOptionCard(
                            label = key,
                            text = text,
                            state = visual,
                            onClick = if (!revealed) {
                                {
                                    selectedMap[q.id] = key
                                    revealedMap[q.id] = true
                                    if (q.correctOption != null) {
                                        val isCorrect = key.equals(q.correctOption, ignoreCase = true)
                                        scope.launch { questionBankRepository.recordPracticeOutcome(q.id, isCorrect) }
                                    }
                                }
                            } else null
                        )
                    }

                    if (revealed) {
                        SectionCard(
                            containerColor = when {
                                q.correctOption == null -> semantic.reviewBg
                                sel.equals(q.correctOption, ignoreCase = true) -> semantic.correctBg
                                else -> semantic.incorrectBg
                            }
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = when {
                                        q.correctOption == null -> stringResource(R.string.needs_verification)
                                        sel.equals(q.correctOption, ignoreCase = true) -> "Correct! (Option ${q.correctOption})"
                                        else -> "Incorrect • Correct option is ${q.correctOption}"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = when {
                                        q.correctOption == null -> semantic.review
                                        sel.equals(q.correctOption, ignoreCase = true) -> semantic.correct
                                        else -> semantic.incorrect
                                    }
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = q.explanation.ifBlank { stringResource(R.string.no_explanation) },
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { if (currentIndex > 0) currentIndex-- },
                            enabled = currentIndex > 0,
                            modifier = Modifier.weight(0.4f),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text(stringResource(R.string.previous)) }

                        Button(
                            onClick = {
                                if (currentIndex < questions.lastIndex) currentIndex++
                                else finished = true
                            },
                            modifier = Modifier.weight(0.6f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(if (currentIndex < questions.lastIndex) stringResource(R.string.next) else stringResource(R.string.finish_practice))
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}
