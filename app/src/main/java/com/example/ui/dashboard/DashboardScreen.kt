package com.example.ui.dashboard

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BusinessProfile
import com.example.data.Conversation
import com.example.data.DataUiState
import com.example.data.FaqItem
import com.example.data.FaqLanguage
import com.example.data.Product
import com.example.data.SupportLanguage
import com.example.data.SupportTicket
import com.example.data.TicketStatus
import com.example.ui.components.DarkCard
import com.example.ui.components.NexEmptyState
import com.example.ui.components.NexText
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.NexBackground
import com.example.ui.theme.NexCyan
import com.example.ui.theme.NexError
import com.example.ui.theme.NexPrimary
import com.example.ui.theme.NexPrimaryBright
import com.example.ui.theme.NexPrimaryContainer
import com.example.ui.theme.NexSuccess
import com.example.ui.theme.NexSuccessContainer
import com.example.ui.theme.NexSurface
import com.example.ui.theme.NexSurfaceBorder
import com.example.ui.theme.NexSurfaceCard
import com.example.ui.theme.NexTextMuted
import com.example.ui.theme.NexTextSecondary
import com.example.ui.theme.NexWhite

@Composable
fun DashboardScreen(
    businessProfile: BusinessProfile?,
    userEmail: String,
    productsState: DataUiState<List<Product>>,
    faqsState: DataUiState<List<FaqItem>>,
    conversationsState: DataUiState<List<Conversation>>,
    ticketsState: DataUiState<List<SupportTicket>>,
    onSaveBusinessProfile: (String, String, String, String, SupportLanguage, () -> Unit) -> Unit,
    onSaveProduct: (String?, String, String, String, String, String, Boolean, () -> Unit) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onSaveFaq: (String?, String, String, FaqLanguage, () -> Unit) -> Unit,
    onDeleteFaq: (String) -> Unit,
    onUpdateTicketStatus: (String, TicketStatus, String) -> Unit,
    onDeleteTicket: (String) -> Unit,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedSection by remember { mutableIntStateOf(0) } // 0 = Products, 1 = FAQs, 2 = Requests
    var showProductDialog by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var showFaqDialog by remember { mutableStateOf(false) }
    var editingFaq by remember { mutableStateOf<FaqItem?>(null) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var managingTicket by remember { mutableStateOf<SupportTicket?>(null) }

    val products = (productsState as? DataUiState.Success)?.data.orEmpty()
    val faqs = (faqsState as? DataUiState.Success)?.data.orEmpty()
    val conversations = (conversationsState as? DataUiState.Success)?.data.orEmpty()
    val tickets = (ticketsState as? DataUiState.Success)?.data.orEmpty()
    val openTicketCount = tickets.count { it.statusEnum != TicketStatus.RESOLVED }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NexBackground),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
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
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Owner Dashboard",
                            style = MaterialTheme.typography.headlineSmall,
                            color = NexWhite,
                        )
                        Text(
                            text = "${businessProfile?.businessName ?: "Nex AI Store"} • $userEmail",
                            style = MaterialTheme.typography.bodySmall,
                            color = NexTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row {
                        IconButton(
                            onClick = { showSettingsDialog = true },
                            modifier = Modifier.testTag("open_business_settings_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Business settings",
                                tint = NexPrimaryBright,
                            )
                        }
                        IconButton(
                            onClick = onSignOutClick,
                            modifier = Modifier.testTag("sign_out_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = "Sign out",
                                tint = NexTextSecondary,
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 14.dp,
                    bottom = 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Metrics 2x2 Grid
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            MetricTile(
                                label = "Products",
                                value = products.size.toString(),
                                icon = Icons.Rounded.Inventory2,
                                accent = NexPrimaryBright,
                                modifier = Modifier.weight(1f),
                            )
                            MetricTile(
                                label = "FAQs",
                                value = faqs.size.toString(),
                                icon = Icons.Rounded.QuestionAnswer,
                                accent = NexCyan,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            MetricTile(
                                label = "Chats",
                                value = conversations.size.toString(),
                                icon = Icons.Rounded.ChatBubbleOutline,
                                accent = NexSuccess,
                                modifier = Modifier.weight(1f),
                            )
                            MetricTile(
                                label = "Open Support",
                                value = openTicketCount.toString(),
                                icon = Icons.Rounded.SupportAgent,
                                accent = Color(0xFFF59E0B),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Segmented Section Switcher
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(NexSurfaceCard)
                            .border(1.dp, NexSurfaceBorder, RoundedCornerShape(16.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val tabs = listOf("Products", "FAQs", "Requests")
                        tabs.forEachIndexed { index, title ->
                            val selected = selectedSection == index
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) NexPrimary else Color.Transparent)
                                    .clickable { selectedSection = index }
                                    .testTag("dashboard_tab_${title.lowercase()}")
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (selected) Color.White else NexTextSecondary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                // Active Section Content
                when (selectedSection) {
                    0 -> {
                        if (products.isEmpty()) {
                            item {
                                NexEmptyState(
                                    icon = Icons.Rounded.Inventory2,
                                    title = "Add your first product",
                                    subtitle = "Nex AI automatically reads your products and prices to answer customer questions accurately.",
                                    actionLabel = "Add Product",
                                    actionTestTag = "empty_add_product_button",
                                    onAction = {
                                        editingProduct = null
                                        showProductDialog = true
                                    },
                                )
                            }
                        } else {
                            items(products, key = { it.id }) { product ->
                                ProductCard(
                                    product = product,
                                    onEdit = {
                                        editingProduct = product
                                        showProductDialog = true
                                    },
                                    onDelete = { onDeleteProduct(product.id) },
                                )
                            }
                        }
                    }
                    1 -> {
                        if (faqs.isEmpty()) {
                            item {
                                NexEmptyState(
                                    icon = Icons.Rounded.QuestionAnswer,
                                    title = "Add your first FAQ",
                                    subtitle = "Add answers in English, Manglish, or Malayalam so Nex AI gives exact business policies.",
                                    actionLabel = "Add FAQ",
                                    actionTestTag = "empty_add_faq_button",
                                    onAction = {
                                        editingFaq = null
                                        showFaqDialog = true
                                    },
                                )
                            }
                        } else {
                            items(faqs, key = { it.id }) { faq ->
                                FaqCard(
                                    faq = faq,
                                    onEdit = {
                                        editingFaq = faq
                                        showFaqDialog = true
                                    },
                                    onDelete = { onDeleteFaq(faq.id) },
                                )
                            }
                        }
                    }
                    else -> {
                        if (tickets.isEmpty()) {
                            item {
                                NexEmptyState(
                                    icon = Icons.Rounded.SupportAgent,
                                    title = "No human support requests",
                                    subtitle = "When customers request a live agent, their tickets appear here for review and resolution.",
                                )
                            }
                        } else {
                            items(tickets, key = { it.id }) { ticket ->
                                OwnerTicketCard(
                                    ticket = ticket,
                                    onManage = { managingTicket = ticket },
                                    onDelete = { onDeleteTicket(ticket.id) },
                                )
                            }
                        }
                    }
                }
            }
        }

        // FAB for Products & FAQs tabs
        if (selectedSection == 0 || selectedSection == 1) {
            FloatingActionButton(
                onClick = {
                    if (selectedSection == 0) {
                        editingProduct = null
                        showProductDialog = true
                    } else {
                        editingFaq = null
                        showFaqDialog = true
                    }
                },
                containerColor = NexPrimary,
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("dashboard_add_fab"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = if (selectedSection == 0) "Add product" else "Add FAQ",
                )
            }
        }
    }

    if (showProductDialog) {
        ProductEditorDialog(
            existing = editingProduct,
            onDismiss = { showProductDialog = false; editingProduct = null },
            onSave = { name, price, currency, category, description, available ->
                onSaveProduct(
                    editingProduct?.id,
                    name,
                    price,
                    currency,
                    category,
                    description,
                    available,
                ) {
                    showProductDialog = false
                    editingProduct = null
                }
            },
        )
    }

    if (showFaqDialog) {
        FaqEditorDialog(
            existing = editingFaq,
            onDismiss = { showFaqDialog = false; editingFaq = null },
            onSave = { question, answer, lang ->
                onSaveFaq(editingFaq?.id, question, answer, lang) {
                    showFaqDialog = false
                    editingFaq = null
                }
            },
        )
    }

    if (showSettingsDialog) {
        BusinessProfileDialog(
            existing = businessProfile,
            onDismiss = { showSettingsDialog = false },
            onSave = { name, tagline, phone, email, lang ->
                onSaveBusinessProfile(name, tagline, phone, email, lang) {
                    showSettingsDialog = false
                }
            },
        )
    }

    managingTicket?.let { ticket ->
        TicketUpdateDialog(
            ticket = ticket,
            onDismiss = { managingTicket = null },
            onUpdate = { status, note ->
                onUpdateTicketStatus(ticket.id, status, note)
                managingTicket = null
            },
        )
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    DarkCard(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(NexSurfaceCard, accent.copy(alpha = 0.08f))
                    )
                )
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall,
                    color = NexWhite,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = NexTextSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ProductCard(
    product: Product,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    DarkCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NexText(
                        text = product.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = NexWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = if (product.available) NexSuccessContainer else NexSurface,
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = if (product.available) "In Stock" else "Out",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (product.available) NexSuccess else NexTextMuted,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = product.formattedPrice(),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = NexCyan,
                    )
                    if (product.category.isNotBlank()) {
                        Text(
                            text = "  •  ${product.category}",
                            style = MaterialTheme.typography.bodySmall,
                            color = NexTextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (product.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    NexText(
                        text = product.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = NexTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_product_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit product",
                        tint = NexPrimaryBright,
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_product_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete product",
                        tint = NexTextMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun FaqCard(
    faq: FaqItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    DarkCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Surface(
                    color = NexPrimaryContainer,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = faq.languageEnum.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = NexCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                NexText(
                    text = faq.question,
                    style = MaterialTheme.typography.titleMedium,
                    color = NexWhite,
                )
                Spacer(modifier = Modifier.height(4.dp))
                NexText(
                    text = faq.answer,
                    style = MaterialTheme.typography.bodySmall,
                    color = NexTextSecondary,
                )
            }
            Row {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_faq_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit FAQ",
                        tint = NexPrimaryBright,
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_faq_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete FAQ",
                        tint = NexTextMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun OwnerTicketCard(
    ticket: SupportTicket,
    onManage: () -> Unit,
    onDelete: () -> Unit,
) {
    DarkCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 10.dp, end = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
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
            Text(
                text = "${ticket.customerName} • ${ticket.contactInfo} • ${ticket.languageEnum.nativeLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = NexCyan,
            )
            NexText(
                text = ticket.message,
                style = MaterialTheme.typography.bodySmall,
                color = NexTextSecondary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatTimestamp(ticket.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = NexTextMuted,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (ticket.statusEnum != TicketStatus.RESOLVED) {
                        IconButton(
                            onClick = onManage,
                            modifier = Modifier.testTag("manage_ticket_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Update ticket status",
                                tint = NexPrimaryBright,
                            )
                        }
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_ticket_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete ticket",
                            tint = NexError.copy(alpha = 0.8f),
                        )
                    }
                }
            }
        }
    }
}
