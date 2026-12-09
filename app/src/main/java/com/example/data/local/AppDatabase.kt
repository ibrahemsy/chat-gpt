package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
  entities =
    [
      ProjectEntity::class,
      FollowUpMessageEntity::class,
      ScheduleEntity::class,
      ActivityHistoryEntity::class,
    ],
  version = 1,
  exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun projectDao(): ProjectDao

  abstract fun messageDao(): FollowUpMessageDao

  abstract fun scheduleDao(): ScheduleDao

  abstract fun historyDao(): ActivityHistoryDao

  companion object {
    const val REQUIRED_DEFAULT_ARABIC_MESSAGE =
      "تابع العمل واستكمل المشروع وسلمني التطبيق جاهز للعمل و النشر"

    fun create(context: Context, inMemory: Boolean = false): AppDatabase {
      val builder =
        if (inMemory) {
          Room.inMemoryDatabaseBuilder(context.applicationContext, AppDatabase::class.java)
            .allowMainThreadQueries()
        } else {
          Room.databaseBuilder(
            context.applicationContext,
            AppDatabase::class.java,
            "chatgpt_project_controller.db",
          )
        }
      return builder.build()
    }

    suspend fun ensureSeeded(db: AppDatabase) {
      val msgDao = db.messageDao()
      val existingMessages = msgDao.getAllOnce()
      val now = System.currentTimeMillis()
      val defaultMsgId: Long =
        if (existingMessages.isEmpty()) {
          val id1 =
            msgDao.insert(
              FollowUpMessageEntity(
                title = "استكمال وتسليم المشروع (الافتراضي)",
                content = REQUIRED_DEFAULT_ARABIC_MESSAGE,
                isDefault = true,
                category = "Default",
                usageCount = 0,
                createdAt = now,
                updatedAt = now,
              )
            )
          msgDao.insert(
            FollowUpMessageEntity(
              title = "PR & CI Failures Review",
              content =
                "راجع طلبات السحب المفتوحة وأخطاء GitHub Actions، أصلح أي فشل في البناء أو الاختبارات، ثم أعطني ملخصاً بالتغييرات.",
              isDefault = false,
              category = "CI/CD",
              usageCount = 0,
              createdAt = now,
              updatedAt = now,
            )
          )
          msgDao.insert(
            FollowUpMessageEntity(
              title = "Release & QA Checklist",
              content =
                "Continue implementation, resolve any remaining edge cases, verify tests pass cleanly, and summarize the release-ready status.",
              isDefault = false,
              category = "Release",
              usageCount = 0,
              createdAt = now,
              updatedAt = now,
            )
          )
          id1
        } else {
          existingMessages.firstOrNull { it.isDefault }?.id ?: existingMessages.first().id
        }

      val projDao = db.projectDao()
      if (projDao.getAllOnce().isEmpty()) {
        projDao.insert(
          ProjectEntity(
            name = "METRA 2027",
            repoOwner = "gfa437926-tech",
            repoName = "metra2027",
            repoUrl = "https://github.com/gfa437926-tech/metra2027",
            description = "Monitored GitHub repository (read-only monitoring)",
            selectedMessageId = defaultMsgId,
            monitoringEnabled = true,
            pollingIntervalMinutes = 30,
            notifyFailedActions = true,
            notifyNewCommits = true,
            notifyNewPrs = true,
            notifyPrStatus = true,
            notifyScheduler = true,
            notifyConnectionIssues = true,
            lastDetectedSha = null,
            lastDetectedPrCount = null,
            lastDetectedRunStatus = null,
            lastCheckedAt = null,
            lastActivitySummary = null,
            isActive = true,
            createdAt = now,
          )
        )
      }
    }
  }
}
