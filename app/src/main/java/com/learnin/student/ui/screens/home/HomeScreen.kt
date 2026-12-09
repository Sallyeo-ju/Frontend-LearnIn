package com.learnin.student.ui.screens.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.Search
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
import com.learnin.core.ui.ScheduleItem
import com.learnin.core.ui.SectionLabel
import com.learnin.core.ui.SubjectCatalog
import com.learnin.core.ui.SubjectGrid
import com.learnin.core.ui.TodayScheduleCard
import com.learnin.core.ui.isActive
import com.learnin.student.ui.screens.order.OrdersViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class TeacherListState(
    val query: String = "",
    val selectedSubjects: Set<String> = emptySet(),
    val loading: Boolean = true,
    val teachers: List<Teacher> = emptyList(),
)

/** Drives both Home (Beranda) and the teacher list on the Chat (Pesan) tab. */
class TeacherListViewModel : ViewModel() {
    private val repo = AppGraph.repository
    private val _state = MutableStateFlow(TeacherListState())
    val state: StateFlow<TeacherListState> = _state.asStateFlow()
    val subjects: List<String> = SubjectCatalog.chipLabels

    init { loadTeachers(query = "", selectedSubjects = emptySet()) }

    fun search(query: String) {
        loadTeachers(query = query, selectedSubjects = _state.value.selectedSubjects)
    }
    fun selectSubject(subject: String){
        val current = _state.value.selectedSubjects
        val updated = if (subject.equals(SubjectCatalog.ALL_LABEL, ignoreCase = true)) {
            emptySet()
        } else if (current.any { it.equals(subject, ignoreCase = true) }) {
            current.filterNot { it.equals(subject, ignoreCase = true) }.toSet()
        } else {
            current + subject
        }
        loadTeachers(query = _state.value.query, selectedSubjects = updated)
    }

    fun selectOnlySubject(subject: String){
        val updated = if(subject.equals("Semua", ignoreCase = true)){
            emptySet()
        } else{
            setOf(subject)
        }
        loadTeachers(query = _state.value.query, selectedSubjects = updated)
    }
    private fun loadTeachers(query: String, selectedSubjects: Set<String>) {
        _state.update { it.copy(query = query, selectedSubjects = selectedSubjects, loading = true) }
        viewModelScope.launch {
            val result = repo.getTeachers(query)
            val filtered = if (selectedSubjects.isEmpty()) {
                result
            } else {
                // Adjust `it.subjects` / `it.subject` to match your Teacher data model property
                result.filter { teacher ->
                    selectedSubjects.any { chosen ->
                        teacher.subjects.any { it.equals(chosen, ignoreCase = true) }
                    }
                }
            }
            _state.update {
                if (it.query == query && it.selectedSubjects == selectedSubjects) {
                    it.copy(teachers = filtered, loading = false)
                } else it
            }
        }
    }
}

@Composable
fun HomeScreen(
    onTabSelected: (MainTab) -> Unit,
    onOrderClick: (String) -> Unit,
    onSearchClick: () -> Unit = { },
    onSubjectClick: (String) -> Unit = { },
    onViewAllBookings: () -> Unit = { },
    vm: TeacherListViewModel = viewModel(),
    ordersVm: OrdersViewModel = viewModel(),
    accountName: String,
) {
    val state by vm.state.collectAsState()
    val orders by ordersVm.orders.collectAsState()
    // Payment due first, then waiting for the teacher, then upcoming sessions.
    val active = orders.filter { it.status.isActive }
        .sortedBy { if (it.status == BookingStatus.AwaitingPayment) 0 else it.status.ordinal + 1 }
    val topActive = active.firstOrNull()
    val today = remember { LocalDate.now() }
    val todayPrefix = remember(today) {
        today.format(DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale("id", "ID")))
    }
    val todayOrders = remember(orders, todayPrefix) {
        orders.filter { o ->
            o.status.isActive && o.schedule.startsWith(todayPrefix, ignoreCase = true)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        MainScaffold(MainTab.Home, onTabSelected) { padding ->
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 84.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Row(
                        Modifier.fillMaxWidth().statusBarsPadding(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Halo, $accountName",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Siap belajar hari ini?",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        IconButton(onClick = { /* TODO: notifications */ }) {
                            Icon(
                                Icons.Outlined.Notifications,
                                "Notifikasi"
                            )
                        }
                    }
                }

                item(key = "subject-grid") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionLabel("Mata Pelajaran")
                        SubjectGrid(
                            onSubjectClick = { subjectItem ->
                                onSubjectClick(subjectItem.label)
                            },
                        )
                    }
                }

                item(key = "active-section") {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SectionLabel("Booking Aktif", modifier = Modifier.weight(1f))
                            TextButton(onClick = onViewAllBookings) {
                                Text(
                                    "Lihat selengkapnya",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                        if (topActive != null) {
                            BookingSummaryCard(
                                title = topActive.teacher.name.substringBefore(","),
                                detail = "${topActive.subject} · ${topActive.levelGrade}",
                                schedule = topActive.schedule,
                                status = topActive.status,
                                onClick = { onOrderClick(topActive.id) },
                            )
                        } else {
                            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp)) {
                                    Text(
                                        text = "Belum ada booking aktif",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Booking yang sedang berjalan akan muncul di sini",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                    }
                }
                item(key = "today-calendar") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionLabel("Jadwal Hari Ini")
                        val todayItems = remember(todayOrders) {
                            todayOrders.map { order ->
                                ScheduleItem(
                                    id = order.id,
                                    title = "${order.subject} · ${order.teacher.name.substringBefore(",")}",
                                    subtitle = order.levelGrade,
                                    schedule = order.schedule,
                                )
                            }
                        }
                        TodayScheduleCard(
                            today = today,
                            items = todayItems,
                            onItemClick = onOrderClick,
                        )
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = onSearchClick,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 30.dp, bottom = 110.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Cari guru"
            )
        }
    }
}
