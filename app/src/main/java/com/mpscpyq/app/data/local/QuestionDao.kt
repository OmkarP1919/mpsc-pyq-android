package com.mpscpyq.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface QuestionDao {

    @Query("""
        SELECT p.*,
            (SELECT COUNT(*) FROM questions q WHERE q.paperId = p.id) AS questionCountInDb,
            (SELECT COUNT(*) FROM test_attempts ta WHERE ta.paperId = p.id AND ta.status = 'SUBMITTED') AS attemptCount,
            (SELECT MAX(ta.score) FROM test_attempts ta WHERE ta.paperId = p.id AND ta.status = 'SUBMITTED') AS bestScore,
            EXISTS(SELECT 1 FROM test_attempts ta WHERE ta.paperId = p.id AND ta.status = 'IN_PROGRESS') AS hasInProgress
        FROM exam_papers p
        WHERE (:groupType IS NULL OR p.groupType = :groupType OR p.groupType = 'BOTH')
          AND (:year IS NULL OR p.year = :year)
          AND p.isPublished = 1
        ORDER BY p.year DESC, p.titleEn ASC
    """)
    fun observePapersWithStats(groupType: String?, year: Int?): Flow<List<PaperWithAttemptSummary>>

    @Query("SELECT * FROM exam_papers WHERE id = :paperId LIMIT 1")
    suspend fun getPaperById(paperId: String): ExamPaperEntity?

    @Query("SELECT * FROM exam_papers ORDER BY year DESC, groupType ASC, titleEn ASC")
    suspend fun getAllPapers(): List<ExamPaperEntity>

    @Query("SELECT COUNT(*) FROM exam_papers WHERE isPublished = 1")
    fun observePublishedPaperCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM questions")
    fun observeTotalQuestionCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM questions WHERE verificationStatus = 'VERIFIED'")
    fun observeVerifiedQuestionCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM questions WHERE verificationStatus != 'VERIFIED'")
    fun observeNeedsVerificationCount(): Flow<Int>

    @Query("SELECT DISTINCT year FROM exam_papers ORDER BY year DESC")
    fun observeAvailableYears(): Flow<List<Int>>

    @Query("SELECT DISTINCT subject FROM questions WHERE subject != '' ORDER BY subject ASC")
    fun observeAvailableSubjects(): Flow<List<String>>

    @Query("SELECT DISTINCT difficulty FROM questions WHERE difficulty IS NOT NULL AND difficulty != '' ORDER BY difficulty ASC")
    fun observeAvailableDifficulties(): Flow<List<String>>

    @Query("SELECT * FROM questions WHERE paperId = :paperId ORDER BY questionNumber ASC")
    suspend fun getQuestionsForPaper(paperId: String): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE id = :questionId LIMIT 1")
    suspend fun getQuestionById(questionId: String): QuestionEntity?

    @Query("SELECT * FROM questions ORDER BY year DESC, paperId ASC, questionNumber ASC")
    suspend fun getAllQuestions(): List<QuestionEntity>

    @Query("SELECT id FROM questions WHERE contentHash = :hash LIMIT 1")
    suspend fun findQuestionIdByHash(hash: String): String?

    @Query("SELECT contentHash FROM questions")
    suspend fun getAllContentHashes(): List<String>

    @Query("""
        SELECT q.*,
            us.isBookmarked, us.personalNote, us.lastAttemptCorrect,
            us.attemptCount, us.correctCount, us.incorrectCount
        FROM questions q
        LEFT JOIN question_user_state us ON us.questionId = q.id
        WHERE (:query = '' OR q.questionText LIKE '%' || :query || '%'
                OR q.optionA LIKE '%' || :query || '%'
                OR q.optionB LIKE '%' || :query || '%'
                OR q.optionC LIKE '%' || :query || '%'
                OR q.optionD LIKE '%' || :query || '%'
                OR q.explanation LIKE '%' || :query || '%'
                OR q.subject LIKE '%' || :query || '%')
          AND (:groupType IS NULL OR q.groupType = :groupType OR q.groupType = 'BOTH')
          AND (:year IS NULL OR q.year = :year)
          AND (:subject IS NULL OR q.subject = :subject)
          AND (:verificationStatus IS NULL OR q.verificationStatus = :verificationStatus)
          AND (:onlyBookmarked = 0 OR us.isBookmarked = 1)
          AND (:onlyIncorrect = 0 OR us.incorrectCount > 0)
        ORDER BY q.year DESC, q.paperId ASC, q.questionNumber ASC
    """)
    fun observeFilteredQuestions(
        query: String,
        groupType: String?,
        year: Int?,
        subject: String?,
        verificationStatus: String?,
        onlyBookmarked: Boolean,
        onlyIncorrect: Boolean
    ): Flow<List<QuestionWithState>>

    @Query("""
        SELECT q.*,
            us.isBookmarked, us.personalNote, us.lastAttemptCorrect,
            us.attemptCount, us.correctCount, us.incorrectCount
        FROM questions q
        LEFT JOIN question_user_state us ON us.questionId = q.id
        WHERE q.isPublished = 1
          AND (:groupType IS NULL OR q.groupType = :groupType OR q.groupType = 'BOTH')
          AND (:year IS NULL OR q.year = :year)
          AND (:subject IS NULL OR q.subject = :subject)
          AND (:difficulty IS NULL OR q.difficulty = :difficulty)
          AND (
                :attemptFilter = 'ALL'
                OR (:attemptFilter = 'UNATTEMPTED' AND (us.attemptCount IS NULL OR us.attemptCount = 0))
                OR (:attemptFilter = 'ATTEMPTED' AND us.attemptCount > 0)
                OR (:attemptFilter = 'BOOKMARKED' AND us.isBookmarked = 1)
                OR (:attemptFilter = 'INCORRECT' AND us.incorrectCount > 0)
              )
        ORDER BY q.year DESC, q.questionNumber ASC
    """)
    suspend fun getPracticeQuestions(
        groupType: String?,
        year: Int?,
        subject: String?,
        difficulty: String?,
        attemptFilter: String
    ): List<QuestionWithState>

    @Query("SELECT COUNT(*) FROM question_user_state WHERE isBookmarked = 1")
    fun observeBookmarkCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM question_user_state WHERE incorrectCount > 0")
    fun observeIncorrectCount(): Flow<Int>

    @Query("SELECT subject, COUNT(*) AS count FROM questions WHERE isPublished = 1 GROUP BY subject ORDER BY count DESC")
    fun observeSubjectCounts(): Flow<List<SubjectCountTuple>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPapers(papers: List<ExamPaperEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuestions(questions: List<QuestionEntity>)

    @Update
    suspend fun updateQuestion(question: QuestionEntity)

    @Query("UPDATE questions SET explanation = :explanation, updatedAtEpochMs = :updatedAt WHERE id = :questionId")
    suspend fun updateExplanation(questionId: String, explanation: String, updatedAt: Long)

    @Query("UPDATE questions SET isPublished = 1 WHERE verificationStatus = 'VERIFIED'")
    suspend fun publishAllVerifiedQuestions(): Int

    @Query("DELETE FROM questions WHERE id = :questionId")
    suspend fun deleteQuestion(questionId: String)

    @Query("SELECT * FROM question_user_state WHERE questionId = :questionId LIMIT 1")
    suspend fun getUserState(questionId: String): QuestionUserStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserState(state: QuestionUserStateEntity)

    @Query("""
        UPDATE question_user_state
        SET lastAttemptCorrect = NULL, attemptCount = 0, correctCount = 0, incorrectCount = 0, updatedAtEpochMs = :now
    """)
    suspend fun resetUserAttemptStats(now: Long)

    @Insert
    suspend fun insertImportBatch(batch: ImportBatchEntity): Long

    @Query("SELECT * FROM import_batches ORDER BY importedAtEpochMs DESC LIMIT 20")
    fun observeImportBatches(): Flow<List<ImportBatchEntity>>
}

data class SubjectCountTuple(
    val subject: String,
    val count: Int
)
