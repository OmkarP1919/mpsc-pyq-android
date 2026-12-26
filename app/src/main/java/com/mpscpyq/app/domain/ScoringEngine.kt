package com.mpscpyq.app.domain

import com.mpscpyq.app.data.model.ScoreEvaluation
import com.mpscpyq.app.data.model.SubjectPerformance
import kotlin.math.roundToInt

data class ScorableItem(
    val questionId: String,
    val subject: String,
    val correctOption: String?, // null if key missing/unverified in PDF
    val selectedOption: String?,
    val timeSpentSeconds: Long
)

object ScoringEngine {

    /**
     * Evaluates a completed attempt using the paper's actual positive and negative marking rules.
     * Questions without a verified answer key (correctOption == null) are marked as null in
     * questionResults and NEVER penalize the student with negative marks or guessed answers.
     */
    fun evaluate(
        items: List<ScorableItem>,
        positiveMarks: Double,
        negativeMarks: Double,
        maxMarksOverride: Double? = null,
        totalElapsedSeconds: Long = items.sumOf { it.timeSpentSeconds }
    ): ScoreEvaluation {
        var correct = 0
        var incorrect = 0
        var unattempted = 0
        var unverified = 0
        val questionResults = mutableMapOf<String, Boolean?>()
        val subjectBuckets = linkedMapOf<String, MutableList<Pair<ScorableItem, Boolean?>>>()

        for (item in items) {
            val normalizedKey = item.correctOption?.trim()?.uppercase()?.takeIf { it in setOf("A", "B", "C", "D") }
            val normalizedSelected = item.selectedOption?.trim()?.uppercase()?.takeIf { it in setOf("A", "B", "C", "D") }

            val result: Boolean? = when {
                normalizedKey == null -> {
                    unverified++
                    null
                }
                normalizedSelected == null -> {
                    unattempted++
                    null
                }
                normalizedSelected == normalizedKey -> {
                    correct++
                    true
                }
                else -> {
                    incorrect++
                    false
                }
            }

            questionResults[item.questionId] = result
            val subj = item.subject.ifBlank { "General" }
            subjectBuckets.getOrPut(subj) { mutableListOf() }.add(item to result)
        }

        val evaluable = items.size - unverified
        val attemptedEvaluable = correct + incorrect
        val grossMarks = correct * positiveMarks
        val negativeDeducted = incorrect * negativeMarks
        val rawScore = grossMarks - negativeDeducted
        val maxMarks = maxMarksOverride ?: (evaluable * positiveMarks)

        val accuracyPercent = if (attemptedEvaluable > 0) {
            (correct.toDouble() / attemptedEvaluable) * 100.0
        } else 0.0

        val attemptPercent = if (evaluable > 0) {
            (attemptedEvaluable.toDouble() / evaluable) * 100.0
        } else 0.0

        val avgTimePerQuestionSec = if (items.isNotEmpty()) {
            totalElapsedSeconds.toDouble() / items.size
        } else 0.0

        val subjectBreakdown = subjectBuckets.map { (subj, entries) ->
            var sCorrect = 0
            var sIncorrect = 0
            var sUnattempted = 0
            var sTime = 0L
            for ((it, res) in entries) {
                sTime += it.timeSpentSeconds
                when (res) {
                    true -> sCorrect++
                    false -> sIncorrect++
                    null -> if (it.correctOption != null) sUnattempted++
                }
            }
            SubjectPerformance(
                subject = subj,
                total = entries.size,
                attempted = sCorrect + sIncorrect,
                correct = sCorrect,
                incorrect = sIncorrect,
                unattempted = sUnattempted,
                totalTimeSec = sTime
            )
        }.sortedByDescending { it.accuracyPercent }

        return ScoreEvaluation(
            totalQuestions = items.size,
            evaluableQuestions = evaluable,
            unverifiedCount = unverified,
            correctCount = correct,
            incorrectCount = incorrect,
            unattemptedCount = unattempted,
            score = round2(rawScore),
            maxMarks = round2(maxMarks),
            negativeDeducted = round2(negativeDeducted),
            accuracyPercent = round2(accuracyPercent),
            attemptPercent = round2(attemptPercent),
            avgTimePerQuestionSec = round2(avgTimePerQuestionSec),
            subjectBreakdown = subjectBreakdown,
            questionResults = questionResults
        )
    }

    fun round2(value: Double): Double = (value * 100.0).roundToInt() / 100.0

    fun formatMarks(value: Double): String {
        return if (value % 1.0 == 0.0) value.toInt().toString()
        else String.format(java.util.Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
    }
}
