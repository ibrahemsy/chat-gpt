package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalAppStrings
import com.example.domain.model.BuildStatus
import com.example.domain.model.HandoffStage
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StatusFailureColor
import com.example.ui.theme.StatusPendingColor
import com.example.ui.theme.StatusRunningColor
import com.example.ui.theme.StatusSuccessColor
import com.example.ui.theme.StatusUnknownColor
import com.example.ui.viewmodel.HandoffSession
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object TimeFormatter {
  fun formatMillis(millis: Long?): String {
    if (millis == null || millis <= 0L) return "—"
    val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    return sdf.format(Date(millis))
  }

  fun formatIsoShort(iso: String?): String {
    if (iso.isNullOrBlank()) return "—"
    return iso.replace("T", " ").removeSuffix("Z").take(16)
  }

  fun formatClock(hour: Int, minute: Int): String {
    return String.format(Locale.US, "%02d:%02d", hour, minute)
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ControllerTopBar(
  title: String,
  onBack: (() -> Unit)? = null,
  actions: @Composable () -> Unit = {},
) {
  val strings = LocalAppStrings.current
  TopAppBar(
    title = {
      Text(
        text = title,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.titleLarge,
      )
    },
    navigationIcon = {
      if (onBack != null) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("top_bar_back")) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = strings.back,
          )
        }
      }
    },
    actions = { actions() },
    colors =
      TopAppBarDefaults.topAppBarColors(
        containerColor = MaterialTheme.colorScheme.background,
        titleContentColor = MaterialTheme.colorScheme.onBackground,
      ),
  )
}

@Composable
fun StatusBadge(status: BuildStatus, modifier: Modifier = Modifier) {
  val strings = LocalAppStrings.current
  val (color, icon, label) =
    when (status) {
      BuildStatus.SUCCESS ->
        Triple(StatusSuccessColor, Icons.Filled.CheckCircle, strings.statusSuccess)
      BuildStatus.FAILURE -> Triple(StatusFailureColor, Icons.Filled.Error, strings.statusFailure)
      BuildStatus.RUNNING ->
        Triple(StatusRunningColor, Icons.Filled.PlayCircle, strings.statusRunning)
      BuildStatus.PENDING ->
        Triple(StatusPendingColor, Icons.Filled.HourglassTop, strings.statusPending)
      BuildStatus.UNKNOWN -> Triple(StatusUnknownColor, Icons.Filled.Sync, strings.statusUnknown)
    }

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(50),
    color = color.copy(alpha = 0.14f),
    border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = color,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = label,
        color = color,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
      )
    }
  }
}

@Composable
fun InfoBanner(
  text: String,
  icon: ImageVector = Icons.Filled.Info,
  tint: Color = MaterialTheme.colorScheme.primary,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    color = tint.copy(alpha = 0.10f),
    border = BorderStroke(1.dp, tint.copy(alpha = 0.25f)),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(20.dp).padding(top = 2.dp),
      )
      Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
fun SectionHeader(title: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onBackground,
    )
    if (actionLabel != null && onAction != null) {
      androidx.compose.material3.TextButton(onClick = onAction) {
        Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
      }
    }
  }
}

@Composable
fun EmptyStateCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    colors =
      CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(0.55f)),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier =
          Modifier.size(52.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(28.dp),
        )
      }
      Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (actionLabel != null && onAction != null) {
        Spacer(Modifier.height(4.dp))
        FilledTonalButton(onClick = onAction) { Text(actionLabel) }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatGptHandoffBottomSheet(
  session: HandoffSession,
  onDismiss: () -> Unit,
  onCopy: () -> Unit,
  onShare: () -> Unit,
  onOpenChatGpt: () -> Unit,
  onConfirmSent: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val context = LocalContext.current

  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = strings.handoffSheetTitle,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
      session.project?.let { proj ->
        Text(
          text = "${proj.name} (${proj.fullRepoName})",
          style = MaterialTheme.typography.labelMedium,
          fontFamily = MonoFontFamily,
          color = MaterialTheme.colorScheme.primary,
        )
      }

      InfoBanner(
        text = strings.handoffHonestNotice,
        tint = MaterialTheme.colorScheme.secondary,
      )

      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = session.messageTitle,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = session.messageText,
            style = MaterialTheme.typography.bodyLarge,
          )
        }
      }

      // Honest 5-stage tracker
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val stages =
          listOf(
            HandoffStage.PREPARED to strings.stagePrepared,
            HandoffStage.COPIED to strings.stageCopied,
            HandoffStage.SHARED to strings.stageShared,
            HandoffStage.CHATGPT_OPENED to strings.stageChatGptOpened,
            HandoffStage.USER_CONFIRMED_SENT to strings.stageConfirmedSent,
          )
        stages.forEach { (stage, label) ->
          val done = stage in session.completedStages
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector =
                if (done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
              contentDescription = label,
              tint =
                if (done) StatusSuccessColor
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = label,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = if (done) FontWeight.SemiBold else FontWeight.Normal,
              color =
                if (done) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      HorizontalDivider()

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onCopy,
          modifier = Modifier.weight(1f).testTag("handoff_copy_btn"),
        ) {
          Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(strings.copy)
        }
        OutlinedButton(
          onClick = onShare,
          modifier = Modifier.weight(1f).testTag("handoff_share_btn"),
        ) {
          Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(strings.share)
        }
      }

      Button(
        onClick = onOpenChatGpt,
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("handoff_open_chatgpt_btn"),
      ) {
        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(strings.openChatGpt)
      }

      AnimatedVisibility(
        visible =
          HandoffStage.COPIED in session.completedStages ||
            HandoffStage.SHARED in session.completedStages ||
            HandoffStage.CHATGPT_OPENED in session.completedStages
      ) {
        FilledTonalButton(
          onClick = onConfirmSent,
          colors =
            ButtonDefaults.filledTonalButtonColors(
              containerColor = StatusSuccessColor.copy(alpha = 0.18f),
              contentColor = StatusSuccessColor,
            ),
          modifier = Modifier.fillMaxWidth().testTag("handoff_confirm_sent_btn"),
        ) {
          Icon(
            Icons.AutoMirrored.Filled.Send,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(strings.confirmSentBtn)
        }
      }
      Spacer(Modifier.height(12.dp))
    }
  }
}
