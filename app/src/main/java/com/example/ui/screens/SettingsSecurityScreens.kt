package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalAppStrings
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppPreferences
import com.example.domain.model.ThemeMode
import com.example.ui.components.ControllerTopBar
import com.example.ui.components.InfoBanner
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StatusFailureColor
import com.example.ui.theme.StatusSuccessColor
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
  preferences: AppPreferences,
  hasGitHubToken: Boolean,
  onSetLanguage: (AppLanguage) -> Unit,
  onSetThemeMode: (ThemeMode) -> Unit,
  onSetPollingInterval: (Int) -> Unit,
  onOpenGitHubConnection: () -> Unit,
  onOpenMonitoring: () -> Unit,
  onOpenNotifications: () -> Unit,
  onOpenHistory: () -> Unit,
  onOpenSecurity: () -> Unit,
) {
  val strings = LocalAppStrings.current

  Column(modifier = Modifier.fillMaxSize()) {
    ControllerTopBar(title = strings.settingsTitle)

    Column(
      modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Language Card
      Card(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.Language, null, tint = MaterialTheme.colorScheme.primary)
            Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = preferences.language == AppLanguage.ENGLISH,
              onClick = { onSetLanguage(AppLanguage.ENGLISH) },
              label = { Text(strings.englishLabel) },
              modifier = Modifier.testTag("settings_lang_en"),
            )
            FilterChip(
              selected = preferences.language == AppLanguage.ARABIC,
              onClick = { onSetLanguage(AppLanguage.ARABIC) },
              label = { Text(strings.arabicLabel) },
              modifier = Modifier.testTag("settings_lang_ar"),
            )
          }
        }
      }

      // Theme Card
      Card(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.Palette, null, tint = MaterialTheme.colorScheme.primary)
            Text(strings.themeLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = preferences.themeMode == ThemeMode.SYSTEM,
              onClick = { onSetThemeMode(ThemeMode.SYSTEM) },
              label = { Text(strings.themeSystem) },
            )
            FilterChip(
              selected = preferences.themeMode == ThemeMode.LIGHT,
              onClick = { onSetThemeMode(ThemeMode.LIGHT) },
              label = { Text(strings.themeLight) },
            )
            FilterChip(
              selected = preferences.themeMode == ThemeMode.DARK,
              onClick = { onSetThemeMode(ThemeMode.DARK) },
              label = { Text(strings.themeDark) },
            )
          }
        }
      }

      // Polling Interval Card
      Card(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "${strings.pollingIntervalLabel}: ${preferences.defaultPollingIntervalMinutes}m",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Slider(
            value = preferences.defaultPollingIntervalMinutes.toFloat().coerceIn(15f, 120f),
            onValueChange = { onSetPollingInterval((it / 15f).roundToInt() * 15) },
            valueRange = 15f..120f,
            steps = 6,
          )
        }
      }

      // Navigation Links
      Card(modifier = Modifier.fillMaxWidth()) {
        Column {
          SettingsNavRow(
            icon = Icons.Filled.Key,
            title = strings.githubConnectionTitle,
            subtitle =
              if (hasGitHubToken) "@${preferences.githubUsername ?: "Connected"}"
              else strings.notConnected,
            onClick = onOpenGitHubConnection,
          )
          HorizontalDivider()
          SettingsNavRow(
            icon = Icons.Filled.MonitorHeart,
            title = strings.monitoringTitle,
            subtitle = "${preferences.defaultPollingIntervalMinutes}m",
            onClick = onOpenMonitoring,
          )
          HorizontalDivider()
          SettingsNavRow(
            icon = Icons.Filled.Notifications,
            title = strings.notificationsTitle,
            subtitle = "",
            onClick = onOpenNotifications,
          )
          HorizontalDivider()
          SettingsNavRow(
            icon = Icons.Filled.History,
            title = strings.historyTitle,
            subtitle = "",
            onClick = onOpenHistory,
          )
          HorizontalDivider()
          SettingsNavRow(
            icon = Icons.Filled.Security,
            title = strings.securityTitle,
            subtitle = strings.keystoreStatus,
            onClick = onOpenSecurity,
          )
        }
      }
    }
  }
}

@Composable
private fun SettingsNavRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.titleMedium)
      if (subtitle.isNotBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
  }
}

@Composable
fun SecurityScreen(
  preferences: AppPreferences,
  hasToken: Boolean,
  maskedToken: String,
  isHardwareEncrypted: Boolean,
  onBack: () -> Unit,
  onOpenGitHubConnection: () -> Unit,
  onRevokeToken: () -> Unit,
  onClearHistory: () -> Unit,
) {
  val strings = LocalAppStrings.current

  Column(modifier = Modifier.fillMaxSize()) {
    ControllerTopBar(title = strings.securityTitle, onBack = onBack)

    Column(
      modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      InfoBanner(text = strings.noTokensInLogsNote, icon = Icons.Filled.VerifiedUser)

      InfoBanner(
        text = "${strings.freeArchitectureTitle}\n${strings.freeArchitectureDesc}",
        icon = Icons.Filled.Security,
        tint = StatusSuccessColor,
      )

      Card(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(strings.keystoreStatus, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            text =
              if (hasToken) "Encrypted credential stored ($maskedToken)"
              else "No credential stored locally",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = MonoFontFamily,
            color = if (hasToken) StatusSuccessColor else MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = "${strings.keystoreActiveLabel}: $isHardwareEncrypted • ${strings.cloudBackupDisabledLabel}",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = MonoFontFamily,
          )
        }
      }

      Card(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(strings.githubConnectionTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            text =
              if (hasToken)
                "@${preferences.githubUsername ?: "GitHub"} (${preferences.githubAuthMethod ?: "Token"})"
              else strings.notConnected,
            style = MaterialTheme.typography.bodyMedium,
          )
          preferences.githubScopes?.takeIf { it.isNotBlank() }?.let {
            Text(
              text = "${strings.scopesLabel}: $it",
              style = MaterialTheme.typography.labelSmall,
              fontFamily = MonoFontFamily,
            )
          }
          OutlinedButton(onClick = onOpenGitHubConnection, modifier = Modifier.fillMaxWidth()) {
            Text(strings.githubConnectionTitle)
          }
          if (hasToken) {
            OutlinedButton(
              onClick = onRevokeToken,
              colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusFailureColor),
              modifier = Modifier.fillMaxWidth().testTag("security_revoke_btn"),
            ) {
              Icon(Icons.Filled.DeleteForever, null, Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(strings.revokeTokenBtn)
            }
          }
        }
      }

      OutlinedButton(
        onClick = onClearHistory,
        modifier = Modifier.fillMaxWidth().testTag("security_wipe_history_btn"),
      ) {
        Text(strings.wipeHistoryBtn)
      }
    }
  }
}
