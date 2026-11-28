package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.AiPlannerRepository
import com.example.data.StudyRepository
import com.example.firebase.signOut
import com.example.model.AiActionState
import com.example.model.UiState
import com.example.ui.components.AiRecoveryPreviewDialog
import com.example.ui.components.AiRoadmapPreviewDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FocusToolsScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.PlannerScreen
import com.example.ui.screens.SyllabusScreen
import com.example.util.AppPreferences
import com.example.util.ThemeMode
import com.example.viewmodel.DashboardSnapshot
import com.example.viewmodel.StudyViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class StudyNavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    DASHBOARD("Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_dashboard"),
    PLANNER("Planner", Icons.Rounded.CalendarToday, Icons.Outlined.CalendarToday, "nav_planner"),
    SYLLABUS("Syllabus", Icons.Rounded.MenuBook, Icons.Outlined.MenuBook, "nav_syllabus"),
    FOCUS("Focus", Icons.Rounded.Timer, Icons.Outlined.Timer, "nav_focus"),
    INSIGHTS("Insights", Icons.Rounded.Analytics, Icons.Outlined.Analytics, "nav_insights")
}

@Composable
fun StudyMissionRoot(
    preferences: AppPreferences,
    onChangeThemeMode: (ThemeMode) -> Unit,
    onUpdateReminder: (Boolean, Int, Int) -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedStudyScaffold(
                currentUserId = uid,
                userEmail = user.email,
                preferences = preferences,
                onChangeThemeMode = onChangeThemeMode,
                onUpdateReminder = onUpdateReminder
            )
        }
    }
}

@Composable
private fun AuthenticatedStudyScaffold(
    currentUserId: String,
    userEmail: String?,
    preferences: AppPreferences,
    onChangeThemeMode: (ThemeMode) -> Unit,
    onUpdateReminder: (Boolean, Int, Int) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: StudyViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                StudyViewModel(
                    repository = StudyRepository(db),
                    aiRepository = AiPlannerRepository(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val aiActionState by viewModel.aiActionState.collectAsStateWithLifecycle()
    val pendingRoadmap by viewModel.pendingRoadmapPreview.collectAsStateWithLifecycle()
    val pendingRecovery by viewModel.pendingRecoveryPreview.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by remember { mutableStateOf(StudyNavTab.DASHBOARD) }
    var syllabusSubTab by remember { mutableIntStateOf(0) }
    var focusSubTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    LaunchedEffect(aiActionState) {
        val state = aiActionState
        if (state is AiActionState.Error) {
            snackbarHostState.showSnackbar(state.message)
            viewModel.clearAiActionState()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
                        StudyNavTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        StudyNavTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .widthIn(max = 820.dp)
                        .fillMaxSize()

                    when (val state = dashboardState) {
                        is UiState.Loading -> {
                            Box(contentModifier, contentAlignment = Alignment.Center) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator()
                                    Text("Syncing your Study Mission...", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }

                        is UiState.Error -> {
                            Box(contentModifier.padding(24.dp), contentAlignment = Alignment.Center) {
                                Card {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "Unable to load your study data",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = state.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            textAlign = TextAlign.Center
                                        )
                                        Button(onClick = {
                                            signOut(credentialManager, scope)
                                        }) {
                                            Text("Switch Account")
                                        }
                                    }
                                }
                            }
                        }

                        is UiState.Success -> {
                            val snapshot: DashboardSnapshot = state.data
                            when (currentTab) {
                                StudyNavTab.DASHBOARD -> DashboardScreen(
                                    snapshot = snapshot,
                                    userEmail = userEmail,
                                    themeMode = preferences.themeMode,
                                    onChangeThemeMode = onChangeThemeMode,
                                    onToggleTask = viewModel::toggleTaskCompleted,
                                    onOpenAiPlanWizard = {
                                        syllabusSubTab = 2
                                        currentTab = StudyNavTab.SYLLABUS
                                    },
                                    onOpenPlannerTab = { currentTab = StudyNavTab.PLANNER },
                                    onOpenTimerTab = {
                                        focusSubTab = 0
                                        currentTab = StudyNavTab.FOCUS
                                    },
                                    onRecoverMissedTargets = {
                                        viewModel.generateMissedRecoveryPreview(snapshot)
                                    },
                                    onSignOut = { signOut(credentialManager, scope) },
                                    modifier = contentModifier
                                )

                                StudyNavTab.PLANNER -> PlannerScreen(
                                    snapshot = snapshot,
                                    selectedDate = selectedDate,
                                    onSelectDate = viewModel::selectDate,
                                    onSaveTask = viewModel::saveDailyTask,
                                    onToggleTask = viewModel::toggleTaskCompleted,
                                    onDeleteTask = viewModel::deleteDailyTask,
                                    onRecoverMissedTargets = {
                                        viewModel.generateMissedRecoveryPreview(snapshot)
                                    },
                                    modifier = contentModifier
                                )

                                StudyNavTab.SYLLABUS -> SyllabusScreen(
                                    snapshot = snapshot,
                                    initialSubTab = syllabusSubTab,
                                    onSavePlan = viewModel::saveStudyPlan,
                                    onGenerateAiPlan = viewModel::generateAiRoadmapPreview,
                                    onSaveSubject = viewModel::saveSubject,
                                    onDeleteSubject = viewModel::deleteSubject,
                                    onSaveChapter = viewModel::saveChapter,
                                    onUpdateChapterTopics = viewModel::updateChapterTopics,
                                    onDeleteChapter = viewModel::deleteChapter,
                                    onScheduleRevisions = viewModel::generateFourStageRevisionsForChapter,
                                    onSaveGoal = viewModel::saveGoal,
                                    onUpdateGoalProgress = viewModel::updateGoalProgress,
                                    onDeleteGoal = viewModel::deleteGoal,
                                    modifier = contentModifier
                                )

                                StudyNavTab.FOCUS -> FocusToolsScreen(
                                    snapshot = snapshot,
                                    timerState = timerState,
                                    initialSubTab = focusSubTab,
                                    onSelectTimerSubject = viewModel::selectTimerSubject,
                                    onStartTimer = viewModel::startTimer,
                                    onPauseTimer = viewModel::pauseTimer,
                                    onResumeTimer = viewModel::resumeTimer,
                                    onStopAndSaveTimer = viewModel::stopAndSaveTimer,
                                    onLogManualStudyTime = viewModel::logManualStudyTime,
                                    onAddManualRevision = viewModel::addManualRevision,
                                    onToggleRevision = viewModel::toggleRevisionCompleted,
                                    onDeleteRevision = viewModel::deleteRevision,
                                    onAddTestResult = viewModel::addTestResult,
                                    onDeleteTestResult = viewModel::deleteTestResult,
                                    modifier = contentModifier
                                )

                                StudyNavTab.INSIGHTS -> InsightsScreen(
                                    snapshot = snapshot,
                                    preferences = preferences,
                                    onUpdateReminder = onUpdateReminder,
                                    modifier = contentModifier
                                )
                            }
                        }
                    }
                }
            }
        }

        // Loading overlay during Gemini AI generation
        val activeAi = aiActionState
        if (activeAi is AiActionState.Loading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Card(modifier = Modifier.padding(24.dp)) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = activeAi.statusText,
                            style = MaterialTheme.typography.titleSmall,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        pendingRoadmap?.let { draft ->
            AiRoadmapPreviewDialog(
                draft = draft,
                onApprove = viewModel::approveAndApplyRoadmap,
                onDismiss = viewModel::dismissRoadmapPreview
            )
        }

        val currentTasks = (dashboardState as? UiState.Success)?.data?.dailyTasks.orEmpty()
        pendingRecovery?.let { recovery ->
            AiRecoveryPreviewDialog(
                recovery = recovery,
                onApprove = { viewModel.approveAndApplyRecovery(currentTasks) },
                onDismiss = viewModel::dismissRecoveryPreview
            )
        }
    }
}
