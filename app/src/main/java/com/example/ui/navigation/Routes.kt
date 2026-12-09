package com.example.ui.navigation

object Routes {
  const val SPLASH = "splash"
  const val ONBOARDING = "onboarding"
  const val DASHBOARD = "dashboard"
  const val PROJECTS = "projects"
  const val PROJECT_EDITOR = "project_editor/{projectId}"
  const val PROJECT_DETAILS = "project_details/{projectId}"
  const val GITHUB_CONNECTION = "github_connection"
  const val REPO_DETAILS = "repo_details"
  const val PULL_REQUESTS = "pull_requests"
  const val COMMITS = "commits"
  const val GITHUB_ACTIONS = "github_actions"
  const val MESSAGES = "messages"
  const val MESSAGE_EDITOR = "message_editor/{messageId}"
  const val SCHEDULER = "scheduler"
  const val HISTORY = "history"
  const val NOTIFICATIONS = "notifications"
  const val SETTINGS = "settings"
  const val SECURITY = "security"
  const val MONITORING = "monitoring"

  fun projectEditor(projectId: Long = 0L) = "project_editor/$projectId"

  fun projectDetails(projectId: Long) = "project_details/$projectId"

  fun messageEditor(messageId: Long = 0L) = "message_editor/$messageId"
}
