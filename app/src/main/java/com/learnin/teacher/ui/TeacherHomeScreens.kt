package com.learnin.teacher.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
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
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.rounded.Star
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import java.text.NumberFormat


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
    onViewAllBookings: () -> Unit = {},
    onManageSchedule: () -> Unit = {},
    onManageCourseOutline: () -> Unit = {},
    onRatingClick: () -> Unit,
    onRevenueClick: () -> Unit,
    onCompletedClick: () -> Unit,
    vm: StudentListViewModel = viewModel(),
    bookingsVm: TeacherBookingsViewModel = viewModel(),
) {
    val bookings by bookingsVm.bookings.collectAsState()
    val stats by bookingsVm.stats.collectAsState()
    // Requests needing an answer first, then payments pending, then upcoming sessions.
    val active = bookings.filter { it.status.isActive }.sortedBy { it.status.ordinal }
    val topActive = active.firstOrNull()
    val today = remember { LocalDate.now() }
    val todayPrefix = remember(today) {
        today.format(DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale("id", "ID")))
    }
    val todayBookings = remember(bookings, todayPrefix) {
        bookings.filter { b ->
            b.status.isActive && b.schedule.startsWith(todayPrefix, ignoreCase = true)
        }
    }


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
                    }
                    IconButton(onClick = { /* TODO: notifications */ }) { Icon(Icons.Outlined.Notifications, "Notifikasi") }
                }
            }

            item(key = "teacher-stats") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("Ringkasan")
                    TeacherStatsCard(
                        totalRevenue = stats.totalRevenue,
                        rating = stats.rating,
                        completedSessions = stats.completedSessions,
                        onRevenueClick = onRevenueClick,
                        onRatingClick = onRatingClick,
                        onCompletedClick = onCompletedClick
                    )
                }
            }

            item(key = "teacher-quick-actions") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("Kelola Pengajaran")
                    TeacherQuickActionGrid(
                        onManageSchedule = onManageSchedule,
                        onManageCourseOutline = onManageCourseOutline,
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
                            title = topActive.studentName,
                            detail = "${topActive.subject} · ${topActive.level}",
                            schedule = topActive.schedule,
                            status = topActive.status,
                            onClick = { onBookingClick(topActive.id) },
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
                    val todayItems = remember(todayBookings){
                        todayBookings.map { booking ->
                            ScheduleItem(
                                booking.id,
                                "${booking.subject} · ${booking.studentName}",
                                booking.level,
                                booking.schedule
                            )
                        }
                    }
                    TodayScheduleCard(
                        today = today,
                        items = todayItems,
                        onItemClick = onBookingClick,
                    )
                }
            }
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

@Composable
fun TeacherSchedulePlaceholderScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            LearnInTopBar(title = "Atur Jadwal", onBack = onBack)
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Pengaturan Jadwal Mengajar",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Atur hari dan jam mengajar yang tersedia untuk murid.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun TeacherQuickActionGrid(
    onManageSchedule: () -> Unit,
    onManageCourseOutline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TeacherActionCard(
            title = "Atur Jadwal",
            subtitle = "Waktu & ketersediaan",
            icon = Icons.Outlined.CalendarMonth,
            onClick = onManageSchedule,
            modifier = Modifier.weight(1f),
        )
        TeacherActionCard(
            title = "Atur Course Outline",
            subtitle = "Materi & silabus kelas",
            icon = Icons.Outlined.Description,
            onClick = onManageCourseOutline,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun TeacherActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun TeacherStatsCard(
    totalRevenue: Int,
    rating: Double,
    completedSessions: Int,
    onRevenueClick: () -> Unit,
    onRatingClick: () -> Unit,
    onCompletedClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val formattedRevenue = remember(totalRevenue) {
        val formatter = NumberFormat.getNumberInstance(Locale("id", "ID"))
        "Rp ${formatter.format(totalRevenue)}"
    }
    val formattedRating = remember(rating) {
        if (rating > 0.0) String.format(Locale.US, "%.1f", rating) else "-"
    }

    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(vertical = 14.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 1. Revenue
            StatBlock(
                value = formattedRevenue,
                label = "Pendapatan",
                onClick = onRevenueClick,
                modifier = Modifier.weight(1f),
            )

            VerticalDivider(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(vertical = 4.dp),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            // 2. Rating
            StatBlock(
                value = formattedRating,
                label = "Rating",
                showStar = rating > 0.0,
                onClick = onRatingClick,
                modifier = Modifier.weight(1f),
            )

            VerticalDivider(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(vertical = 4.dp),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            // 3. Completed Sessions
            StatBlock(
                value = "$completedSessions",
                label = "Sesi Selesai",
                onClick = onCompletedClick,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StatBlock(
    value: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showStar: Boolean = false,
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (showStar) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = "Rating",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}