package com.mpscpyq.app.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.mpscpyq.app.data.local.ExamPaperEntity
import com.mpscpyq.app.data.local.ImportBatchEntity
import com.mpscpyq.app.data.local.MpscDatabase
import com.mpscpyq.app.data.local.PaperWithAttemptSummary
import com.mpscpyq.app.data.local.QuestionEntity
import com.mpscpyq.app.data.local.QuestionUserStateEntity
import com.mpscpyq.app.data.local.QuestionWithState
import com.mpscpyq.app.data.local.SubjectCountTuple
import com.mpscpyq.app.data.model.ExamPaperDto
import com.mpscpyq.app.data.model.ImportResult
import com.mpscpyq.app.data.model.QuestionBankDto
import com.mpscpyq.app.data.model.QuestionDto
import com.mpscpyq.app.data.model.VerificationStatus
import com.mpscpyq.app.data.prefs.UserPreferencesRepository
import com.mpscpyq.app.domain.ContentHasher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class QuestionBankRepository(
    private val context: Context,
    private val database: MpscDatabase,
    private val prefs: UserPreferencesRepository
) {
    private val questionDao = database.questionDao()

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        prettyPrint = true
        encodeDefaults = true
    }

    /**
     * Checks whether a real extracted `assets/question_bank.json` exists and has a newer
     * bankVersion than previously imported. Does nothing when absent or empty — zero dummy data.
     */
    suspend fun ensureBundledQuestionBankLoaded(): ImportResult? = withContext(Dispatchers.IO) {
        val raw = runCatching {
            context.assets.open("question_bank.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrNull() ?: return@withContext null

        val dto = runCatching { json.decodeFromString<QuestionBankDto>(raw) }.getOrNull()
            ?: return@withContext null

        if (dto.papers.isEmpty() && dto.questions.isEmpty()) return@withContext null

        val currentVersion = prefs.getBundledBankVersion()
        if (dto.bankVersion <= currentVersion) return@withContext null

        val result = importQuestionBankDto(dto, dto.sourceName.ifBlank { "Bundled Question Bank" })
        if (result.success) {
            prefs.setBundledBankVersion(dto.bankVersion)
        }
        result
    }

    suspend fun importFromJsonString(rawJson: String, sourceName: String): ImportResult =
        withContext(Dispatchers.IO) {
            try {
                val dto = json.decodeFromString<QuestionBankDto>(rawJson)
                if (dto.papers.isEmpty() || dto.questions.isEmpty()) {
                    return@withContext ImportResult(
                        success = false,
                        errorMessage = "JSON file must contain at least one paper and one question."
                    )
                }
                importQuestionBankDto(dto, sourceName.ifBlank { dto.sourceName })
            } catch (e: Exception) {
                ImportResult(
                    success = false,
                    errorMessage = e.message ?: "Failed to parse question bank JSON."
                )
            }
        }

    suspend fun importQuestionBankDto(dto: QuestionBankDto, sourceName: String): ImportResult =
        withContext(Dispatchers.IO) {
            try {
                val now = System.currentTimeMillis()
                val existingHashes = questionDao.getAllContentHashes().toMutableSet()
                val seenInBatch = mutableSetOf<String>()

                val paperEntities = dto.papers.map { p -> p.toEntity(now) }
                val questionEntities = mutableListOf<QuestionEntity>()
                var duplicatesSkipped = 0
                var needsVerificationCount = 0

                for (q in dto.questions) {
                    val hash = ContentHasher.computeQuestionHash(
                        q.questionText, q.optionA, q.optionB, q.optionC, q.optionD
                    )
                    if (hash in existingHashes || hash in seenInBatch) {
                        duplicatesSkipped++
                        continue
                    }
                    seenInBatch.add(hash)
                    existingHashes.add(hash)

                    val normalizedCorrect = q.correctOption
                        ?.trim()
                        ?.uppercase()
                        ?.takeIf { it in setOf("A", "B", "C", "D") }

                    val resolvedStatus = when {
                        normalizedCorrect == null -> VerificationStatus.MISSING_KEY.code
                        q.verificationStatus.isNotBlank() -> VerificationStatus.fromCode(q.verificationStatus).code
                        else -> VerificationStatus.NEEDS_VERIFICATION.code
                    }
                    if (resolvedStatus != VerificationStatus.VERIFIED.code) {
                        needsVerificationCount++
                    }

                    questionEntities.add(
                        q.toEntity(
                            correctOption = normalizedCorrect,
                            verificationStatus = resolvedStatus,
                            contentHash = hash,
                            now = now
                        )
                    )
                }

                database.withTransaction {
                    questionDao.upsertPapers(paperEntities)
                    if (questionEntities.isNotEmpty()) {
                        questionDao.upsertQuestions(questionEntities)
                    }
                    questionDao.insertImportBatch(
                        ImportBatchEntity(
                            sourceName = sourceName,
                            importedAtEpochMs = now,
                            papersCount = paperEntities.size,
                            questionsCount = questionEntities.size,
                            duplicatesSkipped = duplicatesSkipped,
                            needsVerificationCount = needsVerificationCount,
                            status = "COMPLETED"
                        )
                    )
                }

                ImportResult(
                    success = true,
                    papersImported = paperEntities.size,
                    questionsImported = questionEntities.size,
                    duplicatesSkipped = duplicatesSkipped,
                    needsVerificationCount = needsVerificationCount
                )
            } catch (e: Exception) {
                ImportResult(
                    success = false,
                    errorMessage = e.message ?: "Database import failed."
                )
            }
        }

    suspend fun exportQuestionBankJson(): String = withContext(Dispatchers.IO) {
        val papers = questionDao.getAllPapers().map { p ->
            ExamPaperDto(
                id = p.id,
                groupType = p.groupType,
                year = p.year,
                paperCode = p.paperCode,
                titleEn = p.titleEn,
                titleMr = p.titleMr,
                examDate = p.examDate,
                totalQuestions = p.totalQuestions,
                maxMarks = p.maxMarks,
                positiveMarks = p.positiveMarks,
                negativeMarks = p.negativeMarks,
                durationMinutes = p.durationMinutes,
                language = p.language,
                sourcePdfName = p.sourcePdfName,
                isPublished = p.isPublished,
                description = p.description
            )
        }
        val questions = questionDao.getAllQuestions().map { q ->
            QuestionDto(
                id = q.id,
                paperId = q.paperId,
                questionNumber = q.questionNumber,
                groupType = q.groupType,
                year = q.year,
                paperName = q.paperName,
                subject = q.subject,
                topic = q.topic,
                questionText = q.questionText,
                optionA = q.optionA,
                optionB = q.optionB,
                optionC = q.optionC,
                optionD = q.optionD,
                correctOption = q.correctOption,
                explanation = q.explanation,
                sourcePdfPage = q.sourcePdfPage,
                language = q.language,
                verificationStatus = q.verificationStatus,
                difficulty = q.difficulty,
                isPublished = q.isPublished
            )
        }
        val dto = QuestionBankDto(
            schemaVersion = 1,
            bankVersion = prefs.getBundledBankVersion().coerceAtLeast(1),
            sourceName = "MPSC PYQ Exported Bank",
            generatedAt = java.time.Instant.now().toString(),
            papers = papers,
            questions = questions
        )
        json.encodeToString(dto)
    }

    fun observePapersWithStats(groupType: String?, year: Int?): Flow<List<PaperWithAttemptSummary>> =
        questionDao.observePapersWithStats(groupType, year)

    fun observePublishedPaperCount(): Flow<Int> = questionDao.observePublishedPaperCount()
    fun observeTotalQuestionCount(): Flow<Int> = questionDao.observeTotalQuestionCount()
    fun observeVerifiedQuestionCount(): Flow<Int> = questionDao.observeVerifiedQuestionCount()
    fun observeNeedsVerificationCount(): Flow<Int> = questionDao.observeNeedsVerificationCount()
    fun observeBookmarkCount(): Flow<Int> = questionDao.observeBookmarkCount()
    fun observeIncorrectCount(): Flow<Int> = questionDao.observeIncorrectCount()
    fun observeAvailableYears(): Flow<List<Int>> = questionDao.observeAvailableYears()
    fun observeAvailableSubjects(): Flow<List<String>> = questionDao.observeAvailableSubjects()
    fun observeAvailableDifficulties(): Flow<List<String>> = questionDao.observeAvailableDifficulties()
    fun observeSubjectCounts(): Flow<List<SubjectCountTuple>> = questionDao.observeSubjectCounts()
    fun observeImportBatches(): Flow<List<ImportBatchEntity>> = questionDao.observeImportBatches()

    fun observeFilteredQuestions(
        query: String,
        groupType: String?,
        year: Int?,
        subject: String?,
        verificationStatus: String?,
        onlyBookmarked: Boolean,
        onlyIncorrect: Boolean
    ): Flow<List<QuestionWithState>> = questionDao.observeFilteredQuestions(
        query = query.trim(),
        groupType = groupType,
        year = year,
        subject = subject,
        verificationStatus = verificationStatus,
        onlyBookmarked = onlyBookmarked,
        onlyIncorrect = onlyIncorrect
    )

    suspend fun getQuestionById(questionId: String): QuestionEntity? =
        withContext(Dispatchers.IO) { questionDao.getQuestionById(questionId) }

    suspend fun getPaperById(paperId: String): ExamPaperEntity? =
        withContext(Dispatchers.IO) { questionDao.getPaperById(paperId) }

    suspend fun getPracticeQuestions(
        groupType: String?,
        year: Int?,
        subject: String?,
        subjects: Set<String> = emptySet(),
        difficulty: String?,
        attemptFilter: String
    ): List<QuestionWithState> = withContext(Dispatchers.IO) {
        val base = questionDao.getPracticeQuestions(
            groupType = groupType,
            year = year,
            subject = if (subjects.isEmpty()) subject else null,
            difficulty = difficulty,
            attemptFilter = attemptFilter
        )
        if (subjects.isNotEmpty()) {
            base.filter { it.question.subject in subjects }
        } else base
    }

    suspend fun toggleBookmark(questionId: String) = withContext(Dispatchers.IO) {
        val current = questionDao.getUserState(questionId)
            ?: QuestionUserStateEntity(questionId = questionId)
        questionDao.upsertUserState(
            current.copy(
                isBookmarked = !current.isBookmarked,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun savePersonalNote(questionId: String, note: String) = withContext(Dispatchers.IO) {
        val current = questionDao.getUserState(questionId)
            ?: QuestionUserStateEntity(questionId = questionId)
        questionDao.upsertUserState(
            current.copy(
                personalNote = note.trim(),
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun recordPracticeOutcome(questionId: String, isCorrect: Boolean) = withContext(Dispatchers.IO) {
        val current = questionDao.getUserState(questionId)
            ?: QuestionUserStateEntity(questionId = questionId)
        questionDao.upsertUserState(
            current.copy(
                lastAttemptCorrect = isCorrect,
                attemptCount = current.attemptCount + 1,
                correctCount = current.correctCount + if (isCorrect) 1 else 0,
                incorrectCount = current.incorrectCount + if (!isCorrect) 1 else 0,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateExplanation(questionId: String, explanation: String) = withContext(Dispatchers.IO) {
        questionDao.updateExplanation(questionId, explanation.trim(), System.currentTimeMillis())
    }

    suspend fun updateQuestion(question: QuestionEntity) = withContext(Dispatchers.IO) {
        val newHash = ContentHasher.computeQuestionHash(
            question.questionText,
            question.optionA,
            question.optionB,
            question.optionC,
            question.optionD
        )
        questionDao.updateQuestion(
            question.copy(
                contentHash = newHash,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteQuestion(questionId: String) = withContext(Dispatchers.IO) {
        questionDao.deleteQuestion(questionId)
    }

    suspend fun publishAllVerified(): Int = withContext(Dispatchers.IO) {
        questionDao.publishAllVerifiedQuestions()
    }

    private fun normalizeGroupType(raw: String): String = when (raw.uppercase()) {
        "GROUP_C" -> "GROUP_C"
        "BOTH", "GROUP_B_C", "COMBINED" -> "BOTH"
        else -> "GROUP_B"
    }

    private fun ExamPaperDto.toEntity(now: Long) = ExamPaperEntity(
        id = id,
        groupType = normalizeGroupType(groupType),
        year = year,
        paperCode = paperCode,
        titleEn = titleEn,
        titleMr = titleMr,
        examDate = examDate,
        totalQuestions = totalQuestions,
        maxMarks = maxMarks,
        positiveMarks = positiveMarks,
        negativeMarks = negativeMarks,
        durationMinutes = durationMinutes,
        language = language,
        sourcePdfName = sourcePdfName,
        isPublished = isPublished,
        description = description,
        createdAtEpochMs = now
    )

    private fun QuestionDto.toEntity(
        correctOption: String?,
        verificationStatus: String,
        contentHash: String,
        now: Long
    ) = QuestionEntity(
        id = id,
        paperId = paperId,
        questionNumber = questionNumber,
        groupType = normalizeGroupType(groupType),
        year = year,
        paperName = paperName,
        subject = subject.ifBlank { "General" },
        topic = topic,
        questionText = questionText,
        optionA = optionA,
        optionB = optionB,
        optionC = optionC,
        optionD = optionD,
        correctOption = correctOption,
        explanation = explanation,
        sourcePdfPage = sourcePdfPage,
        language = language,
        verificationStatus = verificationStatus,
        difficulty = difficulty,
        isPublished = isPublished,
        contentHash = contentHash,
        updatedAtEpochMs = now
    )
}
