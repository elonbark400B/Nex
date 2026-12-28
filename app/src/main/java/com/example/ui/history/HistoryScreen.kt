package com.example.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Conversation
import com.example.data.DataUiState
import com.example.ui.components.NexEmptyState
import com.example.ui.components.NexText
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.NexBackground
import com.example.ui.theme.NexCyan
import com.example.ui.theme.NexError
import com.example.ui.theme.NexPrimary
import com.example.ui.theme.NexPrimaryBright
import com.example.ui.theme.NexPrimaryContainer
import com.example.ui.theme.NexSurface
import com.example.ui.theme.NexSurfaceBorder
import com.example.ui.theme.NexSurfaceCard
import com.example.ui.theme.NexTextMuted
import com.example.ui.theme.NexTextSecondary
import com.example.ui.theme.NexWhite

@Composable
fun HistoryScreen(
    conversationsState: DataUiState<List<Conversation>>,
    activeConversationId: String?,
    onOpenConversation: (Conversation) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onNewChatClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchQuery by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<Conversation?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NexBackground),
    ) {
        Surface(
            color = NexSurface,
            border = BorderStroke(1.dp, NexSurfaceBorder.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "Chat History",
                            style = MaterialTheme.typography.headlineSmall,
                            color = NexWhite,
                        )
                        Text(
                            text = "Reopen any past customer support session",
                            style = MaterialTheme.typography.bodySmall,
                            color = NexTextSecondary,
                        )
                    }
                    IconButton(
                        onClick = onNewChatClick,
                        modifier = Modifier.testTag("history_new_chat_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddComment,
                            contentDescription = "Start a new chat",
                            tint = NexPrimaryBright,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search chats…", color = NexTextMuted) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = NexTextMuted,
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = NexSurfaceCard,
                        unfocusedContainerColor = NexSurfaceCard,
                        focusedBorderColor = NexPrimary,
                        unfocusedBorderColor = NexSurfaceBorder,
                        focusedTextColor = NexWhite,
                        unfocusedTextColor = NexWhite,
                        cursorColor = NexCyan,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_search_input"),
                )
            }
        }

        when (conversationsState) {
            DataUiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = NexPrimary)
                }
            }
            is DataUiState.Error -> {
                NexEmptyState(
                    icon = Icons.Rounded.History,
                    title = "Could not load history",
                    subtitle = conversationsState.message,
                )
            }
            is DataUiState.Success -> {
                val filtered = remember(conversationsState.data, searchQuery) {
                    if (searchQuery.isBlank()) {
                        conversationsState.data
                    } else {
                        val q = searchQuery.trim().lowercase()
                        conversationsState.data.filter {
                            it.title.lowercase().contains(q) ||
                                it.lastMessage.lowercase().contains(q)
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    NexEmptyState(
                        icon = Icons.Rounded.History,
                        title = if (searchQuery.isBlank()) "No conversations yet" else "No matching chats",
                        subtitle = if (searchQuery.isBlank()) {
                            "Start a chat with Nex AI in English, Manglish, or Malayalam. Your conversations are saved automatically."
                        } else {
                            "Try a different keyword or start a new chat."
                        },
                        actionLabel = "Start Chat",
                        actionTestTag = "history_empty_start_chat",
                        onAction = onNewChatClick,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(filtered, key = { it.id }) { conversation ->
                            val isActive = conversation.id == activeConversationId
                            Surface(
                                color = if (isActive) NexPrimaryContainer.copy(alpha = 0.6f) else NexSurfaceCard,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isActive) NexPrimaryBright else NexSurfaceBorder.copy(alpha = 0.7f),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onOpenConversation(conversation) }
                                    .testTag("history_item_card"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(NexPrimary.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ChatBubbleOutline,
                                            contentDescription = null,
                                            tint = NexPrimaryBright,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            NexText(
                                                text = conversation.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = NexWhite,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                color = NexPrimaryContainer,
                                                shape = RoundedCornerShape(8.dp),
                                            ) {
                                                Text(
                                                    text = conversation.languageEnum.shortCode,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = NexCyan,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        NexText(
                                            text = conversation.lastMessage.ifBlank { "No messages yet" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = NexTextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "${formatTimestamp(conversation.updatedAt)} • ${conversation.messageCount} msgs",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NexTextMuted,
                                        )
                                    }
                                    IconButton(
                                        onClick = { pendingDelete = conversation },
                                        modifier = Modifier.testTag("delete_history_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete conversation",
                                            tint = NexTextMuted,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { conv ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = NexSurfaceCard,
            title = { Text("Delete chat?", color = NexWhite) },
            text = {
                NexText(
                    text = "Remove \"${conv.title}\" and all its messages permanently?",
                    color = NexTextSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteConversation(conv.id)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = NexError),
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel", color = NexTextSecondary)
                }
            },
        )
    }
}
