package com.mpscpyq.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mpscpyq.app.BuildConfig
import com.mpscpyq.app.R
import com.mpscpyq.app.data.model.LanguagePref
import com.mpscpyq.app.data.model.ThemeMode
import com.mpscpyq.app.data.prefs.UserPreferences
import com.mpscpyq.app.data.prefs.UserPreferencesRepository
import com.mpscpyq.app.data.repository.QuestionBankRepository
import com.mpscpyq.app.data.repository.TestRepository
import com.mpscpyq.app.ui.LocaleHelper
import com.mpscpyq.app.ui.components.SectionCard
import com.mpscpyq.app.ui.components.StatusPill
import com.mpscpyq.app.ui.theme.MpscTheme
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    preferencesRepository: UserPreferencesRepository,
    questionBankRepository: QuestionBankRepository,
    testRepository: TestRepository,
    onTriggerImport: () -> Unit,
    onTriggerExport: () -> Unit,
    onOpenQuestionBank: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs by preferencesRepository.preferencesFlow.collectAsState(initial = UserPreferences())
    val paperCount by questionBankRepository.observePublishedPaperCount().collectAsState(initial = 0)
    val totalQuestions by questionBankRepository.observeTotalQuestionCount().collectAsState(initial = 0)
    val verifiedQuestions by questionBankRepository.observeVerifiedQuestionCount().collectAsState(initial = 0)
    val needsVerification by questionBankRepository.observeNeedsVerificationCount().collectAsState(initial = 0)

    var showEditProfile by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val displayName = prefs.userName.ifBlank { stringResource(R.string.default_aspirant_name) }
    val semantic = MpscTheme.semantic

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(stringResource(R.string.profile_title), style = MaterialTheme.typography.headlineSmall)
        }

        // Profile header
        item {
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = displayName.first().uppercaseChar().toString(),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(displayName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = prefs.targetExam.ifBlank { "MPSC Group B & C" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        StatusPill(
                            text = stringResource(R.string.offline_badge),
                            textColor = semantic.correct,
                            backgroundColor = semantic.correctBg,
                            icon = Icons.Outlined.CloudOff
                        )
                    }
                    IconButton(onClick = { showEditProfile = true }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit Profile")
                    }
                }
            }
        }

        // Appearance (Theme)
        item {
            SectionCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.appearance), style = MaterialTheme.typography.titleSmall)
                    val options = listOf(
                        ThemeMode.SYSTEM to stringResource(R.string.theme_system),
                        ThemeMode.LIGHT to stringResource(R.string.theme_light),
                        ThemeMode.DARK to stringResource(R.string.theme_dark)
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        options.forEachIndexed { idx, (mode, label) ->
                            SegmentedButton(
                                selected = prefs.themeMode == mode,
                                onClick = { scope.launch { preferencesRepository.setThemeMode(mode) } },
                                shape = SegmentedButtonDefaults.itemShape(idx, options.size)
                            ) { Text(label) }
                        }
                    }
                }
            }
        }

        // App Language (English / मराठी)
        item {
            SectionCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.language), style = MaterialTheme.typography.titleSmall)
                    val langs = listOf(
                        LanguagePref.ENGLISH to stringResource(R.string.lang_english),
                        LanguagePref.MARATHI to stringResource(R.string.lang_marathi)
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        langs.forEachIndexed { idx, (lang, label) ->
                            SegmentedButton(
                                selected = prefs.languagePref == lang,
                                onClick = {
                                    scope.launch {
                                        preferencesRepository.setLanguagePref(lang)
                                        LocaleHelper.applyLanguage(lang)
                                    }
                                },
                                shape = SegmentedButtonDefaults.itemShape(idx, langs.size)
                            ) { Text(label) }
                        }
                    }
                }
            }
        }

        // Question Bank & Data
        item {
            SectionCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.data_management), style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "$paperCount papers  •  $totalQuestions questions  •  $verifiedQuestions verified  •  $needsVerification pending",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onTriggerImport,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Import JSON", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onTriggerExport,
                            enabled = totalQuestions > 0,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export JSON", maxLines = 1)
                        }
                    }
                    if (needsVerification > 0) {
                        OutlinedButton(
                            onClick = { onOpenQuestionBank("NEEDS_VERIFICATION") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Review $needsVerification Unverified Question(s)")
                        }
                    }
                }
            }
        }

        // Reset statistics
        item {
            SectionCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Danger Zone", style = MaterialTheme.typography.titleSmall, color = semantic.incorrect)
                    OutlinedButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = semantic.incorrect)
                    ) {
                        Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.reset_statistics))
                    }
                }
            }
        }

        item {
            Text(
                text = "MPSC PYQ v${BuildConfig.VERSION_NAME} • Offline-first Room & Compose",
                style = MaterialTheme.typography.labelSmall,
                color = semantic.textTertiary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }

    if (showEditProfile) {
        var name by remember { mutableStateOf(prefs.userName) }
        var target by remember { mutableStateOf(prefs.targetExam) }
        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Your Name") }, singleLine = true)
                    OutlinedTextField(value = target, onValueChange = { target = it }, label = { Text("Target Exam") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        preferencesRepository.setUserName(name)
                        preferencesRepository.setTargetExam(target)
                        showEditProfile = false
                    }
                }) { Text(stringResource(R.string.save_changes)) }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfile = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(stringResource(R.string.reset_confirm_title)) },
            text = { Text(stringResource(R.string.reset_confirm_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        scope.launch {
                            testRepository.resetStatistics()
                            Toast.makeText(context, "Test statistics reset.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = semantic.incorrect)
                ) { Text(stringResource(R.string.reset)) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}
