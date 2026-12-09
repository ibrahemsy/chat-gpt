package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Commit
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.handoff.ChatGptHandoffManager
import com.example.core.localization.LocalAppStrings
import com.example.data.repository.RepoUrlParser
import com.example.domain.model.ActivityLogEntry
import com.example.domain.model.FollowUpMessage
import com.example.domain.model.Project
import com.example.ui.components.ControllerTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.TimeFormatter
import com.example.ui.theme.MonoFontFamily

@Composable
fun ProjectsListScreen(
  projects: List<Project>,
  onAddProject: () -> Unit,
  onSelectActive: (Long) -> Unit,
  onOpenDetails: (Long) -> Unit,
  onEditProject: (Long) -> Unit,
) {
  val strings = LocalAppStrings.current

  Scaffold(
    topBar = { ControllerTopBar(title = strings.projectsTitle) },
    floatingActionButton = {
      FloatingActionButton(
        onClick = onAddProject,
        modifier = Modifier.testTag("add_project_fab"),
      ) {
        Icon(Icons.Filled.Add, contentDescription = strings.addProject)
      }
    },
  ) { innerPadding ->
    if (projects.isEmpty()) {
      Column(
        modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Image(
          painter = painterResource(R.drawable.img_empty_projects_1796822992332),
          contentDescription = strings.projectsTitle,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(18.dp)),
        )
        Spacer(Modifier.height(16.dp))
        Text(strings.noProjectSelected, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Button(onClick = onAddProject) { Text(strings.addProject) }
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(projects, key = { it.id }) { project ->
          Card(
            modifier =
              Modifier.fillMaxWidth()
                .clickable { onOpenDetails(project.id) }
                .testTag("project_card_${project.id}"),
            border =
              if (project.isActive)
                BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
              else null,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = project.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = project.fullRepoName,
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = MonoFontFamily,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
                if (project.isActive) {
                  Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                      )
                      Text(
                        text = strings.activeBadge,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                      )
                    }
                  }
                }
              }

              if (project.description.isNotBlank()) {
                Text(
                  text = project.description,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "${strings.lastUpdated}: ${TimeFormatter.formatMillis(project.lastCheckedAt)}",
                  style = MaterialTheme.typography.labelSmall,
                  fontFamily = MonoFontFamily,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row {
                  if (!project.isActive) {
                    TextButton(onClick = { onSelectActive(project.id) }) {
                      Text(strings.setAsActive)
                    }
                  }
                  IconButton(onClick = { onEditProject(project.id) }) {
                    Icon(Icons.Filled.Edit, contentDescription = strings.editProject)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectEditorScreen(
  existingProject: Project?,
  messages: List<FollowUpMessage>,
  onBack: () -> Unit,
  onSave: (Project) -> Unit,
  onDelete: ((Long) -> Unit)? = null,
) {
  val strings = LocalAppStrings.current
  var name by remember(existingProject) { mutableStateOf(existingProject?.name ?: "") }
  var repoInput by remember(existingProject) {
    mutableStateOf(existingProject?.repoUrl ?: "")
  }
  var description by remember(existingProject) {
    mutableStateOf(existingProject?.description ?: "")
  }
  var selectedMessageId by remember(existingProject, messages) {
    mutableStateOf(
      existingProject?.selectedMessageId ?: messages.firstOrNull { it.isDefault }?.id
        ?: messages.firstOrNull()?.id
    )
  }
  var monitoringEnabled by remember(existingProject) {
    mutableStateOf(existingProject?.monitoringEnabled ?: true)
  }
  var pollingInterval by remember(existingProject) {
    mutableIntStateOf(existingProject?.pollingIntervalMinutes ?: 30)
  }
  var notifyFailedActions by remember(existingProject) {
    mutableStateOf(existingProject?.notifyFailedActions ?: true)
  }
  var notifyNewCommits by remember(existingProject) {
    mutableStateOf(existingProject?.notifyNewCommits ?: true)
  }
  var notifyNewPrs by remember(existingProject) {
    mutableStateOf(existingProject?.notifyNewPrs ?: true)
  }
  var notifyPrStatus by remember(existingProject) {
    mutableStateOf(existingProject?.notifyPrStatus ?: true)
  }
  var notifyScheduler by remember(existingProject) {
    mutableStateOf(existingProject?.notifyScheduler ?: true)
  }
  var notifyConnectionIssues by remember(existingProject) {
    mutableStateOf(existingProject?.notifyConnectionIssues ?: true)
  }
  var errorText by remember { mutableStateOf<String?>(null) }
  var dropdownExpanded by remember { mutableStateOf(false) }

  Column(modifier = Modifier.fillMaxSize()) {
    ControllerTopBar(
      title = if (existingProject == null) strings.addProject else strings.editProject,
      onBack = onBack,
      actions = {
        if (existingProject != null && onDelete != null) {
          IconButton(onClick = { onDelete(existingProject.id) }) {
            Icon(Icons.Filled.Delete, contentDescription = strings.deleteProject)
          }
        }
      },
    )

    Column(
      modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      OutlinedTextField(
        value = name,
        onValueChange = {
          name = it
          errorText = null
        },
        label = { Text(strings.projectName) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("project_name_input"),
      )

      OutlinedTextField(
        value = repoInput,
        onValueChange = {
          repoInput = it
          errorText = null
        },
        label = { Text(strings.repoInputLabel) },
        placeholder = { Text(strings.repoInputHint) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("project_repo_input"),
      )

      OutlinedTextField(
        value = description,
        onValueChange = { description = it },
        label = { Text(strings.projectDescription) },
        minLines = 2,
        maxLines = 4,
        modifier = Modifier.fillMaxWidth(),
      )

      val selectedMsgTitle =
        messages.firstOrNull { it.id == selectedMessageId }?.title ?: strings.defaultBadge
      ExposedDropdownMenuBox(
        expanded = dropdownExpanded,
        onExpandedChange = { dropdownExpanded = !dropdownExpanded },
      ) {
        OutlinedTextField(
          value = selectedMsgTitle,
          onValueChange = {},
          readOnly = true,
          label = { Text(strings.defaultFollowUpMessage) },
          trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
          modifier =
            Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
              .fillMaxWidth(),
        )
        ExposedDropdownMenu(
          expanded = dropdownExpanded,
          onDismissRequest = { dropdownExpanded = false },
        ) {
          messages.forEach { msg ->
            DropdownMenuItem(
              text = { Text(msg.title) },
              onClick = {
                selectedMessageId = msg.id
                dropdownExpanded = false
              },
            )
          }
        }
      }

      Card(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ToggleRow(strings.monitoringTitle, monitoringEnabled) { monitoringEnabled = it }
          Text(
            text = "${strings.pollingIntervalLabel}: ${pollingInterval}m",
            style = MaterialTheme.typography.labelLarge,
          )
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf(15, 30, 60, 120).forEach { mins ->
              FilterChip(
                selected = pollingInterval == mins,
                onClick = { pollingInterval = mins },
                label = { Text("${mins}m") },
              )
            }
          }
          ToggleRow(strings.notifyFailedActions, notifyFailedActions) { notifyFailedActions = it }
          ToggleRow(strings.notifyNewCommits, notifyNewCommits) { notifyNewCommits = it }
          ToggleRow(strings.notifyNewPrs, notifyNewPrs) { notifyNewPrs = it }
          ToggleRow(strings.notifyPrStatus, notifyPrStatus) { notifyPrStatus = it }
          ToggleRow(strings.notifyScheduler, notifyScheduler) { notifyScheduler = it }
          ToggleRow(strings.notifyConnection, notifyConnectionIssues) { notifyConnectionIssues = it }
        }
      }

      errorText?.let { err ->
        Text(
          text = err,
          color = MaterialTheme.colorScheme.error,
          style = MaterialTheme.typography.bodyMedium,
        )
      }

      Button(
        onClick = {
          val trimmedName = name.trim()
          if (trimmedName.isEmpty()) {
            errorText = strings.projectNameRequiredError
            return@Button
          }
          val parsed = RepoUrlParser.parse(repoInput)
          if (parsed == null) {
            errorText = strings.invalidRepoError
            return@Button
          }
          val toSave =
            (existingProject ?: Project(name = trimmedName, repoOwner = parsed.owner, repoName = parsed.name, repoUrl = parsed.url))
              .copy(
                name = trimmedName,
                repoOwner = parsed.owner,
                repoName = parsed.name,
                repoUrl = parsed.url,
                description = description.trim(),
                selectedMessageId = selectedMessageId,
                monitoringEnabled = monitoringEnabled,
                pollingIntervalMinutes = pollingInterval,
                notifyFailedActions = notifyFailedActions,
                notifyNewCommits = notifyNewCommits,
                notifyNewPrs = notifyNewPrs,
                notifyPrStatus = notifyPrStatus,
                notifyScheduler = notifyScheduler,
                notifyConnectionIssues = notifyConnectionIssues,
              )
          onSave(toSave)
        },
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_project_btn"),
      ) {
        Text(strings.saveProject)
      }
    }
  }
}

@Composable
fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyLarge,
      modifier = Modifier.weight(1f).padding(end = 12.dp),
    )
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}

@Composable
fun ProjectDetailsScreen(
  project: Project?,
  projectHistory: List<ActivityLogEntry>,
  onBack: () -> Unit,
  onSetActive: (Long) -> Unit,
  onEdit: (Long) -> Unit,
  onDelete: (Long) -> Unit,
  onStartHandoff: (Project) -> Unit,
  onUpdateProject: (Project) -> Unit,
  onOpenRepo: () -> Unit,
  onOpenCommits: () -> Unit,
  onOpenPrs: () -> Unit,
  onOpenActions: () -> Unit,
  onOpenScheduler: () -> Unit,
  onOpenMonitoring: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current
  var showDeleteConfirm by remember { mutableStateOf(false) }

  Column(modifier = Modifier.fillMaxSize()) {
    ControllerTopBar(
      title = project?.name ?: strings.projectDetailsTitle,
      onBack = onBack,
      actions = {
        if (project != null) {
          IconButton(onClick = { onEdit(project.id) }) {
            Icon(Icons.Filled.Edit, contentDescription = strings.editProject)
          }
          IconButton(onClick = { showDeleteConfirm = true }) {
            Icon(Icons.Filled.Delete, contentDescription = strings.deleteProject)
          }
        }
      },
    )

    if (project == null) {
      Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        Text(strings.noProjectSelected)
      }
      return@Column
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Card(modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(project.name, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
              text = project.repoUrl,
              style = MaterialTheme.typography.labelLarge,
              fontFamily = MonoFontFamily,
              color = MaterialTheme.colorScheme.primary,
            )
            if (project.description.isNotBlank()) {
              Text(project.description, style = MaterialTheme.typography.bodyMedium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Button(onClick = { onStartHandoff(project) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.prepareHandoffBtn)
              }
              OutlinedButton(onClick = { ChatGptHandoffManager.openExternalUrl(context, project.repoUrl) }) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.openGitHubPage)
              }
            }
            if (!project.isActive) {
              OutlinedButton(onClick = { onSetActive(project.id) }, modifier = Modifier.fillMaxWidth()) {
                Text(strings.setAsActive)
              }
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
            SectionHeader(title = strings.quickActions)
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              AssistChip(
                onClick = {
                  onSetActive(project.id)
                  onOpenRepo()
                },
                label = { Text(strings.openRepoDetails) },
                leadingIcon = { Icon(Icons.Filled.AccountTree, null, Modifier.size(16.dp)) },
              )
              AssistChip(
                onClick = {
                  onSetActive(project.id)
                  onOpenCommits()
                },
                label = { Text(strings.openCommits) },
                leadingIcon = { Icon(Icons.Filled.Commit, null, Modifier.size(16.dp)) },
              )
              AssistChip(
                onClick = {
                  onSetActive(project.id)
                  onOpenMonitoring()
                },
                label = { Text(strings.openMonitoring) },
                leadingIcon = { Icon(Icons.Filled.MonitorHeart, null, Modifier.size(16.dp)) },
              )
            }
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              AssistChip(
                onClick = {
                  onSetActive(project.id)
                  onOpenPrs()
                },
                label = { Text(strings.openPullRequestsBtn) },
                leadingIcon = { Icon(Icons.Filled.SwapHoriz, null, Modifier.size(16.dp)) },
              )
              AssistChip(
                onClick = {
                  onSetActive(project.id)
                  onOpenActions()
                },
                label = { Text(strings.openActionsBtn) },
                leadingIcon = { Icon(Icons.Filled.PlayCircleOutline, null, Modifier.size(16.dp)) },
              )
              AssistChip(
                onClick = {
                  onSetActive(project.id)
                  onOpenScheduler()
                },
                label = { Text(strings.navScheduler) },
                leadingIcon = { Icon(Icons.Filled.Schedule, null, Modifier.size(16.dp)) },
              )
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
            SectionHeader(title = strings.notificationsTitle)
            ToggleRow(strings.monitoringTitle, project.monitoringEnabled) {
              onUpdateProject(project.copy(monitoringEnabled = it))
            }
            ToggleRow(strings.notifyFailedActions, project.notifyFailedActions) {
              onUpdateProject(project.copy(notifyFailedActions = it))
            }
            ToggleRow(strings.notifyNewCommits, project.notifyNewCommits) {
              onUpdateProject(project.copy(notifyNewCommits = it))
            }
            ToggleRow(strings.notifyNewPrs, project.notifyNewPrs) {
              onUpdateProject(project.copy(notifyNewPrs = it))
            }
            ToggleRow(strings.notifyPrStatus, project.notifyPrStatus) {
              onUpdateProject(project.copy(notifyPrStatus = it))
            }
            ToggleRow(strings.notifyScheduler, project.notifyScheduler) {
              onUpdateProject(project.copy(notifyScheduler = it))
            }
            ToggleRow(strings.notifyConnection, project.notifyConnectionIssues) {
              onUpdateProject(project.copy(notifyConnectionIssues = it))
            }
          }
        }
      }

      item { SectionHeader(title = strings.recentActivity) }
      items(projectHistory.take(15), key = { it.id }) { entry -> ActivityRowCard(entry) }
    }

    if (showDeleteConfirm) {
      AlertDialog(
        onDismissRequest = { showDeleteConfirm = false },
        title = { Text(strings.confirmDeleteTitle) },
        text = { Text("${strings.deleteProject}: ${project.name}?") },
        confirmButton = {
          TextButton(
            onClick = {
              showDeleteConfirm = false
              onDelete(project.id)
            }
          ) {
            Text(strings.delete, color = MaterialTheme.colorScheme.error)
          }
        },
        dismissButton = {
          TextButton(onClick = { showDeleteConfirm = false }) {
            Text(strings.cancel)
          }
        },
      )
    }
  }
}
