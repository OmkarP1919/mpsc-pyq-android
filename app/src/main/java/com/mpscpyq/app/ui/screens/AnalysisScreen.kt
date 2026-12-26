package com.mpscpyq.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mpscpyq.app.R
import com.mpscpyq.app.data.local.ResponseWithQuestionAndState
import com.mpscpyq.app.data.model.AnalysisFilter
import com.mpscpyq.app.data.repository.QuestionBankRepository
import com.mpscpyq.app.data.repository.TestRepository
import com.mpscpyq.app.ui.components.OptionVisualState
import com.mpscpyq.app.ui.components.QuestionOptionCard
import com.mpscpyq.app.ui.components.SectionCard
import com.mpscpyq.app.ui.components.StatusPill
import com.mpscpyq.app.ui.theme.MpscTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalysisScreen(
    attemptId: Long,
    testRepository: TestRepository,
    questionBankRepository: QuestionBankRepository,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val allItems by testRepository.observeResponsesWithQuestions(attemptId).collectAsState(initial = emptyList())
    var filter by remember { mutableStateOf(AnalysisFilter.ALL) }
    var selectedIdx by remember { mutableIntStateOf(0) }
    var editingExplanationFor by remember { mutableStateOf<ResponseWithQuestionAndState?>(null) }
    var editingNoteFor by remember { mutableStateOf<ResponseWithQuestionAndState?>(null) }

    val filtered = remember(allItems, filter) {
        when (filter) {
            AnalysisFilter.ALL -> allItems
            AnalysisFilter.CORRECT -> allItems.filter { it.response.isCorrect == true }
            AnalysisFilter.INCORRECT -> allItems.filter { it.response.isCorrect == false }
            AnalysisFilter.UNATTEMPTED -> allItems.filter { it.response.selectedOption.isNullOrBlank() }
            AnalysisFilter.MARKED -> allItems.filter { it.response.isMarkedForReview }
        }
    }

    val safeIndex = selectedIdx.coerceIn(0, (filtered.size - 1).coerceAtLeast(0))
    val active = filtered.getOrNull(safeIndex)
    val semantic = MpscTheme.semantic

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.review_questions)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val filterLabels = listOf(
                    AnalysisFilter.ALL to stringResource(R.string.filter_all),
                    AnalysisFilter.CORRECT to stringResource(R.string.correct),
                    AnalysisFilter.INCORRECT to stringResource(R.string.incorrect),
                    AnalysisFilter.UNATTEMPTED to stringResource(R.string.unattempted),
                    AnalysisFilter.MARKED to stringResource(R.string.marked_for_review)
                )
                filterLabels.forEach { (f, label) ->
                    FilterChip(
                        selected = filter == f,
                        onClick = {
                            filter = f
                            selectedIdx = 0
                        },
                        label = { Text(label) }
                    )
                }
            }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No questions match this filter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                // Quick question jumper strip
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(filtered) { idx, item ->
                        val (bg, fg) = when (item.response.isCorrect) {
                            true -> semantic.correctBg to semantic.correct
                            false -> semantic.incorrectBg to semantic.incorrect
                            null -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        val isSelected = idx == safeIndex
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (isSelected) MaterialTheme.colorScheme.primary else bg)
                                .clickable { selectedIdx = idx },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = (item.response.orderIndex + 1).toString(),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isSelected) Color.White else fg
                            )
                        }
                    }
                }

                active?.let { item ->
                    val q = item.question
                    val r = item.response
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    when (r.isCorrect) {
                                        true -> StatusPill(stringResource(R.string.correct), semantic.correct, semantic.correctBg)
                                        false -> StatusPill(stringResource(R.string.incorrect), semantic.incorrect, semantic.incorrectBg)
                                        null -> StatusPill(
                                            text = if (q.correctOption == null) stringResource(R.string.needs_verification) else stringResource(R.string.unattempted),
                                            textColor = if (q.correctOption == null) semantic.review else semantic.textTertiary,
                                            backgroundColor = if (q.correctOption == null) semantic.reviewBg else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                    }
                                    StatusPill(
                                        text = q.subject,
                                        textColor = MaterialTheme.colorScheme.primary,
                                        backgroundColor = semantic.accentSoft
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Timer, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("${r.timeSpentSeconds}s", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    IconButton(onClick = { scope.launch { questionBankRepository.toggleBookmark(q.id) } }) {
                                        Icon(
                                            imageVector = if (item.isBookmarked == true) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkAdd,
                                            contentDescription = stringResource(R.string.bookmark),
                                            tint = if (item.isBookmarked == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            SectionCard {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "Q ${r.orderIndex + 1}  •  ${q.paperName} (${q.year})",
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
                        }

                        val options = listOf("A" to q.optionA, "B" to q.optionB, "C" to q.optionC, "D" to q.optionD)
                        options.forEach { (key, text) ->
                            val isCorrectKey = q.correctOption.equals(key, ignoreCase = true)
                            val isUserKey = r.selectedOption.equals(key, ignoreCase = true)
                            val visual = when {
                                isCorrectKey && isUserKey -> OptionVisualState.CORRECT
                                isCorrectKey -> OptionVisualState.CORRECT_UNSELECTED
                                isUserKey && q.correctOption != null -> OptionVisualState.INCORRECT
                                isUserKey -> OptionVisualState.SELECTED
                                else -> OptionVisualState.DEFAULT
                            }
                            item {
                                QuestionOptionCard(label = key, text = text, state = visual, onClick = null)
                            }
                        }

                        // Explanation Card
                        item {
                            SectionCard {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.explanation),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        TextButton(onClick = { editingExplanationFor = item }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                if (q.explanation.isBlank()) stringResource(R.string.add_explanation)
                                                else stringResource(R.string.edit_explanation)
                                            )
                                        }
                                    }
                                    Text(
                                        text = q.explanation.ifBlank { stringResource(R.string.no_explanation) },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (q.explanation.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        // Personal Note Card
                        item {
                            SectionCard {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(stringResource(R.string.personal_note), style = MaterialTheme.typography.titleSmall)
                                        TextButton(onClick = { editingNoteFor = item }) {
                                            Icon(Icons.AutoMirrored.Outlined.StickyNote2, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(stringResource(R.string.add_note))
                                        }
                                    }
                                    if (!item.personalNote.isNullOrBlank()) {
                                        Text(
                                            text = item.personalNote,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                TextButton(
                                    onClick = { if (safeIndex > 0) selectedIdx = safeIndex - 1 },
                                    enabled = safeIndex > 0,
                                    modifier = Modifier.weight(1f)
                                ) { Text(stringResource(R.string.previous)) }
                                Button(
                                    onClick = { if (safeIndex < filtered.lastIndex) selectedIdx = safeIndex + 1 },
                                    enabled = safeIndex < filtered.lastIndex,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) { Text(stringResource(R.string.next)) }
                            }
                        }
                    }
                }
            }
        }
    }

    editingExplanationFor?.let { target ->
        var text by remember(target.question.id) { mutableStateOf(target.question.explanation) }
        AlertDialog(
            onDismissRequest = { editingExplanationFor = null },
            title = { Text(stringResource(R.string.edit_explanation)) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth().height(150.dp),
                    placeholder = { Text("Enter verified explanation or reference...") }
                )
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        questionBankRepository.updateExplanation(target.question.id, text)
                        editingExplanationFor = null
                    }
                }) { Text(stringResource(R.string.save_changes)) }
            },
            dismissButton = {
                TextButton(onClick = { editingExplanationFor = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    editingNoteFor?.let { target ->
        var text by remember(target.question.id) { mutableStateOf(target.personalNote.orEmpty()) }
        AlertDialog(
            onDismissRequest = { editingNoteFor = null },
            title = { Text(stringResource(R.string.personal_note)) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth().height(130.dp),
                    placeholder = { Text("Add a personal revision note...") }
                )
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        questionBankRepository.savePersonalNote(target.question.id, text)
                        editingNoteFor = null
                    }
                }) { Text(stringResource(R.string.save_note)) }
            },
            dismissButton = {
                TextButton(onClick = { editingNoteFor = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}
