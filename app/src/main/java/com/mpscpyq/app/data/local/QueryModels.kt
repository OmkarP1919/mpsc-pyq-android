package com.mpscpyq.app.data.local

import androidx.room.Embedded
import androidx.room.Relation

data class PaperWithAttemptSummary(
    @Embedded val paper: ExamPaperEntity,
    val questionCountInDb: Int,
    val attemptCount: Int,
    val bestScore: Double?,
    val hasInProgress: Boolean
)

data class QuestionWithState(
    @Embedded val question: QuestionEntity,
    val isBookmarked: Boolean?,
    val personalNote: String?,
    val lastAttemptCorrect: Boolean?,
    val attemptCount: Int?,
    val correctCount: Int?,
    val incorrectCount: Int?
) {
    val bookmarked: Boolean get() = isBookmarked == true
    val note: String get() = personalNote.orEmpty()
    val totalAttempts: Int get() = attemptCount ?: 0
    val totalIncorrect: Int get() = incorrectCount ?: 0
}

data class ResponseWithQuestion(
    @Embedded val response: AttemptResponseEntity,
    @Relation(
        parentColumn = "questionId",
        entityColumn = "id"
    )
    val question: QuestionEntity
)

data class ResponseWithQuestionAndState(
    @Embedded val response: AttemptResponseEntity,
    @Embedded(prefix = "q_") val question: QuestionEntity,
    val isBookmarked: Boolean?,
    val personalNote: String?
)
