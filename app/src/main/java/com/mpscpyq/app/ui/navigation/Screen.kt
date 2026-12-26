package com.mpscpyq.app.ui.navigation

import android.net.Uri

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object MockTests : Screen("mock_tests?group={group}") {
        fun createRoute(group: String? = null): String =
            if (group != null) "mock_tests?group=$group" else "mock_tests"
    }
    data object Practice : Screen("practice")
    data object Analytics : Screen("analytics")
    data object Profile : Screen("profile")
    data object ResultsHistory : Screen("results_history")
    data object QuestionBank : Screen("question_bank?filter={filter}") {
        fun createRoute(filter: String = "ALL"): String = "question_bank?filter=$filter"
    }
    data object QuestionEditor : Screen("question_editor/{questionId}") {
        fun createRoute(questionId: String): String =
            "question_editor/${Uri.encode(questionId)}"
    }
    data object MockExam : Screen("mock_exam/{attemptId}") {
        fun createRoute(attemptId: Long): String = "mock_exam/$attemptId"
    }
    data object Result : Screen("result/{attemptId}") {
        fun createRoute(attemptId: Long): String = "result/$attemptId"
    }
    data object Analysis : Screen("analysis/{attemptId}") {
        fun createRoute(attemptId: Long): String = "analysis/$attemptId"
    }
    data object InstantPractice : Screen("instant_practice")
}
