package com.learnin.teacher.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.learnin.core.model.Booking
import com.learnin.core.model.BookingStatus
import com.learnin.core.model.UserRole
import com.learnin.core.ui.*

/**
 * Teacher side of the chat. "+" opens the same secondary menu as the student side (Buat Booking for now),
 * and booking cards carry the teacher's next step: Terima/Tolak a student's request, or Teruskan an accepted one.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherChatScreen(
    studentId: String,
    onBack: () -> Unit,
    onOpenBooking: (String) -> Unit,
    vm: TeacherChatViewModel = viewModel(),
) {
    LaunchedEffect(studentId) { vm.load(studentId) }
    val student by vm.student.collectAsState()
    val messages by vm.messages.collectAsState()
    val bookings by vm.bookings.collectAsState()

    val form by vm.form.collectAsState()
    val unavailability by vm.unavailability.collectAsState()
    val canCreate by vm.canCreateBooking.collectAsState()
    var draft by remember { mutableStateOf("") }
    var showMenu by remember { mutableStateOf(false) }
    var showBooking by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, bookings.size) {
        listState.animateScrollToItem(listState.layoutInfo.totalItemsCount.coerceAtLeast(1) - 1)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(36.dp)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(student?.name ?: "", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Online", fontSize = 11.sp)
                        }
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali") } },
                actions = { IconButton(onClick = {}) { Icon(Icons.Filled.MoreVert, "Menu") } },
            )
        },
        bottomBar = {
            ChatInputBar(draft, { draft = it }, onSend = { vm.send(draft); draft = "" }, onPlus = { showMenu = true })
        },
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { Text("Hari ini", Modifier.fillMaxWidth(), textAlign = TextAlign.Center, fontSize = 11.sp) }
            items(messages, key = { it.id }) { ChatBubble(it) }
            items(bookings, key = { "booking-${it.id}" }) { b ->
                val fromStudent = b.requestedBy == UserRole.Student
                when (b.status) {
                    BookingStatus.Requested -> if (fromStudent) {
                        TeacherBookingCard(b, "Murid mengirim permintaan booking.", onOpenBooking,
                            "Terima", { vm.accept(b.id) }, "Tolak", { vm.decline(b.id) })
                    } else {
                        TeacherBookingCard(b, "Menunggu murid menjawab permintaan Anda.", onOpenBooking)
                    }
                    BookingStatus.Accepted ->
                        TeacherBookingCard(b, "Disetujui. Teruskan sebagai konfirmasi ulang agar murid bisa membayar.", onOpenBooking,
                            "Teruskan", { vm.forward(b.id) })
                    BookingStatus.AwaitingPayment -> TeacherBookingCard(b, "Menunggu murid membayar.", onOpenBooking)
                    else -> TeacherBookingCard(b, null, onOpenBooking)
                }
            }
        }
    }

    if (showMenu) {
        ChatPlusMenu(
            items = listOf(bookingMenuItem(canCreate) { showMenu = false; showBooking = true }),
            onDismiss = { showMenu = false },
        )
    }
    LaunchedEffect(showBooking) { if (showBooking) vm.refreshAvailability() }
    if (showBooking) {
        BookingSheet(
            subjectOptions = vm.subjectOptions, form = form, unavailability = unavailability, onChange = vm::updateForm,
            // Swiping the sheet down discards the draft.
            onDismiss = { showBooking = false; vm.clearForm() },
            onSubmit = { vm.submitBooking { showBooking = false } },
        )
    }
}

@Composable
private fun TeacherBookingCard(
    b: Booking, note: String?, onOpen: (String) -> Unit,
    primaryLabel: String? = null, onPrimary: () -> Unit = {},
    secondaryLabel: String? = null, onSecondary: () -> Unit = {},
) {
    BookingChatCard(
        title = "Booking ${b.subject}",
        detail = "${b.level} · ${b.topic}",
        schedule = b.schedule,
        status = b.status,
        note = note,
        onClick = { onOpen(b.id) },
        primaryLabel = primaryLabel, onPrimary = onPrimary,
        secondaryLabel = secondaryLabel, onSecondary = onSecondary,
    )
}
