package com.mpscpyq.app.data.repository

import androidx.room.withTransaction
import com.mpscpyq.app.data.local.AttemptResponseEntity
import com.mpscpyq.app.data.local.MpscDatabase
import com.mpscpyq.app.data.local.QuestionUserStateEntity
import com.mpscpyq.app.data.local.ResponseWithQuestionAndState
import com.mpscpyq.app.data.local.TestAttemptEntity
import com.mpscpyq.app.data.model.AnalyticsSummary
import com.mpscpyq.app.data.model.AttemptMode
import com.mpscpyq.app.data.model.PracticeFilterConfig
import com.mpscpyq.app.data.model.ScoreEvaluation
import com.mpscpyq.app.data.model.SubjectPerformance
import com.mpscpyq.app.domain.AnalyticsEngine
import com.mpscpyq.app.domain.ScorableItem
import com.mpscpyq.app.domain.ScoringEngine
import com.mpscpyq.app.domain.TimerUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class TestRepository(
    private val database: MpscDatabase
) {
    private val testDao = database.testDao()
    private val questionDao = database.questionDao()

    fun observeLastInProgressAttempt(): Flow<TestAttemptEntity?> =
        testDao.observeLastInProgressAttempt()

    fun observeSubmittedAttempts(): Flow<List<TestAttemptEntity>> =
        testDao.observeSubmittedAttempts()

    fun observeRecentSubmittedAttempts(limit: Int): Flow<List<TestAttemptEntity>> =
        testDao.observeRecentSubmittedAttempts(limit)

    fun observeAttemptById(attemptId: Long): Flow<TestAttemptEntity?> =
        testDao.observeAttemptById(attemptId)

    fun observeResponsesWithQuestions(attemptId: Long): Flow<List<ResponseWithQuestionAndState>> =
        testDao.observeResponsesWithQuestions(attemptId)

    /**
     * Auto-submits any IN_PROGRESS test whose deadline elapsed while the app was closed/backgrounded.
     */
    suspend fun sweepExpiredAttempts() = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val inProgress = testDao.getAllInProgressAttempts()
        for (attempt in inProgress) {
            if (TimerUtils.isExpired(attempt.deadlineEpochMs, now)) {
                submitAttempt(attempt.id, now)
            }
        }
    }

    suspend fun startOrResumePaperMockTest(paperId: String, forceNew: Boolean = false): Long? =
        withContext(Dispatchers.IO) {
            if (!forceNew) {
                val existing = testDao.getInProgressAttemptForPaper(paperId)
                if (existing != null) {
                    if (!TimerUtils.isExpired(existing.deadlineEpochMs)) {
                        return@withContext existing.id
                    } else {
                        submitAttempt(existing.id)
                    }
                }
            }

            val paper = questionDao.getPaperById(paperId) ?: return@withContext null
            val questions = questionDao.getQuestionsForPaper(paperId)
            if (questions.isEmpty()) return@withContext null

            val now = System.currentTimeMillis()
            val durationSec = paper.durationMinutes.coerceAtLeast(1) * 60L
            val maxMarks = if (paper.maxMarks > 0) paper.maxMarks else questions.size * paper.positiveMarks

            val attempt = TestAttemptEntity(
                paperId = paper.id,
                mode = AttemptMode.MOCK.code,
                title = paper.titleEn,
                totalQuestions = questions.size,
                maxMarks = maxMarks,
                positiveMarks = paper.positiveMarks,
                negativeMarks = paper.negativeMarks,
                durationSeconds = durationSec,
                startedAtEpochMs = now,
                deadlineEpochMs = now + durationSec * 1000L,
                status = "IN_PROGRESS",
                currentQuestionIndex = 0,
                unattemptedCount = questions.size,
                groupFilter = paper.groupType,
                yearFilter = paper.year
            )

            database.withTransaction {
                val attemptId = testDao.insertAttempt(attempt)
                val responses = questions.mapIndexed { index, q ->
                    AttemptResponseEntity(
                        attemptId = attemptId,
                        questionId = q.id,
                        orderIndex = index,
                        isVisited = index == 0
                    )
                }
                testDao.insertResponses(responses)
                attemptId
            }
        }

    suspend fun createCustomOrPracticeExamAttempt(
        config: PracticeFilterConfig,
        questionIds: List<String>
    ): Long? = withContext(Dispatchers.IO) {
        if (questionIds.isEmpty()) return@withContext null
        val now = System.currentTimeMillis()
        val durationSec = config.durationMinutes.coerceAtLeast(1) * 60L
        val maxMarks = questionIds.size * config.positiveMarks

        val attempt = TestAttemptEntity(
            paperId = null,
            mode = if (config.subjects.size > 1) AttemptMode.CUSTOM.code else AttemptMode.EXAM_PRACTICE.code,
            title = config.title,
            totalQuestions = questionIds.size,
            maxMarks = maxMarks,
            positiveMarks = config.positiveMarks,
            negativeMarks = config.negativeMarks,
            durationSeconds = durationSec,
            startedAtEpochMs = now,
            deadlineEpochMs = now + durationSec * 1000L,
            status = "IN_PROGRESS",
            currentQuestionIndex = 0,
            unattemptedCount = questionIds.size,
            subjectFilter = config.subject ?: config.subjects.joinToString(",").ifBlank { null },
            yearFilter = config.year,
            groupFilter = config.groupType
        )

        database.withTransaction {
            val attemptId = testDao.insertAttempt(attempt)
            val responses = questionIds.mapIndexed { index, qId ->
                AttemptResponseEntity(
                    attemptId = attemptId,
                    questionId = qId,
                    orderIndex = index,
                    isVisited = index == 0
                )
            }
            testDao.insertResponses(responses)
            attemptId
        }
    }

    suspend fun getAttemptById(attemptId: Long): TestAttemptEntity? =
        withContext(Dispatchers.IO) { testDao.getAttemptById(attemptId) }

    suspend fun updateResponse(response: AttemptResponseEntity) = withContext(Dispatchers.IO) {
        testDao.updateResponse(response)
    }

    suspend fun updateCurrentQuestionIndex(attemptId: Long, index: Int) = withContext(Dispatchers.IO) {
        testDao.updateCurrentQuestionIndex(attemptId, index)
    }

    suspend fun submitAttempt(
        attemptId: Long,
        submittedAtEpochMs: Long = System.currentTimeMillis()
    ): TestAttemptEntity? = withContext(Dispatchers.IO) {
        val attempt = testDao.getAttemptById(attemptId) ?: return@withContext null
        if (attempt.status == "SUBMITTED") return@withContext attempt

        val rwq = testDao.getResponsesWithQuestionsOnce(attemptId)
        val elapsedSec = TimerUtils.elapsedSeconds(
            startedAtEpochMs = attempt.startedAtEpochMs,
            durationSeconds = attempt.durationSeconds,
            nowEpochMs = submittedAtEpochMs
        )

        val scorable = rwq.map { pair ->
            ScorableItem(
                questionId = pair.question.id,
                subject = pair.question.subject,
                correctOption = pair.question.correctOption,
                selectedOption = pair.response.selectedOption,
                timeSpentSeconds = pair.response.timeSpentSeconds
            )
        }

        val evaluation = ScoringEngine.evaluate(
            items = scorable,
            positiveMarks = attempt.positiveMarks,
            negativeMarks = attempt.negativeMarks,
            maxMarksOverride = attempt.maxMarks.takeIf { it > 0 },
            totalElapsedSeconds = elapsedSec
        )

        val updatedAttempt = attempt.copy(
            status = "SUBMITTED",
            submittedAtEpochMs = submittedAtEpochMs,
            elapsedSeconds = elapsedSec,
            score = evaluation.score,
            negativeDeducted = evaluation.negativeDeducted,
            correctCount = evaluation.correctCount,
            incorrectCount = evaluation.incorrectCount,
            unattemptedCount = evaluation.unattemptedCount,
            unverifiedCount = evaluation.unverifiedCount,
            accuracyPercent = evaluation.accuracyPercent,
            attemptPercent = evaluation.attemptPercent,
            avgTimePerQuestionSec = evaluation.avgTimePerQuestionSec
        )

        database.withTransaction {
            testDao.updateAttempt(updatedAttempt)
            for (pair in rwq) {
                val res = evaluation.questionResults[pair.question.id]
                testDao.updateResponse(pair.response.copy(isCorrect = res))

                if (res != null) {
                    val existingState = questionDao.getUserState(pair.question.id)
                        ?: QuestionUserStateEntity(questionId = pair.question.id)
                    questionDao.upsertUserState(
                        existingState.copy(
                            lastAttemptCorrect = res,
                            attemptCount = existingState.attemptCount + 1,
                            correctCount = existingState.correctCount + if (res) 1 else 0,
                            incorrectCount = existingState.incorrectCount + if (!res) 1 else 0,
                            updatedAtEpochMs = submittedAtEpochMs
                        )
                    )
                }
            }
        }

        updatedAttempt
    }

    suspend fun evaluateAttemptDetails(attemptId: Long): Pair<TestAttemptEntity, ScoreEvaluation>? =
        withContext(Dispatchers.IO) {
            val attempt = testDao.getAttemptById(attemptId) ?: return@withContext null
            val rwq = testDao.getResponsesWithQuestionsOnce(attemptId)
            val evaluation = ScoringEngine.evaluate(
                items = rwq.map {
                    ScorableItem(
                        questionId = it.question.id,
                        subject = it.question.subject,
                        correctOption = it.question.correctOption,
                        selectedOption = it.response.selectedOption,
                        timeSpentSeconds = it.response.timeSpentSeconds
                    )
                },
                positiveMarks = attempt.positiveMarks,
                negativeMarks = attempt.negativeMarks,
                maxMarksOverride = attempt.maxMarks.takeIf { it > 0 },
                totalElapsedSeconds = attempt.elapsedSeconds
            )
            attempt to evaluation
        }

    suspend fun computeAnalytics(): AnalyticsSummary = withContext(Dispatchers.IO) {
        val attemptsAsc = testDao.getAllSubmittedAttemptsAsc()
        val responses = testDao.getAllSubmittedResponsesWithSubject()
        AnalyticsEngine.compute(attemptsAsc, responses)
    }

    suspend fun getSubjectBreakdownForAttempt(attemptId: Long): List<SubjectPerformance> =
        evaluateAttemptDetails(attemptId)?.second?.subjectBreakdown.orEmpty()

    suspend fun resetStatistics() = withContext(Dispatchers.IO) {
        database.withTransaction {
            testDao.deleteAllAttempts()
            questionDao.resetUserAttemptStats(System.currentTimeMillis())
        }
    }
}
