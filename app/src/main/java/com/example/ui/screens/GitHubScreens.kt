package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Commit
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.handoff.ChatGptHandoffManager
import com.example.core.localization.LocalAppStrings
import com.example.domain.model.AppPreferences
import com.example.domain.model.BuildStatus
import com.example.domain.model.GitHubPullRequest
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
import com.example.ui.viewmodel.ActionsInspectUiState
import com.example.ui.viewmodel.DeviceOAuthUiState

@Composable
fun GitHubConnectionScreen(
  preferences: AppPreferences,
  hasToken: Boolean,
  maskedToken: String,
  isTesting: Boolean,
  actionStatus: String?,
  deviceOAuthState: DeviceOAuthUiState,
  onBack: () -> Unit,
  onConnectPat: (String) -> Unit,
  onTestConnection: () -> Unit,
  onStartDeviceOAuth: (String) -> Unit,
  onPollDeviceOAuth: (String) -> Unit,
  onDisconnect: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current
  var patInput by remember { mutableStateOf("") }
  var clientIdInput by remember { mutableStateOf("") }

  Column(modifier = Modifier.fillMaxSize()) {
    ControllerTopBar(title = strings.githubConnectionTitle, onBack = onBack)

    Column(
      modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      InfoBanner(text = strings.leastPrivilegeNote, icon = Icons.Filled.Lock)

      Card(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = if (hasToken) Icons.Filled.CheckCircle else Icons.Filled.Key,
              contentDescription = null,
              tint = if (hasToken) StatusSuccessColor else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text =
                if (hasToken) "${strings.connectedAs}: @${preferences.githubUsername ?: "GitHub"}"
                else strings.notConnected,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
          if (hasToken) {
            Text(
              text = "${strings.tokenLabel}: $maskedToken",
              style = MaterialTheme.typography.labelSmall,
              fontFamily = MonoFontFamily,
            )
            preferences.githubScopes?.takeIf { it.isNotBlank() }?.let {
              Text(
                text = "${strings.scopesLabel}: $it",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = MonoFontFamily,
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(onClick = onTestConnection, enabled = !isTesting) {
                Text(strings.testConnection)
              }
              OutlinedButton(
                onClick = onDisconnect,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusFailureColor),
              ) {
                Icon(Icons.Filled.Delete, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.disconnectGitHub)
              }
            }
          }
          actionStatus?.let {
            Text(
              text = it,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          if (isTesting) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
      }

      // Personal Access Token Card
      Card(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(strings.patLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          OutlinedTextField(
            value = patInput,
            onValueChange = { patInput = it },
            placeholder = { Text(strings.patHint) },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("github_pat_input"),
          )
          Button(
            onClick = {
              onConnectPat(patInput)
              patInput = ""
            },
            enabled = patInput.isNotBlank() && !isTesting,
            modifier = Modifier.fillMaxWidth().testTag("github_pat_connect_btn"),
          ) {
            Text(strings.connectWithPat)
          }
        }
      }

      // OAuth Device Flow Card
      Card(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(strings.deviceOAuthTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          OutlinedTextField(
            value = clientIdInput,
            onValueChange = { clientIdInput = it },
            label = { Text(strings.oauthClientIdLabel) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
              onClick = { onStartDeviceOAuth(clientIdInput) },
              enabled = clientIdInput.isNotBlank() && !deviceOAuthState.isLoading,
              modifier = Modifier.weight(1f),
            ) {
              Text(strings.startDeviceOAuth)
            }
            if (deviceOAuthState.deviceCode != null) {
              Button(
                onClick = { onPollDeviceOAuth(clientIdInput) },
                enabled = !deviceOAuthState.isLoading,
                modifier = Modifier.weight(1f),
              ) {
                Text(strings.pollDeviceOAuth)
              }
            }
          }
          deviceOAuthState.deviceCode?.let { dc ->
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant,
              shape = MaterialTheme.shapes.small,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text = "${strings.codeLabel}: ${dc.userCode}",
                  style = MaterialTheme.typography.titleLarge,
                  fontFamily = MonoFontFamily,
                  color = MaterialTheme.colorScheme.primary,
                )
                TextButton(
                  onClick = {
                    ChatGptHandoffManager.copyToClipboard(context, "GitHub Code", dc.userCode)
                    ChatGptHandoffManager.openExternalUrl(context, dc.verificationUri)
                  }
                ) {
                  Text("${strings.copyCodeAndOpen} ${dc.verificationUri}")
                }
              }
            }
          }
          deviceOAuthState.statusMessage?.let {
            Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
          }
          deviceOAuthState.errorMessage?.let {
            Text(it, color = StatusFailureColor, style = MaterialTheme.typography.bodyMedium)
          }
        }
      }
    }
  }
}

@Composable
fun RepositoryDetailsScreen(
  project: Project?,
  dashboard: ProjectLiveDashboard,
  onBack: () -> Unit,
  onRefresh: () -> Unit,
  onOpenCommits: () -> Unit,
  onOpenPrs: () -> Unit,
  onOpenActions: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current

  Column(modifier = Modifier.fillMaxSize()) {
    ControllerTopBar(
      title = strings.repoDetailsTitle,
      onBack = onBack,
      actions = {
        IconButton(onClick = onRefresh) { Icon(Icons.Filled.Refresh, contentDescription = strings.refreshGitHub) }
      },
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (dashboard.isLoading) {
        item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
      }
      val info = dashboard.repoInfo
      if (info == null) {
        item {
          EmptyStateCard(
            icon = Icons.Filled.Code,
            title = project?.fullRepoName ?: strings.repoDetailsTitle,
            subtitle = dashboard.errorMessage ?: strings.syncPromptHint,
            actionLabel = strings.refreshGitHub,
            onAction = onRefresh,
          )
        }
      } else {
        item {
          Card(modifier = Modifier.fillMaxWidth()) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(info.fullName, style = MaterialTheme.typography.titleLarge, fontFamily = MonoFontFamily)
              info.description?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
              Text(
                text =
                  "Branch: ${info.defaultBranch} • ★ ${info.stargazersCount} • Forks: ${info.forksCount} • Issues: ${info.openIssuesCount}",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = MonoFontFamily,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                  onClick = { ChatGptHandoffManager.openExternalUrl(context, info.htmlUrl) }
                ) {
                  Icon(Icons.AutoMirrored.Filled.OpenInNew, null, Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text(strings.openGitHubPage)
                }
                OutlinedButton(onClick = onOpenCommits) { Text(strings.commitsTitle) }
              }
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onOpenPrs) { Text(strings.pullRequestsTitle) }
                OutlinedButton(onClick = onOpenActions) { Text(strings.actionsTitle) }
              }
            }
          }
        }
        item { SectionHeader(title = "${strings.branchesTitle} (${dashboard.branches.size})") }
        items(dashboard.branches) { branch ->
          Card(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.padding(14.dp).fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.AccountTree, null, tint = MaterialTheme.colorScheme.primary)
                Text(branch.name, style = MaterialTheme.typography.titleMedium, fontFamily = MonoFontFamily)
              }
              Text(
                text = branch.commitSha.take(7),
                style = MaterialTheme.typography.labelSmall,
                fontFamily = MonoFontFamily,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun PullRequestsScreen(
  dashboard: ProjectLiveDashboard,
  onBack: () -> Unit,
  onRefresh: () -> Unit,
  onUsePrInFollowUp: (GitHubPullRequest) -> Unit,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current
  var filterState by remember { mutableStateOf("open") }
  var selectedPr by remember { mutableStateOf<GitHubPullRequest?>(null) }

  val filteredPrs = remember(dashboard.pullRequests, filterState) {
    when (filterState) {
      "open" -> dashboard.pullRequests.filter { it.state.equals("open", true) }
      "closed" -> dashboard.pullRequests.filter { !it.state.equals("open", true) }
      else -> dashboard.pullRequests
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    ControllerTopBar(
      title = strings.pullRequestsTitle,
      onBack = onBack,
      actions = {
        IconButton(onClick = onRefresh) { Icon(Icons.Filled.Refresh, contentDescription = strings.refreshGitHub) }
      },
    )

    Row(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FilterChip(selected = filterState == "open", onClick = { filterState = "open" }, label = { Text(strings.filterOpen) })
      FilterChip(selected = filterState == "closed", onClick = { filterState = "closed" }, label = { Text(strings.filterClosed) })
      FilterChip(selected = filterState == "all", onClick = { filterState = "all" }, label = { Text(strings.filterAll) })
    }

    if (dashboard.isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

    if (filteredPrs.isEmpty()) {
      Column(modifier = Modifier.padding(16.dp)) {
        EmptyStateCard(
          icon = Icons.Filled.SwapHoriz,
          title = strings.pullRequestsTitle,
          subtitle = dashboard.errorMessage ?: "No matching pull requests",
          actionLabel = strings.refreshGitHub,
          onAction = onRefresh,
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(filteredPrs, key = { it.number }) { pr ->
          Card(
            modifier = Modifier.fillMaxWidth().clickable { selectedPr = if (selectedPr?.number == pr.number) null else pr }
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "#${pr.number} ${pr.title}",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.weight(1f),
                )
                Surface(
                  color =
                    if (pr.state == "open") StatusSuccessColor.copy(0.15f)
                    else MaterialTheme.colorScheme.surfaceVariant,
                  shape = MaterialTheme.shapes.small,
                ) {
                  Text(
                    text = if (pr.merged) "merged" else pr.state,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                  )
                }
              }
              Text(
                text = "${pr.authorLogin} • ${pr.headBranch} -> ${pr.baseBranch}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = MonoFontFamily,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (selectedPr?.number == pr.number) {
                if (!pr.body.isNullOrBlank()) {
                  HorizontalDivider()
                  Text(pr.body, style = MaterialTheme.typography.bodyMedium, maxLines = 8, overflow = TextOverflow.Ellipsis)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedButton(onClick = { ChatGptHandoffManager.openExternalUrl(context, pr.htmlUrl) }) {
                    Text(strings.openGitHubPage)
                  }
                  Button(onClick = { onUsePrInFollowUp(pr) }) {
                    Icon(Icons.AutoMirrored.Filled.Send, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.mentionInFollowUp)
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun CommitsScreen(
  dashboard: ProjectLiveDashboard,
  onBack: () -> Unit,
  onRefresh: () -> Unit,
  onCopySha: (String) -> Unit,
  onUseCommitInFollowUp: (String) -> Unit,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current

  Column(modifier = Modifier.fillMaxSize()) {
    ControllerTopBar(
      title = strings.commitsTitle,
      onBack = onBack,
      actions = {
        IconButton(onClick = onRefresh) { Icon(Icons.Filled.Refresh, contentDescription = strings.refreshGitHub) }
      },
    )

    if (dashboard.isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

    if (dashboard.commits.isEmpty()) {
      Column(modifier = Modifier.padding(16.dp)) {
        EmptyStateCard(
          icon = Icons.Filled.Commit,
          title = strings.commitsTitle,
          subtitle = dashboard.errorMessage ?: strings.syncPromptHint,
          actionLabel = strings.refreshGitHub,
          onAction = onRefresh,
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(dashboard.commits, key = { it.sha }) { commit ->
          Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = commit.message.lineSequence().firstOrNull() ?: commit.sha,
                style = MaterialTheme.typography.titleMedium,
              )
              Text(
                text = "${commit.shortSha} • ${commit.authorName} • ${TimeFormatter.formatIsoShort(commit.authorDate)}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = MonoFontFamily,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { onCopySha(commit.sha) }) {
                  Icon(Icons.Filled.ContentCopy, null, Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text(strings.copySha)
                }
                TextButton(
                  onClick = { ChatGptHandoffManager.openExternalUrl(context, commit.htmlUrl) }
                ) {
                  Text(strings.openGitHubPage)
                }
                TextButton(onClick = { onUseCommitInFollowUp(commit.shortSha) }) {
                  Text(strings.mentionInFollowUp)
                }
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GitHubActionsScreen(
  dashboard: ProjectLiveDashboard,
  inspectState: ActionsInspectUiState,
  onBack: () -> Unit,
  onRefresh: () -> Unit,
  onInspectRun: (Long) -> Unit,
  onLoadJobLogs: (Long) -> Unit,
  onCopyLogs: (String) -> Unit,
  onDismissInspect: () -> Unit,
  onUseRunInFollowUp: (String) -> Unit,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current
  var statusFilter by remember { mutableStateOf<BuildStatus?>(null) }

  val filteredRuns = remember(dashboard.runs, statusFilter) {
    if (statusFilter == null) dashboard.runs
    else dashboard.runs.filter { it.buildStatus == statusFilter }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    ControllerTopBar(
      title = strings.actionsTitle,
      onBack = onBack,
      actions = {
        IconButton(onClick = onRefresh) { Icon(Icons.Filled.Refresh, contentDescription = strings.refreshGitHub) }
      },
    )

    if (dashboard.isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

    Row(
      modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FilterChip(selected = statusFilter == null, onClick = { statusFilter = null }, label = { Text(strings.filterAll) })
      FilterChip(selected = statusFilter == BuildStatus.SUCCESS, onClick = { statusFilter = BuildStatus.SUCCESS }, label = { Text(strings.statusSuccess) })
      FilterChip(selected = statusFilter == BuildStatus.FAILURE, onClick = { statusFilter = BuildStatus.FAILURE }, label = { Text(strings.statusFailure) })
      FilterChip(selected = statusFilter == BuildStatus.RUNNING, onClick = { statusFilter = BuildStatus.RUNNING }, label = { Text(strings.statusRunning) })
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      dashboard.lastSuccessfulRun?.let { okRun ->
        item {
          InfoBanner(
            text = "${strings.lastSuccessfulBuild}: ${okRun.name} #${okRun.runNumber} (${TimeFormatter.formatIsoShort(okRun.updatedAt)})",
            icon = Icons.Filled.CheckCircle,
            tint = StatusSuccessColor,
          )
        }
      }

      if (dashboard.workflows.isNotEmpty()) {
        item { SectionHeader(title = "${strings.workflowsTitle} (${dashboard.workflows.size})") }
        items(dashboard.workflows, key = { it.id }) { wf ->
          Card(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.padding(12.dp).fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(wf.name, style = MaterialTheme.typography.titleMedium)
                Text(wf.path, style = MaterialTheme.typography.labelSmall, fontFamily = MonoFontFamily)
              }
              Text(wf.state, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
          }
        }
      }

      item { SectionHeader(title = strings.workflowRunsTitle) }

      if (filteredRuns.isEmpty()) {
        item {
          EmptyStateCard(
            icon = Icons.Filled.PlayCircleOutline,
            title = strings.actionsTitle,
            subtitle = dashboard.errorMessage ?: "No matching workflow runs",
            actionLabel = strings.refreshGitHub,
            onAction = onRefresh,
          )
        }
      } else {
        items(filteredRuns, key = { it.id }) { run ->
          Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "${run.name} #${run.runNumber}",
                  style = MaterialTheme.typography.titleMedium,
                  modifier = Modifier.weight(1f),
                )
                StatusBadge(run.buildStatus)
              }
              Text(
                text = "${run.headBranch ?: "-"} • ${run.event ?: "-"} • ${TimeFormatter.formatIsoShort(run.updatedAt)}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = MonoFontFamily,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedButton(onClick = { onInspectRun(run.id) }) {
                  Icon(Icons.Filled.Terminal, null, Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text(strings.viewJobsAndLogs)
                }
                TextButton(onClick = { ChatGptHandoffManager.openExternalUrl(context, run.htmlUrl) }) {
                  Text(strings.openGitHubPage)
                }
                TextButton(
                  onClick = {
                    onUseRunInFollowUp("${run.name} #${run.runNumber}: ${run.buildStatus.name}")
                  }
                ) {
                  Text(strings.mentionInFollowUp)
                }
              }
            }
          }
        }
      }
    }
  }

  if (inspectState.runId != null) {
    ModalBottomSheet(onDismissRequest = onDismissInspect) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(strings.viewJobsAndLogs, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (inspectState.isLoadingJobs) CircularProgressIndicator()
        inspectState.errorMessage?.let {
          InfoBanner(text = it, tint = StatusFailureColor)
        }
        inspectState.jobs.forEach { job ->
          Card(
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(0.4f)),
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(job.name, style = MaterialTheme.typography.titleMedium)
                Text(job.conclusion ?: job.status, style = MaterialTheme.typography.labelMedium)
              }
              job.steps.take(6).forEach { step ->
                Text(
                  text = "${step.number}. ${step.name} [${step.conclusion ?: step.status}]",
                  style = MaterialTheme.typography.labelSmall,
                  fontFamily = MonoFontFamily,
                )
              }
              TextButton(onClick = { onLoadJobLogs(job.id) }) {
                Text(strings.fetchJobLogs)
              }
            }
          }
        }
        if (inspectState.isLoadingLogs) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        inspectState.logsText?.let { logs ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
          ) {
            TextButton(onClick = { onCopyLogs(logs) }) {
              Icon(Icons.Filled.ContentCopy, null, Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(strings.copyLogs)
            }
          }
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = logs,
              style = MaterialTheme.typography.labelSmall,
              fontFamily = MonoFontFamily,
              modifier = Modifier.padding(12.dp),
            )
          }
        }
        Spacer(Modifier.height(24.dp))
      }
    }
  }
}
