package com.example.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SupportAgent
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BusinessProfile
import com.example.data.ChatMessage
import com.example.data.MessageSender
import com.example.data.SupportLanguage
import com.example.ui.components.LanguageSelectorRow
import com.example.ui.components.NexAiAvatar
import com.example.ui.components.NexText
import com.example.ui.components.formatShortTime
import com.example.ui.theme.NexBackground
import com.example.ui.theme.NexCyan
import com.example.ui.theme.NexError
import com.example.ui.theme.NexErrorContainer
import com.example.ui.theme.NexPrimary
import com.example.ui.theme.NexPrimaryBright
import com.example.ui.theme.NexPrimaryContainer
import com.example.ui.theme.NexSuccess
import com.example.ui.theme.NexSurface
import com.example.ui.theme.NexSurfaceBorder
import com.example.ui.theme.NexSurfaceCard
import com.example.ui.theme.NexSurfaceElevated
import com.example.ui.theme.NexTextMuted
import com.example.ui.theme.NexTextSecondary
import com.example.ui.theme.NexWhite

@Composable
fun ChatScreen(
    businessProfile: BusinessProfile?,
    productCount: Int,
    faqCount: Int,
    messages: List<ChatMessage>,
    selectedLanguage: SupportLanguage,
    isSending: Boolean,
    streamingReply: String,
    chatError: String?,
    onLanguageSelected: (SupportLanguage) -> Unit,
    onSendMessage: (String) -> Unit,
    onRetry: () -> Unit,
    onNewChat: () -> Unit,
    onHumanSupportClick: () -> Unit,
    onMessageCopied: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val clipboardManager = LocalClipboardManager.current

    val totalItems = messages.size + (if (isSending) 1 else 0)
    LaunchedEffect(totalItems, streamingReply.length) {
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    val starterPrompts = remember(selectedLanguage) {
        when (selectedLanguage) {
            SupportLanguage.ENGLISH -> listOf(
                "What products & prices are available?",
                "How long does delivery take?",
                "What is your return & refund policy?",
                "I want to speak with a human agent",
            )
            SupportLanguage.MALAYALAM -> listOf(
                "ലഭ്യമായ ഉൽപ്പന്നങ്ങളും വിലകളും ഏതെല്ലാമാണ്?",
                "ഡെലിവറി എത്ര ദിവസം എടുക്കും?",
                "റിട്ടേൺ, റീഫണ്ട് പോളിസി എന്താണ്?",
                "എനിക്ക് കസ്റ്റമർ കെയറുമായി സംസാരിക്കണം",
            )
            SupportLanguage.MANGLISH -> listOf(
                "Available products & prices parayumo?",
                "Delivery ethra divasam edukum?",
                "Return policy enthanu?",
                "Human support venam",
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NexBackground)
            .imePadding(),
    ) {
        // Top Header Bar
        Surface(
            color = NexSurface,
            border = BorderStroke(1.dp, NexSurfaceBorder.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        NexAiAvatar(size = 42.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = businessProfile?.businessName?.ifBlank { "Nex AI" } ?: "Nex AI",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = NexWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(NexSuccess)
                                )
                            }
                            Text(
                                text = "Online • $productCount products • $faqCount FAQs",
                                style = MaterialTheme.typography.bodySmall,
                                color = NexTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onHumanSupportClick,
                            modifier = Modifier.testTag("chat_human_support_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SupportAgent,
                                contentDescription = "Talk to Human Support",
                                tint = NexCyan,
                            )
                        }
                        IconButton(
                            onClick = onNewChat,
                            modifier = Modifier.testTag("new_chat_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddComment,
                                contentDescription = "Start new chat",
                                tint = NexPrimaryBright,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                LanguageSelectorRow(
                    selected = selectedLanguage,
                    onSelected = onLanguageSelected,
                )
            }
        }

        // Messages Area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            if (messages.isEmpty() && !isSending) {
                WelcomeChatContent(
                    businessName = businessProfile?.businessName?.ifBlank { "Nex AI" } ?: "Nex AI",
                    language = selectedLanguage,
                    starterPrompts = starterPrompts,
                    onPromptClick = { onSendMessage(it) },
                    onHumanSupportClick = onHumanSupportClick,
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(messages, key = { it.id.ifBlank { it.hashCode().toString() } }) { message ->
                        ChatBubbleItem(
                            message = message,
                            onCopy = {
                                clipboardManager.setText(AnnotatedString(message.text))
                                onMessageCopied()
                            },
                        )
                    }

                    if (isSending) {
                        item(key = "streaming_bubble") {
                            StreamingAiBubble(partialText = streamingReply)
                        }
                    }
                }
            }
        }

        // Error Banner
        AnimatedVisibility(visible = chatError != null) {
            Surface(
                color = NexErrorContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, NexError.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = NexError,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = chatError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = NexWhite,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = onRetry,
                        colors = ButtonDefaults.textButtonColors(contentColor = NexCyan),
                        modifier = Modifier.testTag("chat_retry_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Retry")
                    }
                }
            }
        }

        // Composer Input Bar
        Surface(
            color = NexSurface,
            border = BorderStroke(1.dp, NexSurfaceBorder.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        NexText(
                            text = when (selectedLanguage) {
                                SupportLanguage.MALAYALAM -> "മലയാളത്തിൽ ചോദിക്കൂ…"
                                SupportLanguage.MANGLISH -> "Manglish-il chodikku…"
                                SupportLanguage.ENGLISH -> "Ask anything about products or help…"
                            },
                            color = NexTextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    maxLines = 4,
                    shape = RoundedCornerShape(24.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (inputText.isNotBlank() && !isSending) {
                                onSendMessage(inputText)
                                inputText = ""
                            }
                        }
                    ),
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
                        .weight(1f)
                        .testTag("chat_message_input"),
                )

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = {
                        if (inputText.isNotBlank() && !isSending) {
                            onSendMessage(inputText)
                            inputText = ""
                        }
                    },
                    enabled = inputText.isNotBlank() && !isSending,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (inputText.isNotBlank() && !isSending) {
                                Brush.linearGradient(listOf(NexPrimary, NexCyan))
                            } else {
                                Brush.linearGradient(listOf(NexSurfaceElevated, NexSurfaceElevated))
                            }
                        )
                        .testTag("chat_send_button"),
                ) {
                    if (isSending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = NexWhite,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send message",
                            tint = if (inputText.isNotBlank()) Color.White else NexTextMuted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeChatContent(
    businessName: String,
    language: SupportLanguage,
    starterPrompts: List<String>,
    onPromptClick: (String) -> Unit,
    onHumanSupportClick: () -> Unit,
) {
    val greeting = when (language) {
        SupportLanguage.MALAYALAM -> "നമസ്കാരം! ഞാൻ $businessName-ന്റെ AI അസിസ്റ്റന്റാണ്."
        SupportLanguage.MANGLISH -> "Namaskaram! Njan $businessName-nte Nex AI assistant aanu."
        SupportLanguage.ENGLISH -> "Hi! I'm $businessName's AI support assistant."
    }
    val subGreeting = when (language) {
        SupportLanguage.MALAYALAM -> "വിലകൾ, ഉൽപ്പന്നങ്ങൾ, ഡെലിവറി അല്ലെങ്കിൽ സഹായത്തിന് ഇവിടെ ചോദിക്കൂ."
        SupportLanguage.MANGLISH -> "Products, price, delivery details ellam ivide chodikku."
        SupportLanguage.ENGLISH -> "Ask about products, prices, delivery, or FAQs anytime."
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            NexAiAvatar(size = 82.dp)
            Spacer(modifier = Modifier.height(16.dp))
            NexText(
                text = greeting,
                style = MaterialTheme.typography.headlineSmall,
                color = NexWhite,
            )
            Spacer(modifier = Modifier.height(6.dp))
            NexText(
                text = subGreeting,
                style = MaterialTheme.typography.bodyMedium,
                color = NexTextSecondary,
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        items(starterPrompts) { prompt ->
            Surface(
                color = NexSurfaceCard,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, NexSurfaceBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onPromptClick(prompt) }
                    .testTag("starter_prompt_chip"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    NexText(
                        text = prompt,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = NexWhite,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        tint = NexPrimaryBright,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                color = NexPrimaryContainer.copy(alpha = 0.65f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, NexPrimary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onHumanSupportClick() }
                    .testTag("welcome_human_support_card"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SupportAgent,
                        contentDescription = null,
                        tint = NexCyan,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Need a real person?",
                            style = MaterialTheme.typography.titleSmall,
                            color = NexWhite,
                        )
                        Text(
                            text = "Tap to request human customer support",
                            style = MaterialTheme.typography.bodySmall,
                            color = NexTextSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleItem(
    message: ChatMessage,
    onCopy: () -> Unit,
) {
    val isUser = message.senderEnum == MessageSender.USER

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top,
    ) {
        if (!isUser) {
            NexAiAvatar(size = 32.dp, modifier = Modifier.padding(top = 2.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 310.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(
                        RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (isUser) 18.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 18.dp,
                        )
                    )
                    .background(
                        if (isUser) {
                            Brush.linearGradient(listOf(NexPrimary, Color(0xFF1E64E6)))
                        } else {
                            Brush.linearGradient(listOf(NexSurfaceCard, NexSurfaceElevated))
                        }
                    )
                    .border(
                        width = 1.dp,
                        color = if (isUser) NexPrimaryBright.copy(alpha = 0.4f) else NexSurfaceBorder,
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (isUser) 18.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 18.dp,
                        ),
                    )
                    .padding(horizontal = 14.dp, vertical = 11.dp),
            ) {
                NexText(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isUser) Color.White else NexWhite,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp),
            ) {
                Text(
                    text = formatShortTime(message.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = NexTextMuted,
                )
                if (!isUser) {
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.testTag("copy_message_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy reply",
                            tint = NexTextMuted,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StreamingAiBubble(partialText: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Top,
    ) {
        NexAiAvatar(size = 32.dp, modifier = Modifier.padding(top = 2.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = 4.dp,
                        bottomEnd = 18.dp,
                    )
                )
                .background(NexSurfaceCard)
                .border(
                    width = 1.dp,
                    color = NexPrimary.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = 4.dp,
                        bottomEnd = 18.dp,
                    ),
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            if (partialText.isBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = NexCyan,
                        strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Nex AI is thinking…",
                        style = MaterialTheme.typography.bodySmall,
                        color = NexTextSecondary,
                    )
                }
            } else {
                NexText(
                    text = partialText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = NexWhite,
                )
            }
        }
    }
}
