package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.localization.LocalAppStrings
import com.example.core.localization.stringsFor
import com.example.domain.model.AppLanguage
import com.example.ui.components.ChatGptHandoffBottomSheet
import com.example.ui.navigation.Routes
import com.example.ui.screens.CommitsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GitHubActionsScreen
import com.example.ui.screens.GitHubConnectionScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.MessageEditorScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.MonitoringScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProjectDetailsScreen
import com.example.ui.screens.ProjectEditorScreen
import com.example.ui.screens.ProjectsListScreen
import com.example.ui.screens.PullRequestsScreen
import com.example.ui.screens.RepositoryDetailsScreen
import com.example.ui.screens.SchedulerScreen
import com.example.ui.screens.SecurityScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.ProjectControllerTheme
import com.example.ui.viewmodel.MainViewModel
import com.example.worker.NotificationHelper

class MainActivity : ComponentActivity() {
  private val viewModel: MainViewModel by viewModels { MainViewModel.Factory }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    handleHandoffIntent(intent)

    setContent {
      ControllerAppRoot(viewModel = viewModel)
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    handleHandoffIntent(intent)
  }

  private fun handleHandoffIntent(intent: Intent?) {
    if (intent == null) return
    val projId = intent.getLongExtra(NotificationHelper.EXTRA_HANDOFF_PROJECT_ID, -1L)
    val msgId = intent.getLongExtra(NotificationHelper.EXTRA_HANDOFF_MESSAGE_ID, -1L)
    val scheduleId = intent.getLongExtra(NotificationHelper.EXTRA_HANDOFF_SCHEDULE_ID, -1L)
    if (projId > 0L && msgId > 0L) {
      viewModel.startHandoffFromDeepLink(projId, msgId, scheduleId.takeIf { it > 0L })
    }
  }
}

private data class TopNavTab(
  val route: String,
  val label: String,
  val icon: ImageVector,
  val tag: String,
)

@Composable
fun ControllerAppRoot(viewModel: MainViewModel) {
  val prefs by viewModel.preferences.collectAsStateWithLifecycle()
  val projects by viewModel.projects.collectAsStateWithLifecycle()
  val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
  val messages by viewModel.messages.collectAsStateWithLifecycle()
  val schedules by viewModel.schedules.collectAsStateWithLifecycle()
  val history by viewModel.history.collectAsStateWithLifecycle()
  val dashboard by viewModel.liveDashboard.collectAsStateWithLifecycle()
  val handoffSession by viewModel.handoffSession.collectAsStateWithLifecycle()
  val deviceOAuthState by viewModel.deviceOAuthState.collectAsStateWithLifecycle()
  val actionsInspect by viewModel.actionsInspectState.collectAsStateWithLifecycle()
  val connectionStatus by viewModel.connectionActionStatus.collectAsStateWithLifecycle()
  val isTestingConnection by viewModel.isTestingConnection.collectAsStateWithLifecycle()

  val strings = remember(prefs.language) { stringsFor(prefs.language) }
  val layoutDirection =
    if (prefs.language == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr

  val snackbarHostState = remember { SnackbarHostState() }
  val context = LocalContext.current

  LaunchedEffect(Unit) {
    viewModel.toastEvents.collect { msg -> snackbarHostState.showSnackbar(msg) }
  }

  CompositionLocalProvider(
    LocalAppStrings provides strings,
    LocalLayoutDirection provides layoutDirection,
  ) {
    ProjectControllerTheme(themeMode = prefs.themeMode, language = prefs.language) {
      val navController = rememberNavController()
      val backStack by navController.currentBackStackEntryAsState()
      val currentRoute = backStack?.destination?.route

      val topTabs =
        remember(strings) {
          listOf(
            TopNavTab(Routes.DASHBOARD, strings.navDashboard, Icons.Filled.Dashboard, "nav_dashboard"),
            TopNavTab(Routes.PROJECTS, strings.navProjects, Icons.Filled.Folder, "nav_projects"),
            TopNavTab(Routes.MESSAGES, strings.navMessages, Icons.AutoMirrored.Filled.Message, "nav_messages"),
            TopNavTab(Routes.SCHEDULER, strings.navScheduler, Icons.Filled.Schedule, "nav_scheduler"),
            TopNavTab(Routes.SETTINGS, strings.navSettings, Icons.Filled.Settings, "nav_settings"),
          )
        }
      val showPrimaryNav = currentRoute in topTabs.map { it.route }

      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
          snackbarHost = { SnackbarHost(snackbarHostState) },
          contentWindowInsets = WindowInsets.safeDrawing,
          bottomBar = {
            if (showPrimaryNav && !useRail) {
              NavigationBar(windowInsets = WindowInsets.navigationBars) {
                topTabs.forEach { tab ->
                  NavigationBarItem(
                    selected = currentRoute == tab.route,
                    onClick = {
                      navController.navigate(tab.route) {
                        popUpTo(Routes.DASHBOARD) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                      }
                    },
                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                    label = { Text(tab.label, maxLines = 1) },
                    modifier = Modifier.testTag(tab.tag),
                  )
                }
              }
            }
          },
        ) { innerPadding ->
          Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (showPrimaryNav && useRail) {
              NavigationRail {
                topTabs.forEach { tab ->
                  NavigationRailItem(
                    selected = currentRoute == tab.route,
                    onClick = {
                      navController.navigate(tab.route) {
                        popUpTo(Routes.DASHBOARD) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                      }
                    },
                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                    label = { Text(tab.label) },
                    modifier = Modifier.testTag(tab.tag),
                  )
                }
              }
            }

            NavHost(
              navController = navController,
              startDestination = Routes.SPLASH,
              modifier = Modifier.weight(1f).fillMaxSize(),
            ) {
              // 1. Splash
              composable(Routes.SPLASH) {
                SplashScreen(
                  hasCompletedOnboarding = prefs.hasCompletedOnboarding,
                  onNavigateNext = { target ->
                    val dest = if (target == "dashboard") Routes.DASHBOARD else Routes.ONBOARDING
                    navController.navigate(dest) {
                      popUpTo(Routes.SPLASH) { inclusive = true }
                    }
                  },
                )
              }

              // 2. Onboarding
              composable(Routes.ONBOARDING) {
                OnboardingScreen(
                  currentLanguage = prefs.language,
                  onLanguageChange = { viewModel.setLanguage(it) },
                  onFinish = {
                    viewModel.completeOnboarding()
                    navController.navigate(Routes.DASHBOARD) {
                      popUpTo(Routes.ONBOARDING) { inclusive = true }
                    }
                  },
                )
              }

              // 3. Main Dashboard
              composable(Routes.DASHBOARD) {
                DashboardScreen(
                  activeProject = activeProject,
                  projects = projects,
                  dashboard = dashboard,
                  recentHistory = history,
                  isGitHubConnected = viewModel.hasGitHubToken(),
                  onRefresh = { viewModel.refreshActiveProjectFromGitHub() },
                  onPrepareHandoff = { viewModel.startHandoff() },
                  onOpenProjects = { navController.navigate(Routes.PROJECTS) },
                  onOpenMonitoring = { navController.navigate(Routes.MONITORING) },
                  onOpenRepoDetails = { navController.navigate(Routes.REPO_DETAILS) },
                  onOpenCommits = { navController.navigate(Routes.COMMITS) },
                  onOpenPullRequests = { navController.navigate(Routes.PULL_REQUESTS) },
                  onOpenActions = { navController.navigate(Routes.GITHUB_ACTIONS) },
                  onOpenHistory = { navController.navigate(Routes.HISTORY) },
                  onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                  onOpenGitHubConnection = { navController.navigate(Routes.GITHUB_CONNECTION) },
                  onOpenScheduler = { navController.navigate(Routes.SCHEDULER) },
                )
              }

              // 4. Projects List
              composable(Routes.PROJECTS) {
                ProjectsListScreen(
                  projects = projects,
                  onAddProject = { navController.navigate(Routes.projectEditor(0L)) },
                  onSelectActive = { viewModel.selectActiveProject(it) },
                  onOpenDetails = { navController.navigate(Routes.projectDetails(it)) },
                  onEditProject = { navController.navigate(Routes.projectEditor(it)) },
                )
              }

              // 5. Add/Edit Project
              composable(
                route = Routes.PROJECT_EDITOR,
                arguments = listOf(navArgument("projectId") { type = NavType.LongType }),
              ) { entry ->
                val projId = entry.arguments?.getLong("projectId") ?: 0L
                val existing = projects.firstOrNull { it.id == projId }
                ProjectEditorScreen(
                  existingProject = existing,
                  messages = messages,
                  onBack = { navController.popBackStack() },
                  onSave = { proj ->
                    viewModel.saveProject(proj) { navController.popBackStack() }
                  },
                  onDelete =
                    existing?.let {
                      { id -> viewModel.deleteProject(id) { navController.popBackStack() } }
                    },
                )
              }

              // 6. Project Details
              composable(
                route = Routes.PROJECT_DETAILS,
                arguments = listOf(navArgument("projectId") { type = NavType.LongType }),
              ) { entry ->
                val projId = entry.arguments?.getLong("projectId") ?: 0L
                val project = projects.firstOrNull { it.id == projId }
                val projectHistory = history.filter { it.projectId == projId }
                ProjectDetailsScreen(
                  project = project,
                  projectHistory = projectHistory,
                  onBack = { navController.popBackStack() },
                  onSetActive = { viewModel.selectActiveProject(it) },
                  onEdit = { navController.navigate(Routes.projectEditor(it)) },
                  onDelete = { id -> viewModel.deleteProject(id) { navController.popBackStack() } },
                  onStartHandoff = { proj -> viewModel.startHandoffForProject(proj) },
                  onUpdateProject = { viewModel.saveProject(it) },
                  onOpenRepo = { navController.navigate(Routes.REPO_DETAILS) },
                  onOpenCommits = { navController.navigate(Routes.COMMITS) },
                  onOpenPrs = { navController.navigate(Routes.PULL_REQUESTS) },
                  onOpenActions = { navController.navigate(Routes.GITHUB_ACTIONS) },
                  onOpenScheduler = { navController.navigate(Routes.SCHEDULER) },
                  onOpenMonitoring = { navController.navigate(Routes.MONITORING) },
                )
              }

              // 7. GitHub Connection
              composable(Routes.GITHUB_CONNECTION) {
                GitHubConnectionScreen(
                  preferences = prefs,
                  hasToken = viewModel.hasGitHubToken(),
                  maskedToken = viewModel.maskedGitHubToken(),
                  isTesting = isTestingConnection,
                  actionStatus = connectionStatus,
                  deviceOAuthState = deviceOAuthState,
                  onBack = { navController.popBackStack() },
                  onConnectPat = { viewModel.connectWithPat(it) },
                  onTestConnection = { viewModel.testGitHubConnection() },
                  onStartDeviceOAuth = { viewModel.startDeviceOAuth(it) },
                  onPollDeviceOAuth = { viewModel.pollDeviceOAuth(it) },
                  onDisconnect = { viewModel.disconnectGitHub() },
                )
              }

              // 8. Repository Details
              composable(Routes.REPO_DETAILS) {
                RepositoryDetailsScreen(
                  project = activeProject,
                  dashboard = dashboard,
                  onBack = { navController.popBackStack() },
                  onRefresh = { viewModel.refreshActiveProjectFromGitHub() },
                  onOpenCommits = { navController.navigate(Routes.COMMITS) },
                  onOpenPrs = { navController.navigate(Routes.PULL_REQUESTS) },
                  onOpenActions = { navController.navigate(Routes.GITHUB_ACTIONS) },
                )
              }

              // 9. Pull Requests
              composable(Routes.PULL_REQUESTS) {
                PullRequestsScreen(
                  dashboard = dashboard,
                  onBack = { navController.popBackStack() },
                  onRefresh = { viewModel.refreshActiveProjectFromGitHub() },
                  onUsePrInFollowUp = { pr ->
                    viewModel.startHandoff(extraContext = "PR #${pr.number}: ${pr.title} (${pr.state})")
                  },
                )
              }

              // 10. Commits
              composable(Routes.COMMITS) {
                CommitsScreen(
                  dashboard = dashboard,
                  onBack = { navController.popBackStack() },
                  onRefresh = { viewModel.refreshActiveProjectFromGitHub() },
                  onCopySha = { sha ->
                    viewModel.copyTextWithFeedback(context, "Commit SHA", sha, "${strings.copiedFeedback}: ${sha.take(7)}")
                  },
                  onUseCommitInFollowUp = { sha ->
                    viewModel.startHandoff(extraContext = "Commit $sha")
                  },
                )
              }

              // 11. GitHub Actions
              composable(Routes.GITHUB_ACTIONS) {
                GitHubActionsScreen(
                  dashboard = dashboard,
                  inspectState = actionsInspect,
                  onBack = { navController.popBackStack() },
                  onRefresh = { viewModel.refreshActiveProjectFromGitHub() },
                  onInspectRun = { viewModel.inspectWorkflowRun(it) },
                  onLoadJobLogs = { viewModel.loadJobLogs(it) },
                  onCopyLogs = { logs ->
                    viewModel.copyTextWithFeedback(context, "Actions Logs", logs, strings.copiedFeedback)
                  },
                  onDismissInspect = { viewModel.dismissActionsInspect() },
                  onUseRunInFollowUp = { summary ->
                    viewModel.startHandoff(extraContext = summary)
                  },
                )
              }

              // 12. Follow-Up Message Manager
              composable(Routes.MESSAGES) {
                MessagesScreen(
                  messages = messages,
                  onAddMessage = { navController.navigate(Routes.messageEditor(0L)) },
                  onEditMessage = { navController.navigate(Routes.messageEditor(it)) },
                  onSetDefault = { viewModel.setDefaultMessage(it) },
                  onDuplicate = { viewModel.duplicateMessage(it) },
                  onDelete = { viewModel.deleteMessage(it) },
                  onQuickCopy = { msg -> viewModel.quickCopyMessage(context, msg) },
                  onQuickShare = { msg ->
                    viewModel.quickShareMessage(context, msg, strings.handoffToChatGpt)
                  },
                  onStartHandoff = { viewModel.startHandoff(it) },
                )
              }

              // 13. Message Editor
              composable(
                route = Routes.MESSAGE_EDITOR,
                arguments = listOf(navArgument("messageId") { type = NavType.LongType }),
              ) { entry ->
                val msgId = entry.arguments?.getLong("messageId") ?: 0L
                val existing = messages.firstOrNull { it.id == msgId }
                MessageEditorScreen(
                  existingMessage = existing,
                  onBack = { navController.popBackStack() },
                  onSave = { msg ->
                    viewModel.saveMessage(msg) { navController.popBackStack() }
                  },
                  onTestHandoff = { msg -> viewModel.startHandoff(msg) },
                )
              }

              // 14. Follow-Up Scheduler
              composable(Routes.SCHEDULER) {
                SchedulerScreen(
                  projects = projects,
                  activeProject = activeProject,
                  messages = messages,
                  schedules = schedules,
                  history = history,
                  onSaveSchedule = { viewModel.saveSchedule(it) },
                  onTogglePause = { viewModel.togglePauseSchedule(it) },
                  onResetCounter = { viewModel.resetScheduleCounter(it) },
                  onDeleteSchedule = { viewModel.deleteSchedule(it) },
                  onTriggerReminderNow = { viewModel.triggerReminderNow(it) },
                )
              }

              // 15. Activity History
              composable(Routes.HISTORY) {
                HistoryScreen(
                  history = history,
                  onBack = { navController.popBackStack() },
                  onClearHistory = { viewModel.clearHistory() },
                )
              }

              // 16. Notifications
              composable(Routes.NOTIFICATIONS) {
                NotificationsScreen(
                  preferences = prefs,
                  onBack = { navController.popBackStack() },
                  onToggleSetting = { key, enabled ->
                    viewModel.updateNotificationSetting(key, enabled)
                  },
                )
              }

              // 17. Settings
              composable(Routes.SETTINGS) {
                SettingsScreen(
                  preferences = prefs,
                  hasGitHubToken = viewModel.hasGitHubToken(),
                  onSetLanguage = { viewModel.setLanguage(it) },
                  onSetThemeMode = { viewModel.setThemeMode(it) },
                  onSetPollingInterval = { viewModel.setDefaultPollingInterval(it) },
                  onOpenGitHubConnection = { navController.navigate(Routes.GITHUB_CONNECTION) },
                  onOpenMonitoring = { navController.navigate(Routes.MONITORING) },
                  onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                  onOpenHistory = { navController.navigate(Routes.HISTORY) },
                  onOpenSecurity = { navController.navigate(Routes.SECURITY) },
                )
              }

              // 18. Security & Account Management
              composable(Routes.SECURITY) {
                SecurityScreen(
                  preferences = prefs,
                  hasToken = viewModel.hasGitHubToken(),
                  maskedToken = viewModel.maskedGitHubToken(),
                  isHardwareEncrypted = viewModel.isHardwareEncrypted(),
                  onBack = { navController.popBackStack() },
                  onOpenGitHubConnection = { navController.navigate(Routes.GITHUB_CONNECTION) },
                  onRevokeToken = { viewModel.disconnectGitHub() },
                  onClearHistory = { viewModel.clearHistory() },
                )
              }

              // 19. Project Monitoring
              composable(Routes.MONITORING) {
                MonitoringScreen(
                  activeProject = activeProject,
                  dashboard = dashboard,
                  history = history,
                  pollingIntervalMinutes = prefs.defaultPollingIntervalMinutes,
                  onBack = { navController.popBackStack() },
                  onRunMonitorNow = { viewModel.runMonitoringCheckNow() },
                  onUpdatePollingInterval = { viewModel.setDefaultPollingInterval(it) },
                  onToggleProjectMonitoring = { proj, enabled ->
                    viewModel.saveProject(proj.copy(monitoringEnabled = enabled))
                  },
                )
              }
            }
          }
        }

        handoffSession?.let { session ->
          ChatGptHandoffBottomSheet(
            session = session,
            onDismiss = { viewModel.dismissHandoff() },
            onCopy = { viewModel.performHandoffCopy(context) },
            onShare = { viewModel.performHandoffShare(context, strings.handoffToChatGpt) },
            onOpenChatGpt = { viewModel.performHandoffOpenChatGpt(context) },
            onConfirmSent = { viewModel.confirmHandoffManuallySent() },
          )
        }
      }
    }
  }
}
