package com.learnin.student.ui.screens.order

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.learnin.core.ui.*

/** Written after a session is marked Completed by the teacher. One review per booking. */
@Composable
fun ReviewScreen(orderId: String, onBack: () -> Unit, onDone: () -> Unit, vm: OrdersViewModel = viewModel()) {
    val orders by vm.orders.collectAsState()
    val order = orders.firstOrNull { it.id == orderId }
    var rating by remember { mutableIntStateOf(0) }
    var text by remember { mutableStateOf("") }

    Scaffold(topBar = { LearnInTopBar("Beri Ulasan", onBack) }) { padding ->
        if (order == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { Text("Pesanan tidak ditemukan") }
            return@Scaffold
        }
        Column(
            Modifier.fillMaxSize().padding(padding).imePadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(48.dp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(order.teacher.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Text("${order.subject} · ${order.schedule}", style = MaterialTheme.typography.bodySmall)
                }
            }
            if (order.myReviewRating != null) {
                StatusNote("Anda sudah memberi ulasan untuk sesi ini.")
                Spacer(Modifier.weight(1f))
                SecondaryButton("Kembali", onClick = onBack)
            } else {
                SectionLabel("Bagaimana sesi belajarnya?")
                RatingInput(rating) { rating = it }
                OutlinedTextField(
                    value = text, onValueChange = { text = it },
                    label = { Text("Tulis ulasan Anda") }, minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.weight(1f))
                PrimaryButton(
                    "Kirim Ulasan", enabled = rating > 0,
                    onClick = { vm.review(orderId, rating, text.trim()); onDone() },
                )
            }
        }
    }
}
