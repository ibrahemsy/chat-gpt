package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ProjectControllerApp
import com.example.core.handoff.ChatGptHandoffManager
import com.example.core.localization.stringsFor
import com.example.data.local.AppDatabase
import com.example.data.local.AppPreferencesDataStore
import com.example.data.remote.GitHubDeviceCodeResponseDto
import com.example.data.repository.GitHubRepository
import com.example.data.repository.HistoryRepository
import com.example.data.repository.MessageRepository
import com.example.data.repository.ProjectRepository
import com.example.data.repository.SchedulerRepository
import com.example.domain.model.ActivityEventType
import com.example.domain.model.ActivityLogEntry
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppPreferences
import com.example.domain.model.BuildStatus
import com.example.domain.model.FollowUpMessage
import com.example.domain.model.FollowUpSchedule
import com.example.domain.model.GitHubJob
import com.example.domain.model.HandoffStage
import com.example.domain.model.Project
import com.example.domain.model.ProjectLiveDashboard
import com.example.domain.model.ThemeMode
import com.example.worker.NotificationHelper
import com.example.worker.WorkScheduler
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HandoffSession(
  val project: Project?,
  val messageId: Long?,
  val messageTitle: String,
  val messageText: String,
  val scheduleId: Long? = null,
  val completedStages: Set<HandoffStage> = setOf(HandoffStage.PREPARED),
)

data class DeviceOAuthUiState(
  val isLoading: Boolean = false,
  val deviceCode: GitHubDeviceCodeResponseDto? = null,
  val statusMessage: String? = null,
  val errorMessage: String? = null,
)

data class ActionsInspectUiState(
  val runId: Long? = null,
  val isLoadingJobs: Boolean = false,
  val jobs: List<GitHubJob> = emptyList(),
  val selectedJobId: Long? = null,
  val isLoadingLogs: Boolean = false,
  val logsText: String? = null,
  val errorMessage: String? = null,
)

class MainViewModel(
  application: Application,
  private val projectRepo: ProjectRepository,
  private val messageRepo: MessageRepository,
  private val schedulerRepo: SchedulerRepository,
  private val historyRepo: HistoryRepository,
  private val gitHubRepo: GitHubRepository,
  private val prefsStore: AppPreferencesDataStore,
  private val database: AppDatabase,
) : AndroidViewModel(application) {

  val preferences: StateFlow<AppPreferences> =
    prefsStore.preferences.stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = AppPreferences(),
    )

  val projects: StateFlow<List<Project>> =
    projectRepo.projects.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

  val activeProject: StateFlow<Project?> =
    projectRepo.activeProject.stateIn(viewModelScope, SharingStarted.Eagerly, null)

  val messages: StateFlow<List<FollowUpMessage>> =
    messageRepo.messages.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

  val schedules: StateFlow<List<FollowUpSchedule>> =
    schedulerRepo.schedules.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

  val history: StateFlow<List<ActivityLogEntry>> =
    historyRepo.recentHistory.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

  private val _liveDashboard = MutableStateFlow(ProjectLiveDashboard())
  val liveDashboard: StateFlow<ProjectLiveDashboard> = _liveDashboard.asStateFlow()

  private val _handoffSession = MutableStateFlow<HandoffSession?>(null)
  val handoffSession: StateFlow<HandoffSession?> = _handoffSession.asStateFlow()

  private val _deviceOAuthState = MutableStateFlow(DeviceOAuthUiState())
  val deviceOAuthState: StateFlow<DeviceOAuthUiState> = _deviceOAuthState.asStateFlow()

  private val _actionsInspectState = MutableStateFlow(ActionsInspectUiState())
  val actionsInspectState: StateFlow<ActionsInspectUiState> = _actionsInspectState.asStateFlow()

  private val _connectionActionStatus = MutableStateFlow<String?>(null)
  val connectionActionStatus: StateFlow<String?> = _connectionActionStatus.asStateFlow()

  private val _isTestingConnection = MutableStateFlow(false)
  val isTestingConnection: StateFlow<Boolean> = _isTestingConnection.asStateFlow()

  private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

  private var lastSyncedProjectId: Long? = null

  init {
    viewModelScope.launch {
      AppDatabase.ensureSeeded(database)
    }
    viewModelScope.launch {
      activeProject.collect { project ->
        if (project != null && project.id != lastSyncedProjectId) {
          lastSyncedProjectId = project.id
          _liveDashboard.value = ProjectLiveDashboard()
          refreshActiveProjectFromGitHub(logEvent = false)
        } else if (project == null) {
          lastSyncedProjectId = null
          _liveDashboard.value = ProjectLiveDashboard()
        }
      }
    }
  }

  fun hasGitHubToken(): Boolean = gitHubRepo.hasToken()

  fun maskedGitHubToken(): String = gitHubRepo.maskedToken()

  fun isHardwareEncrypted(): Boolean = gitHubRepo.isHardwareEncrypted()

  fun completeOnboarding() {
    viewModelScope.launch { prefsStore.setOnboardingCompleted(true) }
  }

  fun setLanguage(language: AppLanguage) {
    viewModelScope.launch { prefsStore.setLanguage(language) }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { prefsStore.setThemeMode(mode) }
  }

  fun setDefaultPollingInterval(minutes: Int) {
    viewModelScope.launch {
      prefsStore.setDefaultPollingInterval(minutes)
      WorkScheduler.scheduleBackgroundWorkers(getApplication(), minutes)
    }
  }

  fun updateNotificationSetting(key: String, enabled: Boolean) {
    viewModelScope.launch { prefsStore.updateNotificationSetting(key, enabled) }
  }

  fun selectActiveProject(projectId: Long) {
    viewModelScope.launch {
      projectRepo.setActiveProject(projectId)
    }
  }

  fun saveProject(project: Project, onSaved: () -> Unit = {}) {
    viewModelScope.launch {
      projectRepo.saveProject(project)
      historyRepo.logEvent(
        projectId = project.id.takeIf { it != 0L },
        eventType = ActivityEventType.GITHUB_SYNC,
        title = if (project.id == 0L) "Project added: ${project.name}" else "Project updated: ${project.name}",
        details = project.repoUrl,
        status = "SUCCESS",
      )
      onSaved()
    }
  }

  fun deleteProject(projectId: Long, onDeleted: () -> Unit = {}) {
    viewModelScope.launch {
      projectRepo.deleteProject(projectId)
      onDeleted()
    }
  }

  fun refreshActiveProjectFromGitHub(logEvent: Boolean = true) {
    val project = activeProject.value ?: return
    viewModelScope.launch {
      _liveDashboard.update { it.copy(isLoading = true, errorMessage = null) }
      val result = gitHubRepo.fetchProjectDashboard(project.repoOwner, project.repoName)
      result.fold(
        onSuccess = { dash ->
          _liveDashboard.value = dash
          val latestRunSummary =
            dash.latestRun?.let { "${it.name} (${it.buildStatus.name})" } ?: "No runs"
          val summary =
            "Commit ${dash.latestCommit?.shortSha ?: "none"} • ${dash.openPrCount ?: 0} open PRs • $latestRunSummary"
          projectRepo.updateDetectionState(
            projectId = project.id,
            sha = dash.latestCommit?.sha,
            openPrCount = dash.openPrCount,
            runStatus = dash.latestRun?.let { "${it.id}:${it.buildStatus.name}" },
            summary = summary,
            checkedAt = dash.fetchedAt ?: System.currentTimeMillis(),
          )
          if (logEvent) {
            historyRepo.logEvent(
              projectId = project.id,
              eventType = ActivityEventType.GITHUB_SYNC,
              title = "Synced ${project.fullRepoName}",
              details = summary,
              status = "SUCCESS",
            )
          }
        },
        onFailure = { err ->
          _liveDashboard.update {
            it.copy(isLoading = false, errorMessage = err.message ?: "Sync failed")
          }
          if (logEvent) {
            historyRepo.logEvent(
              projectId = project.id,
              eventType = ActivityEventType.MONITORING,
              title = "Sync failed: ${project.fullRepoName}",
              details = err.message ?: "Unknown error",
              status = "ERROR",
            )
          }
        },
      )
    }
  }

  fun runMonitoringCheckNow() {
    val project = activeProject.value ?: return
    viewModelScope.launch {
      val prevSha = project.lastDetectedSha
      val prevPr = project.lastDetectedPrCount
      val prevRun = project.lastDetectedRunStatus
      _liveDashboard.update { it.copy(isLoading = true, errorMessage = null) }
      val result = gitHubRepo.fetchProjectDashboard(project.repoOwner, project.repoName)
      result.fold(
        onSuccess = { dash ->
          _liveDashboard.value = dash
          val newSha = dash.latestCommit?.sha
          val newPr = dash.openPrCount
          val newRun = dash.latestRun?.let { "${it.id}:${it.buildStatus.name}" }
          val prefs = preferences.value
          val events = mutableListOf<String>()

          if (newSha != null && prevSha != null && newSha != prevSha) {
            events.add("New commit ${dash.latestCommit.shortSha}")
            if (prefs.globalNotifyNewCommits && project.notifyNewCommits) {
              NotificationHelper.showNotification(
                getApplication(),
                NotificationHelper.CHANNEL_REPO,
                (project.id * 10 + 1).toInt(),
                "${project.name}: New Commit",
                dash.latestCommit.message.lineSequence().firstOrNull() ?: newSha,
                projectId = project.id,
              )
            }
          }
          if (newPr != null && prevPr != null && newPr != prevPr) {
            events.add("Open PRs changed ($prevPr -> $newPr)")
          }
          if (dash.latestRun?.buildStatus == BuildStatus.FAILURE && newRun != prevRun) {
            events.add("GitHub Actions failure #${dash.latestRun.runNumber}")
            if (prefs.globalNotifyFailedActions && project.notifyFailedActions) {
              NotificationHelper.showNotification(
                getApplication(),
                NotificationHelper.CHANNEL_CI,
                (project.id * 10 + 3).toInt(),
                "${project.name}: Build Failed",
                "${dash.latestRun.name} #${dash.latestRun.runNumber}",
                projectId = project.id,
              )
            }
          }

          val summary =
            if (events.isNotEmpty()) events.joinToString(" • ")
            else "Healthy check • ${dash.latestCommit?.shortSha ?: "No commits"}"

          projectRepo.updateDetectionState(
            projectId = project.id,
            sha = newSha,
            openPrCount = newPr,
            runStatus = newRun,
            summary = summary,
            checkedAt = System.currentTimeMillis(),
          )
          historyRepo.logEvent(
            projectId = project.id,
            eventType = ActivityEventType.MONITORING,
            title = "Monitoring check completed",
            details = summary,
            status = "SUCCESS",
          )
          _toastEvents.tryEmit(summary)
        },
        onFailure = { err ->
          _liveDashboard.update { it.copy(isLoading = false, errorMessage = err.message) }
          historyRepo.logEvent(
            projectId = project.id,
            eventType = ActivityEventType.MONITORING,
            title = "Monitoring connection issue",
            details = err.message ?: "Connection failed",
            status = "ERROR",
          )
          _toastEvents.tryEmit(err.message ?: "Monitoring failed")
        },
      )
    }
  }

  fun saveMessage(message: FollowUpMessage, onSaved: () -> Unit = {}) {
    viewModelScope.launch {
      messageRepo.saveMessage(message)
      historyRepo.logEvent(
        eventType = ActivityEventType.HANDOFF,
        title = if (message.id == 0L) "Template created" else "Template updated",
        details = message.title,
        status = "SUCCESS",
      )
      onSaved()
    }
  }

  fun setDefaultMessage(messageId: Long) {
    viewModelScope.launch {
      messageRepo.setDefaultMessage(messageId)
      _toastEvents.tryEmit("Default follow-up message updated")
    }
  }

  fun duplicateMessage(messageId: Long) {
    viewModelScope.launch {
      messageRepo.duplicateMessage(messageId)
      _toastEvents.tryEmit("Message duplicated")
    }
  }

  fun deleteMessage(messageId: Long) {
    viewModelScope.launch {
      messageRepo.deleteMessage(messageId)
      _toastEvents.tryEmit("Message deleted")
    }
  }

  fun quickCopyMessage(context: Context, message: FollowUpMessage) {
    if (ChatGptHandoffManager.copyToClipboard(context, message.title, message.content)) {
      _toastEvents.tryEmit("Copied: ${message.title}")
      viewModelScope.launch {
        messageRepo.recordUsage(message.id)
        historyRepo.logEvent(
          projectId = activeProject.value?.id,
          eventType = ActivityEventType.HANDOFF,
          title = "Message copied",
          details = message.title,
          handoffStage = HandoffStage.COPIED,
          status = "COPIED",
        )
      }
    }
  }

  fun quickShareMessage(context: Context, message: FollowUpMessage, chooserTitle: String) {
    if (ChatGptHandoffManager.shareViaSheet(context, message.content, chooserTitle)) {
      viewModelScope.launch {
        messageRepo.recordUsage(message.id)
        historyRepo.logEvent(
          projectId = activeProject.value?.id,
          eventType = ActivityEventType.HANDOFF,
          title = "Message shared via Android sheet",
          details = message.title,
          handoffStage = HandoffStage.SHARED,
          status = "SHARED",
        )
      }
    }
  }

  fun copyTextWithFeedback(context: Context, label: String, text: String, feedback: String) {
    if (ChatGptHandoffManager.copyToClipboard(context, label, text)) {
      _toastEvents.tryEmit(feedback)
    }
  }

  fun startHandoffForProject(project: Project) {
    viewModelScope.launch {
      projectRepo.setActiveProject(project.id)
      val msg =
        project.selectedMessageId?.let { messageRepo.getById(it) }
          ?: messageRepo.getDefaultOrFirst()
      startHandoff(msg)
    }
  }

  // ChatGPT Handoff Session Management
  fun startHandoff(message: FollowUpMessage? = null, extraContext: String? = null, scheduleId: Long? = null) {
    viewModelScope.launch {
      val project = activeProject.value
      val resolvedMsg =
        message
          ?: project?.selectedMessageId?.let { messageRepo.getById(it) }
          ?: messageRepo.getDefaultOrFirst()
      val title = resolvedMsg?.title ?: "Custom Follow-Up"
      val baseText =
        resolvedMsg?.content ?: AppDatabase.REQUIRED_DEFAULT_ARABIC_MESSAGE
      val fullText =
        if (!extraContext.isNullOrBlank()) "$baseText\n\n[$extraContext]" else baseText

      _handoffSession.value =
        HandoffSession(
          project = project,
          messageId = resolvedMsg?.id,
          messageTitle = title,
          messageText = fullText,
          scheduleId = scheduleId,
          completedStages = setOf(HandoffStage.PREPARED),
        )
      historyRepo.logEvent(
        projectId = project?.id,
        eventType = ActivityEventType.HANDOFF,
        title = "Message prepared: $title",
        details = fullText.take(160),
        handoffStage = HandoffStage.PREPARED,
        status = "PREPARED",
      )
    }
  }

  fun startHandoffFromDeepLink(projectId: Long, messageId: Long, scheduleId: Long? = null) {
    viewModelScope.launch {
      val project = projectRepo.getById(projectId) ?: activeProject.value
      val msg = messageRepo.getById(messageId) ?: messageRepo.getDefaultOrFirst()
      if (msg != null) {
        _handoffSession.value =
          HandoffSession(
            project = project,
            messageId = msg.id,
            messageTitle = msg.title,
            messageText = msg.content,
            scheduleId = scheduleId,
            completedStages = setOf(HandoffStage.PREPARED),
          )
      }
    }
  }

  fun dismissHandoff() {
    _handoffSession.value = null
  }

  fun performHandoffCopy(context: Context) {
    val session = _handoffSession.value ?: return
    if (ChatGptHandoffManager.copyToClipboard(context, session.messageTitle, session.messageText)) {
      _handoffSession.update {
        it?.copy(completedStages = it.completedStages + HandoffStage.COPIED)
      }
      viewModelScope.launch {
        session.messageId?.let { messageRepo.recordUsage(it) }
        historyRepo.logEvent(
          projectId = session.project?.id,
          eventType = ActivityEventType.HANDOFF,
          title = "Message copied",
          details = session.messageTitle,
          handoffStage = HandoffStage.COPIED,
          status = "COPIED",
        )
      }
    }
  }

  fun performHandoffShare(context: Context, chooserTitle: String) {
    val session = _handoffSession.value ?: return
    if (ChatGptHandoffManager.shareViaSheet(context, session.messageText, chooserTitle)) {
      _handoffSession.update {
        it?.copy(completedStages = it.completedStages + HandoffStage.SHARED)
      }
      viewModelScope.launch {
        session.messageId?.let { messageRepo.recordUsage(it) }
        historyRepo.logEvent(
          projectId = session.project?.id,
          eventType = ActivityEventType.HANDOFF,
          title = "Message shared via Android sheet",
          details = session.messageTitle,
          handoffStage = HandoffStage.SHARED,
          status = "SHARED",
        )
      }
    }
  }

  fun performHandoffOpenChatGpt(context: Context) {
    val session = _handoffSession.value ?: return
    // Automatically copy to clipboard so user can paste immediately in ChatGPT!
    ChatGptHandoffManager.copyToClipboard(context, session.messageTitle, session.messageText)
    val res = ChatGptHandoffManager.openChatGpt(context)
    if (res.launched) {
      _handoffSession.update {
        it?.copy(
          completedStages =
            it.completedStages + HandoffStage.COPIED + HandoffStage.CHATGPT_OPENED
        )
      }
      viewModelScope.launch {
        session.messageId?.let { messageRepo.recordUsage(it) }
        historyRepo.logEvent(
          projectId = session.project?.id,
          eventType = ActivityEventType.HANDOFF,
          title = if (res.usedNativeApp) "ChatGPT app opened" else "ChatGPT web opened",
          details = "${session.messageTitle} (copied to clipboard for pasting)",
          handoffStage = HandoffStage.CHATGPT_OPENED,
          status = "OPENED",
        )
      }
    } else {
      _toastEvents.tryEmit("Could not launch ChatGPT")
    }
  }

  fun confirmHandoffManuallySent() {
    val session = _handoffSession.value ?: return
    // Ignore repeated taps while the confirmation is being persisted.
    if (HandoffStage.USER_CONFIRMED_SENT in session.completedStages) return
    _handoffSession.update {
      it?.copy(completedStages = it.completedStages + HandoffStage.USER_CONFIRMED_SENT)
    }
    viewModelScope.launch {
      session.scheduleId?.let { schedulerRepo.markTriggered(it, System.currentTimeMillis()) }
      historyRepo.logEvent(
        projectId = session.project?.id,
        eventType = ActivityEventType.HANDOFF,
        title = "Manually sent by user in ChatGPT",
        details = session.messageTitle,
        handoffStage = HandoffStage.USER_CONFIRMED_SENT,
        status = "CONFIRMED_SENT",
      )
      _handoffSession.value = null
    }
  }

  // Scheduler operations
  fun saveSchedule(schedule: FollowUpSchedule) {
    viewModelScope.launch {
      schedulerRepo.saveSchedule(schedule)
      WorkScheduler.scheduleBackgroundWorkers(getApplication())
      historyRepo.logEvent(
        projectId = schedule.projectId,
        eventType = ActivityEventType.SCHEDULER,
        title = if (schedule.enabled) "Schedule saved & active" else "Schedule disabled",
        details = "Every ${schedule.intervalMinutes} min • Max ${schedule.maxRepetitions}x",
        status = "INFO",
      )
      _toastEvents.tryEmit("Schedule updated")
    }
  }

  fun togglePauseSchedule(schedule: FollowUpSchedule) {
    viewModelScope.launch {
      schedulerRepo.setPaused(schedule.id, !schedule.isPaused)
    }
  }

  fun resetScheduleCounter(scheduleId: Long) {
    viewModelScope.launch {
      schedulerRepo.resetCounter(scheduleId)
      _toastEvents.tryEmit("Counter reset to 0")
    }
  }

  fun deleteSchedule(scheduleId: Long) {
    viewModelScope.launch {
      schedulerRepo.deleteSchedule(scheduleId)
      _toastEvents.tryEmit("Schedule deleted")
    }
  }

  fun triggerReminderNow(schedule: FollowUpSchedule) {
    viewModelScope.launch {
      val now = System.currentTimeMillis()
      val effectiveId =
        if (schedule.id == 0L) schedulerRepo.saveSchedule(schedule) else schedule.id
      val project = projectRepo.getById(schedule.projectId)
      val msg = messageRepo.getById(schedule.messageId) ?: messageRepo.getDefaultOrFirst()
      if (msg != null) {
        schedulerRepo.markReminderPrepared(effectiveId, now)
        historyRepo.logEvent(
          projectId = schedule.projectId,
          eventType = ActivityEventType.SCHEDULER,
          title = "Scheduled follow-up prepared",
          details = "${msg.title} for ${project?.name ?: "project"} — ready for handoff",
          handoffStage = HandoffStage.PREPARED,
          status = "PREPARED",
        )
        NotificationHelper.showNotification(
          context = getApplication(),
          channelId = NotificationHelper.CHANNEL_SCHEDULER,
          notificationId = (effectiveId * 100 + 7).toInt(),
          title = "Follow-up Ready: ${project?.name ?: "Project"}",
          body = "Tap to copy/share '${msg.title}' and open ChatGPT",
          projectId = project?.id,
          messageId = msg.id,
          scheduleId = effectiveId,
        )
        startHandoff(msg, scheduleId = effectiveId)
      }
    }
  }

  // GitHub Auth & Actions Details
  fun connectWithPat(rawToken: String) {
    viewModelScope.launch {
      _isTestingConnection.value = true
      _connectionActionStatus.value = null
      val res = gitHubRepo.verifyAndSavePat(rawToken)
      _isTestingConnection.value = false
      res.fold(
        onSuccess = { user ->
          _connectionActionStatus.value = "Connected as ${user.login}"
          historyRepo.logEvent(
            eventType = ActivityEventType.SECURITY,
            title = "GitHub token connected",
            details = "Authenticated as ${user.login} (${user.scopes.joinToString(", ")})",
            status = "SUCCESS",
          )
          refreshActiveProjectFromGitHub(logEvent = false)
        },
        onFailure = { err ->
          _connectionActionStatus.value = err.message
        },
      )
    }
  }

  fun testGitHubConnection() {
    viewModelScope.launch {
      _isTestingConnection.value = true
      _connectionActionStatus.value = null
      val res = gitHubRepo.testCurrentConnection()
      _isTestingConnection.value = false
      res.fold(
        onSuccess = { user ->
          _connectionActionStatus.value = "Verified: @${user.login}"
        },
        onFailure = { err ->
          _connectionActionStatus.value = err.message
        },
      )
    }
  }

  fun startDeviceOAuth(clientId: String) {
    viewModelScope.launch {
      _deviceOAuthState.value = DeviceOAuthUiState(isLoading = true)
      val res = gitHubRepo.startDeviceOAuthFlow(clientId)
      res.fold(
        onSuccess = { dto ->
          _deviceOAuthState.value =
            DeviceOAuthUiState(
              isLoading = false,
              deviceCode = dto,
              statusMessage = stringsFor(preferences.value.language).oauthEnterCodeAt.format(dto.userCode, dto.verificationUri),
            )
        },
        onFailure = { err ->
          _deviceOAuthState.value =
            DeviceOAuthUiState(isLoading = false, errorMessage = err.message)
        },
      )
    }
  }

  fun pollDeviceOAuth(clientId: String) {
    val deviceCode = _deviceOAuthState.value.deviceCode?.deviceCode ?: return
    viewModelScope.launch {
      _deviceOAuthState.update { it.copy(isLoading = true, errorMessage = null) }
      val res = gitHubRepo.pollDeviceOAuthToken(clientId, deviceCode)
      res.fold(
        onSuccess = { dto ->
          if (!dto.accessToken.isNullOrBlank()) {
            _deviceOAuthState.value =
              DeviceOAuthUiState(isLoading = false, statusMessage = stringsFor(preferences.value.language).oauthConnected)
            historyRepo.logEvent(
              eventType = ActivityEventType.SECURITY,
              title = "GitHub OAuth connected",
              details = "Device Flow authorized",
              status = "SUCCESS",
            )
            refreshActiveProjectFromGitHub(logEvent = false)
          } else {
            val strings = stringsFor(preferences.value.language)
            val oauthMessage = when (dto.error) {
              "authorization_pending" -> strings.oauthWaitingApproval
              "slow_down" -> strings.oauthSlowDown
              "expired_token" -> strings.oauthExpired
              "access_denied" -> strings.oauthDenied
              else -> dto.errorDescription ?: dto.error ?: strings.oauthPendingFallback
            }
            _deviceOAuthState.update {
              it.copy(
                isLoading = false,
                statusMessage = if (dto.error == "authorization_pending" || dto.error == "slow_down") oauthMessage else null,
                errorMessage = if (dto.error == "authorization_pending" || dto.error == "slow_down") null else oauthMessage,
                deviceCode = if (dto.error == "expired_token" || dto.error == "access_denied") null else it.deviceCode,
              )
            }
          }
        },
        onFailure = { err ->
          _deviceOAuthState.update { it.copy(isLoading = false, errorMessage = err.message) }
        },
      )
    }
  }

  fun disconnectGitHub() {
    viewModelScope.launch {
      gitHubRepo.disconnect()
      _connectionActionStatus.value = "Disconnected & token revoked locally"
      _deviceOAuthState.value = DeviceOAuthUiState()
      historyRepo.logEvent(
        eventType = ActivityEventType.SECURITY,
        title = "GitHub disconnected",
        details = "Encrypted credentials wiped from device",
        status = "INFO",
      )
    }
  }

  fun inspectWorkflowRun(runId: Long) {
    val project = activeProject.value ?: return
    viewModelScope.launch {
      _actionsInspectState.value = ActionsInspectUiState(runId = runId, isLoadingJobs = true)
      val res = gitHubRepo.fetchRunJobs(project.repoOwner, project.repoName, runId)
      res.fold(
        onSuccess = { jobs ->
          _actionsInspectState.update { it.copy(isLoadingJobs = false, jobs = jobs) }
        },
        onFailure = { err ->
          _actionsInspectState.update {
            it.copy(isLoadingJobs = false, errorMessage = err.message)
          }
        },
      )
    }
  }

  fun loadJobLogs(jobId: Long) {
    val project = activeProject.value ?: return
    viewModelScope.launch {
      _actionsInspectState.update {
        it.copy(selectedJobId = jobId, isLoadingLogs = true, logsText = null, errorMessage = null)
      }
      val res = gitHubRepo.fetchJobLogs(project.repoOwner, project.repoName, jobId)
      res.fold(
        onSuccess = { logs ->
          _actionsInspectState.update { it.copy(isLoadingLogs = false, logsText = logs) }
        },
        onFailure = { err ->
          _actionsInspectState.update {
            it.copy(isLoadingLogs = false, errorMessage = err.message)
          }
        },
      )
    }
  }

  fun dismissActionsInspect() {
    _actionsInspectState.value = ActionsInspectUiState()
  }

  fun clearHistory() {
    viewModelScope.launch {
      historyRepo.clearAll()
      _toastEvents.tryEmit("Activity history cleared")
    }
  }

  fun resetPreferences() {
    viewModelScope.launch {
      prefsStore.resetPreferences()
      prefsStore.setOnboardingCompleted(true)
    }
  }

  companion object {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
      initializer {
        val app =
          this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as ProjectControllerApp
        val c = app.container
        MainViewModel(
          application = app,
          projectRepo = c.projectRepository,
          messageRepo = c.messageRepository,
          schedulerRepo = c.schedulerRepository,
          historyRepo = c.historyRepository,
          gitHubRepo = c.gitHubRepository,
          prefsStore = c.preferencesDataStore,
          database = c.database,
        )
      }
    }
  }
}
