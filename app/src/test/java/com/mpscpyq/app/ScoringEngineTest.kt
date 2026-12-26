package com.mpscpyq.app

import com.mpscpyq.app.domain.ScorableItem
import com.mpscpyq.app.domain.ScoringEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScoringEngineTest {

    @Test
    fun calculatesExactScoreWithQuarterNegativeMarking() {
        val items = listOf(
            ScorableItem("q1", "History", "A", "A", 30),
            ScorableItem("q2", "History", "B", "B", 25),
            ScorableItem("q3", "Geography", "C", "A", 40), // wrong
            ScorableItem("q4", "Economics", "D", null, 15) // skipped
        )
        val eval = ScoringEngine.evaluate(
            items = items,
            positiveMarks = 1.0,
            negativeMarks = 0.25,
            totalElapsedSeconds = 110
        )

        assertEquals(4, eval.totalQuestions)
        assertEquals(2, eval.correctCount)
        assertEquals(1, eval.incorrectCount)
        assertEquals(1, eval.unattemptedCount)
        assertEquals(0, eval.unverifiedCount)
        assertEquals(1.75, eval.score, 0.001)
        assertEquals(4.0, eval.maxMarks, 0.001)
        assertEquals(0.25, eval.negativeDeducted, 0.001)
        assertEquals(66.67, eval.accuracyPercent, 0.01)
        assertEquals(75.0, eval.attemptPercent, 0.01)
        assertEquals(true, eval.questionResults["q1"])
        assertEquals(false, eval.questionResults["q3"])
        assertNull(eval.questionResults["q4"])
    }

    @Test
    fun excludesMissingAnswerKeyFromPenaltyAndScoring() {
        val items = listOf(
            ScorableItem("q1", "Polity", "B", "B", 20),
            ScorableItem("q2", "Science", null, "C", 25) // no key in PDF
        )
        val eval = ScoringEngine.evaluate(
            items = items,
            positiveMarks = 2.0,
            negativeMarks = 0.5
        )
        assertEquals(1, eval.evaluableQuestions)
        assertEquals(1, eval.unverifiedCount)
        assertEquals(1, eval.correctCount)
        assertEquals(0, eval.incorrectCount)
        assertEquals(2.0, eval.score, 0.001)
        assertEquals(2.0, eval.maxMarks, 0.001)
        assertEquals(100.0, eval.accuracyPercent, 0.001)
        assertNull(eval.questionResults["q2"])
    }

    @Test
    fun handlesZeroAttemptsCleanly() {
        val eval = ScoringEngine.evaluate(
            items = listOf(ScorableItem("q1", "History", "A", null, 5)),
            positiveMarks = 1.0,
            negativeMarks = 0.25
        )
        assertEquals(0.0, eval.score, 0.001)
        assertEquals(0.0, eval.accuracyPercent, 0.001)
        assertEquals(0.0, eval.attemptPercent, 0.001)
    }

    @Test
    fun computesSubjectBreakdownAccurately() {
        val items = listOf(
            ScorableItem("q1", "History", "A", "A", 30),
            ScorableItem("q2", "History", "B", "C", 30),
            ScorableItem("q3", "Polity", "D", "D", 20)
        )
        val eval = ScoringEngine.evaluate(items, positiveMarks = 1.0, negativeMarks = 0.25)
        val polity = eval.subjectBreakdown.first { it.subject == "Polity" }
        val history = eval.subjectBreakdown.first { it.subject == "History" }
        assertEquals(100.0, polity.accuracyPercent, 0.01)
        assertEquals(50.0, history.accuracyPercent, 0.01)
        assertEquals(60L, history.totalTimeSec)
    }
}
