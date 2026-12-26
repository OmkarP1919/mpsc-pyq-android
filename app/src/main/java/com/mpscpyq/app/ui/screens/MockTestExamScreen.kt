package com.mpscpyq.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mpscpyq.app.R
import com.mpscpyq.app.data.local.ResponseWithQuestionAndState
import com.mpscpyq.app.data.model.PaletteStatus
import com.mpscpyq.app.data.repository.QuestionBankRepository
import com.mpscpyq.app.data.repository.TestRepository
import com.mpscpyq.app.domain.ScoringEngine
import com.mpscpyq.app.domain.TimerUtils
import com.mpscpyq.app.ui.components.OptionVisualState
import com.mpscpyq.app.ui.components.QuestionOptionCard
import com.mpscpyq.app.ui.components.SectionCard
import com.mpscpyq.app.ui.components.StatusPill
import com.mpscpyq.app.ui.theme.MpscTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MockTestExamScreen(
    attemptId: Long,
    testRepository: TestRepository,
    questionBankRepository: QuestionBankRepository,
    onSubmitted: (Long) -> Unit,
    onExitPaused: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val attempt by testRepository.observeAttemptById(attemptId).collectAsState(initial = null)
    val items by testRepository.observeResponsesWithQuestions(attemptId).collectAsState(initial = emptyList())

    var currentIndex by remember(attemptId) { mutableStateOf(0) }
    var initializedIndex by remember(attemptId) { mutableStateOf(false) }
    var remainingSec by remember(attemptId) { mutableLongStateOf(0L) }
    var questionEnteredAtMs by remember(attemptId) { mutableLongStateOf(System.currentTimeMillis()) }
    var showPalette by remember { mutableStateOf(false) }
    var showSubmitDialog by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }
    var showTimeUpDialog by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }

    // Restore exact question index when resuming an unfinished test
    LaunchedEffect(attempt, items.size) {
        val a = attempt ?: return@LaunchedEffect
        if (a.status == "SUBMITTED") {
            onSubmitted(attemptId)
            return@LaunchedEffect
        }
        if (!initializedIndex && items.isNotEmpty()) {
            currentIndex = a.currentQuestionIndex.coerceIn(0, items.lastIndex)
            initializedIndex = true
            questionEnteredAtMs = System.currentTimeMillis()
            val cur = items[currentIndex]
            if (!cur.response.isVisited) {
                testRepository.updateResponse(cur.response.copy(isVisited = true))
            }
        }
    }

    // Background-safe countdown timer anchored strictly to deadlineEpochMs
    LaunchedEffect(attempt?.deadlineEpochMs, attempt?.status) {
        val a = attempt ?: return@LaunchedEffect
        if (a.status != "IN_PROGRESS") return@LaunchedEffect
        while (true) {
            val now = System.currentTimeMillis()
            val rem = TimerUtils.remainingSeconds(a.deadlineEpochMs, now)
            remainingSec = rem
            if (rem <= 0L && !isSubmitting) {
                isSubmitting = true
                // Flush time spent on active question
                val cur = items.getOrNull(currentIndex)
                if (cur != null) {
                    val deltaSec = ((now - questionEnteredAtMs) / 1000L).coerceAtLeast(0L)
                    testRepository.updateResponse(
                        cur.response.copy(timeSpentSeconds = cur.response.timeSpentSeconds + deltaSec)
                    )
                }
                testRepository.submitAttempt(attemptId, now)
                showTimeUpDialog = true
                break
            }
            delay(500L)
        }
    }

    fun navigateToQuestion(newIndex: Int) {
        if (items.isEmpty()) return
        val target = newIndex.coerceIn(0, items.lastIndex)
        if (target == currentIndex) return
        val now = System.currentTimeMillis()
        val deltaSec = ((now - questionEnteredAtMs) / 1000L).coerceAtLeast(0L)
        val oldItem = items.getOrNull(currentIndex)
        val newItem = items.getOrNull(target)
        currentIndex = target
        questionEnteredAtMs = now
        scope.launch {
            if (oldItem != null) {
                testRepository.updateResponse(
                    oldItem.response.copy(
                        isVisited = true,
                        timeSpentSeconds = oldItem.response.timeSpentSeconds + deltaSec
                    )
                )
            }
            if (newItem != null && !newItem.response.isVisited) {
                testRepository.updateResponse(newItem.response.copy(isVisited = true))
            }
            testRepository.updateCurrentQuestionIndex(attemptId, target)
        }
    }

    fun flushTimeAndExit() {
        val now = System.currentTimeMillis()
        val deltaSec = ((now - questionEnteredAtMs) / 1000L).coerceAtLeast(0L)
        val cur = items.getOrNull(currentIndex)
        scope.launch {
            if (cur != null) {
                testRepository.updateResponse(
                    cur.response.copy(
                        isVisited = true,
                        timeSpentSeconds = cur.response.timeSpentSeconds + deltaSec
                    )
                )
            }
            testRepository.updateCurrentQuestionIndex(attemptId, currentIndex)
            onExitPaused()
        }
    }

    fun submitNow() {
        if (isSubmitting) return
        isSubmitting = true
        showSubmitDialog = false
        val now = System.currentTimeMillis()
        val deltaSec = ((now - questionEnteredAtMs) / 1000L).coerceAtLeast(0L)
        val cur = items.getOrNull(currentIndex)
        scope.launch {
            if (cur != null) {
                testRepository.updateResponse(
                    cur.response.copy(
                        isVisited = true,
                        timeSpentSeconds = cur.response.timeSpentSeconds + deltaSec
                    )
                )
            }
            testRepository.submitAttempt(attemptId, now)
            onSubmitted(attemptId)
        }
    }

    BackHandler {
        showExitDialog = true
    }

    val currentAttempt = attempt
    if (currentAttempt == null || items.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val currentItem = items[currentIndex.coerceIn(0, items.lastIndex)]
    val q = currentItem.question
    val r = currentItem.response
    val semantic = MpscTheme.semantic
    val isUrgent = remainingSec in 1..300

    // Palette counts
    val paletteCounts = remember(items) {
        val statuses = items.map {
            TimerUtils.computePaletteStatus(it.response.isVisited, it.response.selectedOption, it.response.isMarkedForReview)
        }
        statuses.groupingBy { it }.eachCount()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 0.dp
            ) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { showExitDialog = true }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentAttempt.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Q ${currentIndex + 1} / ${items.size}  •  +${ScoringEngine.formatMarks(currentAttempt.positiveMarks)} / -${ScoringEngine.formatMarks(currentAttempt.negativeMarks)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        // Countdown timer badge
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isUrgent) semantic.incorrectBg else semantic.accentSoft
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Timer,
                                    contentDescription = null,
                                    tint = if (isUrgent) semantic.incorrect else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = TimerUtils.formatCountdown(remainingSec),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (isUrgent) semantic.incorrect else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(onClick = { showPalette = true }) {
                            Icon(Icons.Outlined.GridView, contentDescription = stringResource(R.string.question_palette))
                        }
                    }
                    HorizontalDivider(color = semantic.cardBorder)
                }
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(color = semantic.cardBorder)
                    // Secondary tools row: Clear, Mark for Review, Submit
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                scope.launch {
                                    testRepository.updateResponse(
                                        r.copy(selectedOption = null, isVisited = true, answeredAtEpochMs = null)
                                    )
                                }
                            },
                            enabled = !r.selectedOption.isNullOrBlank()
                        ) {
                            Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.clear_response), style = MaterialTheme.typography.labelMedium)
                        }

                        TextButton(
                            onClick = {
                                scope.launch {
                                    testRepository.updateResponse(
                                        r.copy(isMarkedForReview = !r.isMarkedForReview, isVisited = true)
                                    )
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (r.isMarkedForReview) Icons.Rounded.Flag else Icons.Outlined.Flag,
                                contentDescription = null,
                                tint = if (r.isMarkedForReview) semantic.review else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (r.isMarkedForReview) stringResource(R.string.marked_for_review) else stringResource(R.string.mark_for_review),
                                color = if (r.isMarkedForReview) semantic.review else MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }

                        TextButton(onClick = { showSubmitDialog = true }) {
                            Text(
                                text = stringResource(R.string.submit_test),
                                color = semantic.correct,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    // Primary navigation row: Previous & Save and Next
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { navigateToQuestion(currentIndex - 1) },
                            enabled = currentIndex > 0,
                            modifier = Modifier.weight(0.42f),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.previous))
                        }

                        Button(
                            onClick = {
                                if (currentIndex < items.lastIndex) {
                                    navigateToQuestion(currentIndex + 1)
                                } else {
                                    showSubmitDialog = true
                                }
                            },
                            modifier = Modifier.weight(0.58f),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                            Text(
                                text = if (currentIndex < items.lastIndex) stringResource(R.string.save_and_next) else stringResource(R.string.submit_test)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Question metadata header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(
                        text = q.subject,
                        textColor = MaterialTheme.colorScheme.primary,
                        backgroundColor = semantic.accentSoft
                    )
                    if (q.verificationStatus != "VERIFIED") {
                        StatusPill(
                            text = stringResource(R.string.needs_verification),
                            textColor = semantic.review,
                            backgroundColor = semantic.reviewBg
                        )
                    }
                }
                IconButton(
                    onClick = { scope.launch { questionBankRepository.toggleBookmark(q.id) } },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = if (currentItem.isBookmarked == true) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkAdd,
                        contentDescription = stringResource(R.string.bookmark),
                        tint = if (currentItem.isBookmarked == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Question text card
            SectionCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Question ${currentIndex + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = q.questionText,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // 4 Options
            val options = listOf("A" to q.optionA, "B" to q.optionB, "C" to q.optionC, "D" to q.optionD)
            options.forEach { (key, text) ->
                val isSelected = r.selectedOption.equals(key, ignoreCase = true)
                QuestionOptionCard(
                    label = key,
                    text = text,
                    state = if (isSelected) OptionVisualState.SELECTED else OptionVisualState.DEFAULT,
                    onClick = {
                        scope.launch {
                            testRepository.updateResponse(
                                r.copy(
                                    selectedOption = key,
                                    isVisited = true,
                                    answeredAtEpochMs = System.currentTimeMillis()
                                )
                            )
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Question Palette Bottom Sheet
    if (showPalette) {
        ModalBottomSheet(
            onDismissRequest = { showPalette = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = stringResource(R.string.question_palette),
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.height(12.dp))
                // Legend
                PaletteLegendRow(paletteCounts)
                Spacer(modifier = Modifier.height(14.dp))
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 48.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(items) { idx, item ->
                        val status = TimerUtils.computePaletteStatus(
                            item.response.isVisited,
                            item.response.selectedOption,
                            item.response.isMarkedForReview
                        )
                        PaletteCell(
                            number = idx + 1,
                            status = status,
                            isCurrent = idx == currentIndex,
                            onClick = {
                                showPalette = false
                                navigateToQuestion(idx)
                            }
                        )
                    }
                }
            }
        }
    }

    // Submit confirmation dialog
    if (showSubmitDialog) {
        val answered = (paletteCounts[PaletteStatus.ANSWERED] ?: 0) +
            (paletteCounts[PaletteStatus.ANSWERED_AND_MARKED] ?: 0)
        val marked = (paletteCounts[PaletteStatus.MARKED_FOR_REVIEW] ?: 0) +
            (paletteCounts[PaletteStatus.ANSWERED_AND_MARKED] ?: 0)
        val unanswered = items.size - answered

        AlertDialog(
            onDismissRequest = { showSubmitDialog = false },
            title = { Text(stringResource(R.string.submit_confirm_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.submit_confirm_body), style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    SummaryCountRow(stringResource(R.string.palette_answered), answered, semantic.correct)
                    SummaryCountRow(stringResource(R.string.palette_not_answered), unanswered, semantic.incorrect)
                    SummaryCountRow(stringResource(R.string.palette_marked), marked, semantic.review)
                }
            },
            confirmButton = {
                Button(
                    onClick = { submitNow() },
                    colors = ButtonDefaults.buttonColors(containerColor = semantic.correct)
                ) {
                    Text(stringResource(R.string.confirm_submit))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text(stringResource(R.string.exit_test_title)) },
            text = { Text(stringResource(R.string.exit_test_body)) },
            confirmButton = {
                Button(onClick = {
                    showExitDialog = false
                    flushTimeAndExit()
                }) {
                    Text(stringResource(R.string.exit_test))
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text(stringResource(R.string.stay_in_test))
                }
            }
        )
    }

    if (showTimeUpDialog) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.time_up_title)) },
            text = { Text(stringResource(R.string.time_up_body)) },
            confirmButton = {
                Button(onClick = {
                    showTimeUpDialog = false
                    onSubmitted(attemptId)
                }) {
                    Text(stringResource(R.string.result_title))
                }
            }
        )
    }
}

@Composable
private fun SummaryCountRow(label: String, count: Int, color: Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(count.toString(), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = color)
    }
}

@Composable
private fun PaletteLegendRow(counts: Map<PaletteStatus, Int>) {
    val semantic = MpscTheme.semantic
    val items = listOf(
        Triple(stringResource(R.string.palette_answered), counts[PaletteStatus.ANSWERED] ?: 0, semantic.correct),
        Triple(stringResource(R.string.palette_not_answered), counts[PaletteStatus.NOT_ANSWERED] ?: 0, semantic.incorrect),
        Triple(stringResource(R.string.palette_marked), counts[PaletteStatus.MARKED_FOR_REVIEW] ?: 0, semantic.review),
        Triple(stringResource(R.string.palette_answered_marked), counts[PaletteStatus.ANSWERED_AND_MARKED] ?: 0, semantic.answeredMarked),
        Triple(stringResource(R.string.palette_not_visited), counts[PaletteStatus.NOT_VISITED] ?: 0, semantic.textTertiary)
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items.chunked(2).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { (label, count, color) ->
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Text(
                            text = "$label ($count)",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PaletteCell(
    number: Int,
    status: PaletteStatus,
    isCurrent: Boolean,
    onClick: () -> Unit
) {
    val semantic = MpscTheme.semantic
    val (bg, fg) = when (status) {
        PaletteStatus.ANSWERED -> semantic.correct to Color.White
        PaletteStatus.NOT_ANSWERED -> semantic.incorrectBg to semantic.incorrect
        PaletteStatus.MARKED_FOR_REVIEW -> semantic.reviewBg to semantic.review
        PaletteStatus.ANSWERED_AND_MARKED -> semantic.answeredMarked to Color.White
        PaletteStatus.NOT_VISITED -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = Modifier
            .height(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(
                width = if (isCurrent) 2.5.dp else 1.dp,
                color = if (isCurrent) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = number.toString(),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = fg
        )
    }
}
