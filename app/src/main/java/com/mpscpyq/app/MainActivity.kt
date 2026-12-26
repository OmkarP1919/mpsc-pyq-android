package com.mpscpyq.app

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mpscpyq.app.data.model.PracticeFilterConfig
import com.mpscpyq.app.data.prefs.UserPreferences
import com.mpscpyq.app.ui.navigation.Screen
import com.mpscpyq.app.ui.screens.AnalysisScreen
import com.mpscpyq.app.ui.screens.AnalyticsScreen
import com.mpscpyq.app.ui.screens.HomeScreen
import com.mpscpyq.app.ui.screens.InstantPracticeScreen
import com.mpscpyq.app.ui.screens.MockTestExamScreen
import com.mpscpyq.app.ui.screens.MockTestsScreen
import com.mpscpyq.app.ui.screens.PracticeScreen
import com.mpscpyq.app.ui.screens.ProfileScreen
import com.mpscpyq.app.ui.screens.QuestionBankScreen
import com.mpscpyq.app.ui.screens.QuestionEditorScreen
import com.mpscpyq.app.ui.screens.ResultScreen
import com.mpscpyq.app.ui.screens.ResultsHistoryScreen
import com.mpscpyq.app.ui.theme.MpscPyqTheme
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private val app by lazy { application as MpscPyqApp }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val container = app.container
            val prefs by container.preferences.preferencesFlow.collectAsState(initial = UserPreferences())
            MpscPyqTheme(themeMode = prefs.themeMode) {
                MpscMainApp(container = container)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            app.container.testRepository.sweepExpiredAttempts()
        }
    }
}

private data class BottomNavItem(
    val routeBase: String,
    val routeTarget: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
private fun MpscMainApp(container: AppContainer) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pendingInstantPracticeConfig by remember { mutableStateOf<PracticeFilterConfig?>(null) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val raw = runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull()
                if (raw.isNullOrBlank()) {
                    Toast.makeText(context, "Could not read selected file.", Toast.LENGTH_LONG).show()
                } else {
                    val res = container.questionBankRepository.importFromJsonString(raw, uri.lastPathSegment ?: "Imported JSON")
                    if (res.success) {
                        Toast.makeText(
                            context,
                            "Imported ${res.papersImported} papers, ${res.questionsImported} questions (${res.duplicatesSkipped} dupes skipped, ${res.needsVerificationCount} need review).",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        Toast.makeText(context, res.errorMessage ?: "Import failed.", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val jsonStr = container.questionBankRepository.exportQuestionBankJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(jsonStr.toByteArray(Charsets.UTF_8))
                    }
                    Toast.makeText(context, "Question bank exported successfully.", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(context, "Export failed: ${it.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val triggerImport = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
    val triggerExport = { exportLauncher.launch("mpsc_pyq_question_bank.json") }

    val navItems = remember {
        listOf(
            BottomNavItem("home", Screen.Home.route, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
            BottomNavItem("mock_tests", Screen.MockTests.createRoute(), R.string.nav_mock_tests, Icons.AutoMirrored.Rounded.Assignment, Icons.AutoMirrored.Outlined.Assignment),
            BottomNavItem("practice", Screen.Practice.route, R.string.nav_practice, Icons.AutoMirrored.Rounded.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
            BottomNavItem("analytics", Screen.Analytics.route, R.string.nav_analytics, Icons.Rounded.Analytics, Icons.Outlined.Analytics),
            BottomNavItem("profile", Screen.Profile.route, R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person)
        )
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute != null && (
        currentRoute == Screen.Home.route ||
            currentRoute.startsWith("mock_tests") ||
            currentRoute == Screen.Practice.route ||
            currentRoute == Screen.Analytics.route ||
            currentRoute == Screen.Profile.route
        )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    navItems.forEach { item ->
                        val selected = currentRoute?.startsWith(item.routeBase) == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(item.routeTarget) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = stringResource(item.labelRes)
                                )
                            },
                            label = { Text(stringResource(item.labelRes), maxLines = 1) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            NavHost(
                navController = navController,
                startDestination = Screen.Home.route
            ) {
                composable(Screen.Home.route) {
                    HomeScreen(
                        questionBankRepository = container.questionBankRepository,
                        testRepository = container.testRepository,
                        preferencesRepository = container.preferences,
                        onOpenMockTests = { grp -> navController.navigate(Screen.MockTests.createRoute(grp)) },
                        onOpenPractice = { navController.navigate(Screen.Practice.route) },
                        onOpenResults = { navController.navigate(Screen.ResultsHistory.route) },
                        onOpenAnalytics = { navController.navigate(Screen.Analytics.route) },
                        onOpenQuestionBank = { filter -> navController.navigate(Screen.QuestionBank.createRoute(filter)) },
                        onResumeTest = { id -> navController.navigate(Screen.MockExam.createRoute(id)) },
                        onOpenAttemptResult = { id -> navController.navigate(Screen.Result.createRoute(id)) },
                        onTriggerImport = triggerImport,
                        onOpenProfile = { navController.navigate(Screen.Profile.route) }
                    )
                }

                composable(
                    route = Screen.MockTests.route,
                    arguments = listOf(navArgument("group") { type = NavType.StringType; nullable = true; defaultValue = null })
                ) { entry ->
                    val grp = entry.arguments?.getString("group")
                    MockTestsScreen(
                        initialGroup = grp,
                        questionBankRepository = container.questionBankRepository,
                        testRepository = container.testRepository,
                        onStartAttempt = { attemptId -> navController.navigate(Screen.MockExam.createRoute(attemptId)) },
                        onTriggerImport = triggerImport
                    )
                }

                composable(Screen.Practice.route) {
                    PracticeScreen(
                        questionBankRepository = container.questionBankRepository,
                        testRepository = container.testRepository,
                        onStartInstantPractice = { cfg ->
                            pendingInstantPracticeConfig = cfg
                            navController.navigate(Screen.InstantPractice.route)
                        },
                        onStartExamPractice = { attemptId ->
                            navController.navigate(Screen.MockExam.createRoute(attemptId))
                        },
                        onTriggerImport = triggerImport
                    )
                }

                composable(Screen.InstantPractice.route) {
                    val cfg = pendingInstantPracticeConfig ?: PracticeFilterConfig()
                    InstantPracticeScreen(
                        config = cfg,
                        questionBankRepository = container.questionBankRepository,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Screen.Analytics.route) {
                    AnalyticsScreen(testRepository = container.testRepository)
                }

                composable(Screen.Profile.route) {
                    ProfileScreen(
                        preferencesRepository = container.preferences,
                        questionBankRepository = container.questionBankRepository,
                        testRepository = container.testRepository,
                        onTriggerImport = triggerImport,
                        onTriggerExport = triggerExport,
                        onOpenQuestionBank = { filter -> navController.navigate(Screen.QuestionBank.createRoute(filter)) }
                    )
                }

                composable(Screen.ResultsHistory.route) {
                    ResultsHistoryScreen(
                        testRepository = container.testRepository,
                        onBack = { navController.popBackStack() },
                        onOpenResult = { id -> navController.navigate(Screen.Result.createRoute(id)) }
                    )
                }

                composable(
                    route = Screen.QuestionBank.route,
                    arguments = listOf(navArgument("filter") { type = NavType.StringType; defaultValue = "ALL" })
                ) { entry ->
                    val filter = entry.arguments?.getString("filter") ?: "ALL"
                    QuestionBankScreen(
                        initialFilter = filter,
                        questionBankRepository = container.questionBankRepository,
                        onBack = { navController.popBackStack() },
                        onEditQuestion = { qId -> navController.navigate(Screen.QuestionEditor.createRoute(qId)) },
                        onTriggerImport = triggerImport,
                        onTriggerExport = triggerExport
                    )
                }

                composable(
                    route = Screen.QuestionEditor.route,
                    arguments = listOf(navArgument("questionId") { type = NavType.StringType })
                ) { entry ->
                    val qId = Uri.decode(entry.arguments?.getString("questionId").orEmpty())
                    QuestionEditorScreen(
                        questionId = qId,
                        questionBankRepository = container.questionBankRepository,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = Screen.MockExam.route,
                    arguments = listOf(navArgument("attemptId") { type = NavType.LongType })
                ) { entry ->
                    val attemptId = entry.arguments?.getLong("attemptId") ?: return@composable
                    MockTestExamScreen(
                        attemptId = attemptId,
                        testRepository = container.testRepository,
                        questionBankRepository = container.questionBankRepository,
                        onSubmitted = { submittedId ->
                            navController.navigate(Screen.Result.createRoute(submittedId)) {
                                popUpTo(Screen.MockExam.route) { inclusive = true }
                            }
                        },
                        onExitPaused = { navController.popBackStack() }
                    )
                }

                composable(
                    route = Screen.Result.route,
                    arguments = listOf(navArgument("attemptId") { type = NavType.LongType })
                ) { entry ->
                    val attemptId = entry.arguments?.getLong("attemptId") ?: return@composable
                    ResultScreen(
                        attemptId = attemptId,
                        testRepository = container.testRepository,
                        preferencesRepository = container.preferences,
                        onBack = { navController.popBackStack() },
                        onReviewQuestions = { id -> navController.navigate(Screen.Analysis.createRoute(id)) },
                        onRetakePaper = { newAttemptId ->
                            navController.navigate(Screen.MockExam.createRoute(newAttemptId)) {
                                popUpTo(Screen.Result.route) { inclusive = true }
                            }
                        }
                    )
                }

                composable(
                    route = Screen.Analysis.route,
                    arguments = listOf(navArgument("attemptId") { type = NavType.LongType })
                ) { entry ->
                    val attemptId = entry.arguments?.getLong("attemptId") ?: return@composable
                    AnalysisScreen(
                        attemptId = attemptId,
                        testRepository = container.testRepository,
                        questionBankRepository = container.questionBankRepository,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
