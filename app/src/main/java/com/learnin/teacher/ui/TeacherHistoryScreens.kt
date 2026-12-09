package com.learnin.teacher.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.learnin.core.model.Booking
import com.learnin.core.model.BookingStatus
import com.learnin.core.model.UserRole
import com.learnin.core.ui.*

/** "Riwayat Mengajar": every booking in every status; tap one for the detail and its actions. */
@Composable
fun TeacherHistoryScreen(onBack: () -> Unit, onRecordClick: (String) -> Unit, vm: TeacherBookingsViewModel = viewModel()) {
    val records by vm.bookings.collectAsState()
    var query by remember { mutableStateOf("") }
    val filtered = records.filter { query.isBlank() || it.studentName.contains(query, true) || it.subject.contains(query, true) }
    val activeRecords = remember(filtered) {
        filtered.filter { it.status.isActive }
            .sortedBy { it.status.ordinal }
    }
    val historyRecords = remember(filtered) {
        filtered.filterNot { it.status.isActive }
    }

    Scaffold(topBar = { LearnInTopBar("Riwayat Mengajar", onBack) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            SearchField(query, { query = it }, "Cari Riwayat", Modifier.padding(16.dp))
            if (filtered.isEmpty()) {
                Text("Belum ada riwayat murid.",
                    Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            } else{
                LazyColumn (
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ){
                    item(key = "active-header") {
                        SectionLabel(
                            text = "Aktif",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }

                    if (activeRecords.isEmpty()) {
                        item(key = "active-empty") {
                            Text(
                                text = if (query.isBlank()) {
                                    "Anda belum mempunyai booking aktif saat ini."
                                } else {
                                    "Tidak ada booking aktif yang cocok."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            )
                        }
                    } else {
                        items(activeRecords, key = { "active_${it.id}" }) { r ->
                            TeacherRecordListItem(record = r, onClick = { onRecordClick(r.id) })
                        }
                    }

                    item(key = "section-divider") {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 16.dp),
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

                    if (historyRecords.isEmpty()) {
                        item(key = "history-empty") {
                            Text(
                                text = if (query.isBlank()) {
                                    "Belum ada riwayat mengajar."
                                } else {
                                    "Tidak ada riwayat mengajar yang cocok."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            )
                        }
                    } else {
                        items(historyRecords, key = { "history_${it.id}" }) { r ->
                            TeacherRecordListItem(record = r, onClick = { onRecordClick(r.id) })
                        }
                    }
                }
            }
        }
    }
}

private enum class PendingAction { Decline, Cancel, Complete }

/** Booking detail for the teacher. The buttons at the bottom depend on where the booking is in its lifecycle. */
@Composable
fun TeacherRecordDetailScreen(recordId: String, onBack: () -> Unit, vm: TeacherBookingsViewModel = viewModel()) {
    val all by vm.bookings.collectAsState()
    val r = all.firstOrNull { it.id == recordId }
    var pending by remember { mutableStateOf<PendingAction?>(null) }

    Scaffold(topBar = { LearnInTopBar("Detail Pesanan", onBack) }) { padding ->
        if (r == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { Text("Data tidak ditemukan") }
            return@Scaffold
        }
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(48.dp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(r.studentName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    StatusChip(r.status)
                }
            }
            OutlinedBox {
                SectionLabel("Detail Pemesanan")
                Spacer(Modifier.height(4.dp))
                Text("Mata Pelajaran: ${r.subject} · ${r.level}", style = MaterialTheme.typography.bodySmall)
                Text("Topik: ${r.topic}", style = MaterialTheme.typography.bodySmall)
                Text("Metode Pembelajaran: ${r.method}", style = MaterialTheme.typography.bodySmall)
                Text("Jadwal & Waktu: ${r.schedule}", style = MaterialTheme.typography.bodySmall)
                if (r.location.isNotBlank()) Text("Lokasi: ${r.location}", style = MaterialTheme.typography.bodySmall)
                Text("Durasi: ${r.durationHours} Jam", style = MaterialTheme.typography.bodySmall)
            }
            OutlinedBox {
                SectionLabel("Rincian Biaya")
                Spacer(Modifier.height(4.dp))
                LabeledRow("Biaya Sesi (${r.durationHours} jam)", r.sessionFee.rupiah())
                if (r.serviceFee > 0) LabeledRow("Biaya Layanan", r.serviceFee.rupiah())
                HorizontalDivider(Modifier.padding(vertical = 6.dp))
                LabeledRow("Total Pembayaran", r.total.rupiah(), bold = true)
                r.paymentMethod?.let { LabeledRow("Metode Pembayaran", it) }
            }
            if (r.status == BookingStatus.Completed) {
                SectionLabel("Ulasan Murid")
                OutlinedBox {
                    val review = r.review
                    if (review == null) {
                        Text("Murid belum memberi ulasan.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        RatingStars(review.rating)
                        Text(review.text, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            when (r.status) {
                BookingStatus.Requested -> if (r.requestedBy == UserRole.Student) {
                    StatusNote("Murid mengirim permintaan booking ini.")
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SecondaryButton("Tolak", onClick = { pending = PendingAction.Decline  }, modifier = Modifier.weight(1f))
                        PrimaryButton("Terima Booking", onClick = { vm.accept(r.id) }, modifier = Modifier.weight(1f))
                    }
                } else {
                    StatusNote("Anda mengirim permintaan ini. Menunggu murid menerima atau menolak.")
                    SecondaryButton("Batalkan Permintaan", onClick = { pending = PendingAction.Cancel })
                }
                BookingStatus.Accepted -> {
                    StatusNote("Disetujui. Teruskan permintaan ini sebagai konfirmasi ulang agar murid bisa membayar.")
                    PrimaryButton("Teruskan ke Murid", onClick = { vm.forward(r.id) })
                    SecondaryButton("Batalkan Permintaan", onClick = { pending = PendingAction.Cancel })
                }
                BookingStatus.AwaitingPayment ->
                    StatusNote("Sudah diteruskan. Menunggu murid menyelesaikan pembayaran.")
                BookingStatus.Upcoming -> {
                    StatusNote("Pembayaran sudah diterima. Tandai selesai setelah sesi berlangsung.")
                    PrimaryButton("Tandai Sesi Selesai", onClick = { pending = PendingAction.Complete })
                }
                BookingStatus.Completed -> Unit
                BookingStatus.Declined -> StatusNote("Permintaan ini ditolak. Bicarakan di chat; kalau sudah cocok, buat permintaan baru lewat \"+\".")
                BookingStatus.Cancelled -> StatusNote("Booking ini dibatalkan.")
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (-6).dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ){
                Text(
                    "Butuh Bantuan?",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(
                    onClick = { /* TODO: help center */ },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                    modifier = Modifier.defaultMinSize(minWidth = 1.dp, minHeight = 32.dp),
                ){
                    Text(
                        "Klik Disini",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                }
        }
    }

    val id = r?.id
    when (pending) {
        PendingAction.Decline -> ConfirmDialog(
            title = "Tolak booking ini?",
            text = "Murid akan diberi tahu bahwa booking ditolak.",
            confirmText = "Tolak",
            onConfirm = { if (id != null) vm.decline(id); pending = null },
            onDismiss = { pending = null },
        )
        PendingAction.Cancel -> ConfirmDialog(
            title = "Batalkan permintaan ini?",
            text = "Permintaan akan dibatalkan. Anda bisa membuat yang baru lewat tombol \"+\" di chat.",
            confirmText = "Batalkan",
            onConfirm = { if (id != null) vm.cancel(id); pending = null },
            onDismiss = { pending = null },
        )
        PendingAction.Complete -> ConfirmDialog(
            title = "Tandai sesi selesai?",
            text = "Murid akan diminta memberi ulasan.",
            confirmText = "Selesai",
            onConfirm = { if (id != null) vm.complete(id); pending = null },
            onDismiss = { pending = null },
        )
        null -> Unit
    }
}

@Composable
private fun TeacherRecordListItem(
    record: Booking,
    onClick: () -> Unit,
) {
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Avatar(40.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(record.studentName, fontWeight = FontWeight.Bold)
                Text("${record.subject} · ${record.level}", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(4.dp))
                Text("Jadwal & Waktu:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                Text(record.schedule, style = MaterialTheme.typography.bodySmall)
                Text(
                    text = "Total Pembayaran: ${record.total.rupiah()}",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(6.dp))
                StatusChip(record.status)
            }
        }
    }
}
