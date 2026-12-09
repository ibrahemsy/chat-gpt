package com.example.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.ProjectControllerApp
import com.example.domain.model.ActivityEventType
import com.example.domain.model.BuildStatus
import com.example.domain.model.FollowUpSchedule
import com.example.domain.model.HandoffStage
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

object ScheduleEvaluator {
  fun isWithinTimeWindow(
    hour: Int,
    minute: Int,
    startHour: Int,
    startMinute: Int,
    stopHour: Int,
    stopMinute: Int,
  ): Boolean {
    val current = hour * 60 + minute
    val start = startHour * 60 + startMinute
    val stop = stopHour * 60 + stopMinute
    return if (start <= stop) {
      current in start..stop
    } else {
      // Overnight window (e.g., 22:00 -> 06:00)
      current >= start || current <= stop
    }
  }

  fun shouldTriggerNow(
    schedule: FollowUpSchedule,
    nowMillis: Long,
    currentHour: Int,
    currentMinute: Int,
  ): Boolean {
    if (!schedule.enabled || schedule.isPaused) return false
    if (schedule.maxRepetitions > 0 && schedule.completedRepetitions >= schedule.maxRepetitions) {
      return false
    }
    if (
      !isWithinTimeWindow(
        currentHour,
        currentMinute,
        schedule.startHour,
        schedule.startMinute,
        schedule.stopHour,
        schedule.stopMinute,
      )
    ) {
      return false
    }
    val nextAt = schedule.nextRunAt ?: return true
    return nowMillis >= nextAt
  }
}

class GitHubMonitorWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    val container = (applicationContext as ProjectControllerApp).container
    val prefs = container.preferencesDataStore.preferences.first()
    val projects = container.projectRepository.getAllOnce().filter { it.monitoringEnabled }
    val now = System.currentTimeMillis()

    for (project in projects) {
      val lastCheck = project.lastCheckedAt ?: 0L
      val intervalMs = project.pollingIntervalMinutes.coerceAtLeast(15) * 60_000L
      if (lastCheck > 0L && now - lastCheck < intervalMs) continue

      val result = container.gitHubRepository.fetchProjectDashboard(project.repoOwner, project.repoName)
      result.fold(
        onSuccess = { dash ->
          val newSha = dash.latestCommit?.sha
          val newPrCount = dash.openPrCount
          val newRunStatus = dash.latestRun?.let { "${it.id}:${it.buildStatus.name}" }
          val summaryParts = mutableListOf<String>()

          if (newSha != null && project.lastDetectedSha != null && newSha != project.lastDetectedSha) {
            summaryParts.add("New commit ${dash.latestCommit.shortSha}")
            if (prefs.globalNotifyNewCommits && project.notifyNewCommits) {
              NotificationHelper.showNotification(
                context = applicationContext,
                channelId = NotificationHelper.CHANNEL_REPO,
                notificationId = (project.id * 10 + 1).toInt(),
                title = "${project.name}: New commit",
                body = "${dash.latestCommit.shortSha} — ${dash.latestCommit.message.lineSequence().firstOrNull() ?: ""}",
                projectId = project.id,
              )
            }
            container.historyRepository.logEvent(
              projectId = project.id,
              eventType = ActivityEventType.MONITORING,
              title = "New commit detected",
              details = "${dash.latestCommit.shortSha} by ${dash.latestCommit.authorName}",
              status = "SUCCESS",
            )
          }

          if (
            newPrCount != null &&
              project.lastDetectedPrCount != null &&
              newPrCount != project.lastDetectedPrCount
          ) {
            val delta = newPrCount - project.lastDetectedPrCount
            val label = if (delta > 0) "New open PR(s)" else "PR status changed"
            summaryParts.add("$label ($newPrCount open)")
            val shouldNotify =
              if (delta > 0) prefs.globalNotifyNewPrs && project.notifyNewPrs
              else prefs.globalNotifyPrStatus && project.notifyPrStatus
            if (shouldNotify) {
              NotificationHelper.showNotification(
                context = applicationContext,
                channelId = NotificationHelper.CHANNEL_REPO,
                notificationId = (project.id * 10 + 2).toInt(),
                title = "${project.name}: $label",
                body = "Open pull requests: $newPrCount",
                projectId = project.id,
              )
            }
            container.historyRepository.logEvent(
              projectId = project.id,
              eventType = ActivityEventType.MONITORING,
              title = label,
              details = "Open pull requests updated to $newPrCount",
              status = "INFO",
            )
          }

          val latestRun = dash.latestRun
          if (latestRun != null && newRunStatus != null && newRunStatus != project.lastDetectedRunStatus) {
            if (latestRun.buildStatus == BuildStatus.FAILURE) {
              summaryParts.add("Actions failed #${latestRun.runNumber}")
              if (prefs.globalNotifyFailedActions && project.notifyFailedActions) {
                NotificationHelper.showNotification(
                  context = applicationContext,
                  channelId = NotificationHelper.CHANNEL_CI,
                  notificationId = (project.id * 10 + 3).toInt(),
                  title = "${project.name}: GitHub Actions Failed",
                  body = "${latestRun.name} (#${latestRun.runNumber}) failed on ${latestRun.headBranch ?: "branch"}",
                  projectId = project.id,
                )
              }
              container.historyRepository.logEvent(
                projectId = project.id,
                eventType = ActivityEventType.MONITORING,
                title = "GitHub Actions failure",
                details = "${latestRun.name} #${latestRun.runNumber} failed",
                status = "FAILURE",
              )
            } else if (latestRun.buildStatus == BuildStatus.SUCCESS) {
              summaryParts.add("Actions succeeded #${latestRun.runNumber}")
              container.historyRepository.logEvent(
                projectId = project.id,
                eventType = ActivityEventType.MONITORING,
                title = "Build completed",
                details = "${latestRun.name} #${latestRun.runNumber} passed",
                status = "SUCCESS",
              )
            }
          }

          val summary =
            if (summaryParts.isNotEmpty()) summaryParts.joinToString(" • ")
            else "Synced (${dash.latestCommit?.shortSha ?: "no commits"})"

          container.projectRepository.updateDetectionState(
            projectId = project.id,
            sha = newSha,
            openPrCount = newPrCount,
            runStatus = newRunStatus,
            summary = summary,
            checkedAt = now,
          )
        },
        onFailure = { err ->
          if (prefs.globalNotifyConnection && project.notifyConnectionIssues) {
            NotificationHelper.showNotification(
              context = applicationContext,
              channelId = NotificationHelper.CHANNEL_CONNECTION,
              notificationId = (project.id * 10 + 4).toInt(),
              title = "${project.name}: Monitoring connection issue",
              body = err.message ?: "Unable to reach GitHub API",
              projectId = project.id,
            )
          }
          container.historyRepository.logEvent(
            projectId = project.id,
            eventType = ActivityEventType.MONITORING,
            title = "Monitoring error",
            details = err.message ?: "Connection failed",
            status = "ERROR",
          )
        },
      )
    }

    return Result.success()
  }
}

class FollowUpSchedulerWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    val container = (applicationContext as ProjectControllerApp).container
    val prefs = container.preferencesDataStore.preferences.first()
    val schedules = container.schedulerRepository.getAllOnce()
    val now = System.currentTimeMillis()
    val cal = Calendar.getInstance().apply { timeInMillis = now }
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    val minute = cal.get(Calendar.MINUTE)

    for (schedule in schedules) {
      if (!ScheduleEvaluator.shouldTriggerNow(schedule, now, hour, minute)) continue

      val project = container.projectRepository.getById(schedule.projectId) ?: continue
      val message =
        container.messageRepository.getById(schedule.messageId)
          ?: container.messageRepository.getDefaultOrFirst()
          ?: continue

      container.schedulerRepository.markReminderPrepared(schedule.id, now)
      container.historyRepository.logEvent(
        projectId = project.id,
        eventType = ActivityEventType.SCHEDULER,
        title = "Scheduled Follow-up Prepared",
        details =
          "Prepared '${message.title}' for ${project.name}. Tap notification for one-tap ChatGPT handoff.",
        handoffStage = HandoffStage.PREPARED,
        status = "PREPARED",
      )

      if (prefs.globalNotifyScheduler && project.notifyScheduler) {
        NotificationHelper.showNotification(
          context = applicationContext,
          channelId = NotificationHelper.CHANNEL_SCHEDULER,
          notificationId = (schedule.id * 100 + 7).toInt(),
          title = "Follow-up Ready: ${project.name}",
          body = "Tap to copy/share '${message.title}' and open ChatGPT",
          projectId = project.id,
          messageId = message.id,
          scheduleId = schedule.id,
        )
      }
    }

    return Result.success()
  }
}

object WorkScheduler {
  private const val WORK_MONITOR = "github_periodic_monitor"
  private const val WORK_FOLLOWUP = "followup_scheduler_check"

  fun scheduleBackgroundWorkers(context: Context, pollingIntervalMinutes: Int = 30) {
    val wm = WorkManager.getInstance(context.applicationContext)

    val monitorConstraints =
      Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
    val monitorRequest =
      PeriodicWorkRequestBuilder<GitHubMonitorWorker>(
          pollingIntervalMinutes.coerceAtLeast(15).toLong(),
          TimeUnit.MINUTES,
        )
        .setConstraints(monitorConstraints)
        .build()

    wm.enqueueUniquePeriodicWork(
      WORK_MONITOR,
      ExistingPeriodicWorkPolicy.UPDATE,
      monitorRequest,
    )

    val schedulerRequest =
      PeriodicWorkRequestBuilder<FollowUpSchedulerWorker>(15, TimeUnit.MINUTES).build()

    wm.enqueueUniquePeriodicWork(
      WORK_FOLLOWUP,
      ExistingPeriodicWorkPolicy.KEEP,
      schedulerRequest,
    )
  }
}
