package com.mpscpyq.app.domain

import com.mpscpyq.app.data.local.SubmittedResponseSubjectTuple
import com.mpscpyq.app.data.local.TestAttemptEntity
import com.mpscpyq.app.data.model.ActionableInsight
import com.mpscpyq.app.data.model.AnalyticsSummary
import com.mpscpyq.app.data.model.InsightType
import com.mpscpyq.app.data.model.SubjectPerformance
import com.mpscpyq.app.data.model.TrendPoint

object AnalyticsEngine {

    /**
     * Computes analytics and actionable insights strictly from real submitted attempts.
     * Never fabricates placeholder trends or insights when there is insufficient data.
     */
    fun compute(
        attemptsAsc: List<TestAttemptEntity>,
        responses: List<SubmittedResponseSubjectTuple>
    ): AnalyticsSummary {
        if (attemptsAsc.isEmpty()) {
            return AnalyticsSummary(
                totalAttempts = 0,
                totalQuestionsPracticed = 0,
                totalCorrect = 0,
                totalIncorrect = 0,
                totalUnattempted = 0,
                averageAccuracy = 0.0,
                averageScorePercent = 0.0,
                averageTimePerQuestionSec = 0.0,
                scoreProgression = emptyList(),
                subjectPerformances = emptyList(),
                strongestSubjects = emptyList(),
                weakestSubjects = emptyList(),
                frequentlyIncorrectSubjects = emptyList(),
                insights = emptyList()
            )
        }

        val scoreProgression = attemptsAsc.mapIndexed { idx, attempt ->
            val scorePct = if (attempt.maxMarks > 0) (attempt.score / attempt.maxMarks) * 100.0 else 0.0
            TrendPoint(
                attemptId = attempt.id,
                label = "T${idx + 1}",
                timestampMs = attempt.submittedAtEpochMs ?: attempt.startedAtEpochMs,
                scorePercent = ScoringEngine.round2(scorePct.coerceIn(-100.0, 100.0)),
                accuracyPercent = ScoringEngine.round2(attempt.accuracyPercent),
                score = attempt.score,
                maxMarks = attempt.maxMarks
            )
        }

        val totalCorrect = attemptsAsc.sumOf { it.correctCount }
        val totalIncorrect = attemptsAsc.sumOf { it.incorrectCount }
        val totalUnattempted = attemptsAsc.sumOf { it.unattemptedCount }
        val totalPracticed = totalCorrect + totalIncorrect
        val totalElapsed = attemptsAsc.sumOf { it.elapsedSeconds }
        val totalQuestionsAll = attemptsAsc.sumOf { it.totalQuestions }

        val avgAccuracy = if (totalPracticed > 0) (totalCorrect.toDouble() / totalPracticed) * 100.0 else 0.0
        val avgScorePct = scoreProgression.map { it.scorePercent }.average()
        val avgTimePerQ = if (totalQuestionsAll > 0) totalElapsed.toDouble() / totalQuestionsAll else 0.0

        val bySubject = responses.groupBy { it.subject.ifBlank { "General" } }
            .map { (subj, list) ->
                val corr = list.count { it.isCorrect == true }
                val inc = list.count { it.isCorrect == false }
                val unatt = list.count { it.selectedOption.isNullOrBlank() }
                val time = list.sumOf { it.timeSpentSeconds }
                SubjectPerformance(
                    subject = subj,
                    total = list.size,
                    attempted = corr + inc,
                    correct = corr,
                    incorrect = inc,
                    unattempted = unatt,
                    totalTimeSec = time
                )
            }
            .sortedByDescending { it.accuracyPercent }

        val attemptedSubjects = bySubject.filter { it.attempted >= 1 }
        val strongest = attemptedSubjects.filter { it.accuracyPercent >= 65.0 }.take(3)
        val weakest = attemptedSubjects.sortedBy { it.accuracyPercent }.filter { it.accuracyPercent < 60.0 }.take(3)
        val frequentlyIncorrect = bySubject.filter { it.incorrect > 0 }.sortedByDescending { it.incorrect }.take(5)

        val insights = buildInsights(attemptsAsc, scoreProgression, bySubject, avgTimePerQ)

        return AnalyticsSummary(
            totalAttempts = attemptsAsc.size,
            totalQuestionsPracticed = totalPracticed,
            totalCorrect = totalCorrect,
            totalIncorrect = totalIncorrect,
            totalUnattempted = totalUnattempted,
            averageAccuracy = ScoringEngine.round2(avgAccuracy),
            averageScorePercent = ScoringEngine.round2(avgScorePct),
            averageTimePerQuestionSec = ScoringEngine.round2(avgTimePerQ),
            scoreProgression = scoreProgression,
            subjectPerformances = bySubject,
            strongestSubjects = strongest,
            weakestSubjects = weakest,
            frequentlyIncorrectSubjects = frequentlyIncorrect,
            insights = insights
        )
    }

    private fun buildInsights(
        attemptsAsc: List<TestAttemptEntity>,
        trend: List<TrendPoint>,
        subjects: List<SubjectPerformance>,
        avgTimePerQ: Double
    ): List<ActionableInsight> {
        val insights = mutableListOf<ActionableInsight>()

        if (trend.size >= 2) {
            val delta = trend.last().accuracyPercent - trend.first().accuracyPercent
            if (delta >= 5.0) {
                insights.add(
                    ActionableInsight(
                        title = "Accuracy is trending upward",
                        detail = "Your accuracy improved by +${ScoringEngine.formatMarks(delta)}% from your first test (${ScoringEngine.formatMarks(trend.first().accuracyPercent)}%) to your latest (${ScoringEngine.formatMarks(trend.last().accuracyPercent)}%).",
                        type = InsightType.POSITIVE
                    )
                )
            } else if (delta <= -5.0) {
                insights.add(
                    ActionableInsight(
                        title = "Accuracy dipped in recent tests",
                        detail = "Accuracy dropped by ${ScoringEngine.formatMarks(-delta)}% compared to your first attempt. Review your mistake notebook to eliminate repeated errors.",
                        type = InsightType.WARNING
                    )
                )
            }
        }

        subjects.filter { it.attempted >= 3 }
            .maxByOrNull { it.accuracyPercent }
            ?.takeIf { it.accuracyPercent >= 70.0 }
            ?.let { best ->
                insights.add(
                    ActionableInsight(
                        title = "Strong grip on ${best.subject}",
                        detail = "You scored ${ScoringEngine.formatMarks(best.accuracyPercent)}% accuracy across ${best.attempted} attempted questions in ${best.subject}.",
                        type = InsightType.POSITIVE
                    )
                )
            }

        subjects.filter { it.attempted >= 3 }
            .minByOrNull { it.accuracyPercent }
            ?.takeIf { it.accuracyPercent < 55.0 }
            ?.let { weak ->
                insights.add(
                    ActionableInsight(
                        title = "${weak.subject} needs focused practice",
                        detail = "Accuracy is ${ScoringEngine.formatMarks(weak.accuracyPercent)}% (${weak.incorrect} incorrect of ${weak.attempted} attempted). Try a dedicated subject-wise drill.",
                        type = InsightType.WARNING
                    )
                )
            }

        subjects.filter { it.total >= 3 && it.avgTimeSec > 60.0 }
            .maxByOrNull { it.avgTimeSec }
            ?.let { slow ->
                insights.add(
                    ActionableInsight(
                        title = "High time spent on ${slow.subject}",
                        detail = "You average ${ScoringEngine.formatMarks(slow.avgTimeSec)}s per question in ${slow.subject}. Aim closer to 36s for a 100-question, 60-minute MPSC paper.",
                        type = InsightType.INFO
                    )
                )
            }

        if (avgTimePerQ > 48.0 && attemptsAsc.isNotEmpty()) {
            insights.add(
                ActionableInsight(
                    title = "Watch overall pacing",
                    detail = "Overall average is ${ScoringEngine.formatMarks(avgTimePerQ)}s per question. Skipping tough items for review helps complete more high-confidence questions.",
                    type = InsightType.INFO
                )
            )
        }

        return insights
    }
}
