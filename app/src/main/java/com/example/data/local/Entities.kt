package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.ActivityEventType
import com.example.domain.model.ActivityLogEntry
import com.example.domain.model.FollowUpMessage
import com.example.domain.model.FollowUpSchedule
import com.example.domain.model.HandoffStage
import com.example.domain.model.Project

@Entity(tableName = "projects")
data class ProjectEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val repoOwner: String,
  val repoName: String,
  val repoUrl: String,
  val description: String,
  val selectedMessageId: Long?,
  val monitoringEnabled: Boolean,
  val pollingIntervalMinutes: Int,
  val notifyFailedActions: Boolean,
  val notifyNewCommits: Boolean,
  val notifyNewPrs: Boolean,
  val notifyPrStatus: Boolean,
  val notifyScheduler: Boolean,
  val notifyConnectionIssues: Boolean,
  val lastDetectedSha: String?,
  val lastDetectedPrCount: Int?,
  val lastDetectedRunStatus: String?,
  val lastCheckedAt: Long?,
  val lastActivitySummary: String?,
  val isActive: Boolean,
  val createdAt: Long,
) {
  fun toDomain(): Project =
    Project(
      id = id,
      name = name,
      repoOwner = repoOwner,
      repoName = repoName,
      repoUrl = repoUrl,
      description = description,
      selectedMessageId = selectedMessageId,
      monitoringEnabled = monitoringEnabled,
      pollingIntervalMinutes = pollingIntervalMinutes,
      notifyFailedActions = notifyFailedActions,
      notifyNewCommits = notifyNewCommits,
      notifyNewPrs = notifyNewPrs,
      notifyPrStatus = notifyPrStatus,
      notifyScheduler = notifyScheduler,
      notifyConnectionIssues = notifyConnectionIssues,
      lastDetectedSha = lastDetectedSha,
      lastDetectedPrCount = lastDetectedPrCount,
      lastDetectedRunStatus = lastDetectedRunStatus,
      lastCheckedAt = lastCheckedAt,
      lastActivitySummary = lastActivitySummary,
      isActive = isActive,
      createdAt = createdAt,
    )

  companion object {
    fun fromDomain(p: Project): ProjectEntity =
      ProjectEntity(
        id = p.id,
        name = p.name,
        repoOwner = p.repoOwner,
        repoName = p.repoName,
        repoUrl = p.repoUrl,
        description = p.description,
        selectedMessageId = p.selectedMessageId,
        monitoringEnabled = p.monitoringEnabled,
        pollingIntervalMinutes = p.pollingIntervalMinutes,
        notifyFailedActions = p.notifyFailedActions,
        notifyNewCommits = p.notifyNewCommits,
        notifyNewPrs = p.notifyNewPrs,
        notifyPrStatus = p.notifyPrStatus,
        notifyScheduler = p.notifyScheduler,
        notifyConnectionIssues = p.notifyConnectionIssues,
        lastDetectedSha = p.lastDetectedSha,
        lastDetectedPrCount = p.lastDetectedPrCount,
        lastDetectedRunStatus = p.lastDetectedRunStatus,
        lastCheckedAt = p.lastCheckedAt,
        lastActivitySummary = p.lastActivitySummary,
        isActive = p.isActive,
        createdAt = p.createdAt,
      )
  }
}

@Entity(tableName = "follow_up_messages")
data class FollowUpMessageEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val title: String,
  val content: String,
  val isDefault: Boolean,
  val category: String,
  val usageCount: Int,
  val createdAt: Long,
  val updatedAt: Long,
) {
  fun toDomain(): FollowUpMessage =
    FollowUpMessage(
      id = id,
      title = title,
      content = content,
      isDefault = isDefault,
      category = category,
      usageCount = usageCount,
      createdAt = createdAt,
      updatedAt = updatedAt,
    )

  companion object {
    fun fromDomain(m: FollowUpMessage): FollowUpMessageEntity =
      FollowUpMessageEntity(
        id = m.id,
        title = m.title,
        content = m.content,
        isDefault = m.isDefault,
        category = m.category,
        usageCount = m.usageCount,
        createdAt = m.createdAt,
        updatedAt = m.updatedAt,
      )
  }
}

@Entity(tableName = "follow_up_schedules")
data class ScheduleEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val projectId: Long,
  val messageId: Long,
  val enabled: Boolean,
  val isPaused: Boolean,
  val intervalMinutes: Int,
  val maxRepetitions: Int,
  val completedRepetitions: Int,
  val startHour: Int,
  val startMinute: Int,
  val stopHour: Int,
  val stopMinute: Int,
  val nextRunAt: Long?,
  val lastRunAt: Long?,
  val updatedAt: Long,
) {
  fun toDomain(): FollowUpSchedule =
    FollowUpSchedule(
      id = id,
      projectId = projectId,
      messageId = messageId,
      enabled = enabled,
      isPaused = isPaused,
      intervalMinutes = intervalMinutes,
      maxRepetitions = maxRepetitions,
      completedRepetitions = completedRepetitions,
      startHour = startHour,
      startMinute = startMinute,
      stopHour = stopHour,
      stopMinute = stopMinute,
      nextRunAt = nextRunAt,
      lastRunAt = lastRunAt,
      updatedAt = updatedAt,
    )

  companion object {
    fun fromDomain(s: FollowUpSchedule): ScheduleEntity =
      ScheduleEntity(
        id = s.id,
        projectId = s.projectId,
        messageId = s.messageId,
        enabled = s.enabled,
        isPaused = s.isPaused,
        intervalMinutes = s.intervalMinutes,
        maxRepetitions = s.maxRepetitions,
        completedRepetitions = s.completedRepetitions,
        startHour = s.startHour,
        startMinute = s.startMinute,
        stopHour = s.stopHour,
        stopMinute = s.stopMinute,
        nextRunAt = s.nextRunAt,
        lastRunAt = s.lastRunAt,
        updatedAt = s.updatedAt,
      )
  }
}

@Entity(tableName = "activity_history")
data class ActivityHistoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val projectId: Long?,
  val eventType: String,
  val title: String,
  val details: String,
  val handoffStage: String?,
  val status: String,
  val timestamp: Long,
) {
  fun toDomain(): ActivityLogEntry =
    ActivityLogEntry(
      id = id,
      projectId = projectId,
      eventType =
        runCatching { ActivityEventType.valueOf(eventType) }.getOrDefault(ActivityEventType.HANDOFF),
      title = title,
      details = details,
      handoffStage = handoffStage?.let { runCatching { HandoffStage.valueOf(it) }.getOrNull() },
      status = status,
      timestamp = timestamp,
    )

  companion object {
    fun fromDomain(a: ActivityLogEntry): ActivityHistoryEntity =
      ActivityHistoryEntity(
        id = a.id,
        projectId = a.projectId,
        eventType = a.eventType.name,
        title = a.title,
        details = a.details,
        handoffStage = a.handoffStage?.name,
        status = a.status,
        timestamp = a.timestamp,
      )
  }
}
