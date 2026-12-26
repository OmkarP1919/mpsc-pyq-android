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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Publish
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.rounded.Bookmark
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mpscpyq.app.R
import com.mpscpyq.app.data.model.VerificationStatus
import com.mpscpyq.app.data.repository.QuestionBankRepository
import com.mpscpyq.app.ui.components.EmptyQuestionBankCard
import com.mpscpyq.app.ui.components.SectionCard
import com.mpscpyq.app.ui.components.StatusPill
import com.mpscpyq.app.ui.theme.MpscTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestionBankScreen(
    initialFilter: String,
    questionBankRepository: QuestionBankRepository,
    onBack: () -> Unit,
    onEditQuestion: (String) -> Unit,
    onTriggerImport: () -> Unit,
    onTriggerExport: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf<String?>(null) }
    var selectedYear by remember { mutableStateOf<Int?>(null) }
    var selectedSubject by remember { mutableStateOf<String?>(null) }
    var selectedMode by remember(initialFilter) { mutableStateOf(initialFilter) }

    val totalQuestions by questionBankRepository.observeTotalQuestionCount().collectAsState(initial = 0)
    val availableYears by questionBankRepository.observeAvailableYears().collectAsState(initial = emptyList())
    val availableSubjects by questionBankRepository.observeAvailableSubjects().collectAsState(initial = emptyList())

    val verificationParam = when (selectedMode) {
        "NEEDS_VERIFICATION" -> VerificationStatus.NEEDS_VERIFICATION.code
        "MISSING_KEY" -> VerificationStatus.MISSING_KEY.code
        "VERIFIED" -> VerificationStatus.VERIFIED.code
        else -> null
    }

    val questions by questionBankRepository.observeFilteredQuestions(
        query = searchQuery,
        groupType = selectedGroup,
        year = selectedYear,
        subject = selectedSubject,
        verificationStatus = verificationParam,
        onlyBookmarked = selectedMode == "BOOKMARKED",
        onlyIncorrect = selectedMode == "INCORRECT"
    ).collectAsState(initial = emptyList())

    val title = when (selectedMode) {
        "BOOKMARKED" -> stringResource(R.string.card_bookmarks)
        "INCORRECT" -> stringResource(R.string.card_incorrect)
        else -> stringResource(R.string.question_bank_title)
    }

    val semantic = MpscTheme.semantic

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onTriggerImport) {
                        Icon(Icons.Outlined.UploadFile, contentDescription = stringResource(R.string.import_question_bank))
                    }
                    if (totalQuestions > 0) {
                        IconButton(onClick = onTriggerExport) {
                            Icon(Icons.Outlined.Download, contentDescription = stringResource(R.string.export_bank))
                        }
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (totalQuestions == 0) {
                item { EmptyQuestionBankCard(onImportClick = onTriggerImport) }
            } else {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(stringResource(R.string.search_hint)) },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                }

                // Primary mode filter chips
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "ALL" to stringResource(R.string.filter_all),
                            "BOOKMARKED" to stringResource(R.string.card_bookmarks),
                            "INCORRECT" to stringResource(R.string.incorrect),
                            "VERIFIED" to stringResource(R.string.verified),
                            "UNCLEAR_OCR" to "Unclear OCR",
                            "MISSING_KEY" to "Cancelled / No Key",
                            "NEEDS_VERIFICATION" to stringResource(R.string.needs_verification)
                        ).forEach { (code, label) ->
                            FilterChip(
                                selected = selectedMode == code,
                                onClick = { selectedMode = code },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                // Year / group / subject filters
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedGroup == "GROUP_B",
                            onClick = { selectedGroup = if (selectedGroup == "GROUP_B") null else "GROUP_B" },
                            label = { Text(stringResource(R.string.group_b)) }
                        )
                        FilterChip(
                            selected = selectedGroup == "GROUP_C",
                            onClick = { selectedGroup = if (selectedGroup == "GROUP_C") null else "GROUP_C" },
                            label = { Text(stringResource(R.string.group_c)) }
                        )
                        availableYears.forEach { yr ->
                            FilterChip(
                                selected = selectedYear == yr,
                                onClick = { selectedYear = if (selectedYear == yr) null else yr },
                                label = { Text(yr.toString()) }
                            )
                        }
                        availableSubjects.forEach { subj ->
                            FilterChip(
                                selected = selectedSubject == subj,
                                onClick = { selectedSubject = if (selectedSubject == subj) null else subj },
                                label = { Text(subj) }
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${questions.size} question(s)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = { scope.launch { questionBankRepository.publishAllVerified() } }) {
                            Icon(Icons.Outlined.Publish, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.publish_all_verified), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                items(questions, key = { it.question.id }) { item ->
                    val q = item.question
                    val isVerified = q.verificationStatus == VerificationStatus.VERIFIED.code
                    SectionCard(modifier = Modifier.clickable { onEditQuestion(q.id) }) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(
                                        text = "${q.year} • ${when (q.groupType) { "GROUP_C" -> "Grp C"; "BOTH" -> "Grp B&C"; else -> "Grp B" }}",
                                        textColor = MaterialTheme.colorScheme.primary,
                                        backgroundColor = semantic.accentSoft
                                    )
                                    StatusPill(
                                        text = q.subject,
                                        textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        backgroundColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    StatusPill(
                                        text = if (isVerified) "Verified" else q.verificationStatus.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() },
                                        textColor = if (isVerified) semantic.correct else semantic.review,
                                        backgroundColor = if (isVerified) semantic.correctBg else semantic.reviewBg
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = { scope.launch { questionBankRepository.toggleBookmark(q.id) } },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (item.bookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkAdd,
                                            contentDescription = stringResource(R.string.bookmark),
                                            tint = if (item.bookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onEditQuestion(q.id) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = stringResource(R.string.edit_question),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = q.questionText,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "Key: ${q.correctOption ?: "Missing"}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (q.correctOption != null) semantic.correct else semantic.incorrect
                                )
                                if (q.sourcePdfPage != null) {
                                    Text(
                                        text = "PDF p.${q.sourcePdfPage}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = semantic.textTertiary
                                    )
                                }
                                if (item.totalIncorrect > 0) {
                                    Text(
                                        text = "Missed ${item.totalIncorrect}×",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = semantic.incorrect
                                    )
                                }
                            }
                            if (item.note.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Note: ${item.note}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }
}
