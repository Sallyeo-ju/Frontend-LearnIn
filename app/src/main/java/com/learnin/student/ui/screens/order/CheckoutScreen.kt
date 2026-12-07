package com.learnin.student.ui.screens.order

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.learnin.core.model.BookingStatus
import com.learnin.core.ui.*
import com.learnin.student.data.model.Order
import com.learnin.student.data.repository.AppGraph
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val QRIS = "QRIS"

class CheckoutViewModel : ViewModel() {
    private val repo = AppGraph.repository
    private val _paying = MutableStateFlow(false)
    val paying: StateFlow<Boolean> = _paying.asStateFlow()
    val orders: StateFlow<List<Order>> = repo.orders

    // TODO(backend): in production the paid state arrives from the payment provider, not from a button.
    fun pay(orderId: String) {
        viewModelScope.launch {
            _paying.value = true
            repo.payOrder(orderId, QRIS)
            _paying.value = false
        }
    }
}

/**
 * Pays an accepted booking with QRIS. Three states: waiting for payment (QR + confirm button),
 * paid (success panel), or not payable (already cancelled, still unanswered...).
 */
@Composable
fun CheckoutScreen(orderId: String, onBack: () -> Unit, onDone: () -> Unit, vm: CheckoutViewModel = viewModel()) {
    val orders by vm.orders.collectAsState()
    val paying by vm.paying.collectAsState()
    val o = orders.firstOrNull { it.id == orderId }

    Scaffold(
        topBar = { LearnInTopBar(if (o?.status == BookingStatus.Upcoming) "Pembayaran" else "Konfirmasi Pesanan", onBack) },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (o == null) {
                Text("Pesanan tidak ditemukan.")
            } else when (o.status) {
                BookingStatus.AwaitingPayment -> {
                    Summary(o)
                    SectionLabel("Metode Pembayaran")
                    QrisPlaceholder(o.total)
                    PrimaryButton(
                        text = if (paying) "Memproses..." else "Saya Sudah Bayar",
                        onClick = { vm.pay(o.id) },
                        enabled = !paying,
                    )
                }
                BookingStatus.Upcoming -> {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.CheckCircle, null, Modifier.size(72.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(8.dp))
                        Text("Pembayaran Berhasil", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Sesi Anda sudah terjadwal.", style = MaterialTheme.typography.bodySmall)
                    }
                    Summary(o)
                    PrimaryButton("Lihat Pesanan", onClick = onDone)
                }
                else -> {
                    StatusNote("Pesanan ini tidak menunggu pembayaran (${o.status.label()}).")
                    SecondaryButton("Kembali", onClick = onBack)
                }
            }
        }
    }
}

@Composable
private fun Summary(o: Order) {
    OutlinedBox {
        SectionLabel("Ringkasan")
        Spacer(Modifier.height(8.dp))
        LabeledRow("Guru", o.teacher.name.substringBefore(","))
        LabeledRow("Pelajaran", o.subject)
        LabeledRow("Jenjang", o.levelGrade)
        LabeledRow("Jadwal", o.schedule)
        LabeledRow("Durasi", o.durationLabel)
        HorizontalDivider(Modifier.padding(vertical = 6.dp))
        LabeledRow("Total", o.total.rupiah(), bold = true)
    }
}
