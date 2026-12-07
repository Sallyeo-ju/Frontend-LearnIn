package com.learnin.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import com.learnin.core.model.BookingStatus
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.learnin.core.model.ChatMessage

@Composable
fun ChatBubble(m: ChatMessage) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.fromMe) Arrangement.End else Arrangement.Start) {
        Column(
            Modifier.widthIn(max = 280.dp)
                .background(
                    if (m.fromMe) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    RoundedCornerShape(12.dp),
                )
                .padding(10.dp),
        ) {
            Text(m.text, fontSize = 14.sp)
            Text(m.time, fontSize = 10.sp, modifier = Modifier.align(Alignment.End))
        }
    }
}

/** One entry in the "+" menu. Add more here later (send file, share location, ...); "Buat Booking" is the first. */
data class ChatMenuItem(
    val label: String,
    val icon: ImageVector,
    val subtitle: String? = null,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

/** Message field + "+" + send, identical for student and teacher. */
@Composable
fun ChatInputBar(draft: String, onDraftChange: (String) -> Unit, onSend: () -> Unit, onPlus: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPlus) { Icon(Icons.Outlined.Add, "Menu tambahan") }
        OutlinedTextField(
            value = draft, onValueChange = onDraftChange,
            placeholder = { Text("Ketik pesan...") },
            modifier = Modifier.weight(1f), shape = RoundedCornerShape(24.dp), singleLine = true,
        )
        IconButton(onClick = onSend) { Icon(Icons.AutoMirrored.Filled.Send, "Kirim") }
    }
}

/** Secondary menu opened by the "+" button, for both roles. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatPlusMenu(items: List<ChatMenuItem>, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 16.dp)) {
            items.forEach { item ->
                ListItem(
                    headlineContent = { Text(item.label, fontWeight = FontWeight.SemiBold) },
                    supportingContent = item.subtitle?.let { { Text(it) } },
                    leadingContent = { Icon(item.icon, null) },
                    modifier = Modifier.clickable(enabled = item.enabled, onClick = item.onClick)
                        .alpha(if (item.enabled) 1f else 0.5f),
                )
            }
        }
    }
}

/** The "Buat Booking" entry, shared so both sides word the disabled state the same way. */
fun bookingMenuItem(canCreate: Boolean, onClick: () -> Unit) = ChatMenuItem(
    label = "Buat Booking",
    icon = Icons.Outlined.CalendarMonth,
    subtitle = if (canCreate) "Kirim permintaan jadwal belajar" else "Masih ada permintaan yang berjalan di chat ini",
    enabled = canCreate,
    onClick = onClick,
)

/** A booking inside the chat: the card, a one-line "what happens next", and up to two inline actions. */
@Composable
fun BookingChatCard(
    title: String,
    detail: String,
    schedule: String,
    status: BookingStatus,
    note: String?,
    onClick: () -> Unit,
    primaryLabel: String? = null,
    onPrimary: () -> Unit = {},
    secondaryLabel: String? = null,
    onSecondary: () -> Unit = {},
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BookingSummaryCard(title, detail, schedule, status, onClick)
        if (note != null) Text(note, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 4.dp))
        if (primaryLabel != null || secondaryLabel != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (secondaryLabel != null) {
                    OutlinedButton(onClick = onSecondary, modifier = Modifier.weight(1f)) { Text(secondaryLabel) }
                }
                if (primaryLabel != null) {
                    Button(onClick = onPrimary, modifier = Modifier.weight(1f)) { Text(primaryLabel) }
                }
            }
        }
    }
}
