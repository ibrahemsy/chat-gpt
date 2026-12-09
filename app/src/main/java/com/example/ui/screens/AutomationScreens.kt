package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalAppStrings
import com.example.domain.model.ActivityEventType
import com.example.domain.model.ActivityLogEntry
import com.example.domain.model.AppPreferences
import com.example.domain.model.FollowUpMessage
import com.example.domain.model.FollowUpSchedule
import com.example.domain.model.Project
import com.example.ui.components.ControllerTopBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InfoBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.TimeFormatter
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StatusSuccessColor
import com.example.worker.NotificationHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchedulerScreen(
  projects: List<Project>,
  activeProject: Project?,
  messages: List<FollowUpMessage>,
  schedules: List<FollowUpSchedule>,
  history: List<ActivityLogEntry>,
  onSaveSchedule: (FollowUpSchedule) -> Unit,
  onTogglePause: (FollowUpSchedule) -> Unit,
  onResetCounter: (Long) -> Unit,
  onDeleteSchedule: (Long) -> Unit,
  onTriggerReminderNow: (FollowUpSchedule) -> Unit,
) {
  val strings = LocalAppStrings.current
  var selectedProjectId by remember(activeProject, projects) {
    mutableStateOf(activeProject?.id ?: projects.firstOrNull()?.id ?: 0L)
  }
  val currentSchedule = remember(schedules, selectedProjectId) {
    schedules.firstOrNull { it.projectId == selectedProjectId }
  }
  var enabled by remember(selectedProjectId, currentSchedule) {
    mutableStateOf(currentSchedule?.enabled ?: false)
  }
  var selectedMessageId by remember(selectedProjectId, currentSchedule, messages) {
    mutableStateOf(
      currentSchedule?.messageId ?: messages.firstOrNull { it.isDefault }?.id
        ?: messages.firstOrNull()?.id ?: 0L
    )
  }
  var intervalMinutes by remember(selectedProjectId, currentSchedule) {
    mutableIntStateOf(currentSchedule?.intervalMinutes ?: 60)
  }
  var maxRepetitions by remember(selectedProjectId, currentSchedule) {
    mutableIntStateOf(currentSchedule?.maxRepetitions ?: 5)
  }
  var startHour by remember(selectedProjectId, currentSchedule) {
    mutableIntStateOf(currentSchedule?.startHour ?: 9)
  }
  var startMinute by remember(selectedProjectId, currentSchedule) {
    mutableIntStateOf(currentSchedule?.startMinute ?: 0)
  }
  var stopHour by remember(selectedProjectId, currentSchedule) {
    mutableIntStateOf(currentSchedule?.stopHour ?: 22)
  }
  var stopMinute by remember(selectedProjectId, currentSchedule) {
    mutableIntStateOf(currentSchedule?.stopMinute ?: 0)
  }

  var editingStartTime by remember { mutableStateOf(false) }
  var editingStopTime by remember { mutableStateOf(false) }
  var projectMenuOpen by remember { mutableStateOf(false) }
  var msgMenuOpen by remember { mutableStateOf(false) }
  val schedulerHistory = history.filter { it.eventType == ActivityEventType.SCHEDULER }

  Column(modifier = Modifier.fillMaxSize()) {
    ControllerTopBar(title = strings.schedulerTitle)

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        InfoBanner(
          text = strings.schedulerHonestNotice,
          icon = Icons.Filled.Schedule,
          tint = MaterialTheme.colorScheme.secondary,
        )
      }

      item {
        Card(modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            ToggleRow(strings.enableScheduler, enabled) { enabled = it }

            val projName = projects.firstOrNull { it.id == selectedProjectId }?.name ?: "-"
            ExposedDropdownMenuBox(
              expanded = projectMenuOpen,
              onExpandedChange = { projectMenuOpen = !projectMenuOpen },
            ) {
              OutlinedTextField(
                value = projName,
                onValueChange = {},
                readOnly = true,
                label = { Text(strings.activeProjectLabel) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(projectMenuOpen) },
                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
              )
              ExposedDropdownMenu(
                expanded = projectMenuOpen,
                onDismissRequest = { projectMenuOpen = false },
              ) {
                projects.forEach { p ->
                  DropdownMenuItem(
                    text = { Text(p.name) },
                    onClick = {
                      selectedProjectId = p.id
                      projectMenuOpen = false
                    },
                  )
                }
              }
            }

            val msgTitle = messages.firstOrNull { it.id == selectedMessageId }?.title ?: "-"
            ExposedDropdownMenuBox(
              expanded = msgMenuOpen,
              onExpandedChange = { msgMenuOpen = !msgMenuOpen },
            ) {
              OutlinedTextField(
                value = msgTitle,
                onValueChange = {},
                readOnly = true,
                label = { Text(strings.defaultFollowUpMessage) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(msgMenuOpen) },
                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
              )
              ExposedDropdownMenu(
                expanded = msgMenuOpen,
                onDismissRequest = { msgMenuOpen = false },
              ) {
                messages.forEach { m ->
                  DropdownMenuItem(
                    text = { Text(m.title) },
                    onClick = {
                      selectedMessageId = m.id
                      msgMenuOpen = false
                    },
                  )
                }
              }
            }

            Text(strings.intervalMinutesLabel, style = MaterialTheme.typography.labelLarge)
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              listOf(15, 30, 60, 120, 240, 480, 720).forEach { mins ->
                FilterChip(
                  selected = intervalMinutes == mins,
                  onClick = { intervalMinutes = mins },
                  label = { Text("${mins}m") },
                )
              }
            }

            Text(
              text =
                "${strings.maxRepetitionsLabel}: ${if (maxRepetitions == 0) strings.unlimitedLabel else "${maxRepetitions}x"}",
              style = MaterialTheme.typography.labelLarge,
            )
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              listOf(1, 3, 5, 10, 20, 0).forEach { rep ->
                FilterChip(
                  selected = maxRepetitions == rep,
                  onClick = { maxRepetitions = rep },
                  label = { Text(if (rep == 0) strings.unlimitedLabel else "${rep}x") },
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedButton(
                onClick = { editingStartTime = true },
                modifier = Modifier.weight(1f),
              ) {
                Text("${strings.startTimeLabel}: ${TimeFormatter.formatClock(startHour, startMinute)}")
              }
              OutlinedButton(
                onClick = { editingStopTime = true },
                modifier = Modifier.weight(1f),
              ) {
                Text("${strings.stopTimeLabel}: ${TimeFormatter.formatClock(stopHour, stopMinute)}")
              }
            }

            if (currentSchedule != null) {
              val repText =
                if (currentSchedule.maxRepetitions == 0)
                  "${currentSchedule.completedRepetitions}/${strings.unlimitedLabel}"
                else "${currentSchedule.completedRepetitions}/${currentSchedule.maxRepetitions}"
              Text(
                text =
                  "${strings.nextScheduledTime}: ${TimeFormatter.formatMillis(currentSchedule.nextRunAt)} • $repText",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = MonoFontFamily,
                color = MaterialTheme.colorScheme.primary,
              )
            }

            val scheduleToSave =
              FollowUpSchedule(
                id = currentSchedule?.id ?: 0L,
                projectId = selectedProjectId,
                messageId = selectedMessageId,
                enabled = enabled,
                isPaused = currentSchedule?.isPaused ?: false,
                intervalMinutes = intervalMinutes,
                maxRepetitions = maxRepetitions,
                completedRepetitions = currentSchedule?.completedRepetitions ?: 0,
                startHour = startHour,
                startMinute = startMinute,
                stopHour = stopHour,
                stopMinute = stopMinute,
              )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Button(
                onClick = { onSaveSchedule(scheduleToSave) },
                enabled = selectedProjectId != 0L && selectedMessageId != 0L,
                modifier = Modifier.weight(1f).testTag("save_schedule_btn"),
              ) {
                Text(strings.save)
              }
              if (currentSchedule != null) {
                OutlinedButton(onClick = { onTogglePause(currentSchedule) }) {
                  Icon(
                    imageVector =
                      if (currentSchedule.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                    contentDescription = null,
                  )
                  Spacer(Modifier.width(4.dp))
                  Text(
                    if (currentSchedule.isPaused) strings.resumeScheduler
                    else strings.pauseScheduler
                  )
                }
              }
            }

            if (currentSchedule != null) {
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (currentSchedule.completedRepetitions > 0) {
                  TextButton(
                    onClick = { onResetCounter(currentSchedule.id) },
                    modifier = Modifier.weight(1f),
                  ) {
                    Text(strings.resetCounter)
                  }
                }
                TextButton(
                  onClick = { onDeleteSchedule(currentSchedule.id) },
                  modifier = Modifier.weight(1f),
                ) {
                  Text(strings.deleteSchedule, color = MaterialTheme.colorScheme.error)
                }
              }
            }

            OutlinedButton(
              onClick = { onTriggerReminderNow(scheduleToSave) },
              enabled = selectedProjectId != 0L && selectedMessageId != 0L,
              modifier = Modifier.fillMaxWidth().testTag("trigger_reminder_now_btn"),
            ) {
              Text(strings.triggerReminderNow)
            }
          }
        }
      }

      item { SectionHeader(title = strings.executionHistory) }

      if (schedulerHistory.isEmpty()) {
        item {
          EmptyStateCard(
            icon = Icons.Filled.Schedule,
            title = strings.executionHistory,
            subtitle = strings.emptyHistory,
          )
        }
      } else {
        items(schedulerHistory, key = { it.id }) { entry -> ActivityRowCard(entry) }
      }
    }

    if (editingStartTime) {
      val pickerState = rememberTimePickerState(initialHour = startHour, initialMinute = startMinute, is24Hour = true)
      AlertDialog(
        onDismissRequest = { editingStartTime = false },
        title = { Text(strings.startTimeLabel) },
        text = { TimePicker(state = pickerState) },
        confirmButton = {
          TextButton(
            onClick = {
              startHour = pickerState.hour
              startMinute = pickerState.minute
              editingStartTime = false
            }
          ) { Text(strings.save) }
        },
        dismissButton = {
          TextButton(onClick = { editingStartTime = false }) { Text(strings.cancel) }
        },
      )
    }

    if (editingStopTime) {
      val pickerState = rememberTimePickerState(initialHour = stopHour, initialMinute = stopMinute, is24Hour = true)
      AlertDialog(
        onDismissRequest = { editingStopTime = false },
        title = { Text(strings.stopTimeLabel) },
        text = { TimePicker(state = pickerState) },
        confirmButton = {
          TextButton(
            onClick = {
              stopHour = pickerState.hour
              stopMinute = pickerState.minute
              editingStopTime = false
            }
          ) { Text(strings.save) }
        },
        dismissButton = {
          TextButton(onClick = { editingStopTime = false }) { Text(strings.cancel) }
        },
      )
    }
  }
}

@Composable
fun HistoryScreen(
  history: List<ActivityLogEntry>,
  onBack: () -> Unit,
  onClearHistory: () -> Unit,
) {
  val strings = LocalAppStrings.current
  var filterType by remember { mutableStateOf<ActivityEventType?>(null) }
  val filtered = remember(history, filterType) {
    if (filterType == null) history else history.filter { it.eventType == filterType }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    ControllerTopBar(
      title = strings.historyTitle,
      onBack = onBack,
      actions = {
        if (history.isNotEmpty()) {
          IconButton(onClick = onClearHistory) {
            Icon(Icons.Filled.Delete, contentDescription = strings.clearHistory)
          }
        }
      },
    )

    Row(
      modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FilterChip(selected = filterType == null, onClick = { filterType = null }, label = { Text(strings.filterAll) })
      ActivityEventType.entries.forEach { type ->
        FilterChip(
          selected = filterType == type,
          onClick = { filterType = type },
          label = { Text(type.name) },
        )
      }
    }

    if (filtered.isEmpty()) {
      Column(modifier = Modifier.padding(16.dp)) {
        EmptyStateCard(
          icon = Icons.Filled.History,
          title = strings.historyTitle,
          subtitle = strings.emptyHistory,
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(filtered, key = { it.id }) { entry -> ActivityRowCard(entry) }
      }
    }
  }
}

@Composable
fun NotificationsScreen(
  preferences: AppPreferences,
  onBack: () -> Unit,
  onToggleSetting: (String, Boolean) -> Unit,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current
  var hasPermission by remember {
    mutableStateOf(NotificationHelper.hasNotificationPermission(context))
  }
  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasPermission = granted
    }

  Column(modifier = Modifier.fillMaxSize()) {
    ControllerTopBar(title = strings.notificationsTitle, onBack = onBack)

    Column(
      modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Card(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              Icons.Filled.NotificationsActive,
              contentDescription = null,
              tint =
                if (hasPermission) StatusSuccessColor else MaterialTheme.colorScheme.primary,
            )
            Text(
              text = if (hasPermission) strings.permissionGranted else strings.permissionNeeded,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
          if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Button(
              onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
              modifier = Modifier.fillMaxWidth().testTag("grant_notifications_btn"),
            ) {
              Text(strings.grantPermission)
            }
          }
        }
      }

      Card(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          ToggleRow(strings.notifyFailedActions, preferences.globalNotifyFailedActions) {
            onToggleSetting("failed_actions", it)
          }
          ToggleRow(strings.notifyNewCommits, preferences.globalNotifyNewCommits) {
            onToggleSetting("new_commits", it)
          }
          ToggleRow(strings.notifyNewPrs, preferences.globalNotifyNewPrs) {
            onToggleSetting("new_prs", it)
          }
          ToggleRow(strings.notifyPrStatus, preferences.globalNotifyPrStatus) {
            onToggleSetting("pr_status", it)
          }
          ToggleRow(strings.notifyScheduler, preferences.globalNotifyScheduler) {
            onToggleSetting("scheduler", it)
          }
          ToggleRow(strings.notifyConnection, preferences.globalNotifyConnection) {
            onToggleSetting("connection", it)
          }
        }
      }
    }
  }
}
