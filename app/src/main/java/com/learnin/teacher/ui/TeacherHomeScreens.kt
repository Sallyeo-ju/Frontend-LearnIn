package com.learnin.teacher.ui

import androidx.compose.foundation.clickable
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
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.learnin.core.ui.*
import com.learnin.teacher.data.Student

@Composable
fun StudentCard(student: Student, onClick: () -> Unit) {
    OutlinedCard(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
            Avatar()
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(student.name, fontWeight = FontWeight.Bold)
                Text("${student.subjects.joinToString()} · ${student.level}", style = MaterialTheme.typography.bodySmall)
                Text(student.location, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun TeacherHomeScreen(
    teacherName: String,
    onTabSelected: (MainTab) -> Unit,
    onStudentClick: (String) -> Unit,
    onBookingClick: (String) -> Unit,
    vm: StudentListViewModel = viewModel(),
    bookingsVm: TeacherBookingsViewModel = viewModel(),
) {
    val state by vm.state.collectAsState()
    val bookings by bookingsVm.bookings.collectAsState()
    // Requests needing an answer first, then payments pending, then upcoming sessions.
    val active = bookings.filter { it.status.isActive }.sortedBy { it.status.ordinal }
    MainScaffold(MainTab.Home, onTabSelected) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(Modifier.fillMaxWidth().statusBarsPadding(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Halo, $teacherName", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text("Siap cari murid hari ini?", style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { /* TODO: notifications */ }) { Icon(Icons.Outlined.Notifications, "Notifikasi") }
                }
            }
            if (active.isNotEmpty()) {
                item { SectionLabel("Booking Aktif") }
                items(active, key = { "active-${it.id}" }) { b ->
                    BookingSummaryCard(
                        title = b.studentName,
                        detail = "${b.subject} · ${b.level}",
                        schedule = b.schedule,
                        status = b.status,
                        onClick = { onBookingClick(b.id) },
                    )
                }
            }
            item { SearchField(state.query, vm::search, "Cari guru atau mata pelajaran") }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Murid yang cocok untukmu", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = { /* TODO: filter sheet */ }) { Icon(Icons.Outlined.Tune, "Filter") }
                }
            }
            if (state.loading && state.students.isEmpty()) {
                item { CircularProgressIndicator(Modifier.padding(24.dp)) }
            } else if (state.students.isEmpty()) {
                item { Text("Murid tidak ditemukan") }
            }
            items(state.students, key = { it.id }) { s -> StudentCard(s, onClick = { onStudentClick(s.id) }) }
        }
    }
}

/** "Pesan" tab for teachers. */
@Composable
fun TeacherChatListScreen(
    teacherName: String,
    onTabSelected: (MainTab) -> Unit,
    onOpenChat: (String) -> Unit,
    vm: StudentListViewModel = viewModel(),
) {
    val state by vm.state.collectAsState()
    MainScaffold(MainTab.Chat, onTabSelected) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            Column(Modifier.statusBarsPadding().padding(vertical = 12.dp)) {
                Text("Halo, $teacherName", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Siap mengajar hari ini?", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(12.dp))
                SearchField(state.query, vm::search, "Cari guru atau mata pelajaran")
            }
            LazyColumn {
                items(state.students, key = { it.id }) { s ->
                    ListItem(
                        headlineContent = { Text(s.name, fontWeight = FontWeight.Bold) },
                        supportingContent = { Text("${s.subjects.joinToString()} · ${s.level}", fontSize = 12.sp) },
                        leadingContent = { Avatar() },
                        modifier = Modifier.clickable { onOpenChat(s.id) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}
