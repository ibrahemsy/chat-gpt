package com.example

import com.example.data.local.ActivityHistoryDao
import com.example.data.local.ActivityHistoryEntity
import com.example.data.local.AppDatabase
import com.example.data.local.FollowUpMessageDao
import com.example.data.local.FollowUpMessageEntity
import com.example.data.local.ProjectDao
import com.example.data.local.ProjectEntity
import com.example.data.local.ScheduleDao
import com.example.data.local.ScheduleEntity
import com.example.data.repository.HistoryRepository
import com.example.data.repository.MessageRepository
import com.example.data.repository.ProjectRepository
import com.example.data.repository.SchedulerRepository
import com.example.domain.model.ActivityEventType
import com.example.domain.model.FollowUpMessage
import com.example.domain.model.FollowUpSchedule
import com.example.domain.model.HandoffStage
import com.example.domain.model.Project
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PersistenceAndRepositoryTest {

  private class InMemoryProjectDao : ProjectDao {
    private val items = MutableStateFlow<List<ProjectEntity>>(emptyList())
    private var seq = 1L

    override fun observeAll(): Flow<List<ProjectEntity>> = items

    override suspend fun getAllOnce(): List<ProjectEntity> = items.value

    override fun observeActive(): Flow<ProjectEntity?> = items.map { it.firstOrNull { p -> p.isActive } }

    override suspend fun getById(id: Long): ProjectEntity? = items.value.firstOrNull { it.id == id }

    override suspend fun insert(entity: ProjectEntity): Long {
      val id = if (entity.id == 0L) seq++ else entity.id
      val saved = entity.copy(id = id)
      items.value = items.value.filterNot { it.id == id } + saved
      return id
    }

    override suspend fun update(entity: ProjectEntity) {
      items.value = items.value.map { if (it.id == entity.id) entity else it }
    }

    override suspend fun deleteById(id: Long) {
      items.value = items.value.filterNot { it.id == id }
    }

    override suspend fun clearActiveFlags() {
      items.value = items.value.map { it.copy(isActive = false) }
    }

    override suspend fun markActive(id: Long) {
      items.value = items.value.map { if (it.id == id) it.copy(isActive = true) else it }
    }
  }

  private class InMemoryMessageDao : FollowUpMessageDao {
    private val items = MutableStateFlow<List<FollowUpMessageEntity>>(emptyList())
    private var seq = 1L

    override fun observeAll(): Flow<List<FollowUpMessageEntity>> = items

    override suspend fun getAllOnce(): List<FollowUpMessageEntity> = items.value

    override suspend fun getById(id: Long): FollowUpMessageEntity? = items.value.firstOrNull { it.id == id }

    override suspend fun getDefaultOnce(): FollowUpMessageEntity? = items.value.firstOrNull { it.isDefault }

    override suspend fun insert(entity: FollowUpMessageEntity): Long {
      val id = if (entity.id == 0L) seq++ else entity.id
      val saved = entity.copy(id = id)
      items.value = items.value.filterNot { it.id == id } + saved
      return id
    }

    override suspend fun update(entity: FollowUpMessageEntity) {
      items.value = items.value.map { if (it.id == entity.id) entity else it }
    }

    override suspend fun deleteById(id: Long) {
      items.value = items.value.filterNot { it.id == id }
    }

    override suspend fun clearDefaultFlags() {
      items.value = items.value.map { it.copy(isDefault = false) }
    }

    override suspend fun markDefault(id: Long, now: Long) {
      items.value = items.value.map { if (it.id == id) it.copy(isDefault = true, updatedAt = now) else it }
    }

    override suspend fun incrementUsage(id: Long, now: Long) {
      items.value =
        items.value.map { if (it.id == id) it.copy(usageCount = it.usageCount + 1, updatedAt = now) else it }
    }
  }

  private class InMemoryScheduleDao : ScheduleDao {
    private val items = MutableStateFlow<List<ScheduleEntity>>(emptyList())
    private var seq = 1L

    override fun observeAll(): Flow<List<ScheduleEntity>> = items

    override suspend fun getAllOnce(): List<ScheduleEntity> = items.value

    override suspend fun getByProjectId(projectId: Long): ScheduleEntity? =
      items.value.firstOrNull { it.projectId == projectId }

    override suspend fun getById(id: Long): ScheduleEntity? = items.value.firstOrNull { it.id == id }

    override suspend fun upsert(entity: ScheduleEntity): Long {
      val id = if (entity.id == 0L) seq++ else entity.id
      val saved = entity.copy(id = id)
      items.value = items.value.filterNot { it.id == id } + saved
      return id
    }

    override suspend fun deleteById(id: Long) {
      items.value = items.value.filterNot { it.id == id }
    }
  }

  private class InMemoryHistoryDao : ActivityHistoryDao {
    private val items = MutableStateFlow<List<ActivityHistoryEntity>>(emptyList())
    private var seq = 1L

    override fun observeRecent(): Flow<List<ActivityHistoryEntity>> = items

    override fun observeByProject(projectId: Long): Flow<List<ActivityHistoryEntity>> =
      items.map { list -> list.filter { it.projectId == projectId } }

    override suspend fun insert(entity: ActivityHistoryEntity): Long {
      val id = if (entity.id == 0L) seq++ else entity.id
      items.value = listOf(entity.copy(id = id)) + items.value
      return id
    }

    override suspend fun clearForProject(projectId: Long) {
      items.value = items.value.filterNot { it.projectId == projectId }
    }

    override suspend fun clearAll() {
      items.value = emptyList()
    }
  }

  private lateinit var projectRepo: ProjectRepository
  private lateinit var messageRepo: MessageRepository
  private lateinit var schedulerRepo: SchedulerRepository
  private lateinit var historyRepo: HistoryRepository

  @Before
  fun setUp() {
    projectRepo = ProjectRepository(InMemoryProjectDao())
    messageRepo = MessageRepository(InMemoryMessageDao())
    schedulerRepo = SchedulerRepository(InMemoryScheduleDao())
    historyRepo = HistoryRepository(InMemoryHistoryDao())
  }

  @Test
  fun `message repository supports create edit duplicate and switching default`() = runTest {
    messageRepo.saveMessage(
      FollowUpMessage(
        title = "Default",
        content = AppDatabase.REQUIRED_DEFAULT_ARABIC_MESSAGE,
        isDefault = true,
      )
    )
    val initialDefault = messageRepo.getDefaultOrFirst()
    assertNotNull(initialDefault)
    assertEquals(AppDatabase.REQUIRED_DEFAULT_ARABIC_MESSAGE, initialDefault!!.content)

    val customId =
      messageRepo.saveMessage(
        FollowUpMessage(
          title = "Custom Follow-Up",
          content = "Focus on unit tests and APK release check",
          isDefault = true,
          category = "QA",
        )
      )
    val newDefault = messageRepo.getDefaultOrFirst()
    assertEquals(customId, newDefault?.id)

    val dupId = messageRepo.duplicateMessage(customId)
    assertNotNull(dupId)
    val all = messageRepo.getAllOnce()
    assertEquals(3, all.size)
  }

  @Test
  fun `project repository manages multiple independent projects and active switch`() = runTest {
    val id1 =
      projectRepo.saveProject(
        Project(
          name = "METRA",
          repoOwner = "gfa437926-tech",
          repoName = "metra2027",
          repoUrl = "https://github.com/gfa437926-tech/metra2027",
          isActive = true,
        )
      )
    val id2 =
      projectRepo.saveProject(
        Project(
          name = "Second App",
          repoOwner = "octocat",
          repoName = "Hello-World",
          repoUrl = "https://github.com/octocat/Hello-World",
          isActive = false,
        )
      )
    assertEquals(id1, projectRepo.activeProject.first()?.id)
    projectRepo.setActiveProject(id2)
    assertEquals(id2, projectRepo.activeProject.first()?.id)
    projectRepo.deleteProject(id2)
    assertEquals(id1, projectRepo.activeProject.first()?.id)
  }

  @Test
  fun `scheduler repository enforces max repetitions and pause state`() = runTest {
    val id =
      schedulerRepo.saveSchedule(
        FollowUpSchedule(
          projectId = 1,
          messageId = 1,
          enabled = true,
          intervalMinutes = 30,
          maxRepetitions = 2,
        )
      )
    schedulerRepo.setPaused(id, true)
    assertTrue(schedulerRepo.getForProject(1)!!.isPaused)
    schedulerRepo.setPaused(id, false)
    assertFalse(schedulerRepo.getForProject(1)!!.isPaused)

    schedulerRepo.markReminderPrepared(id, 5_000L)
    val prepared = schedulerRepo.getForProject(1)!!
    assertEquals("Preparing a reminder must not consume a completed repetition", 0, prepared.completedRepetitions)
    assertEquals(5_000L + 30 * 60_000L, prepared.nextRunAt)
    assertTrue(prepared.enabled)

    schedulerRepo.markTriggered(id, 10_000L)
    assertEquals(1, schedulerRepo.getForProject(1)!!.completedRepetitions)
    assertTrue(schedulerRepo.getForProject(1)!!.enabled)

    schedulerRepo.markTriggered(id, 20_000L)
    val finished = schedulerRepo.getForProject(1)!!
    assertEquals(2, finished.completedRepetitions)
    assertFalse(finished.enabled)

    schedulerRepo.resetCounter(id)
    assertEquals(0, schedulerRepo.getForProject(1)!!.completedRepetitions)
    schedulerRepo.deleteSchedule(id)
    assertEquals(null, schedulerRepo.getForProject(1))
  }

  @Test
  fun `history repository records honest handoff stages and clears cleanly`() = runTest {
    historyRepo.logEvent(
      projectId = 1,
      eventType = ActivityEventType.HANDOFF,
      title = "Prepared",
      details = "Message ready",
      handoffStage = HandoffStage.PREPARED,
    )
    historyRepo.logEvent(
      projectId = 1,
      eventType = ActivityEventType.HANDOFF,
      title = "Copied",
      details = "Copied to clipboard",
      handoffStage = HandoffStage.COPIED,
    )
    assertEquals(2, historyRepo.recentHistory.first().size)
    historyRepo.clearAll()
    assertTrue(historyRepo.recentHistory.first().isEmpty())
  }
}
