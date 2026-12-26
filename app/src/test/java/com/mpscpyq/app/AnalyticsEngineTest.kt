package com.mpscpyq.app

import com.mpscpyq.app.data.local.SubmittedResponseSubjectTuple
import com.mpscpyq.app.data.local.TestAttemptEntity
import com.mpscpyq.app.data.model.InsightType
import com.mpscpyq.app.domain.AnalyticsEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyticsEngineTest {

    @Test
    fun returnsEmptyAnalyticsWhenNoAttempts() {
        val summary = AnalyticsEngine.compute(emptyList(), emptyList())
        assertEquals(0, summary.totalAttempts)
        assertTrue(summary.scoreProgression.isEmpty())
        assertTrue(summary.insights.isEmpty())
    }

    @Test
    fun detectsUpwardTrendAndWeakSubject() {
        val a1 = TestAttemptEntity(
            id = 1, paperId = "p1", mode = "MOCK", title = "Test 1",
            totalQuestions = 10, maxMarks = 10.0, positiveMarks = 1.0, negativeMarks = 0.25,
            durationSeconds = 600, startedAtEpochMs = 1000L, deadlineEpochMs = 601000L,
            submittedAtEpochMs = 200000L, elapsedSeconds = 200, status = "SUBMITTED",
            score = 4.0, correctCount = 5, incorrectCount = 4, unattemptedCount = 1,
            accuracyPercent = 55.56, attemptPercent = 90.0, avgTimePerQuestionSec = 20.0
        )
        val a2 = a1.copy(
            id = 2, title = "Test 2", submittedAtEpochMs = 500000L,
            score = 7.5, correctCount = 8, incorrectCount = 2, unattemptedCount = 0,
            accuracyPercent = 80.0, attemptPercent = 100.0
        )
        val responses = listOf(
            SubmittedResponseSubjectTuple(1, "q1", 0, "A", false, true, 15, 1, true, "History"),
            SubmittedResponseSubjectTuple(1, "q2", 1, "B", false, true, 15, 1, true, "History"),
            SubmittedResponseSubjectTuple(1, "q3", 2, "C", false, true, 15, 1, true, "History"),
            SubmittedResponseSubjectTuple(1, "q4", 3, "A", false, true, 70, 1, false, "Geography"),
            SubmittedResponseSubjectTuple(1, "q5", 4, "B", false, true, 70, 1, false, "Geography"),
            SubmittedResponseSubjectTuple(1, "q6", 5, "C", false, true, 70, 1, false, "Geography")
        )

        val summary = AnalyticsEngine.compute(listOf(a1, a2), responses)
        assertEquals(2, summary.totalAttempts)
        assertEquals("History", summary.strongestSubjects.first().subject)
        assertEquals("Geography", summary.weakestSubjects.first().subject)
        assertTrue(summary.insights.any { it.type == InsightType.POSITIVE })
        assertTrue(summary.insights.any { it.type == InsightType.WARNING })
    }
}
