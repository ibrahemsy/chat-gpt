package com.example

import android.app.Application
import android.content.Context
import com.example.core.security.AndroidKeystoreTokenStore
import com.example.core.security.SecureTokenStore
import com.example.data.local.AppDatabase
import com.example.data.local.AppPreferencesDataStore
import com.example.data.remote.GitHubApiService
import com.example.data.remote.GitHubNetworkFactory
import com.example.data.remote.GitHubOAuthService
import com.example.data.repository.GitHubRepository
import com.example.data.repository.HistoryRepository
import com.example.data.repository.MessageRepository
import com.example.data.repository.ProjectRepository
import com.example.data.repository.SchedulerRepository
import com.example.worker.NotificationHelper
import com.example.worker.WorkScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
  private val appContext = context.applicationContext

  val database: AppDatabase by lazy { AppDatabase.create(appContext) }
  val preferencesDataStore: AppPreferencesDataStore by lazy { AppPreferencesDataStore(appContext) }
  val tokenStore: SecureTokenStore by lazy { AndroidKeystoreTokenStore(appContext) }

  val gitHubApiService: GitHubApiService by lazy {
    GitHubNetworkFactory.createApiService(tokenStore)
  }
  val gitHubOAuthService: GitHubOAuthService by lazy { GitHubNetworkFactory.createOAuthService() }

  val projectRepository: ProjectRepository by lazy { ProjectRepository(database.projectDao()) }
  val messageRepository: MessageRepository by lazy { MessageRepository(database.messageDao()) }
  val schedulerRepository: SchedulerRepository by lazy { SchedulerRepository(database.scheduleDao()) }
  val historyRepository: HistoryRepository by lazy { HistoryRepository(database.historyDao()) }
  val gitHubRepository: GitHubRepository by lazy {
    GitHubRepository(gitHubApiService, gitHubOAuthService, tokenStore, preferencesDataStore)
  }
}

class ProjectControllerApp : Application() {
  lateinit var container: AppContainer
    private set

  private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  override fun onCreate() {
    super.onCreate()
    container = AppContainer(this)
    NotificationHelper.ensureChannels(this)
    appScope.launch { AppDatabase.ensureSeeded(container.database) }
    WorkScheduler.scheduleBackgroundWorkers(this)
  }
}
