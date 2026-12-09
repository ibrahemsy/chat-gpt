package com.example.data.repository

import com.example.core.security.SecureTokenStore
import com.example.core.security.TokenValidator
import com.example.data.local.AccountMetaStore
import com.example.data.local.ActivityHistoryDao
import com.example.data.local.ActivityHistoryEntity
import com.example.data.local.FollowUpMessageDao
import com.example.data.local.FollowUpMessageEntity
import com.example.data.local.ProjectDao
import com.example.data.local.ProjectEntity
import com.example.data.local.ScheduleDao
import com.example.data.local.ScheduleEntity
import com.example.data.remote.GitHubApiService
import com.example.data.remote.GitHubDeviceCodeResponseDto
import com.example.data.remote.GitHubDeviceTokenResponseDto
import com.example.data.remote.GitHubOAuthService
import com.example.domain.model.ActivityEventType
import com.example.domain.model.ActivityLogEntry
import com.example.domain.model.FollowUpMessage
import com.example.domain.model.FollowUpSchedule
import com.example.domain.model.GitHubBranch
import com.example.domain.model.GitHubCommit
import com.example.domain.model.GitHubJob
import com.example.domain.model.GitHubJobStep
import com.example.domain.model.GitHubPullRequest
import com.example.domain.model.GitHubRateLimit
import com.example.domain.model.GitHubRepoInfo
import com.example.domain.model.GitHubUserInfo
import com.example.domain.model.GitHubWorkflow
import com.example.domain.model.GitHubWorkflowRun
import com.example.domain.model.HandoffStage
import com.example.domain.model.Project
import com.example.domain.model.ProjectLiveDashboard
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import retrofit2.Response

object RepoUrlParser {
  data class ParsedRepo(val owner: String, val name: String, val url: String)

  private val SEGMENT_REGEX = Regex("^[A-Za-z0-9_.-]+$")

  fun parse(input: String): ParsedRepo? {
    val trimmed = input.trim().removeSuffix("/").removeSuffix(".git")
    if (trimmed.isEmpty()) return null

    val path =
      when {
        trimmed.startsWith("https://github.com/", ignoreCase = true) ->
          trimmed.substringAfter("github.com/")
        trimmed.startsWith("http://github.com/", ignoreCase = true) ->
          trimmed.substringAfter("github.com/")
        trimmed.startsWith("github.com/", ignoreCase = true) ->
          trimmed.substringAfter("github.com/")
        trimmed.contains("://") -> return null
        else -> trimmed
      }

    val segments = path.split("/").filter { it.isNotBlank() }
    if (segments.size < 2) return null
    val owner = segments[0]
    val repo = segments[1]
    if (!SEGMENT_REGEX.matches(owner) || !SEGMENT_REGEX.matches(repo)) return null
    return ParsedRepo(owner = owner, name = repo, url = "https://github.com/$owner/$repo")
  }
}

class ProjectRepository(private val projectDao: ProjectDao) {
  val projects: Flow<List<Project>> = projectDao.observeAll().map { list -> list.map { it.toDomain() } }

  val activeProject: Flow<Project?> = projectDao.observeActive().map { it?.toDomain() }

  suspend fun getAllOnce(): List<Project> = projectDao.getAllOnce().map { it.toDomain() }

  suspend fun getById(id: Long): Project? = projectDao.getById(id)?.toDomain()

  suspend fun saveProject(project: Project): Long {
    val existing = if (project.id != 0L) projectDao.getById(project.id) else null
    val all = projectDao.getAllOnce()
    val shouldBeActive = project.isActive || all.isEmpty()
    val entity =
      ProjectEntity.fromDomain(
        project.copy(
          isActive = shouldBeActive,
          createdAt = existing?.createdAt ?: project.createdAt,
        )
      )
    val savedId = projectDao.insert(entity)
    if (shouldBeActive) {
      projectDao.setActiveProject(if (project.id != 0L) project.id else savedId)
    }
    return if (project.id != 0L) project.id else savedId
  }

  suspend fun setActiveProject(projectId: Long) {
    projectDao.setActiveProject(projectId)
  }

  suspend fun updateDetectionState(
    projectId: Long,
    sha: String?,
    openPrCount: Int?,
    runStatus: String?,
    summary: String?,
    checkedAt: Long,
  ) {
    val current = projectDao.getById(projectId) ?: return
    projectDao.update(
      current.copy(
        lastDetectedSha = sha ?: current.lastDetectedSha,
        lastDetectedPrCount = openPrCount ?: current.lastDetectedPrCount,
        lastDetectedRunStatus = runStatus ?: current.lastDetectedRunStatus,
        lastCheckedAt = checkedAt,
        lastActivitySummary = summary ?: current.lastActivitySummary,
      )
    )
  }

  suspend fun deleteProject(projectId: Long) {
    val wasActive = projectDao.getById(projectId)?.isActive == true
    projectDao.deleteById(projectId)
    if (wasActive) {
      val remaining = projectDao.getAllOnce()
      if (remaining.isNotEmpty()) {
        projectDao.setActiveProject(remaining.first().id)
      }
    }
  }
}

class MessageRepository(private val messageDao: FollowUpMessageDao) {
  val messages: Flow<List<FollowUpMessage>> =
    messageDao.observeAll().map { list -> list.map { it.toDomain() } }

  suspend fun getAllOnce(): List<FollowUpMessage> = messageDao.getAllOnce().map { it.toDomain() }

  suspend fun getById(id: Long): FollowUpMessage? = messageDao.getById(id)?.toDomain()

  suspend fun getDefaultOrFirst(): FollowUpMessage? =
    (messageDao.getDefaultOnce() ?: messageDao.getAllOnce().firstOrNull())?.toDomain()

  suspend fun saveMessage(message: FollowUpMessage): Long {
    val now = System.currentTimeMillis()
    val entity =
      FollowUpMessageEntity.fromDomain(
        message.copy(
          updatedAt = now,
          createdAt = if (message.id == 0L) now else message.createdAt,
        )
      )
    val id = messageDao.insert(entity)
    val finalId = if (message.id != 0L) message.id else id
    if (message.isDefault) {
      messageDao.setDefaultMessage(finalId, now)
    }
    return finalId
  }

  suspend fun setDefaultMessage(id: Long) {
    messageDao.setDefaultMessage(id, System.currentTimeMillis())
  }

  suspend fun duplicateMessage(id: Long, copySuffix: String = "(Copy)"): Long? {
    val original = messageDao.getById(id) ?: return null
    val now = System.currentTimeMillis()
    return messageDao.insert(
      original.copy(
        id = 0,
        title = "${original.title} $copySuffix",
        isDefault = false,
        usageCount = 0,
        createdAt = now,
        updatedAt = now,
      )
    )
  }

  suspend fun recordUsage(id: Long) {
    messageDao.incrementUsage(id, System.currentTimeMillis())
  }

  suspend fun deleteMessage(id: Long) {
    val target = messageDao.getById(id) ?: return
    messageDao.deleteById(id)
    if (target.isDefault) {
      val next = messageDao.getAllOnce().firstOrNull()
      if (next != null) {
        messageDao.setDefaultMessage(next.id, System.currentTimeMillis())
      }
    }
  }
}

class SchedulerRepository(private val scheduleDao: ScheduleDao) {
  val schedules: Flow<List<FollowUpSchedule>> =
    scheduleDao.observeAll().map { list -> list.map { it.toDomain() } }

  suspend fun getAllOnce(): List<FollowUpSchedule> = scheduleDao.getAllOnce().map { it.toDomain() }

  suspend fun getForProject(projectId: Long): FollowUpSchedule? =
    scheduleDao.getByProjectId(projectId)?.toDomain()

  suspend fun saveSchedule(schedule: FollowUpSchedule): Long {
    val now = System.currentTimeMillis()
    val nextRun =
      if (schedule.enabled && !schedule.isPaused) {
        schedule.nextRunAt ?: (now + schedule.intervalMinutes * 60_000L)
      } else {
        null
      }
    return scheduleDao.upsert(
      ScheduleEntity.fromDomain(schedule.copy(nextRunAt = nextRun, updatedAt = now))
    )
  }

  suspend fun setPaused(id: Long, paused: Boolean) {
    val current = scheduleDao.getById(id) ?: return
    val now = System.currentTimeMillis()
    val nextRun =
      if (!paused && current.enabled) {
        now + current.intervalMinutes * 60_000L
      } else {
        current.nextRunAt
      }
    scheduleDao.upsert(current.copy(isPaused = paused, nextRunAt = nextRun, updatedAt = now))
  }

  /**
   * A reminder being prepared is not a completed follow-up: the user still has
   * to send it in ChatGPT. Move the next reminder forward without consuming a
   * repetition. Repetitions are reserved for an explicitly confirmed send.
   */
  suspend fun markReminderPrepared(id: Long, now: Long) {
    val current = scheduleDao.getById(id) ?: return
    val nextRun =
      if (current.enabled && !current.isPaused) {
        now + current.intervalMinutes.coerceAtLeast(1) * 60_000L
      } else {
        null
      }
    scheduleDao.upsert(current.copy(nextRunAt = nextRun, updatedAt = now))
  }

  suspend fun markTriggered(id: Long, now: Long) {
    val current = scheduleDao.getById(id) ?: return
    val newCount = current.completedRepetitions + 1
    val reachedLimit = current.maxRepetitions > 0 && newCount >= current.maxRepetitions
    val stillEnabled = current.enabled && !reachedLimit
    val nextRun = if (stillEnabled && !current.isPaused) now + current.intervalMinutes.coerceAtLeast(1) * 60_000L else null
    scheduleDao.upsert(
      current.copy(
        completedRepetitions = newCount,
        enabled = stillEnabled,
        lastRunAt = now,
        nextRunAt = nextRun,
        updatedAt = now,
      )
    )
  }

  suspend fun resetCounter(id: Long) {
    val current = scheduleDao.getById(id) ?: return
    scheduleDao.upsert(current.copy(completedRepetitions = 0, updatedAt = System.currentTimeMillis()))
  }

  suspend fun deleteSchedule(id: Long) {
    scheduleDao.deleteById(id)
  }
}

class HistoryRepository(private val historyDao: ActivityHistoryDao) {
  val recentHistory: Flow<List<ActivityLogEntry>> =
    historyDao.observeRecent().map { list -> list.map { it.toDomain() } }

  fun observeForProject(projectId: Long): Flow<List<ActivityLogEntry>> =
    historyDao.observeByProject(projectId).map { list -> list.map { it.toDomain() } }

  suspend fun logEvent(
    projectId: Long? = null,
    eventType: ActivityEventType,
    title: String,
    details: String,
    handoffStage: HandoffStage? = null,
    status: String = "INFO",
  ): Long {
    return historyDao.insert(
      ActivityHistoryEntity.fromDomain(
        ActivityLogEntry(
          projectId = projectId,
          eventType = eventType,
          title = title,
          details = details,
          handoffStage = handoffStage,
          status = status,
          timestamp = System.currentTimeMillis(),
        )
      )
    )
  }

  suspend fun clearAll() {
    historyDao.clearAll()
  }
}

class GitHubRepository(
  private val api: GitHubApiService,
  private val oauthApi: GitHubOAuthService,
  private val tokenStore: SecureTokenStore,
  private val prefs: AccountMetaStore,
) {
  @Volatile private var lastKnownRateLimit: GitHubRateLimit? = null

  fun hasToken(): Boolean = tokenStore.hasGitHubToken()

  fun maskedToken(): String = TokenValidator.maskToken(tokenStore.getGitHubToken())

  fun isHardwareEncrypted(): Boolean = tokenStore.isHardwareBackedOrEncrypted()

  suspend fun verifyAndSavePat(rawToken: String): Result<GitHubUserInfo> {
    val validation = TokenValidator.validateGitHubToken(rawToken)
    if (!validation.isValid) {
      return Result.failure(IllegalArgumentException("Invalid token format (${validation.errorKey})"))
    }
    val previous = tokenStore.getGitHubToken()
    return try {
      // Credential storage can fail when AndroidKeyStore is unavailable; keep that
      // failure inside Result so the UI can report it without crashing the screen.
      tokenStore.saveGitHubToken(rawToken.trim())
      val response = api.getAuthenticatedUser()
      if (response.isSuccessful && response.body() != null) {
        val dto = response.body()!!
        val scopesHeader = response.headers()["X-OAuth-Scopes"] ?: "fine-grained"
        val scopes =
          scopesHeader.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        prefs.saveGitHubAccountMeta(
          username = dto.login,
          avatarUrl = dto.avatarUrl,
          authMethod = "Personal Access Token",
          scopes = scopes.joinToString(", "),
        )
        Result.success(
          GitHubUserInfo(
            login = dto.login,
            name = dto.name,
            avatarUrl = dto.avatarUrl,
            htmlUrl = dto.htmlUrl,
            scopes = scopes,
          )
        )
      } else {
        restorePreviousToken(previous)
        Result.failure(Exception(formatHttpError(response)))
      }
    } catch (e: Exception) {
      restorePreviousToken(previous)
      Result.failure(Exception(TokenValidator.sanitizeForLog(e.message ?: "Connection failed")))
    }
  }

  suspend fun testCurrentConnection(): Result<GitHubUserInfo> {
    if (!tokenStore.hasGitHubToken()) {
      return Result.failure(IllegalStateException("No GitHub token stored"))
    }
    return try {
      val response = api.getAuthenticatedUser()
      if (response.isSuccessful && response.body() != null) {
        val dto = response.body()!!
        val scopesHeader = response.headers()["X-OAuth-Scopes"] ?: "fine-grained"
        val scopes = scopesHeader.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        prefs.saveGitHubAccountMeta(
          username = dto.login,
          avatarUrl = dto.avatarUrl,
          authMethod = "Connected",
          scopes = scopes.joinToString(", "),
        )
        Result.success(
          GitHubUserInfo(
            login = dto.login,
            name = dto.name,
            avatarUrl = dto.avatarUrl,
            htmlUrl = dto.htmlUrl,
            scopes = scopes,
          )
        )
      } else {
        Result.failure(Exception(formatHttpError(response)))
      }
    } catch (e: Exception) {
      Result.failure(Exception(TokenValidator.sanitizeForLog(e.message ?: "Network error")))
    }
  }

  suspend fun startDeviceOAuthFlow(clientId: String): Result<GitHubDeviceCodeResponseDto> {
    val cleanId = clientId.trim()
    if (cleanId.isEmpty()) {
      return Result.failure(IllegalArgumentException("GitHub OAuth Client ID is required"))
    }
    return try {
      val resp = oauthApi.requestDeviceCode(clientId = cleanId)
      if (resp.isSuccessful && resp.body() != null && resp.body()!!.deviceCode.isNotEmpty()) {
        Result.success(resp.body()!!)
      } else {
        Result.failure(Exception(formatHttpError(resp)))
      }
    } catch (e: Exception) {
      Result.failure(Exception(TokenValidator.sanitizeForLog(e.message ?: "OAuth request failed")))
    }
  }

  suspend fun pollDeviceOAuthToken(
    clientId: String,
    deviceCode: String,
  ): Result<GitHubDeviceTokenResponseDto> {
    return try {
      val resp = oauthApi.pollDeviceToken(clientId = clientId.trim(), deviceCode = deviceCode)
      val body = resp.body()
      if (!resp.isSuccessful || body == null) {
        return Result.failure(Exception(formatHttpError(resp)))
      }

      val token = body.accessToken
      if (token.isNullOrBlank()) {
        // Device Flow may return authorization_pending / slow_down while the
        // user is still approving the request. Keep the polling state intact.
        return Result.success(body)
      }

      val previous = tokenStore.getGitHubToken()
      try {
        tokenStore.saveGitHubToken(token)
        val userRes = api.getAuthenticatedUser()
        val user = userRes.body()
        if (!userRes.isSuccessful || user == null || user.login.isBlank()) {
          restorePreviousToken(previous)
          return Result.failure(
            Exception("GitHub issued a token but account verification failed (HTTP ${userRes.code()}).")
          )
        }
        prefs.saveGitHubAccountMeta(
          username = user.login,
          avatarUrl = user.avatarUrl,
          authMethod = "GitHub OAuth Device Flow",
          scopes = body.scope ?: "public_repo, read:user",
        )
        Result.success(body)
      } catch (e: Exception) {
        restorePreviousToken(previous)
        throw e
      }
    } catch (e: Exception) {
      Result.failure(Exception(TokenValidator.sanitizeForLog(e.message ?: "OAuth poll failed")))
    }
  }

  suspend fun disconnect() {
    tokenStore.clearGitHubToken()
    prefs.saveGitHubAccountMeta(username = null, avatarUrl = null, authMethod = null, scopes = null)
  }

  suspend fun fetchProjectDashboard(owner: String, repo: String): Result<ProjectLiveDashboard> {
    val rlSnapshot = lastKnownRateLimit
    val nowSeconds = System.currentTimeMillis() / 1000L
    if (rlSnapshot != null && rlSnapshot.remaining <= 1 && rlSnapshot.resetEpochSeconds > nowSeconds) {
      val waitMinutes = ((rlSnapshot.resetEpochSeconds - nowSeconds) / 60L).coerceAtLeast(1L)
      return Result.failure(
        Exception(
          "GitHub free API rate limit reached (${rlSnapshot.remaining}/${rlSnapshot.limit}). Resets in ~$waitMinutes min (or connect a free GitHub PAT for 5,000 req/hr)."
        )
      )
    }
    return try {
      val repoResp = api.getRepository(owner, repo)
      if (!repoResp.isSuccessful || repoResp.body() == null) {
        parseRateLimit(repoResp)?.let { lastKnownRateLimit = it }
        return Result.failure(Exception(formatHttpError(repoResp)))
      }
      val rateLimit = parseRateLimit(repoResp)
      if (rateLimit != null) lastKnownRateLimit = rateLimit
      val repoDto = repoResp.body()!!
      val repoInfo =
        GitHubRepoInfo(
          fullName = repoDto.fullName,
          name = repoDto.name,
          ownerLogin = repoDto.owner?.login ?: owner,
          description = repoDto.description,
          htmlUrl = repoDto.htmlUrl,
          defaultBranch = repoDto.defaultBranch,
          isPrivate = repoDto.isPrivate,
          stargazersCount = repoDto.stargazersCount,
          forksCount = repoDto.forksCount,
          openIssuesCount = repoDto.openIssuesCount,
          licenseName = repoDto.license?.spdxId ?: repoDto.license?.name,
          pushedAt = repoDto.pushedAt,
          updatedAt = repoDto.updatedAt,
        )

      val branchesResp = runCatching { api.getBranches(owner, repo) }.getOrNull()
      val branches =
        branchesResp?.body()?.map {
          GitHubBranch(name = it.name, commitSha = it.commit.sha, isProtected = it.isProtected)
        } ?: emptyList()

      val commitsResp = runCatching { api.getCommits(owner, repo) }.getOrNull()
      val commits =
        commitsResp?.body()?.map { item ->
          GitHubCommit(
            sha = item.sha,
            shortSha = item.sha.take(7),
            message = item.commit.message,
            authorName = item.commit.author?.name ?: "Unknown",
            authorDate = item.commit.author?.date,
            htmlUrl = item.htmlUrl,
          )
        } ?: emptyList()

      val prsResp = runCatching { api.getPullRequests(owner, repo, state = "all") }.getOrNull()
      val pullRequests =
        prsResp?.body()?.map { pr ->
          GitHubPullRequest(
            number = pr.number,
            title = pr.title,
            state = pr.state,
            isDraft = pr.draft,
            authorLogin = pr.user?.login ?: "unknown",
            headBranch = pr.head?.ref ?: "",
            baseBranch = pr.base?.ref ?: "",
            body = pr.body,
            updatedAt = pr.updatedAt,
            createdAt = pr.createdAt,
            htmlUrl = pr.htmlUrl,
            merged = pr.mergedAt != null,
          )
        } ?: emptyList()

      val workflowsResp = runCatching { api.getWorkflows(owner, repo) }.getOrNull()
      val workflows =
        workflowsResp?.body()?.workflows?.map { wf ->
          GitHubWorkflow(
            id = wf.id,
            name = wf.name,
            path = wf.path,
            state = wf.state,
            htmlUrl = wf.htmlUrl,
          )
        } ?: emptyList()

      val runsResp = runCatching { api.getWorkflowRuns(owner, repo) }.getOrNull()
      val runs =
        runsResp?.body()?.workflowRuns?.map { r ->
          GitHubWorkflowRun(
            id = r.id,
            name = r.name ?: "Workflow #${r.runNumber}",
            status = r.status ?: "unknown",
            conclusion = r.conclusion,
            headBranch = r.headBranch,
            headSha = r.headSha,
            event = r.event,
            runNumber = r.runNumber,
            createdAt = r.createdAt,
            updatedAt = r.updatedAt,
            htmlUrl = r.htmlUrl,
          )
        } ?: emptyList()

      val finalRateLimit = parseRateLimit(runsResp) ?: parseRateLimit(commitsResp) ?: rateLimit
      if (finalRateLimit != null) lastKnownRateLimit = finalRateLimit

      val openPrCount = pullRequests.count { it.state.equals("open", ignoreCase = true) }
      val latestRun = runs.firstOrNull()
      val lastSuccessfulRun =
        runs.firstOrNull {
          it.status == "completed" && it.conclusion.equals("success", ignoreCase = true)
        }

      Result.success(
        ProjectLiveDashboard(
          repoInfo = repoInfo,
          branches = branches,
          latestCommit = commits.firstOrNull(),
          commits = commits,
          openPrCount = openPrCount,
          pullRequests = pullRequests,
          latestRun = latestRun,
          lastSuccessfulRun = lastSuccessfulRun,
          runs = runs,
          workflows = workflows,
          fetchedAt = System.currentTimeMillis(),
          rateLimit = finalRateLimit,
          isLoading = false,
          errorMessage = null,
        )
      )
    } catch (e: IOException) {
      Result.failure(Exception("Network unavailable or timed out: ${e.localizedMessage ?: ""}"))
    } catch (e: Exception) {
      Result.failure(Exception(TokenValidator.sanitizeForLog(e.message ?: "GitHub sync error")))
    }
  }

  suspend fun fetchRunJobs(owner: String, repo: String, runId: Long): Result<List<GitHubJob>> {
    return try {
      val resp = api.getWorkflowRunJobs(owner, repo, runId)
      if (resp.isSuccessful && resp.body() != null) {
        val jobs =
          resp.body()!!.jobs.map { job ->
            GitHubJob(
              id = job.id,
              name = job.name,
              status = job.status,
              conclusion = job.conclusion,
              startedAt = job.startedAt,
              completedAt = job.completedAt,
              steps =
                job.steps.map { step ->
                  GitHubJobStep(
                    name = step.name,
                    status = step.status,
                    conclusion = step.conclusion,
                    number = step.number,
                  )
                },
            )
          }
        Result.success(jobs)
      } else {
        Result.failure(Exception(formatHttpError(resp)))
      }
    } catch (e: Exception) {
      Result.failure(Exception(TokenValidator.sanitizeForLog(e.message ?: "Failed to load jobs")))
    }
  }

  suspend fun fetchJobLogs(owner: String, repo: String, jobId: Long): Result<String> {
    return try {
      val resp = api.getJobLogs(owner, repo, jobId)
      if (resp.isSuccessful && resp.body() != null) {
        val raw = resp.body()!!.string()
        val truncated =
          if (raw.length > 24_000) raw.takeLast(24_000) else raw
        Result.success(truncated)
      } else if (resp.code() == 403 || resp.code() == 401) {
        Result.failure(
          Exception(
            "Logs require GitHub Actions read permissions (HTTP ${resp.code()}). Connect a token with Actions:Read."
          )
        )
      } else if (resp.code() == 404 || resp.code() == 410) {
        Result.failure(Exception("Workflow logs are unavailable or expired (HTTP ${resp.code()})."))
      } else {
        Result.failure(Exception(formatHttpError(resp)))
      }
    } catch (e: Exception) {
      Result.failure(Exception(TokenValidator.sanitizeForLog(e.message ?: "Failed to fetch logs")))
    }
  }

  private fun restorePreviousToken(previous: String?) {
    // Restoration is best-effort: a broken/unavailable Keystore must not turn an
    // authentication error into an uncaught exception on the UI coroutine.
    runCatching {
      if (previous.isNullOrBlank()) tokenStore.clearGitHubToken()
      else tokenStore.saveGitHubToken(previous)
    }
  }

  private fun <T> parseRateLimit(response: Response<T>?): GitHubRateLimit? {
    if (response == null) return null
    val limit = response.headers()["X-RateLimit-Limit"]?.toIntOrNull() ?: return null
    val remaining = response.headers()["X-RateLimit-Remaining"]?.toIntOrNull() ?: return null
    val reset = response.headers()["X-RateLimit-Reset"]?.toLongOrNull() ?: 0L
    return GitHubRateLimit(limit = limit, remaining = remaining, resetEpochSeconds = reset)
  }

  private fun <T> formatHttpError(response: Response<T>): String {
    val code = response.code()
    return when (code) {
      401 -> "GitHub authentication failed (401). Please verify or reconnect your token."
      403 -> {
        val rem = response.headers()["X-RateLimit-Remaining"]
        if (rem == "0") "GitHub API rate limit reached (403). Please wait before retrying."
        else "Access forbidden (403). Token may lack required read permissions."
      }
      404 -> "Repository or resource not found (404). If private, connect a GitHub token."
      else -> "GitHub API error (HTTP $code)"
    }
  }
}
