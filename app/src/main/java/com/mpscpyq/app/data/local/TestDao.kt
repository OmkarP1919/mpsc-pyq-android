package com.mpscpyq.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TestDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttempt(attempt: TestAttemptEntity): Long

    @Update
    suspend fun updateAttempt(attempt: TestAttemptEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResponses(responses: List<AttemptResponseEntity>)

    @Update
    suspend fun updateResponse(response: AttemptResponseEntity)

    @Query("SELECT * FROM test_attempts WHERE id = :attemptId LIMIT 1")
    suspend fun getAttemptById(attemptId: Long): TestAttemptEntity?

    @Query("SELECT * FROM test_attempts WHERE id = :attemptId LIMIT 1")
    fun observeAttemptById(attemptId: Long): Flow<TestAttemptEntity?>

    @Query("SELECT * FROM test_attempts WHERE status = 'IN_PROGRESS' ORDER BY startedAtEpochMs DESC LIMIT 1")
    fun observeLastInProgressAttempt(): Flow<TestAttemptEntity?>

    @Query("SELECT * FROM test_attempts WHERE status = 'IN_PROGRESS' AND paperId = :paperId ORDER BY startedAtEpochMs DESC LIMIT 1")
    suspend fun getInProgressAttemptForPaper(paperId: String): TestAttemptEntity?

    @Query("SELECT * FROM test_attempts WHERE status = 'IN_PROGRESS'")
    suspend fun getAllInProgressAttempts(): List<TestAttemptEntity>

    @Query("SELECT * FROM test_attempts WHERE status = 'SUBMITTED' ORDER BY submittedAtEpochMs DESC")
    fun observeSubmittedAttempts(): Flow<List<TestAttemptEntity>>

    @Query("SELECT * FROM test_attempts WHERE status = 'SUBMITTED' ORDER BY submittedAtEpochMs ASC")
    suspend fun getAllSubmittedAttemptsAsc(): List<TestAttemptEntity>

    @Query("SELECT * FROM test_attempts WHERE status = 'SUBMITTED' ORDER BY submittedAtEpochMs DESC LIMIT :limit")
    fun observeRecentSubmittedAttempts(limit: Int): Flow<List<TestAttemptEntity>>

    @Query("SELECT * FROM attempt_responses WHERE attemptId = :attemptId ORDER BY orderIndex ASC")
    suspend fun getResponsesForAttempt(attemptId: Long): List<AttemptResponseEntity>

    @Query("""
        SELECT ar.*,
            q.id AS q_id, q.paperId AS q_paperId, q.questionNumber AS q_questionNumber,
            q.groupType AS q_groupType, q.year AS q_year, q.paperName AS q_paperName,
            q.subject AS q_subject, q.topic AS q_topic, q.questionText AS q_questionText,
            q.optionA AS q_optionA, q.optionB AS q_optionB, q.optionC AS q_optionC, q.optionD AS q_optionD,
            q.correctOption AS q_correctOption, q.explanation AS q_explanation,
            q.sourcePdfPage AS q_sourcePdfPage, q.language AS q_language,
            q.verificationStatus AS q_verificationStatus, q.duplicateOfId AS q_duplicateOfId,
            q.difficulty AS q_difficulty, q.isPublished AS q_isPublished,
            q.contentHash AS q_contentHash, q.updatedAtEpochMs AS q_updatedAtEpochMs,
            us.isBookmarked, us.personalNote
        FROM attempt_responses ar
        INNER JOIN questions q ON q.id = ar.questionId
        LEFT JOIN question_user_state us ON us.questionId = ar.questionId
        WHERE ar.attemptId = :attemptId
        ORDER BY ar.orderIndex ASC
    """)
    fun observeResponsesWithQuestions(attemptId: Long): Flow<List<ResponseWithQuestionAndState>>

    @Transaction
    @Query("SELECT * FROM attempt_responses WHERE attemptId = :attemptId ORDER BY orderIndex ASC")
    suspend fun getResponsesWithQuestionsOnce(attemptId: Long): List<ResponseWithQuestion>

    @Query("""
        SELECT ar.attemptId, ar.questionId, ar.orderIndex, ar.selectedOption, ar.isMarkedForReview,
            ar.isVisited, ar.timeSpentSeconds, ar.answeredAtEpochMs, ar.isCorrect,
            q.subject AS subject
        FROM attempt_responses ar
        INNER JOIN test_attempts ta ON ta.id = ar.attemptId
        INNER JOIN questions q ON q.id = ar.questionId
        WHERE ta.status = 'SUBMITTED'
    """)
    suspend fun getAllSubmittedResponsesWithSubject(): List<SubmittedResponseSubjectTuple>

    @Query("UPDATE test_attempts SET currentQuestionIndex = :index WHERE id = :attemptId")
    suspend fun updateCurrentQuestionIndex(attemptId: Long, index: Int)

    @Query("DELETE FROM test_attempts")
    suspend fun deleteAllAttempts()

    @Query("DELETE FROM test_attempts WHERE id = :attemptId")
    suspend fun deleteAttemptById(attemptId: Long)
}

data class SubmittedResponseSubjectTuple(
    val attemptId: Long,
    val questionId: String,
    val orderIndex: Int,
    val selectedOption: String?,
    val isMarkedForReview: Boolean,
    val isVisited: Boolean,
    val timeSpentSeconds: Long,
    val answeredAtEpochMs: Long?,
    val isCorrect: Boolean?,
    val subject: String
)
