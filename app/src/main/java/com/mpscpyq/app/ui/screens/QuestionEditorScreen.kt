package com.mpscpyq.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mpscpyq.app.R
import com.mpscpyq.app.data.local.QuestionEntity
import com.mpscpyq.app.data.model.VerificationStatus
import com.mpscpyq.app.data.repository.QuestionBankRepository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestionEditorScreen(
    questionId: String,
    questionBankRepository: QuestionBankRepository,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var original by remember(questionId) { mutableStateOf<QuestionEntity?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(questionId) {
        original = questionBankRepository.getQuestionById(questionId)
    }

    val entity = original
    if (entity == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    var questionText by remember(entity.id) { mutableStateOf(entity.questionText) }
    var optionA by remember(entity.id) { mutableStateOf(entity.optionA) }
    var optionB by remember(entity.id) { mutableStateOf(entity.optionB) }
    var optionC by remember(entity.id) { mutableStateOf(entity.optionC) }
    var optionD by remember(entity.id) { mutableStateOf(entity.optionD) }
    var correctOption by remember(entity.id) { mutableStateOf(entity.correctOption) }
    var explanation by remember(entity.id) { mutableStateOf(entity.explanation) }
    var subject by remember(entity.id) { mutableStateOf(entity.subject) }
    var status by remember(entity.id) { mutableStateOf(entity.verificationStatus) }
    var isPublished by remember(entity.id) { mutableStateOf(entity.isPublished) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.edit_question)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "${entity.paperName} (${entity.year}) • Q${entity.questionNumber}" +
                    (entity.sourcePdfPage?.let { " • PDF Page $it" } ?: ""),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = subject,
                onValueChange = { subject = it },
                label = { Text("Subject") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = questionText,
                onValueChange = { questionText = it },
                label = { Text("Question Text") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
            OutlinedTextField(value = optionA, onValueChange = { optionA = it }, label = { Text("Option A") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = optionB, onValueChange = { optionB = it }, label = { Text("Option B") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = optionC, onValueChange = { optionC = it }, label = { Text("Option C") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = optionD, onValueChange = { optionD = it }, label = { Text("Option D") }, modifier = Modifier.fillMaxWidth())

            Text("Correct Answer Key", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("A", "B", "C", "D", null).forEach { opt ->
                    FilterChip(
                        selected = correctOption == opt,
                        onClick = {
                            correctOption = opt
                            if (opt == null) status = VerificationStatus.MISSING_KEY.code
                        },
                        label = { Text(opt ?: "Unverified") }
                    )
                }
            }

            Text("Verification Status", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    VerificationStatus.VERIFIED to "Verified",
                    VerificationStatus.NEEDS_VERIFICATION to "Needs Review",
                    VerificationStatus.MISSING_KEY to "No Key"
                ).forEach { (vs, label) ->
                    FilterChip(
                        selected = status == vs.code,
                        onClick = { status = vs.code },
                        label = { Text(label) }
                    )
                }
            }

            OutlinedTextField(
                value = explanation,
                onValueChange = { explanation = it },
                label = { Text(stringResource(R.string.explanation)) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Published in Mock Tests & Practice", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = isPublished, onCheckedChange = { isPublished = it })
            }

            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = {
                    scope.launch {
                        questionBankRepository.updateQuestion(
                            entity.copy(
                                subject = subject.trim().ifBlank { "General" },
                                questionText = questionText.trim(),
                                optionA = optionA.trim(),
                                optionB = optionB.trim(),
                                optionC = optionC.trim(),
                                optionD = optionD.trim(),
                                correctOption = correctOption,
                                explanation = explanation.trim(),
                                verificationStatus = if (correctOption == null) VerificationStatus.MISSING_KEY.code else status,
                                isPublished = isPublished
                            )
                        )
                        onBack()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(stringResource(R.string.save_changes))
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Question?") },
            text = { Text("This removes the question permanently from your local database.") },
            confirmButton = {
                Button(onClick = {
                    showDeleteConfirm = false
                    scope.launch {
                        questionBankRepository.deleteQuestion(entity.id)
                        onBack()
                    }
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}
