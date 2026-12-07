package com.learnin.core.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.learnin.core.model.BookingStatus
import com.learnin.core.theme.StarColor

/** Booking UI shared by both roles; the status labels read the same on either side. */
fun BookingStatus.label(): String = when (this) {
    BookingStatus.Requested -> "Menunggu konfirmasi"
    BookingStatus.Accepted -> "Disetujui"
    BookingStatus.AwaitingPayment -> "Menunggu pembayaran"
    BookingStatus.Upcoming -> "Terjadwal"
    BookingStatus.Completed -> "Selesai"
    BookingStatus.Declined -> "Ditolak"
    BookingStatus.Cancelled -> "Dibatalkan"
}

/** Bookings that still need someone to do something (or are coming up). */
val BookingStatus.isActive: Boolean
    get() = this == BookingStatus.Requested || this == BookingStatus.Accepted || this == BookingStatus.AwaitingPayment || this == BookingStatus.Upcoming

@Composable
fun StatusChip(status: BookingStatus) {
    AssistChip(onClick = {}, label = { Text(status.label(), fontSize = 12.sp) })
}

@Composable
fun BookingSummaryCard(
    title: String,
    detail: String,
    schedule: String,
    status: BookingStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
            Avatar(40.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold)
                Text(detail, style = MaterialTheme.typography.bodySmall)
                Text(schedule, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(4.dp))
                StatusChip(status)
            }
        }
    }
}

/** Tappable 1-5 stars for writing a review (RatingStars is the read-only one). */
@Composable
fun RatingInput(rating: Int, onChange: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        (1..5).forEach { i ->
            IconButton(onClick = { onChange(i) }) {
                Icon(
                    Icons.Filled.Star, "Bintang $i", Modifier.size(36.dp),
                    tint = if (i <= rating) StarColor else MaterialTheme.colorScheme.outlineVariant,
                )
            }
        }
    }
}

@Composable
fun ConfirmDialog(title: String, text: String, confirmText: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmText) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}

/**
 * Space reserved for the QRIS code. TODO(backend): replace the icon with the QR image / payload
 * returned by the payment API; the amount and surrounding layout can stay as they are.
 */
@Composable
fun QrisPlaceholder(total: Int) {
    OutlinedBox {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("QRIS", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier.size(200.dp).border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Outlined.QrCode2, null, Modifier.size(120.dp)) }
            Spacer(Modifier.height(8.dp))
            Text("Total ${total.rupiah()}", fontWeight = FontWeight.Bold)
            Text(
                "Scan kode ini dengan e-wallet atau mobile banking Anda.",
                style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
            )
        }
    }
}

/** One-line explanation of where a booking stands, shown above the action buttons. */
@Composable
fun StatusNote(text: String) {
    OutlinedBox { Text(text, style = MaterialTheme.typography.bodySmall) }
}
