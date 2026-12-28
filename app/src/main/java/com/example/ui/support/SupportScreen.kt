package com.example.ui.support

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BusinessProfile
import com.example.data.DataUiState
import com.example.data.SupportLanguage
import com.example.data.SupportTicket
import com.example.ui.components.DarkCard
import com.example.ui.components.LanguageSelectorRow
import com.example.ui.components.NexText
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.NexBackground
import com.example.ui.theme.NexCyan
import com.example.ui.theme.NexPrimary
import com.example.ui.theme.NexPrimaryBright
import com.example.ui.theme.NexSurface
import com.example.ui.theme.NexSurfaceBorder
import com.example.ui.theme.NexSurfaceCard
import com.example.ui.theme.NexTextMuted
import com.example.ui.theme.NexTextSecondary
import com.example.ui.theme.NexWhite

@Composable
fun SupportScreen(
    businessProfile: BusinessProfile?,
    ticketsState: DataUiState<List<SupportTicket>>,
    defaultCustomerName: String,
    defaultContact: String,
    defaultLanguage: SupportLanguage,
    activeConversationId: String?,
    onSubmitTicket: (
        subject: String,
        message: String,
        customerName: String,
        contactInfo: String,
        preferredLanguage: SupportLanguage,
        conversationId: String?,
        onSuccess: () -> Unit,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    var name by remember(defaultCustomerName) { mutableStateOf(defaultCustomerName) }
    var contact by remember(defaultContact) { mutableStateOf(defaultContact) }
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var preferredLanguage by remember(defaultLanguage) { mutableStateOf(defaultLanguage) }
    var formError by remember { mutableStateOf<String?>(null) }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = NexSurfaceCard,
        unfocusedContainerColor = NexSurfaceCard,
        focusedBorderColor = NexPrimary,
        unfocusedBorderColor = NexSurfaceBorder,
        focusedTextColor = NexWhite,
        unfocusedTextColor = NexWhite,
        cursorColor = NexCyan,
        focusedLabelColor = NexPrimaryBright,
        unfocusedLabelColor = NexTextSecondary,
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NexBackground)
            .imePadding(),
    ) {
        Surface(
            color = NexSurface,
            border = BorderStroke(1.dp, NexSurfaceBorder.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(NexCyan.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SupportAgent,
                        contentDescription = null,
                        tint = NexCyan,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Human Support",
                        style = MaterialTheme.typography.headlineSmall,
                        color = NexWhite,
                    )
                    Text(
                        text = "Connect directly with a real support agent",
                        style = MaterialTheme.typography.bodySmall,
                        color = NexTextSecondary,
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Direct contact info card if owner configured it
            if (!businessProfile?.supportPhone.isNullOrBlank() || !businessProfile?.supportEmail.isNullOrBlank()) {
                item {
                    DarkCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Direct Support Desk",
                                style = MaterialTheme.typography.titleMedium,
                                color = NexWhite,
                            )
                            if (!businessProfile?.supportPhone.isNullOrBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.Phone,
                                        contentDescription = "Support phone",
                                        tint = NexCyan,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = businessProfile.supportPhone,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = NexTextSecondary,
                                    )
                                }
                            }
                            if (!businessProfile?.supportEmail.isNullOrBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.Email,
                                        contentDescription = "Support email",
                                        tint = NexPrimaryBright,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = businessProfile.supportEmail,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = NexTextSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Request Form
            item {
                DarkCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Request a Callback or Help",
                            style = MaterialTheme.typography.titleLarge,
                            color = NexWhite,
                        )
                        Text(
                            text = "Prefer Malayalam, Manglish, or English? Pick below and our team will follow up.",
                            style = MaterialTheme.typography.bodySmall,
                            color = NexTextSecondary,
                        )

                        LanguageSelectorRow(
                            selected = preferredLanguage,
                            onSelected = { preferredLanguage = it },
                        )

                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it; formError = null },
                            label = { Text("Your Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = textFieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("support_name_input"),
                        )

                        OutlinedTextField(
                            value = contact,
                            onValueChange = { contact = it; formError = null },
                            label = { Text("Phone or Email") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = textFieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("support_contact_input"),
                        )

                        OutlinedTextField(
                            value = subject,
                            onValueChange = { subject = it; formError = null },
                            label = { Text("Topic (e.g., Order delay, Refund)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = textFieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("support_subject_input"),
                        )

                        OutlinedTextField(
                            value = message,
                            onValueChange = { message = it; formError = null },
                            label = { Text("How can we help?") },
                            minLines = 3,
                            maxLines = 5,
                            shape = RoundedCornerShape(14.dp),
                            colors = textFieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("support_message_input"),
                        )

                        if (formError != null) {
                            Text(
                                text = formError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }

                        Button(
                            onClick = {
                                if (name.isBlank() || contact.isBlank() || subject.isBlank() || message.isBlank()) {
                                    formError = "Please fill in all fields before submitting."
                                } else {
                                    onSubmitTicket(
                                        subject,
                                        message,
                                        name,
                                        contact,
                                        preferredLanguage,
                                        activeConversationId,
                                    ) {
                                        subject = ""
                                        message = ""
                                        formError = null
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(vertical = 14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NexPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("submit_support_ticket_button"),
                        ) {
                            Text(
                                text = "Send to Human Support",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            // Recent Tickets List
            item {
                Text(
                    text = "Your Support Requests",
                    style = MaterialTheme.typography.titleLarge,
                    color = NexWhite,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }

            when (ticketsState) {
                DataUiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = NexPrimary)
                        }
                    }
                }
                is DataUiState.Error -> {
                    item {
                        Text(
                            text = ticketsState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                is DataUiState.Success -> {
                    if (ticketsState.data.isEmpty()) {
                        item {
                            DarkCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "No human support requests yet. Submit the form above whenever you need personal assistance.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NexTextSecondary,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                    } else {
                        items(ticketsState.data, key = { it.id }) { ticket ->
                            DarkCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        NexText(
                                            text = ticket.subject,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = NexWhite,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        StatusBadge(status = ticket.statusEnum)
                                    }
                                    NexText(
                                        text = ticket.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NexTextSecondary,
                                    )
                                    if (ticket.agentNote.isNotBlank()) {
                                        Surface(
                                            color = NexSurface,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            NexText(
                                                text = "Support note: ${ticket.agentNote}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = NexCyan,
                                                modifier = Modifier.padding(10.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${ticket.languageEnum.nativeLabel} • ${formatTimestamp(ticket.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NexTextMuted,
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
