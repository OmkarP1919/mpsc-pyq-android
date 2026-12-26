package com.mpscpyq.app.data.model

enum class ExamGroup(val code: String, val labelEn: String, val labelMr: String) {
    GROUP_B("GROUP_B", "Group B", "गट ब"),
    GROUP_C("GROUP_C", "Group C", "गट क");

    companion object {
        fun fromCode(code: String?): ExamGroup =
            if (code.equals("GROUP_C", ignoreCase = true)) GROUP_C else GROUP_B
    }
}

enum class VerificationStatus(val code: String, val labelEn: String, val labelMr: String) {
    VERIFIED("VERIFIED", "Verified", "प्रमाणित"),
    NEEDS_VERIFICATION("NEEDS_VERIFICATION", "Needs Verification", "पडताळणी आवश्यक"),
    MISSING_KEY("MISSING_KEY", "Missing Key", "उत्तरतालिका नाही"),
    UNCLEAR_OCR("UNCLEAR_OCR", "Unclear OCR", "अस्पष्ट मजकूर"),
    DRAFT("DRAFT", "Draft", "मसुदा");

    companion object {
        fun fromCode(code: String?): VerificationStatus =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: NEEDS_VERIFICATION
    }
}

enum class ThemeMode(val code: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromCode(code: String?): ThemeMode =
            entries.firstOrNull { it.code == code } ?: SYSTEM
    }
}

enum class LanguagePref(val code: String) {
    ENGLISH("en"),
    MARATHI("mr");

    companion object {
        fun fromCode(code: String?): LanguagePref =
            if (code == "mr") MARATHI else ENGLISH
    }
}

enum class AttemptMode(val code: String) {
    MOCK("MOCK"),
    EXAM_PRACTICE("EXAM_PRACTICE"),
    CUSTOM("CUSTOM");

    companion object {
        fun fromCode(code: String?): AttemptMode =
            entries.firstOrNull { it.code == code } ?: MOCK
    }
}

enum class PaletteStatus {
    NOT_VISITED,
    NOT_ANSWERED,
    ANSWERED,
    MARKED_FOR_REVIEW,
    ANSWERED_AND_MARKED
}

enum class AnalysisFilter {
    ALL,
    CORRECT,
    INCORRECT,
    UNATTEMPTED,
    MARKED
}

data class SubjectPerformance(
    val subject: String,
    val total: Int,
    val attempted: Int,
    val correct: Int,
    val incorrect: Int,
    val unattempted: Int,
    val totalTimeSec: Long
) {
    val accuracyPercent: Double
        get() = if (attempted > 0) (correct.toDouble() / attempted) * 100.0 else 0.0

    val avgTimeSec: Double
        get() = if (total > 0) totalTimeSec.toDouble() / total else 0.0
}

data class ScoreEvaluation(
    val totalQuestions: Int,
    val evaluableQuestions: Int,
    val unverifiedCount: Int,
    val correctCount: Int,
    val incorrectCount: Int,
    val unattemptedCount: Int,
    val score: Double,
    val maxMarks: Double,
    val negativeDeducted: Double,
    val accuracyPercent: Double,
    val attemptPercent: Double,
    val avgTimePerQuestionSec: Double,
    val subjectBreakdown: List<SubjectPerformance>,
    val questionResults: Map<String, Boolean?>
)

data class TrendPoint(
    val attemptId: Long,
    val label: String,
    val timestampMs: Long,
    val scorePercent: Double,
    val accuracyPercent: Double,
    val score: Double,
    val maxMarks: Double
)

enum class InsightType {
    POSITIVE,
    WARNING,
    INFO
}

data class ActionableInsight(
    val title: String,
    val detail: String,
    val type: InsightType
)

data class AnalyticsSummary(
    val totalAttempts: Int,
    val totalQuestionsPracticed: Int,
    val totalCorrect: Int,
    val totalIncorrect: Int,
    val totalUnattempted: Int,
    val averageAccuracy: Double,
    val averageScorePercent: Double,
    val averageTimePerQuestionSec: Double,
    val scoreProgression: List<TrendPoint>,
    val subjectPerformances: List<SubjectPerformance>,
    val strongestSubjects: List<SubjectPerformance>,
    val weakestSubjects: List<SubjectPerformance>,
    val frequentlyIncorrectSubjects: List<SubjectPerformance>,
    val insights: List<ActionableInsight>
)

data class ImportResult(
    val success: Boolean,
    val papersImported: Int = 0,
    val questionsImported: Int = 0,
    val duplicatesSkipped: Int = 0,
    val needsVerificationCount: Int = 0,
    val errorMessage: String? = null
)

data class PracticeFilterConfig(
    val subject: String? = null,
    val subjects: Set<String> = emptySet(),
    val year: Int? = null,
    val groupType: String? = null,
    val difficulty: String? = null,
    val attemptFilter: String = "ALL", // ALL, UNATTEMPTED, ATTEMPTED, BOOKMARKED, INCORRECT
    val maxQuestions: Int = 25,
    val durationMinutes: Int = 20,
    val positiveMarks: Double = 1.0,
    val negativeMarks: Double = 0.25,
    val randomize: Boolean = true,
    val title: String = "Practice Session"
)

data class DashboardStats(
    val totalPapers: Int = 0,
    val totalQuestions: Int = 0,
    val verifiedQuestions: Int = 0,
    val needsVerificationCount: Int = 0,
    val totalAttempts: Int = 0,
    val totalQuestionsPracticed: Int = 0,
    val averageAccuracy: Double = 0.0,
    val averageScorePercent: Double = 0.0,
    val bookmarkCount: Int = 0,
    val incorrectCount: Int = 0
)

val STANDARD_MPSC_SUBJECTS = listOf(
    "History",
    "Geography",
    "Indian Polity",
    "Economics",
    "General Science",
    "Mathematics",
    "Reasoning",
    "Current Affairs",
    "Marathi",
    "English"
)
