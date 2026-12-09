package com.learnin.teacher.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.learnin.core.model.Booking
import com.learnin.core.model.BookingStatus
import com.learnin.core.ui.*
import java.text.NumberFormat
import java.util.Locale

fun Number.rupiah(): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale("id", "ID")).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }
    return formatter.format(this)
}

@Composable
fun TeacherRevenueScreen(
    onBack: () -> Unit,
    onRecordClick: (String) -> Unit,
    vm: TeacherBookingsViewModel = viewModel(),
) {
    val bookings by vm.bookings.collectAsState()
    val active = remember(bookings) { bookings.filter { it.status.isActive } }
    val history = remember(bookings) { bookings.filterNot { it.status.isActive } }

    StatHistoryScaffold(
        title = "Riwayat Pendapatan",
        active = active,
        history = history,
        activeEmptyText = "Belum ada pendapatan aktif.",
        historyEmptyText = "Belum ada riwayat pendapatan.",
        trailingText = { b, isActive ->
            val amount = (b.pricePerHour.toLong() * b.durationHours).rupiah()
            if (!isActive && b.status == BookingStatus.Completed) "+$amount" else amount
        },
        onRecordClick = onRecordClick,
        onBack = onBack,
    )
}

@Composable
fun TeacherRatingScreen(
    onBack: () -> Unit,
    onRecordClick: (String) -> Unit,
    vm: TeacherBookingsViewModel = viewModel(),
) {
    val bookings by vm.bookings.collectAsState()
    val active = remember(bookings) { bookings.filter { it.status.isActive } }
    val history = remember(bookings) { bookings.filterNot { it.status.isActive } }

    StatHistoryScaffold(
        title = "Rating Murid",
        active = active,
        history = history,
        activeEmptyText = "Belum ada sesi aktif.",
        historyEmptyText = "Belum ada rating murid.",
        trailingText = { b, _ ->
            b.review?.rating?.let { "★ $it.0" } ?: "-"
        },
        onRecordClick = onRecordClick,
        onBack = onBack,
    )
}

@Composable
private fun StatHistoryScaffold(
    title: String,
    active: List<Booking>,
    history: List<Booking>,
    activeEmptyText: String,
    historyEmptyText: String,
    trailingText: (Booking, Boolean) -> String,
    onRecordClick: (String) -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(topBar = { LearnInTopBar(title, onBack) }) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(vertical = 12.dp),
        ) {
            item(key = "active-header") {
                SectionLabel(
                    text = "Aktif",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            if (active.isEmpty()) {
                item(key = "active-empty") {
                    Text(
                        text = activeEmptyText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            } else {
                itemsIndexed(active, key = { _, b -> "active_${b.id}" }) { index, b ->
                    StatHistoryRow(
                        title = b.studentName,
                        subtitle = "${b.subject} · ${b.dateLabel}",
                        trailing = trailingText(b, true),
                        onClick = { onRecordClick(b.id) },
                        showDivider = index < active.lastIndex,
                    )
                }
            }

            item(key = "section-divider") {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 16.dp),
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                )
            }

            item(key = "history-header") {
                SectionLabel(
                    text = "Riwayat",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            if (history.isEmpty()) {
                item(key = "history-empty") {
                    Text(
                        text = historyEmptyText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            } else {
                itemsIndexed(history, key = { _, b -> "history_${b.id}" }) { index, b ->
                    StatHistoryRow(
                        title = b.studentName,
                        subtitle = "${b.subject} · ${b.dateLabel}",
                        trailing = trailingText(b, false),
                        onClick = { onRecordClick(b.id) },
                        showDivider = index < history.lastIndex,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatHistoryRow(
    title: String,
    subtitle: String,
    trailing: String,
    onClick: () -> Unit,
    showDivider: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = trailing,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
            )
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )
        }
    }
}