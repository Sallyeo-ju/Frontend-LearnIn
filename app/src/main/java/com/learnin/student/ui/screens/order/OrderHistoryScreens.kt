package com.learnin.student.ui.screens.order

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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.learnin.core.model.BookingStatus
import com.learnin.core.model.UserRole
import com.learnin.student.data.model.Order
import com.learnin.student.data.repository.AppGraph
import com.learnin.core.ui.*
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class OrdersViewModel : ViewModel() {
    private val repo = AppGraph.repository
    val orders: StateFlow<List<Order>> = repo.orders
    fun cancel(id: String) { viewModelScope.launch { repo.cancelOrder(id) } }
    fun accept(id: String) { viewModelScope.launch { repo.acceptOrder(id) } }
    fun decline(id: String) { viewModelScope.launch { repo.declineOrder(id) } }
    fun review(id: String, rating: Int, text: String) { viewModelScope.launch { repo.submitReview(id, rating, text) } }
}

@Composable
fun OrderHistoryScreen(onBack: () -> Unit, onOrderClick: (String) -> Unit, vm: OrdersViewModel = viewModel()) {
    val orders by vm.orders.collectAsState()
    var query by remember { mutableStateOf("") }
    val filtered = orders.filter {
        query.isBlank() || it.teacher.name.contains(query, true) || it.subject.contains(query, true)
    }

    val activeBookings = remember(filtered){
        filtered.filter { it.status.isActive }
            .sortedBy {
                if (it.status == BookingStatus.AwaitingPayment) 0
                else it.status.ordinal + 1
            }
    }

    val historyBookings = remember(filtered){
        filtered.filterNot { it.status.isActive }
    }

    Scaffold(topBar = { LearnInTopBar("Daftar Pesanan", onBack) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            SearchField(query, { query = it }, "Cari Riwayat", Modifier.padding(16.dp))
            LazyColumn (
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ){
                item(key ="active-header") {
                    SectionLabel(
                        text = "Aktif",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
                if (activeBookings.isEmpty()){
                    item(key = "active-empty"){
                        Text(
                            text = if (query.isBlank()){
                                "Anda belum mempunyai booking aktif saat ini."
                            } else{
                                "Tidak ada booking aktif yang cocok"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                } else{
                    items(activeBookings, key = { "active_${it.id}"}) { o ->
                        OrderListItem(order = o, onClick = { onOrderClick(o.id) })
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

                if (historyBookings.isEmpty()) {
                    item(key = "history-empty") {
                        Text(
                            text = if (query.isBlank()) {
                                "Belum ada riwayat pemesanan."
                            } else {
                                "Tidak ada riwayat pemesanan yang cocok."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        )
                    }
                } else {
                    items(historyBookings, key = { "history_${it.id}" }) { o ->
                        OrderListItem(order = o, onClick = { onOrderClick(o.id) })
                    }
                }
            }
        }
    }
}


@Composable
private fun OrderListItem(
    order: Order,
    onClick: () -> Unit
){
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Avatar(40.dp)
            Spacer(Modifier.width(12.dp))
            Column (modifier = Modifier.weight(1f)){
                Text(order.teacher.name, fontWeight = FontWeight.Bold)
                Text("${order.subject} · ${order.teacher.levels.joinToString()}", style = MaterialTheme.typography.bodySmall)
                Text("★ ${order.teacher.rating} (${order.teacher.reviewCount} ulasan)", style = MaterialTheme.typography.bodySmall)
                if (order.myReviewRating != null) {
                    Spacer(Modifier.height(4.dp))
                    Text("Ulasan anda", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                    RatingStars(order.myReviewRating)
                    Text(order.myReviewText.orEmpty(), style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(6.dp))
                StatusChip(order.status)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrderDetailScreen(
    orderId: String,
    onBack: () -> Unit,
    onReorder: (String) -> Unit,
    onPay: (String) -> Unit,
    onReview: (String) -> Unit,
    vm: OrdersViewModel = viewModel(),
) {
    val orders by vm.orders.collectAsState()
    val order = orders.firstOrNull { it.id == orderId }
    var confirmCancel by remember { mutableStateOf(false) }
    Scaffold(topBar = { LearnInTopBar("Detail Pesanan", onBack) }) { padding ->
        if (order == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { Text("Pesanan tidak ditemukan") }
            return@Scaffold
        }
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row {
                Avatar(48.dp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(order.teacher.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Text("${order.subject} · ${order.teacher.levels.joinToString()}", style = MaterialTheme.typography.bodySmall)
                    Text("★ ${order.teacher.rating} (${order.teacher.reviewCount} ulasan)", style = MaterialTheme.typography.bodySmall)
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusChip(order.status)
                AssistChip(onClick = {}, label = { Text("Berpengalaman") })
                order.teacher.levels.forEach { AssistChip(onClick = {}, label = { Text(it) }) }
            }
            OutlinedBox {
                SectionLabel("Detail Pemesanan")
                Spacer(Modifier.height(4.dp))
                Text("Mata Pelajaran: ${order.subject} · ${order.levelGrade}", style = MaterialTheme.typography.bodySmall)
                Text("Topik: ${order.topic}", style = MaterialTheme.typography.bodySmall)
                Text("Metode Pembelajaran: ${order.method}", style = MaterialTheme.typography.bodySmall)
                Text("Jadwal & Waktu: ${order.schedule}", style = MaterialTheme.typography.bodySmall)
                if (order.location.isNotBlank()) Text("Lokasi: ${order.location}", style = MaterialTheme.typography.bodySmall)
                Text("Durasi: ${order.durationLabel}", style = MaterialTheme.typography.bodySmall)
                Text("Tarif: ${order.teacher.pricePerHour.rupiah()} / jam", style = MaterialTheme.typography.bodySmall)
            }
            OutlinedBox {
                SectionLabel("Rincian Biaya")
                Spacer(Modifier.height(4.dp))
                LabeledRow("Biaya Sesi (${order.durationLabel.lowercase()})", order.sessionFee.rupiah())
                if (order.serviceFee > 0) LabeledRow("Biaya Layanan", order.serviceFee.rupiah())
                HorizontalDivider(Modifier.padding(vertical = 6.dp))
                LabeledRow("Total Pembayaran", order.total.rupiah(), bold = true)
                order.paymentMethod?.let { LabeledRow("Metode Pembayaran", it) }
            }
            if (order.myReviewRating != null) {
                SectionLabel("Ulasan Anda")
                OutlinedBox {
                    RatingStars(order.myReviewRating)
                    Text(order.myReviewText.orEmpty(), style = MaterialTheme.typography.bodySmall)
                }
            }
            when (order.status) {
                BookingStatus.Requested -> if (order.requestedBy == UserRole.Teacher) {
                    StatusNote("Guru mengirim permintaan booking ini. Terima untuk melanjutkan, atau tolak dan bicarakan dulu di chat.")
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SecondaryButton("Tolak", onClick = { vm.decline(order.id) }, modifier = Modifier.weight(1f))
                        PrimaryButton("Terima", onClick = { vm.accept(order.id) }, modifier = Modifier.weight(1f))
                    }
                } else {
                    StatusNote("Menunggu guru menerima atau menolak permintaan Anda.")
                    SecondaryButton("Batalkan Permintaan", onClick = { confirmCancel = true })
                }
                BookingStatus.Accepted -> {
                    StatusNote("Disetujui. Guru akan meneruskan permintaan ini sebagai konfirmasi ulang; setelah itu Anda bisa membayar.")
                    SecondaryButton("Batalkan Permintaan", onClick = { confirmCancel = true })
                }
                BookingStatus.AwaitingPayment -> {
                    StatusNote("Guru sudah mengonfirmasi ulang permintaan ini. Selesaikan pembayaran untuk menjadwalkan sesi.")
                    PrimaryButton("Bayar dengan QRIS", onClick = { onPay(order.id) })
                    SecondaryButton("Batalkan Pesanan", onClick = { confirmCancel = true })
                }
                BookingStatus.Upcoming ->
                    StatusNote("Sesi terjadwal. Untuk pembatalan atau refund setelah pembayaran, hubungi admin lewat Bantuan.")
                BookingStatus.Completed ->
                    if (order.myReviewRating == null) {
                        PrimaryButton("Beri Ulasan", onClick = { onReview(order.id) })
                    }
                BookingStatus.Declined -> StatusNote("Permintaan ini ditolak. Bicarakan di chat; kalau sudah cocok, buat permintaan baru lewat tombol \"+\".")
                BookingStatus.Cancelled -> StatusNote("Pesanan ini dibatalkan.")
            }

            if (order.status == BookingStatus.Completed){
                PrimaryButton("Pesan Lagi", onClick = { onReorder(order.teacher.id) }, modifier = Modifier.padding(top = 8.dp))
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

    if (confirmCancel) {
        ConfirmDialog(
            title = "Batalkan pesanan?",
            text = "Permintaan ini akan dibatalkan.",
            confirmText = "Batalkan",
            onConfirm = { vm.cancel(orderId); confirmCancel = false },
            onDismiss = { confirmCancel = false },
        )
    }
}
