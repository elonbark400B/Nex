package com.example.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.BusinessProfile
import com.example.data.FaqItem
import com.example.data.FaqLanguage
import com.example.data.Product
import com.example.data.SupportLanguage
import com.example.data.SupportTicket
import com.example.data.TicketStatus
import com.example.ui.components.LanguageSelectorRow
import com.example.ui.theme.NexCyan
import com.example.ui.theme.NexPrimary
import com.example.ui.theme.NexPrimaryBright
import com.example.ui.theme.NexPrimaryContainer
import com.example.ui.theme.NexSurfaceBorder
import com.example.ui.theme.NexSurfaceCard
import com.example.ui.theme.NexTextSecondary
import com.example.ui.theme.NexWhite

@Composable
private fun dialogFieldColors() = OutlinedTextFieldDefaults.colors(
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

@Composable
fun ProductEditorDialog(
    existing: Product?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        priceText: String,
        currency: String,
        category: String,
        description: String,
        available: Boolean,
    ) -> Unit,
) {
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var price by remember(existing) {
        mutableStateOf(
            existing?.let {
                if (it.price % 1.0 == 0.0) it.price.toLong().toString() else it.price.toString()
            }.orEmpty()
        )
    }
    var currency by remember(existing) { mutableStateOf(existing?.currency ?: "INR") }
    var category by remember(existing) { mutableStateOf(existing?.category.orEmpty()) }
    var description by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
    var available by remember(existing) { mutableStateOf(existing?.available ?: true) }
    var error by remember { mutableStateOf<String?>(null) }

    val currencies = listOf("INR", "USD", "AED", "EUR")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NexSurfaceCard,
        title = {
            Text(
                text = if (existing == null) "Add Product" else "Edit Product",
                style = MaterialTheme.typography.titleLarge,
                color = NexWhite,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Product Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = dialogFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("product_name_input"),
                )
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it; error = null },
                    label = { Text("Price") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    colors = dialogFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("product_price_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    currencies.forEach { code ->
                        FilterChip(
                            selected = currency == code,
                            onClick = { currency = code },
                            label = { Text(code) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NexPrimaryContainer,
                                selectedLabelColor = NexCyan,
                            ),
                        )
                    }
                }
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = dialogFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("product_category_input"),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Details for AI (optional)") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    colors = dialogFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("product_description_input"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("In Stock", style = MaterialTheme.typography.bodyMedium, color = NexWhite)
                    Switch(
                        checked = available,
                        onCheckedChange = { available = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = NexPrimary),
                    )
                }
                if (error != null) {
                    Text(
                        text = error.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = price.trim().toDoubleOrNull()
                    when {
                        name.isBlank() -> error = "Enter a product name."
                        p == null || p < 0.0 -> error = "Enter a valid non-negative price."
                        else -> onSave(name, price, currency, category, description, available)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NexPrimary),
                modifier = Modifier.testTag("save_product_button"),
            ) {
                Text("Save", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = NexTextSecondary)
            }
        },
    )
}

@Composable
fun FaqEditorDialog(
    existing: FaqItem?,
    onDismiss: () -> Unit,
    onSave: (question: String, answer: String, language: FaqLanguage) -> Unit,
) {
    var question by remember(existing) { mutableStateOf(existing?.question.orEmpty()) }
    var answer by remember(existing) { mutableStateOf(existing?.answer.orEmpty()) }
    var language by remember(existing) { mutableStateOf(existing?.languageEnum ?: FaqLanguage.ALL) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NexSurfaceCard,
        title = {
            Text(
                text = if (existing == null) "Add FAQ" else "Edit FAQ",
                style = MaterialTheme.typography.titleLarge,
                color = NexWhite,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it; error = null },
                    label = { Text("Customer Question") },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    colors = dialogFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("faq_question_input"),
                )
                OutlinedTextField(
                    value = answer,
                    onValueChange = { answer = it; error = null },
                    label = { Text("Answer") },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(12.dp),
                    colors = dialogFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("faq_answer_input"),
                )
                Text("Language", style = MaterialTheme.typography.labelMedium, color = NexTextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(FaqLanguage.ALL, FaqLanguage.ENGLISH).forEach { lang ->
                        FilterChip(
                            selected = language == lang,
                            onClick = { language = lang },
                            label = { Text(lang.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NexPrimaryContainer,
                                selectedLabelColor = NexCyan,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(FaqLanguage.MALAYALAM, FaqLanguage.MANGLISH).forEach { lang ->
                        FilterChip(
                            selected = language == lang,
                            onClick = { language = lang },
                            label = { Text(lang.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NexPrimaryContainer,
                                selectedLabelColor = NexCyan,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                if (error != null) {
                    Text(
                        text = error.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        question.isBlank() -> error = "Enter a question."
                        answer.isBlank() -> error = "Enter an answer."
                        else -> onSave(question, answer, language)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NexPrimary),
                modifier = Modifier.testTag("save_faq_button"),
            ) {
                Text("Save", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = NexTextSecondary)
            }
        },
    )
}

@Composable
fun BusinessProfileDialog(
    existing: BusinessProfile?,
    onDismiss: () -> Unit,
    onSave: (
        businessName: String,
        tagline: String,
        supportPhone: String,
        supportEmail: String,
        defaultLanguage: SupportLanguage,
    ) -> Unit,
) {
    var name by remember(existing) { mutableStateOf(existing?.businessName ?: "Nex AI Store") }
    var tagline by remember(existing) { mutableStateOf(existing?.tagline.orEmpty()) }
    var phone by remember(existing) { mutableStateOf(existing?.supportPhone.orEmpty()) }
    var email by remember(existing) { mutableStateOf(existing?.supportEmail.orEmpty()) }
    var defaultLanguage by remember(existing) {
        mutableStateOf(existing?.languageEnum ?: SupportLanguage.ENGLISH)
    }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NexSurfaceCard,
        title = { Text("Business Settings", color = NexWhite) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Business Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = dialogFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("business_name_input"),
                )
                OutlinedTextField(
                    value = tagline,
                    onValueChange = { tagline = it },
                    label = { Text("Short Description / Greeting") },
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    colors = dialogFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Support Phone (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = dialogFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Support Email (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = dialogFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text("Default AI Language", style = MaterialTheme.typography.labelMedium, color = NexTextSecondary)
                LanguageSelectorRow(
                    selected = defaultLanguage,
                    onSelected = { defaultLanguage = it },
                )
                if (error != null) {
                    Text(
                        text = error.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) error = "Business name is required."
                    else onSave(name, tagline, phone, email, defaultLanguage)
                },
                colors = ButtonDefaults.buttonColors(containerColor = NexPrimary),
                modifier = Modifier.testTag("save_business_settings_button"),
            ) {
                Text("Save", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = NexTextSecondary)
            }
        },
    )
}

@Composable
fun TicketUpdateDialog(
    ticket: SupportTicket,
    onDismiss: () -> Unit,
    onUpdate: (TicketStatus, String) -> Unit,
) {
    var status by remember(ticket) { mutableStateOf(ticket.statusEnum) }
    var note by remember(ticket) { mutableStateOf(ticket.agentNote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NexSurfaceCard,
        title = { Text("Manage Support Request", color = NexWhite) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(ticket.subject, style = MaterialTheme.typography.titleMedium, color = NexWhite)
                Text(
                    text = "${ticket.customerName} • ${ticket.contactInfo}",
                    style = MaterialTheme.typography.bodySmall,
                    color = NexCyan,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TicketStatus.entries.forEach { option ->
                        FilterChip(
                            selected = status == option,
                            onClick = { status = option },
                            label = { Text(option.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NexPrimaryContainer,
                                selectedLabelColor = NexCyan,
                            ),
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Agent Note / Resolution") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    colors = dialogFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("ticket_agent_note_input"),
                )
                if (status == TicketStatus.RESOLVED) {
                    Text(
                        text = "Resolved tickets are locked once saved.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NexTextSecondary,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onUpdate(status, note) },
                colors = ButtonDefaults.buttonColors(containerColor = NexPrimary),
                modifier = Modifier.testTag("save_ticket_status_button"),
            ) {
                Text("Update", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = NexTextSecondary)
            }
        },
    )
}
