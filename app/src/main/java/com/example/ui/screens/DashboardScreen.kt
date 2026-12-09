package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Commit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.handoff.ChatGptHandoffManager
import com.example.core.localization.LocalAppStrings
import com.example.domain.model.ActivityEventType
import com.example.domain.model.ActivityLogEntry
import com.example.domain.model.BuildStatus
import com.example.domain.model.Project
import com.example.domain.model.ProjectLiveDashboard
import com.example.ui.components.ControllerTopBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InfoBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TimeFormatter
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StatusFailureColor
import com.example.ui.theme.StatusSuccessColor
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
  activeProject: Project?,
  projects: List<Project>,
  dashboard: ProjectLiveDashboard,
  recentHistory: List<ActivityLogEntry>,
  isGitHubConnected: Boolean,
  onRefresh: () -> Unit,
  onPrepareHandoff: () -> Unit,
  onOpenProjects: () -> Unit,
  onOpenMonitoring: () -> Unit,
  onOpenRepoDetails: () -> Unit,
  onOpenCommits: () -> Unit,
  onOpenPullRequests: () -> Unit,
  onOpenActions: () -> Unit,
  onOpenHistory: () -> Unit,
  onOpenNotifications: () -> Unit,
  onOpenGitHubConnection: () -> Unit,
  onOpenScheduler: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current

  Column(modifier = Modifier.fillMaxSize()) {
    ControllerTopBar(
      title = strings.dashboardTitle,
      actions = {
        IconButton(onClick = onOpenNotifications, modifier = Modifier.testTag("dash_notifications_btn")) {
          Icon(Icons.Filled.Notifications, contentDescription = strings.notificationsTitle)
        }
        IconButton(onClick = onRefresh, modifier = Modifier.testTag("dash_refresh_btn")) {
          Icon(Icons.Filled.Refresh, contentDescription = strings.refreshGitHub)
        }
      },
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      if (activeProject == null) {
        item {
          EmptyStateCard(
            icon = Icons.Filled.FolderOpen,
            title = strings.noProjectSelected,
            subtitle = strings.syncPromptHint,
            actionLabel = strings.addProject,
            onAction = onOpenProjects,
          )
        }
      } else {
        // Hero Active Project Card
        item {
          Card(
            modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          ) {
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .background(
                    Brush.horizontalGradient(
                      listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f),
                      )
                    )
                  )
                  .padding(18.dp)
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = strings.activeProjectLabel,
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                      text = activeProject.name,
                      style = MaterialTheme.typography.headlineMedium,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = activeProject.fullRepoName,
                      style = MaterialTheme.typography.labelLarge,
                      fontFamily = MonoFontFamily,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  if (projects.size > 1) {
                    AssistChip(
                      onClick = onOpenProjects,
                      label = { Text(strings.switchProject) },
                      leadingIcon = {
                        Icon(
                          Icons.Filled.SwapHoriz,
                          contentDescription = null,
                          modifier = Modifier.size(16.dp),
                        )
                      },
                      modifier = Modifier.testTag("dash_switch_project"),
                    )
                  }
                }

                if (dashboard.isLoading) {
                  LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                dashboard.errorMessage?.let { err ->
                  InfoBanner(text = err, icon = Icons.Filled.Warning, tint = StatusFailureColor)
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Button(
                    onClick = onPrepareHandoff,
                    modifier = Modifier.weight(1f).testTag("dash_handoff_btn"),
                  ) {
                    Icon(
                      Icons.AutoMirrored.Filled.Send,
                      contentDescription = null,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(strings.prepareHandoffBtn)
                  }
                  OutlinedButton(
                    onClick = {
                      ChatGptHandoffManager.openExternalUrl(context, activeProject.repoUrl)
                    },
                    modifier = Modifier.testTag("dash_open_github_btn"),
                  ) {
                    Icon(
                      Icons.AutoMirrored.Filled.OpenInNew,
                      contentDescription = strings.openGitHubPage,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }
          }
        }

        // GitHub Live Metrics Grid
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            MetricCard(
              modifier = Modifier.weight(1f).clickable { onOpenActions() },
              title = strings.latestActionsStatus,
              content = {
                if (dashboard.latestRun != null) {
                  StatusBadge(dashboard.latestRun.buildStatus)
                  Spacer(Modifier.height(4.dp))
                  Text(
                    text = "${dashboard.latestRun.name} #${dashboard.latestRun.runNumber}",
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                } else {
                  Text(
                    text = strings.statusNotSynced,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              },
            )
            MetricCard(
              modifier = Modifier.weight(1f).clickable { onOpenPullRequests() },
              title = strings.openPullRequests,
              content = {
                Text(
                  text = dashboard.openPrCount?.toString() ?: "—",
                  style = MaterialTheme.typography.headlineMedium,
                  fontWeight = FontWeight.Bold,
                  fontFamily = MonoFontFamily,
                  color = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = strings.pullRequestsTitle,
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              },
            )
          }
        }

        // Latest Commit & Last Successful Build
        item {
          Card(
            modifier = Modifier.fillMaxWidth().clickable { onOpenCommits() },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  Icons.Filled.Commit,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = strings.latestCommit,
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              val commit = dashboard.latestCommit
              if (commit != null) {
                Text(
                  text = commit.message.lineSequence().firstOrNull() ?: commit.sha,
                  style = MaterialTheme.typography.bodyLarge,
                  fontWeight = FontWeight.Medium,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text =
                    "${commit.shortSha} • ${commit.authorName} • ${TimeFormatter.formatIsoShort(commit.authorDate)}",
                  style = MaterialTheme.typography.labelSmall,
                  fontFamily = MonoFontFamily,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              } else {
                Text(
                  text = strings.syncPromptHint,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(strings.lastSuccessfulBuild, style = MaterialTheme.typography.labelLarge)
                Text(
                  text =
                    dashboard.lastSuccessfulRun?.let {
                      "#${it.runNumber} • ${TimeFormatter.formatIsoShort(it.updatedAt)}"
                    } ?: "—",
                  style = MaterialTheme.typography.labelSmall,
                  fontFamily = MonoFontFamily,
                  color = StatusSuccessColor,
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(strings.lastUpdated, style = MaterialTheme.typography.labelLarge)
                Text(
                  text = TimeFormatter.formatMillis(dashboard.fetchedAt ?: activeProject.lastCheckedAt),
                  style = MaterialTheme.typography.labelSmall,
                  fontFamily = MonoFontFamily,
                )
              }
              dashboard.rateLimit?.let { rl ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(strings.rateLimitLabel, style = MaterialTheme.typography.labelLarge)
                  Text(
                    text = "${rl.remaining}/${rl.limit}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = MonoFontFamily,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }
          }
        }

        // Quick Access Hub
        item {
          SectionHeader(title = strings.quickActions)
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            QuickChip(Icons.Filled.MonitorHeart, strings.openMonitoring, onOpenMonitoring)
            QuickChip(Icons.Filled.AccountTree, strings.openRepoDetails, onOpenRepoDetails)
            QuickChip(Icons.Filled.Commit, strings.openCommits, onOpenCommits)
            QuickChip(Icons.Filled.SwapHoriz, strings.openPullRequestsBtn, onOpenPullRequests)
            QuickChip(Icons.Filled.PlayCircleOutline, strings.openActionsBtn, onOpenActions)
            QuickChip(Icons.Filled.Schedule, strings.navScheduler, onOpenScheduler)
            QuickChip(
              Icons.Filled.Verified,
              if (isGitHubConnected) strings.githubConnectionTitle else strings.connectWithPat,
              onOpenGitHubConnection,
            )
            QuickChip(Icons.Filled.History, strings.openHistoryBtn, onOpenHistory)
          }
        }
      }

      // Recent Follow-up Activity History
      item {
        SectionHeader(
          title = strings.recentActivity,
          actionLabel = strings.openHistoryBtn,
          onAction = onOpenHistory,
        )
      }

      if (recentHistory.isEmpty()) {
        item {
          EmptyStateCard(
            icon = Icons.Filled.History,
            title = strings.historyTitle,
            subtitle = strings.emptyHistory,
          )
        }
      } else {
        items(recentHistory.take(5), key = { it.id }) { entry ->
          ActivityRowCard(entry)
        }
      }
    }
  }
}

@Composable
private fun MetricCard(
  title: String,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  Card(
    modifier = modifier,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      content()
    }
  }
}

@Composable
private fun QuickChip(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  onClick: () -> Unit,
) {
  AssistChip(
    onClick = onClick,
    label = { Text(label) },
    leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
  )
}

@Composable
fun ActivityRowCard(entry: ActivityLogEntry) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    colors =
      CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(0.45f)),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Box(
        modifier =
          Modifier.padding(top = 4.dp)
            .size(10.dp)
            .clip(CircleShape)
            .background(
              when (entry.status) {
                "ERROR", "FAILURE" -> StatusFailureColor
                "SUCCESS", "CONFIRMED_SENT" -> StatusSuccessColor
                else -> MaterialTheme.colorScheme.primary
              }
            )
      )
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = entry.title, style = MaterialTheme.typography.titleMedium)
        if (entry.details.isNotBlank()) {
          Text(
            text = entry.details,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Text(
          text =
            "${entry.eventType.name}${entry.handoffStage?.let { " • ${it.name}" } ?: ""} • ${TimeFormatter.formatMillis(entry.timestamp)}",
          style = MaterialTheme.typography.labelSmall,
          fontFamily = MonoFontFamily,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun MonitoringScreen(
  activeProject: Project?,
  dashboard: ProjectLiveDashboard,
  history: List<ActivityLogEntry>,
  pollingIntervalMinutes: Int,
  onBack: () -> Unit,
  onRunMonitorNow: () -> Unit,
  onUpdatePollingInterval: (Int) -> Unit,
  onToggleProjectMonitoring: (Project, Boolean) -> Unit,
) {
  val strings = LocalAppStrings.current
  val monitorEvents = history.filter { it.eventType == ActivityEventType.MONITORING }

  Column(modifier = Modifier.fillMaxSize()) {
    ControllerTopBar(title = strings.monitoringTitle, onBack = onBack)
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Card(modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text =
                  if (dashboard.errorMessage == null) strings.monitoringConnected
                  else strings.monitoringDisconnected,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color =
                  if (dashboard.errorMessage == null) StatusSuccessColor else StatusFailureColor,
              )
              if (activeProject != null) {
                Switch(
                  checked = activeProject.monitoringEnabled,
                  onCheckedChange = { onToggleProjectMonitoring(activeProject, it) },
                )
              }
            }
            Text(
              text = "${strings.lastDetectedActivity}: ${activeProject?.lastActivitySummary ?: "—"}",
              style = MaterialTheme.typography.bodyMedium,
            )
            Text(
              text = "${strings.lastUpdated}: ${TimeFormatter.formatMillis(activeProject?.lastCheckedAt)}",
              style = MaterialTheme.typography.labelSmall,
              fontFamily = MonoFontFamily,
            )
            dashboard.rateLimit?.let { rl ->
              Text(
                text = "${strings.rateLimitLabel}: ${rl.remaining} / ${rl.limit}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = MonoFontFamily,
              )
            }
            if (dashboard.isLoading) {
              CircularProgressIndicator(modifier = Modifier.size(24.dp))
            }
            Button(
              onClick = onRunMonitorNow,
              enabled = activeProject != null && !dashboard.isLoading,
              modifier = Modifier.fillMaxWidth().testTag("monitoring_run_now_btn"),
            ) {
              Icon(Icons.Filled.Refresh, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text(strings.runMonitorNow)
            }
          }
        }
      }

      item {
        Card(modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "${strings.pollingIntervalLabel}: $pollingIntervalMinutes min",
              style = MaterialTheme.typography.titleMedium,
            )
            Slider(
              value = pollingIntervalMinutes.toFloat().coerceIn(15f, 120f),
              onValueChange = { onUpdatePollingInterval((it / 15f).roundToInt() * 15) },
              valueRange = 15f..120f,
              steps = 6,
            )
          }
        }
      }

      item { SectionHeader(title = strings.recentActivity) }

      if (monitorEvents.isEmpty()) {
        item {
          EmptyStateCard(
            icon = Icons.Filled.MonitorHeart,
            title = strings.monitoringTitle,
            subtitle = strings.emptyHistory,
          )
        }
      } else {
        items(monitorEvents, key = { it.id }) { event -> ActivityRowCard(event) }
      }
    }
  }
}
