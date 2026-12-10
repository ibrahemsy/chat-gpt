package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileCopy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalAppStrings
import com.example.domain.model.FollowUpMessage
import com.example.ui.components.ControllerTopBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.MonoFontFamily

@Composable
fun MessagesScreen(
  messages: List<FollowUpMessage>,
  onAddMessage: () -> Unit,
  onEditMessage: (Long) -> Unit,
  onSetDefault: (Long) -> Unit,
  onDuplicate: (Long) -> Unit,
  onDelete: (Long) -> Unit,
  onQuickCopy: (FollowUpMessage) -> Unit,
  onQuickShare: (FollowUpMessage) -> Unit,
  onStartHandoff: (FollowUpMessage) -> Unit,
) {
  val strings = LocalAppStrings.current
  var searchQuery by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf("ALL") }

  val categories = remember(messages) {
    listOf("ALL") + messages.map { it.category }.distinct().filter { it.isNotBlank() }
  }

  val filtered = remember(messages, searchQuery, selectedCategory) {
    messages.filter { msg ->
      val matchesQuery =
        searchQuery.isBlank() ||
          msg.title.contains(searchQuery, ignoreCase = true) ||
          msg.content.contains(searchQuery, ignoreCase = true)
      val matchesCat = selectedCategory == "ALL" || msg.category == selectedCategory
      matchesQuery && matchesCat
    }
  }

  Scaffold(
    topBar = { ControllerTopBar(title = strings.messagesTitle) },
    floatingActionButton = {
      FloatingActionButton(
        onClick = onAddMessage,
        modifier = Modifier.testTag("add_message_fab"),
      ) {
        Icon(Icons.Filled.Add, contentDescription = strings.newMessage)
      }
    },
  ) { innerPadding ->
    Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text(strings.searchMessagesHint) },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("search_messages_input"),
        )
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          categories.forEach { cat ->
            FilterChip(
              selected = selectedCategory == cat,
              onClick = { selectedCategory = cat },
              label = { Text(if (cat == "ALL") strings.filterAll else cat) },
            )
          }
        }
      }

      if (filtered.isEmpty()) {
        Column(modifier = Modifier.padding(16.dp)) {
          EmptyStateCard(
            icon = Icons.AutoMirrored.Filled.Send,
            title = strings.messagesTitle,
            subtitle = strings.searchMessagesHint,
            actionLabel = strings.newMessage,
            onAction = onAddMessage,
          )
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(filtered, key = { it.id }) { msg ->
            Card(
              modifier = Modifier.fillMaxWidth().testTag("message_card_${msg.id}"),
              border =
                if (msg.isDefault)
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
                      text = msg.title,
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = "${msg.category} • ${msg.usageCount}x",
                      style = MaterialTheme.typography.labelSmall,
                      fontFamily = MonoFontFamily,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  if (msg.isDefault) {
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
                          Icons.Filled.Star,
                          contentDescription = null,
                          tint = MaterialTheme.colorScheme.primary,
                          modifier = Modifier.size(14.dp),
                        )
                        Text(
                          text = strings.defaultBadge,
                          style = MaterialTheme.typography.labelMedium,
                          color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                      }
                    }
                  }
                }

                Text(
                  text = msg.content,
                  style = MaterialTheme.typography.bodyLarge,
                  maxLines = 4,
                  overflow = TextOverflow.Ellipsis,
                )

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Button(
                    onClick = { onStartHandoff(msg) },
                    modifier = Modifier.weight(1f).testTag("handoff_msg_${msg.id}"),
                  ) {
                    Icon(
                      Icons.AutoMirrored.Filled.Send,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(strings.handoffToChatGpt)
                  }
                  IconButton(onClick = { onQuickCopy(msg) }) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = strings.copy)
                  }
                  IconButton(onClick = { onQuickShare(msg) }) {
                    Icon(Icons.Filled.Share, contentDescription = strings.share)
                  }
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row {
                    if (!msg.isDefault) {
                      TextButton(onClick = { onSetDefault(msg.id) }) {
                        Text(strings.setAsDefault)
                      }
                    }
                    TextButton(onClick = { onDuplicate(msg.id) }) {
                      Icon(
                        Icons.Filled.FileCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                      )
                      Spacer(Modifier.width(4.dp))
                      Text(strings.duplicate)
                    }
                  }
                  Row {
                    IconButton(onClick = { onEditMessage(msg.id) }) {
                      Icon(Icons.Filled.Edit, contentDescription = strings.messageEditorTitle)
                    }
                    if (messages.size > 1) {
                      IconButton(onClick = { onDelete(msg.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = strings.delete)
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
  }
}

@Composable
fun MessageEditorScreen(
  existingMessage: FollowUpMessage?,
  onBack: () -> Unit,
  onSave: (FollowUpMessage) -> Unit,
  onTestHandoff: (FollowUpMessage) -> Unit,
) {
  val strings = LocalAppStrings.current
  var title by remember(existingMessage) { mutableStateOf(existingMessage?.title ?: "") }
  var content by remember(existingMessage) { mutableStateOf(existingMessage?.content ?: "") }
  var category by remember(existingMessage) {
    mutableStateOf(existingMessage?.category ?: "Follow-Up")
  }
  var isDefault by remember(existingMessage) {
    mutableStateOf(existingMessage?.isDefault ?: false)
  }
  var validationError by remember { mutableStateOf<String?>(null) }

  Column(modifier = Modifier.fillMaxSize()) {
    ControllerTopBar(title = strings.messageEditorTitle, onBack = onBack)

    Column(
      modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      OutlinedTextField(
        value = title,
        onValueChange = {
          title = it
          validationError = null
        },
        label = { Text(strings.messageTitleLabel) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("message_title_input"),
      )

      OutlinedTextField(
        value = category,
        onValueChange = { category = it },
        label = { Text(strings.messageCategoryLabel) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      OutlinedTextField(
        value = content,
        onValueChange = {
          content = it
          validationError = null
        },
        label = { Text(strings.messageBodyLabel) },
        minLines = 6,
        maxLines = 12,
        modifier = Modifier.fillMaxWidth().testTag("message_body_input"),
      )

      Text(
        text = "${content.length} ${strings.charactersLabel}",
        style = MaterialTheme.typography.labelSmall,
        fontFamily = MonoFontFamily,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      ToggleRow(strings.setAsDefault, isDefault) { isDefault = it }

      validationError?.let { err ->
        Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = {
            if (content.isNotBlank()) {
              onTestHandoff(
                (existingMessage ?: FollowUpMessage(title = title, content = content)).copy(
                  title = title.ifBlank { "Preview" },
                  content = content,
                )
              )
            }
          },
          modifier = Modifier.weight(1f),
        ) {
          Text(strings.handoffToChatGpt)
        }
        Button(
          onClick = {
            if (title.isBlank() || content.isBlank()) {
              validationError = "Title and message body are required"
              return@Button
            }
            val msg =
              (existingMessage ?: FollowUpMessage(title = title.trim(), content = content.trim()))
                .copy(
                  title = title.trim(),
                  content = content.trim(),
                  category = category.trim().ifBlank { "General" },
                  isDefault = isDefault,
                )
            onSave(msg)
          },
          modifier = Modifier.weight(1f).testTag("save_message_btn"),
        ) {
          Text(strings.save)
        }
      }
    }
  }
}
