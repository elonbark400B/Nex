package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.SupportLanguage
import com.example.data.TicketStatus
import com.example.ui.theme.MalayalamFontFamily
import com.example.ui.theme.NexBackground
import com.example.ui.theme.NexCyan
import com.example.ui.theme.NexPrimary
import com.example.ui.theme.NexPrimaryBright
import com.example.ui.theme.NexPrimaryContainer
import com.example.ui.theme.NexSuccess
import com.example.ui.theme.NexSuccessContainer
import com.example.ui.theme.NexSurfaceBorder
import com.example.ui.theme.NexSurfaceCard
import com.example.ui.theme.NexTextSecondary
import com.example.ui.theme.NexWarning
import com.example.ui.theme.NexWarningContainer
import com.example.ui.theme.containsMalayalamScript
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun NexText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = MaterialTheme.colorScheme.onSurface,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    textAlign: TextAlign? = null,
) {
    val resolvedStyle = if (containsMalayalamScript(text)) {
        style.copy(fontFamily = MalayalamFontFamily)
    } else {
        style
    }
    Text(
        text = text,
        modifier = modifier,
        style = resolvedStyle,
        color = color,
        maxLines = maxLines,
        overflow = overflow,
        textAlign = textAlign,
    )
}

@Composable
fun NexAiAvatar(
    size: Dp = 40.dp,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_nex_avatar)
    } else {
        null
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(NexBackground)
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(listOf(NexCyan, NexPrimary)),
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = R.drawable.img_nex_avatar,
            contentDescription = "Nex AI assistant avatar",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape),
        )
    }
}

@Composable
fun LanguageSelectorRow(
    selected: SupportLanguage,
    onSelected: (SupportLanguage) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Translate,
            contentDescription = "Language selection",
            tint = NexPrimaryBright,
            modifier = Modifier.size(18.dp),
        )
        SupportLanguage.entries.forEach { lang ->
            val isSelected = lang == selected
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) NexPrimary else NexSurfaceCard,
                animationSpec = spring(),
                label = "lang_bg",
            )
            val borderColor by animateColorAsState(
                targetValue = if (isSelected) NexPrimaryBright else NexSurfaceBorder,
                animationSpec = spring(),
                label = "lang_border",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(bgColor)
                    .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                    .clickable { onSelected(lang) }
                    .testTag("lang_chip_${lang.name.lowercase()}")
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                NexText(
                    text = lang.nativeLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (isSelected) Color.White else NexTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun StatusBadge(
    status: TicketStatus,
    modifier: Modifier = Modifier,
) {
    val (bg, fg) = when (status) {
        TicketStatus.OPEN -> NexPrimaryContainer to NexPrimaryBright
        TicketStatus.IN_PROGRESS -> NexWarningContainer to NexWarning
        TicketStatus.RESOLVED -> NexSuccessContainer to NexSuccess
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp),
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun DarkCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        color = NexSurfaceCard,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, NexSurfaceBorder.copy(alpha = 0.7f)),
    ) {
        content()
    }
}

@Composable
fun NexEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    actionTestTag: String = "empty_action_button",
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.linearGradient(
                        listOf(NexPrimaryContainer, NexSurfaceCard)
                    )
                )
                .border(1.dp, NexSurfaceBorder, RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = NexPrimaryBright,
                modifier = Modifier.size(30.dp),
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        NexText(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        NexText(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = NexTextSecondary,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NexPrimary),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag(actionTestTag),
            ) {
                Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

fun formatTimestamp(timestamp: Timestamp?): String {
    if (timestamp == null) return "Just now"
    val formatter = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
    return formatter.format(timestamp.toDate())
}

fun formatShortTime(timestamp: Timestamp?): String {
    if (timestamp == null) return "Now"
    val formatter = SimpleDateFormat("h:mm a", Locale.getDefault())
    return formatter.format(timestamp.toDate())
}
