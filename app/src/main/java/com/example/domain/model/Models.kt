package com.example.domain.model

enum class AppLanguage(val code: String) {
  ENGLISH("en"),
  ARABIC("ar"),
}

enum class ThemeMode {
  SYSTEM,
  LIGHT,
  DARK,
}

enum class BuildStatus {
  SUCCESS,
  FAILURE,
  RUNNING,
  PENDING,
  UNKNOWN,
}

enum class HandoffStage {
  PREPARED,
  COPIED,
  SHARED,
  CHATGPT_OPENED,
  USER_CONFIRMED_SENT,
}

enum class ActivityEventType {
  HANDOFF,
  SCHEDULER,
  MONITORING,
  GITHUB_SYNC,
  SECURITY,
}

data class Project(
  val id: Long = 0,
  val name: String,
  val repoOwner: String,
  val repoName: String,
  val repoUrl: String,
  val description: String = "",
  val selectedMessageId: Long? = null,
  val monitoringEnabled: Boolean = true,
  val pollingIntervalMinutes: Int = 30,
  val notifyFailedActions: Boolean = true,
  val notifyNewCommits: Boolean = true,
  val notifyNewPrs: Boolean = true,
  val notifyPrStatus: Boolean = true,
  val notifyScheduler: Boolean = true,
  val notifyConnectionIssues: Boolean = true,
  val lastDetectedSha: String? = null,
  val lastDetectedPrCount: Int? = null,
  val lastDetectedRunStatus: String? = null,
  val lastCheckedAt: Long? = null,
  val lastActivitySummary: String? = null,
  val isActive: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
) {
  val fullRepoName: String
    get() = "$repoOwner/$repoName"
}

data class FollowUpMessage(
  val id: Long = 0,
  val title: String,
  val content: String,
  val isDefault: Boolean = false,
  val category: String = "General",
  val usageCount: Int = 0,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

data class FollowUpSchedule(
  val id: Long = 0,
  val projectId: Long,
  val messageId: Long,
  val enabled: Boolean = false,
  val isPaused: Boolean = false,
  val intervalMinutes: Int = 60,
  val maxRepetitions: Int = 5,
  val completedRepetitions: Int = 0,
  val startHour: Int = 9,
  val startMinute: Int = 0,
  val stopHour: Int = 22,
  val stopMinute: Int = 0,
  val nextRunAt: Long? = null,
  val lastRunAt: Long? = null,
  val updatedAt: Long = System.currentTimeMillis(),
)

data class ActivityLogEntry(
  val id: Long = 0,
  val projectId: Long? = null,
  val eventType: ActivityEventType,
  val title: String,
  val details: String,
  val handoffStage: HandoffStage? = null,
  val status: String = "INFO",
  val timestamp: Long = System.currentTimeMillis(),
)

data class GitHubUserInfo(
  val login: String,
  val name: String?,
  val avatarUrl: String?,
  val htmlUrl: String,
  val scopes: List<String>,
)

data class GitHubRepoInfo(
  val fullName: String,
  val name: String,
  val ownerLogin: String,
  val description: String?,
  val htmlUrl: String,
  val defaultBranch: String,
  val isPrivate: Boolean,
  val stargazersCount: Int,
  val forksCount: Int,
  val openIssuesCount: Int,
  val licenseName: String?,
  val pushedAt: String?,
  val updatedAt: String?,
)

data class GitHubBranch(
  val name: String,
  val commitSha: String,
  val isProtected: Boolean,
)

data class GitHubCommit(
  val sha: String,
  val shortSha: String,
  val message: String,
  val authorName: String,
  val authorDate: String?,
  val htmlUrl: String,
)

data class GitHubPullRequest(
  val number: Int,
  val title: String,
  val state: String,
  val isDraft: Boolean,
  val authorLogin: String,
  val headBranch: String,
  val baseBranch: String,
  val body: String?,
  val updatedAt: String?,
  val createdAt: String?,
  val htmlUrl: String,
  val merged: Boolean = false,
)

data class GitHubWorkflow(
  val id: Long,
  val name: String,
  val path: String,
  val state: String,
  val htmlUrl: String,
)

data class GitHubWorkflowRun(
  val id: Long,
  val name: String,
  val status: String,
  val conclusion: String?,
  val headBranch: String?,
  val headSha: String?,
  val event: String?,
  val runNumber: Int,
  val createdAt: String?,
  val updatedAt: String?,
  val htmlUrl: String,
) {
  val buildStatus: BuildStatus
    get() =
      when {
        status == "in_progress" -> BuildStatus.RUNNING
        status == "queued" || status == "waiting" || status == "requested" -> BuildStatus.PENDING
        status == "completed" && conclusion == "success" -> BuildStatus.SUCCESS
        status == "completed" &&
          (conclusion == "failure" || conclusion == "timed_out" || conclusion == "cancelled") ->
          BuildStatus.FAILURE
        else -> BuildStatus.UNKNOWN
      }
}

data class GitHubJobStep(
  val name: String,
  val status: String,
  val conclusion: String?,
  val number: Int,
)

data class GitHubJob(
  val id: Long,
  val name: String,
  val status: String,
  val conclusion: String?,
  val startedAt: String?,
  val completedAt: String?,
  val steps: List<GitHubJobStep>,
)

data class GitHubRateLimit(
  val limit: Int,
  val remaining: Int,
  val resetEpochSeconds: Long,
)

data class ProjectLiveDashboard(
  val repoInfo: GitHubRepoInfo? = null,
  val branches: List<GitHubBranch> = emptyList(),
  val latestCommit: GitHubCommit? = null,
  val commits: List<GitHubCommit> = emptyList(),
  val openPrCount: Int? = null,
  val pullRequests: List<GitHubPullRequest> = emptyList(),
  val latestRun: GitHubWorkflowRun? = null,
  val lastSuccessfulRun: GitHubWorkflowRun? = null,
  val runs: List<GitHubWorkflowRun> = emptyList(),
  val workflows: List<GitHubWorkflow> = emptyList(),
  val fetchedAt: Long? = null,
  val rateLimit: GitHubRateLimit? = null,
  val isLoading: Boolean = false,
  val errorMessage: String? = null,
)

data class AppPreferences(
  val hasCompletedOnboarding: Boolean = false,
  val language: AppLanguage = AppLanguage.ENGLISH,
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val globalNotifyFailedActions: Boolean = true,
  val globalNotifyNewCommits: Boolean = true,
  val globalNotifyNewPrs: Boolean = true,
  val globalNotifyPrStatus: Boolean = true,
  val globalNotifyScheduler: Boolean = true,
  val globalNotifyConnection: Boolean = true,
  val defaultPollingIntervalMinutes: Int = 30,
  val githubUsername: String? = null,
  val githubAvatarUrl: String? = null,
  val githubAuthMethod: String? = null,
  val githubScopes: String? = null,
)

sealed interface UiResult<out T> {
  data object Idle : UiResult<Nothing>
  data object Loading : UiResult<Nothing>
  data class Success<T>(val data: T) : UiResult<T>
  data class Error(val message: String) : UiResult<Nothing>
}
