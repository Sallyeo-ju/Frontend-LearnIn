package com.learnin.student.ui.screens.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.learnin.core.model.BookingStatus
import com.learnin.core.model.UserRole
import com.learnin.core.model.isOpenRequest
import com.learnin.student.data.model.BookingRequest
import com.learnin.core.model.ChatMessage
import com.learnin.core.model.TeacherUnavailability
import com.learnin.student.data.model.Order
import com.learnin.student.data.model.Teacher
import com.learnin.student.data.repository.AppGraph
import com.learnin.core.ui.*
import com.learnin.student.ui.screens.home.TeacherListViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModel : ViewModel() {
    private val repo = AppGraph.repository
    private val teacherId = MutableStateFlow<String?>(null)

    val teacher: StateFlow<Teacher?> = teacherId.filterNotNull()
        .map { repo.getTeacher(it) }
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    val messages: StateFlow<List<ChatMessage>> = teacherId.filterNotNull()
        .flatMapLatest { repo.messages(it) }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    /** Booking cards shown in this chat. */
    val orders: StateFlow<List<Order>> = teacherId.filterNotNull()
        .flatMapLatest { repo.ordersWith(it) }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _unavailability = MutableStateFlow(TeacherUnavailability())
    /** Periods the teacher can't take; the booking sheet greys these out. */
    val unavailability: StateFlow<TeacherUnavailability> = _unavailability.asStateFlow()
    /** Called whenever the sheet opens, so slots booked in the meantime show up as taken. */
    fun refreshAvailability() {
        val id = teacherId.value ?: return
        viewModelScope.launch { _unavailability.value = repo.getUnavailability(id) }
    }

    private val _form = MutableStateFlow(BookingForm())
    val form: StateFlow<BookingForm> = _form.asStateFlow()
    fun updateForm(transform: (BookingForm) -> BookingForm) = _form.update(transform)
    fun clearForm() { _form.value = BookingForm() }

    /** "+" > Buat Booking is only offered while no request in this chat is open. */
    val canCreateBooking: StateFlow<Boolean> = orders
        .map { list -> list.none { it.status.isOpenRequest } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    fun load(id: String) { teacherId.value = id }

    fun send(text: String) {
        val id = teacherId.value ?: return
        if (text.isBlank()) return
        viewModelScope.launch { repo.sendMessage(id, text.trim()) }
    }

    fun submitBooking(onDone: () -> Unit) {
        val t = teacher.value ?: return
        val draft = _form.value.toDraft() ?: return
        viewModelScope.launch {
            repo.submitBooking(BookingRequest(t.id, t.name.substringBefore(","), draft, pricePerHour = t.pricePerHour))
            _form.value = BookingForm()
            onDone()
        }
    }

    fun accept(orderId: String) { viewModelScope.launch { repo.acceptOrder(orderId) } }
    fun decline(orderId: String) { viewModelScope.launch { repo.declineOrder(orderId) } }
}

/** "Pesan" tab: list of teachers the student can chat with. */
@Composable
fun ChatListScreen(
    onTabSelected: (MainTab) -> Unit,
    onOpenChat: (String) -> Unit,
    accountName: String,
    vm: TeacherListViewModel = viewModel(),
) {
    val state by vm.state.collectAsState()
    MainScaffold(MainTab.Chat, onTabSelected) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            Column(Modifier.statusBarsPadding().padding(vertical = 12.dp)) {
                Text("Halo, $accountName", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Siap belajar hari ini?", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(12.dp))
                SearchField(state.query, vm::search, "Cari guru atau mata pelajaran")
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(state.teachers, key = { it.id }) { t ->
                    ListItem(
                        headlineContent = { Text(t.name, fontWeight = FontWeight.Bold) },
                        supportingContent = {
                            Column {
                                Text(t.subjects.joinToString() + " · " + t.levels.joinToString(), fontSize = 12.sp)
                                Text("★ ${t.rating} (${t.reviewCount} ulasan)", fontSize = 12.sp)
                                Text("${t.pricePerHour.rupiah()} / jam", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        },
                        leadingContent = { Avatar() },
                        modifier = Modifier.clickable { onOpenChat(t.id) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    teacherId: String,
    onBack: () -> Unit,
    onOpenOrder: (String) -> Unit,
    onPay: (String) -> Unit,
    vm: ChatViewModel = viewModel(),
) {
    LaunchedEffect(teacherId) { vm.load(teacherId) }
    val teacher by vm.teacher.collectAsState()
    val messages by vm.messages.collectAsState()
    val orders by vm.orders.collectAsState()
    val form by vm.form.collectAsState()
    val unavailability by vm.unavailability.collectAsState()
    val canCreate by vm.canCreateBooking.collectAsState()
    var draft by remember { mutableStateOf("") }
    var showMenu by remember { mutableStateOf(false) }
    var showBooking by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, orders.size) { if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size + orders.size) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(36.dp)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(teacher?.name?.substringBefore(",") ?: "", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Online", fontSize = 11.sp)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali") }
                },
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
            items(orders, key = { "order-${it.id}" }) { o ->
                val fromTeacher = o.requestedBy == UserRole.Teacher
                when (o.status) {
                    BookingStatus.Requested -> if (fromTeacher) {
                        OrderCard(o, "Guru mengirim permintaan booking. Terima untuk melanjutkan.", onOpenOrder,
                            "Terima", { vm.accept(o.id) }, "Tolak", { vm.decline(o.id) })
                    } else {
                        OrderCard(o, "Menunggu guru menjawab permintaan Anda.", onOpenOrder)
                    }
                    BookingStatus.Accepted ->
                        OrderCard(o, "Disetujui. Guru akan meneruskan konfirmasi sebelum Anda bisa membayar.", onOpenOrder)
                    BookingStatus.AwaitingPayment ->
                        OrderCard(o, "Guru sudah mengonfirmasi. Bayar untuk menjadwalkan sesi.", onOpenOrder,
                            "Bayar Sekarang", { onPay(o.id) })
                    else -> OrderCard(o, null, onOpenOrder)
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
    val t = teacher
    LaunchedEffect(showBooking) { if (showBooking) vm.refreshAvailability() }
    if (showBooking && t != null) {
        BookingSheet(
            subjectOptions = t.subjects, form = form, unavailability = unavailability, onChange = vm::updateForm,
            // Swiping the sheet down discards the draft.
            onDismiss = { showBooking = false; vm.clearForm() },
            onSubmit = { vm.submitBooking { showBooking = false } },
        )
    }
}

@Composable
private fun OrderCard(
    o: Order, note: String?, onOpen: (String) -> Unit,
    primaryLabel: String? = null, onPrimary: () -> Unit = {},
    secondaryLabel: String? = null, onSecondary: () -> Unit = {},
) {
    BookingChatCard(
        title = "Booking ${o.subject}",
        detail = "${o.levelGrade} · ${o.topic}",
        schedule = o.schedule,
        status = o.status,
        note = note,
        onClick = { onOpen(o.id) },
        primaryLabel = primaryLabel, onPrimary = onPrimary,
        secondaryLabel = secondaryLabel, onSecondary = onSecondary,
    )
}
