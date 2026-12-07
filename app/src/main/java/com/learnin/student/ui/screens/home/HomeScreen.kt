package com.learnin.student.ui.screens.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Tune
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
import com.learnin.student.data.model.Teacher
import com.learnin.student.data.repository.AppGraph
import com.learnin.core.ui.BookingSummaryCard
import com.learnin.core.ui.MainScaffold
import com.learnin.core.ui.MainTab
import com.learnin.core.ui.SearchField
import com.learnin.core.ui.SectionLabel
import com.learnin.core.ui.isActive
import com.learnin.student.ui.screens.order.OrdersViewModel
import com.learnin.student.ui.components.TeacherCard
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class TeacherListState(
    val query: String = "",
    val loading: Boolean = true,
    val teachers: List<Teacher> = emptyList(),
)

/** Drives both Home (Beranda) and the teacher list on the Chat (Pesan) tab. */
class TeacherListViewModel : ViewModel() {
    private val repo = AppGraph.repository
    private val _state = MutableStateFlow(TeacherListState())
    val state: StateFlow<TeacherListState> = _state.asStateFlow()

    init { search("") }

    fun search(query: String) {
        _state.update { it.copy(query = query, loading = true) }
        viewModelScope.launch {
            val result = repo.getTeachers(query)
            _state.update { if (it.query == query) it.copy(teachers = result, loading = false) else it }
        }
    }
}

@Composable
fun HomeScreen(
    onTabSelected: (MainTab) -> Unit,
    onTeacherClick: (String) -> Unit,
    onOrderClick: (String) -> Unit,
    vm: TeacherListViewModel = viewModel(),
    ordersVm: OrdersViewModel = viewModel(),
    accountName: String,
) {
    val state by vm.state.collectAsState()
    val orders by ordersVm.orders.collectAsState()
    // Payment due first, then waiting for the teacher, then upcoming sessions.
    val active = orders.filter { it.status.isActive }.sortedBy { if (it.status == BookingStatus.AwaitingPayment) 0 else it.status.ordinal + 1 }

    MainScaffold(MainTab.Home, onTabSelected) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(Modifier.fillMaxWidth().statusBarsPadding(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Halo, $accountName", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text("Siap belajar hari ini?", style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { /* TODO: notifications */ }) { Icon(Icons.Outlined.Notifications, "Notifikasi") }
                }
            }
            if (active.isNotEmpty()) {
                item { SectionLabel("Booking Aktif") }
                items(active, key = { "active-${it.id}" }) { o ->
                    BookingSummaryCard(
                        title = o.teacher.name.substringBefore(","),
                        detail = "${o.subject} · ${o.levelGrade}",
                        schedule = o.schedule,
                        status = o.status,
                        onClick = { onOrderClick(o.id) },
                    )
                }
            }
            item { SearchField(state.query, vm::search, "Cari guru atau mata pelajaran") }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Guru yang cocok untukmu", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = { /* TODO: filter sheet */ }) { Icon(Icons.Outlined.Tune, "Filter") }
                }
            }
            if (state.loading && state.teachers.isEmpty()) {
                item { CircularProgressIndicator(Modifier.padding(24.dp)) }
            } else if (state.teachers.isEmpty()) {
                item { Text("Guru tidak ditemukan", style = MaterialTheme.typography.bodyMedium) }
            }
            items(state.teachers, key = { it.id }) { teacher ->
                TeacherCard(teacher, onClick = { onTeacherClick(teacher.id) })
            }
        }
    }
}
