package com.mpscpyq.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "exam_papers",
    indices = [
        Index(value = ["groupType", "year"]),
        Index(value = ["isPublished"])
    ]
)
data class ExamPaperEntity(
    @PrimaryKey val id: String,
    val groupType: String,
    val year: Int,
    val paperCode: String = "",
    val titleEn: String,
    val titleMr: String = "",
    val examDate: String = "",
    val totalQuestions: Int,
    val maxMarks: Double,
    val positiveMarks: Double,
    val negativeMarks: Double,
    val durationMinutes: Int,
    val language: String = "bilingual",
    val sourcePdfName: String = "",
    val isPublished: Boolean = true,
    val description: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "questions",
    foreignKeys = [
        ForeignKey(
            entity = ExamPaperEntity::class,
            parentColumns = ["id"],
            childColumns = ["paperId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["paperId", "questionNumber"]),
        Index(value = ["subject"]),
        Index(value = ["year"]),
        Index(value = ["groupType"]),
        Index(value = ["verificationStatus"]),
        Index(value = ["isPublished"]),
        Index(value = ["contentHash"])
    ]
)
data class QuestionEntity(
    @PrimaryKey val id: String,
    val paperId: String,
    val questionNumber: Int,
    val groupType: String,
    val year: Int,
    val paperName: String,
    val subject: String,
    val topic: String = "",
    val questionText: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctOption: String? = null,
    val explanation: String = "",
    val sourcePdfPage: Int? = null,
    val language: String = "mr",
    val verificationStatus: String = "NEEDS_VERIFICATION",
    val duplicateOfId: String? = null,
    val difficulty: String? = null,
    val isPublished: Boolean = true,
    val contentHash: String,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "test_attempts",
    indices = [
        Index(value = ["paperId"]),
        Index(value = ["status"]),
        Index(value = ["submittedAtEpochMs"])
    ]
)
data class TestAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val paperId: String? = null,
    val mode: String, // MOCK, EXAM_PRACTICE, CUSTOM
    val title: String,
    val totalQuestions: Int,
    val maxMarks: Double,
    val positiveMarks: Double,
    val negativeMarks: Double,
    val durationSeconds: Long,
    val startedAtEpochMs: Long,
    val deadlineEpochMs: Long,
    val submittedAtEpochMs: Long? = null,
    val elapsedSeconds: Long = 0,
    val status: String, // IN_PROGRESS, SUBMITTED
    val currentQuestionIndex: Int = 0,
    val score: Double = 0.0,
    val negativeDeducted: Double = 0.0,
    val correctCount: Int = 0,
    val incorrectCount: Int = 0,
    val unattemptedCount: Int = 0,
    val unverifiedCount: Int = 0,
    val accuracyPercent: Double = 0.0,
    val attemptPercent: Double = 0.0,
    val avgTimePerQuestionSec: Double = 0.0,
    val subjectFilter: String? = null,
    val yearFilter: Int? = null,
    val groupFilter: String? = null
)

@Entity(
    tableName = "attempt_responses",
    primaryKeys = ["attemptId", "questionId"],
    foreignKeys = [
        ForeignKey(
            entity = TestAttemptEntity::class,
            parentColumns = ["id"],
            childColumns = ["attemptId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = QuestionEntity::class,
            parentColumns = ["id"],
            childColumns = ["questionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["attemptId", "orderIndex"]),
        Index(value = ["questionId"])
    ]
)
data class AttemptResponseEntity(
    val attemptId: Long,
    val questionId: String,
    val orderIndex: Int,
    val selectedOption: String? = null,
    val isMarkedForReview: Boolean = false,
    val isVisited: Boolean = false,
    val timeSpentSeconds: Long = 0,
    val answeredAtEpochMs: Long? = null,
    val isCorrect: Boolean? = null
)

@Entity(
    tableName = "question_user_state",
    foreignKeys = [
        ForeignKey(
            entity = QuestionEntity::class,
            parentColumns = ["id"],
            childColumns = ["questionId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class QuestionUserStateEntity(
    @PrimaryKey val questionId: String,
    val isBookmarked: Boolean = false,
    val personalNote: String = "",
    val lastAttemptCorrect: Boolean? = null,
    val attemptCount: Int = 0,
    val correctCount: Int = 0,
    val incorrectCount: Int = 0,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "import_batches")
data class ImportBatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceName: String,
    val importedAtEpochMs: Long,
    val papersCount: Int,
    val questionsCount: Int,
    val duplicatesSkipped: Int,
    val needsVerificationCount: Int,
    val status: String
)
