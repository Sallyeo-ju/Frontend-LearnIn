# CHANGES (v5): Kota at signup, new Buat Booking sheet

Built on v4. Paths are relative to `app/src/main/java/com/learnin/`. Not compiled (no Android SDK where this was made).

## Kota (city) at account setup
- `core/ui/CityPicker.kt` (new): `CityPickerField`, a read-only field that opens a searchable list. City list is `EducationOptions.cities`.
- Step 3 of both setups (`EducationScreen`, `TeacherBackgroundScreen`) now starts with a required "Kota"; the button stays disabled until it is chosen.
  It is only shown while onboarding. Afterwards it is edited in Edit Profil, where "Your Location" is now the same picker.
- Saved into the existing `location` field (`saveSetup(prefs, city)` on both account view models). Seed locations changed to "Jakarta".

## Kelas depends on Jenjang (`EducationScreen`)
- `EducationOptions.gradesByLevel`: SD 1-6, SMP 7-9, SMA 10-12 (replaces `EducationOptions.grades`). Kelas only appears for the jenjang(s) ticked,
  one "Kelas SD" / "Kelas SMP" / "Kelas SMA" row each. Unticking a jenjang removes its kelas. Umum / Mahasiswa is not a choice here, so no kelas for it.
- Heads-up: seed data still has "SMP Kelas 1-3" labels in bookings; the backend should use the same 7-9 / 10-12 numbering.

## Buat Booking sheet (`core/ui/BookingSheet.kt`, rewritten to match the new Figma frames)
- New **Lokasi** field (meeting place). First tap on it asks for location permission (while using the app); if allowed, the address is filled in.
  It is always editable, and the pin icon re-detects. If permission is denied, or nothing is detected, a hint says to type it manually.
  Needs the two location permissions added to `AndroidManifest.xml`. Logic is in `core/location/LocationHelper.kt` (no extra dependencies: `LocationManager` + `Geocoder`).
- **Several sessions in one go**: pick one date, then any number of 1-hour slots on it. Back-to-back slots merge in the label ("10:00 - 12:00, 14:00"). Duration = slot count.
- **Unavailable times are greyed out and can't be picked**: slots the teacher can't take, times already past today, and whole days with nothing left in the calendar.
  Picking another date clears the slots.
- Lokasi is required before "Kirim" (also for online sessions; tell me if you want it optional then).

## Data contract changes (for the backend person)
- `core/model/BookingModels.kt`: new `BookingDraft` (what the sheet sends), `TeacherUnavailability` (blocked slots per date), and `Booking` gets `location`, `date`, `slots`.
- Repositories: `LearnInRepository.getUnavailability(teacherId)`, `TeacherRepository.getMyUnavailability()`; `submitBooking` now takes a `BookingDraft`.
- `core/data/MockAvailability.kt` (new, MOCK ONLY): Sundays off, tomorrow blocked 09:00/15:00/16:00, +3 days fully blocked, plus slots already booked. The real endpoint replaces it.
- `BookingStore.request(...)` takes a `BookingDraft`. Detail screens (student + teacher) show "Lokasi".

---

(previous notes below)

# CHANGES (v4): account setup, "+" menu, two-sided booking flow

Built on v2. Paths are relative to `app/src/main/java/com/learnin/`. Not compiled (no Android SDK where this was made).

## Account setup (mandatory, resumable)
- Register (step 1/3) -> Role (step 2/3) -> Education or Background (step 3/3). Nothing is skipped and back is blocked from Role onward.
- `core/auth/AuthRepository.kt`: accounts keep `role` and `onboarded`. The role is saved the moment it is picked and cannot change.
  Signing in again resumes where the person stopped (no role -> role screen, no setup -> setup screen).
  Google / Apple (mock) create an account with no role, so they also land on the role screen.
- Role screen: "Murid" / "Guru", nothing preselected, Lanjutkan disabled until one is chosen.
- Setup starts blank. Student needs a subject + a level; teacher needs a subject + an education.
- The name typed at Register now shows in the app.

## "+" menu (both sides)
- `core/ui/ChatUi.kt`: `ChatInputBar`, `ChatPlusMenu`, `ChatMenuItem`. To add an item, add it to the `items` list in `ChatScreens.kt` / `TeacherChatScreen.kt`.
- "Buat Booking" is the only item for now. Swiping the sheet down discards the draft.

## Booking flow
Requested --(other side: Terima)--> Accepted ("Disetujui") --(teacher: Teruskan)--> AwaitingPayment --(student pays, QRIS)--> Upcoming -> Completed -> review.
Tolak = Declined; the two keep talking and send a new request from "+".
- `core/model/BookingModels.kt`: new `Accepted` status, `Booking.requestedBy`.
- `core/data/BookingStore.kt`: `request(requestedBy, ...)`, `accept(id, by)`, `forward(id)`; a sender cannot answer their own request;
  one open request per chat (`hasOpenRequest`), "+" > Buat Booking is disabled while one exists. You can book again after it is paid.
- `core/data/ChatStore.kt` (new): one shared conversation per teacher/student pair.
- Chat cards carry the next step inline (Terima / Tolak / Teruskan / Bayar Sekarang); the detail screens have the same actions plus cancel.

## Still stubbed
Filter button, notifications, Verifikasi akun, Pusat Bantuan, Privasi & Sekuriti. Accounts live in memory and are lost when the app is killed.
Every registered student/teacher acts as the demo ids `s1` / `t1`, so they see the seeded demo bookings.

---

(previous notes below)

# CHANGES: booking lifecycle, auth steps, QRIS space

Paths are relative to `app/src/main/java/com/learnin/`. Line numbers are approximate (original file).
Files marked REWRITTEN: replace the whole file with the version in the zip.

## New files (add as-is from the zip)

- `core/auth/RegisterScreens.kt`
- `core/data/BookingStore.kt`
- `core/model/BookingModels.kt`
- `core/ui/BookingUi.kt`
- `student/ui/screens/order/ReviewScreen.kt`

## Modified files

### `core/auth/AuthRepository.kt`
**Around line 19** (insert):
ADD:
```kotlin

    /** TODO(backend): create the account. The role is chosen on the next screen and saved with onboarding. */
    suspend fun register(name: String, email: String, password: String): Result<Unit> {
        delay(400)
        if (name.isBlank() || email.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("Semua kolom wajib diisi"))
        }
        return Result.success(Unit)
    }

    /** TODO(backend): send the reset link. Always succeeds here, like most real APIs (no account enumeration). */
    suspend fun requestPasswordReset(email: String): Result<Unit> {
        delay(400)
        if (email.isBlank()) return Result.failure(IllegalArgumentException("Email wajib diisi"))
        return Result.success(Unit)
    }
```

### `core/auth/AuthScreens.kt`
**Around line 59** (replace):
FIND:
```kotlin
fun LoginScreen(onSignedIn: (UserRole) -> Unit, onGetStarted: () -> Unit, vm: LoginViewModel = viewModel()) {
```
REPLACE WITH:
```kotlin
fun LoginScreen(
    onSignedIn: (UserRole) -> Unit,
    onGetStarted: () -> Unit,
    onForgotPassword: () -> Unit,
    vm: LoginViewModel = viewModel(),
) {
```

**Around line 109** (replace):
FIND:
```kotlin
        TextButton(onClick = { /* TODO: forgot password flow */ }) { Text("Forgot your password?") }
```
REPLACE WITH:
```kotlin
        TextButton(onClick = onForgotPassword) { Text("Forgot your password?") }
```

### `core/model/CoreModels.kt`
**Around line 20** (replace):
FIND:
```kotlin
    val paymentMethods = listOf("Transfer Bank", "OVO", "GoPay", "DANA / E-Wallet")
```
REPLACE WITH:
```kotlin
    val paymentMethods = listOf("QRIS")
```

### `core/ui/AccountUi.kt`
**Around line 43** (insert):
ADD:
```kotlin
    var confirmLogout by remember { mutableStateOf(false) }
```

**Around line 64** (replace):
FIND:
```kotlin
            MenuRow(Icons.AutoMirrored.Outlined.Logout, "Keluar", onLogout)
```
REPLACE WITH:
```kotlin
            MenuRow(Icons.AutoMirrored.Outlined.Logout, "Keluar") { confirmLogout = true }
```

**Around line 70** (insert):
ADD:
```kotlin
    }
    if (confirmLogout) {
        ConfirmDialog(
            title = "Keluar dari akun?",
            text = "Anda perlu masuk lagi untuk melanjutkan.",
            confirmText = "Keluar",
            onConfirm = { confirmLogout = false; onLogout() },
            onDismiss = { confirmLogout = false },
        )
```

### `navigation/AppNavHost.kt`
**Around line 13** (insert):
ADD:
```kotlin
import com.learnin.core.auth.ForgotPasswordScreen
```

**Around line 14** (insert):
ADD:
```kotlin
import com.learnin.core.auth.RegisterScreen
```

**Around line 24** (insert):
ADD:
```kotlin
import com.learnin.student.ui.screens.order.ReviewScreen
```

**Around line 31** (insert):
ADD:
```kotlin
    const val REGISTER = "register"
    const val FORGOT = "forgot_password"
```

**Around line 44** (insert):
ADD:
```kotlin
    const val REVIEW = "review/{id}"
```

**Around line 61** (insert):
ADD:
```kotlin
    fun review(id: String) = "review/$id"
```

**Around line 106** (replace):
FIND:
```kotlin
            LoginScreen(onSignedIn = ::toHome, onGetStarted = { nav.navigate(Routes.ROLE) })
```
REPLACE WITH:
```kotlin
            LoginScreen(
                onSignedIn = ::toHome,
                onGetStarted = { nav.navigate(Routes.REGISTER) },
                onForgotPassword = { nav.navigate(Routes.FORGOT) },
            )
        }
        composable(Routes.REGISTER) {
            RegisterScreen(onRegistered = { nav.navigate(Routes.ROLE) }, onBack = { nav.popBackStack() })
        }
        composable(Routes.FORGOT) {
            ForgotPasswordScreen(onBack = { nav.popBackStack() })
```

**Around line 119** (replace):
FIND:
```kotlin
            HomeScreen({ nav.switchTab(UserRole.Student, it) }, { nav.navigate(Routes.teacher(it)) }, accountName = studentProfile.name)
```
REPLACE WITH:
```kotlin
            HomeScreen(
                onTabSelected = { nav.switchTab(UserRole.Student, it) },
                onTeacherClick = { nav.navigate(Routes.teacher(it)) },
                onOrderClick = { nav.navigate(Routes.order(it)) },
                accountName = studentProfile.name,
            )
```

**Around line 138** (replace):
FIND:
```kotlin
            ChatScreen(id, onBack = { nav.popBackStack() }, onBookNow = { nav.navigate(Routes.checkout(id)) })
```
REPLACE WITH:
```kotlin
            ChatScreen(
                id,
                onBack = { nav.popBackStack() },
                onOpenOrder = { nav.navigate(Routes.order(it)) },
                onPay = { nav.navigate(Routes.checkout(it)) },
            )
```

**Around line 142** (replace):
FIND:
```kotlin
                teacherId = entry.arguments!!.getString("id")!!,
```
REPLACE WITH:
```kotlin
                orderId = entry.arguments!!.getString("id")!!,
```

**Around line 144** (replace):
FIND:
```kotlin
                onPaid = { nav.popBackStack() }, // back to chat, which now shows "Booking Confirmed"
```
REPLACE WITH:
```kotlin
                onDone = { nav.popBackStack() }, // back to wherever the student came from; it now shows "Terjadwal"
```

**Around line 161** (insert):
ADD:
```kotlin
                onPay = { nav.navigate(Routes.checkout(it)) },
                onReview = { nav.navigate(Routes.review(it)) },
            )
        }
        composable(Routes.REVIEW, idArg) { entry ->
            ReviewScreen(
                orderId = entry.arguments!!.getString("id")!!,
                onBack = { nav.popBackStack() },
                onDone = { nav.popBackStack() },
```

**Around line 172** (replace):
FIND:
```kotlin
            TeacherHomeScreen(teacherAccount.name, { nav.switchTab(UserRole.Teacher, it) }, { nav.navigate(Routes.tStudent(it)) })
```
REPLACE WITH:
```kotlin
            TeacherHomeScreen(
                teacherName = teacherAccount.name,
                onTabSelected = { nav.switchTab(UserRole.Teacher, it) },
                onStudentClick = { nav.navigate(Routes.tStudent(it)) },
                onBookingClick = { nav.navigate(Routes.tRecord(it)) },
            )
```

**Around line 190** (replace):
FIND:
```kotlin
            TeacherChatScreen(entry.arguments!!.getString("id")!!, onBack = { nav.popBackStack() })
```
REPLACE WITH:
```kotlin
            TeacherChatScreen(
                entry.arguments!!.getString("id")!!,
                onBack = { nav.popBackStack() },
                onOpenBooking = { nav.navigate(Routes.tRecord(it)) },
            )
```

### `student/data/model/Models.kt`
**Around line 2** (insert):
ADD:
```kotlin

import com.learnin.core.model.BookingStatus
```

**Around line 37** (delete):
FIND:
```kotlin
enum class OrderStatus { Confirmed, Completed }

```
REPLACE WITH: (nothing, delete)

**Around line 43** (insert):
ADD:
```kotlin
    val topic: String,
```

**Around line 49** (replace):
FIND:
```kotlin
    val paymentMethod: String,
    val status: OrderStatus,
```
REPLACE WITH:
```kotlin
    val paymentMethod: String?,   // null until paid
    val status: BookingStatus,
```

### `student/data/repository/FakeLearnInRepository.kt`
**Around line 3** (insert):
ADD:
```kotlin
import com.learnin.core.data.BookingStore
import com.learnin.core.data.MockIdentity
import com.learnin.core.model.Booking
```

**Around line 5** (insert):
ADD:
```kotlin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
```

**Around line 6** (insert):
ADD:
```kotlin
import kotlinx.coroutines.flow.Flow
```

**Around line 7** (insert):
ADD:
```kotlin
import kotlinx.coroutines.flow.SharingStarted
```

**Around line 9** (insert):
ADD:
```kotlin
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
```

**Around line 56** (replace):
FIND:
```kotlin
    private val _orders = MutableStateFlow(
        listOf(
            Order(
                id = "o1", teacher = teachers[0], subject = "Matematika", levelGrade = "SMP Kelas 1",
                method = "Tatap Muka (Offline)", schedule = "Rabu, 14 Okt 2026 | 16:00 - 18:00",
                durationLabel = "2 Jam", sessionFee = 160_000, serviceFee = 5_000,
                paymentMethod = "GoPay", status = OrderStatus.Completed,
                myReviewRating = 4, myReviewText = "Gurunya sangat baik, saya dibuat permen, dan saya jadi lebih rajin belajar matematika",
            ),
        )
```
REPLACE WITH:
```kotlin
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val store = BookingStore

    private fun toOrders(list: List<Booking>): List<Order> = list
        .filter { it.studentId == MockIdentity.STUDENT_ID }
        .mapNotNull { b -> teachers.firstOrNull { it.id == b.teacherId }?.let { b.toOrder(it) } }

    private fun Booking.toOrder(teacher: Teacher) = Order(
        id = id, teacher = teacher, subject = subject, topic = topic, levelGrade = level, method = method,
        schedule = schedule, durationLabel = "$durationHours Jam", sessionFee = sessionFee, serviceFee = serviceFee,
        paymentMethod = paymentMethod, status = status,
        myReviewRating = review?.rating, myReviewText = review?.text,
```

**Around line 67** (replace):
FIND:
```kotlin
    override val orders = _orders.asStateFlow()
```
REPLACE WITH:
```kotlin

    override val orders: StateFlow<List<Order>> = store.bookings
        .map { toOrders(it) }
        .stateIn(scope, SharingStarted.Eagerly, toOrders(store.bookings.value))
```

**Around line 70** (delete):
FIND:
```kotlin
    private val bookingStore = mutableMapOf<String, MutableStateFlow<BookingRequest?>>()
    private val confirmedStore = mutableMapOf<String, MutableStateFlow<Boolean>>()
```
REPLACE WITH: (nothing, delete)

**Around line 105** (replace):
FIND:
```kotlin
    private fun bookingFlow(id: String) = bookingStore.getOrPut(id) { MutableStateFlow(null) }
    private fun confirmedFlow(id: String) = confirmedStore.getOrPut(id) { MutableStateFlow(false) }

    override fun pendingBooking(teacherId: String) = bookingFlow(teacherId).asStateFlow()
    override fun isBookingConfirmed(teacherId: String) = confirmedFlow(teacherId).asStateFlow()
```
REPLACE WITH:
```kotlin
    override fun ordersWith(teacherId: String): Flow<List<Order>> = orders.map { list -> list.filter { it.teacher.id == teacherId } }
```

**Around line 112** (replace):
FIND:
```kotlin
        confirmedFlow(request.teacherId).value = false
        bookingFlow(request.teacherId).value = request
```
REPLACE WITH:
```kotlin
        store.request(
            teacherId = request.teacherId, teacherName = request.teacherName,
            studentId = MockIdentity.STUDENT_ID, studentName = _profile.value.name,
            subject = request.subject, topic = request.topic, level = request.level,
            dateLabel = request.dateLabel, timeLabel = request.timeLabel,
            durationHours = request.durationHours, pricePerHour = request.pricePerHour,
        )
```

**Around line 120** (replace):
FIND:
```kotlin
    override suspend fun confirmBooking(teacherId: String, paymentMethod: String) {
```
REPLACE WITH:
```kotlin
    override suspend fun cancelOrder(orderId: String) = store.cancel(orderId)

    // TODO(backend): the QRIS payment is confirmed by the payment provider's callback, not by the app.
    override suspend fun payOrder(orderId: String, method: String) {
```

**Around line 122** (replace):
FIND:
```kotlin
        val req = bookingFlow(teacherId).value ?: return
        val teacher = teachers.first { it.id == teacherId }
        _orders.update {
            listOf(
                Order(
                    id = "o${it.size + 1}", teacher = teacher, subject = req.subject, levelGrade = req.level,
                    method = "Online", schedule = "${req.dateLabel} | ${req.timeLabel}",
                    durationLabel = "${req.durationHours} Jam", sessionFee = req.total, serviceFee = 0,
                    paymentMethod = paymentMethod, status = OrderStatus.Confirmed,
                )
            ) + it
        }
        confirmedFlow(teacherId).value = true
        bookingFlow(teacherId).value = null
```
REPLACE WITH:
```kotlin
        store.pay(orderId, method)
```

**Around line 137** (insert):
ADD:
```kotlin

    override suspend fun submitReview(orderId: String, rating: Int, text: String) = store.review(orderId, rating, text)
```

**Around line 142** (replace):
FIND:
```kotlin
    override fun order(id: String) = _orders.value.firstOrNull { it.id == id }
```
REPLACE WITH:
```kotlin
    override fun order(id: String) = orders.value.firstOrNull { it.id == id }
```

### `student/data/repository/LearnInRepository.kt`
**Around line 5** (insert):
ADD:
```kotlin
import kotlinx.coroutines.flow.Flow
```

**Around line 11** (insert):
ADD:
```kotlin
 *
 * Booking lifecycle (see core/model/BookingModels.kt):
 * student [submitBooking] -> teacher accepts -> student [payOrder] (QRIS) -> teacher completes -> student [submitReview].
```

**Around line 22** (replace):
FIND:
```kotlin
    fun pendingBooking(teacherId: String): StateFlow<BookingRequest?>
    fun isBookingConfirmed(teacherId: String): StateFlow<Boolean>
```
REPLACE WITH:
```kotlin
    /** Orders between the signed-in student and one teacher (shown as cards in that chat). */
    fun ordersWith(teacherId: String): Flow<List<Order>>
```

**Around line 25** (replace):
FIND:
```kotlin
    suspend fun confirmBooking(teacherId: String, paymentMethod: String)
```
REPLACE WITH:
```kotlin
    suspend fun cancelOrder(orderId: String)
    suspend fun payOrder(orderId: String, method: String)
    suspend fun submitReview(orderId: String, rating: Int, text: String)
```

### `student/ui/components/TeacherCard.kt`
**Around line 7** (insert):
ADD:
```kotlin
import androidx.compose.runtime.Composable
```

### `student/ui/screens/chat/ChatScreens.kt`
**Around line 26** (replace):
FIND:
```kotlin
import com.learnin.student.data.model.BookingRequest
```
REPLACE WITH:
```kotlin
import com.learnin.core.model.BookingStatus
```

**Around line 28** (insert):
ADD:
```kotlin
import com.learnin.student.data.model.Order
```

**Around line 49** (replace):
FIND:
```kotlin
    val pendingBooking: StateFlow<BookingRequest?> = teacherId.filterNotNull()
        .flatMapLatest { repo.pendingBooking(it) }
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    val bookingConfirmed: StateFlow<Boolean> = teacherId.filterNotNull()
        .flatMapLatest { repo.isBookingConfirmed(it) }
        .stateIn(viewModelScope, SharingStarted.Lazily, false)
```
REPLACE WITH:
```kotlin
    /** Booking cards shown in this chat. */
    val orders: StateFlow<List<Order>> = teacherId.filterNotNull()
        .flatMapLatest { repo.ordersWith(it) }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
```

**Around line 109** (replace):
FIND:
```kotlin
    onBookNow: () -> Unit,
```
REPLACE WITH:
```kotlin
    onOpenOrder: (String) -> Unit,
    onPay: (String) -> Unit,
```

**Around line 115** (replace):
FIND:
```kotlin
    val pending by vm.pendingBooking.collectAsState()
    val confirmed by vm.bookingConfirmed.collectAsState()
```
REPLACE WITH:
```kotlin
    val orders by vm.orders.collectAsState()
```

**Around line 120** (replace):
FIND:
```kotlin
    LaunchedEffect(messages.size) { if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size) }
```
REPLACE WITH:
```kotlin
    LaunchedEffect(messages.size, orders.size) { if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size + orders.size) }
```

**Around line 164** (replace):
FIND:
```kotlin
            item {
                when {
                    confirmed -> Text("Booking Confirmed", Modifier.fillMaxWidth(), textAlign = TextAlign.Center, fontSize = 12.sp)
                    pending != null -> OutlinedButton(onClick = onBookNow, shape = MaterialTheme.shapes.medium) { Text("Book Sekarang") }
```
REPLACE WITH:
```kotlin
            items(orders, key = { "order-${it.id}" }) { o ->
                Column {
                    BookingSummaryCard(
                        title = "Booking ${o.subject}",
                        detail = "${o.levelGrade} · ${o.topic}",
                        schedule = o.schedule,
                        status = o.status,
                        onClick = { onOpenOrder(o.id) },
                    )
                    if (o.status == BookingStatus.AwaitingPayment) {
                        Spacer(Modifier.height(8.dp))
                        PrimaryButton("Bayar Sekarang", onClick = { onPay(o.id) })
                    }
```

### `student/ui/screens/home/HomeScreen.kt`
**Around line 18** (insert):
ADD:
```kotlin
import com.learnin.core.model.BookingStatus
```

**Around line 20** (insert):
ADD:
```kotlin
import com.learnin.core.ui.BookingSummaryCard
```

**Around line 23** (insert):
ADD:
```kotlin
import com.learnin.core.ui.SectionLabel
import com.learnin.core.ui.isActive
import com.learnin.student.ui.screens.order.OrdersViewModel
```

**Around line 54** (insert):
ADD:
```kotlin
    onOrderClick: (String) -> Unit,
```

**Around line 55** (insert):
ADD:
```kotlin
    ordersVm: OrdersViewModel = viewModel(),
```

**Around line 58** (insert):
ADD:
```kotlin
    val orders by ordersVm.orders.collectAsState()
    // Payment due first, then waiting for the teacher, then upcoming sessions.
    val active = orders.filter { it.status.isActive }.sortedBy { if (it.status == BookingStatus.AwaitingPayment) 0 else it.status.ordinal + 1 }
```

**Around line 72** (insert):
ADD:
```kotlin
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
```

### `student/ui/screens/order/CheckoutScreen.kt`
REWRITTEN - replace the whole file with the version in the zip.

### `student/ui/screens/order/OrderHistoryScreens.kt`
**Around line 17** (insert):
ADD:
```kotlin
import androidx.lifecycle.viewModelScope
import com.learnin.core.model.BookingStatus
```

**Around line 21** (insert):
ADD:
```kotlin
import kotlinx.coroutines.launch
```

**Around line 25** (replace):
FIND:
```kotlin
    fun order(id: String) = repo.order(id)
```
REPLACE WITH:
```kotlin
    fun cancel(id: String) { viewModelScope.launch { repo.cancelOrder(id) } }
    fun review(id: String, rating: Int, text: String) { viewModelScope.launch { repo.submitReview(id, rating, text) } }
```

**Around line 58** (insert):
ADD:
```kotlin
                                StatusChip(o.status)
```

**Around line 70** (replace):
FIND:
```kotlin
fun OrderDetailScreen(orderId: String, onBack: () -> Unit, onReorder: (String) -> Unit, vm: OrdersViewModel = viewModel()) {
    val order = vm.order(orderId)
```
REPLACE WITH:
```kotlin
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
```

**Around line 91** (insert):
ADD:
```kotlin
                StatusChip(order.status)
```

**Around line 98** (insert):
ADD:
```kotlin
                Text("Topik: ${order.topic}", style = MaterialTheme.typography.bodySmall)
```

**Around line 110** (replace):
FIND:
```kotlin
                LabeledRow("Metode Pembayaran", order.paymentMethod)
```
REPLACE WITH:
```kotlin
                order.paymentMethod?.let { LabeledRow("Metode Pembayaran", it) }
```

**Around line 119** (insert):
ADD:
```kotlin
            when (order.status) {
                BookingStatus.Requested -> {
                    StatusNote("Menunggu guru menerima atau menolak permintaan Anda.")
                    SecondaryButton("Batalkan Permintaan", onClick = { confirmCancel = true })
                }
                BookingStatus.AwaitingPayment -> {
                    StatusNote("Guru menerima permintaan Anda. Selesaikan pembayaran untuk mengonfirmasi sesi.")
                    PrimaryButton("Bayar dengan QRIS", onClick = { onPay(order.id) })
                    SecondaryButton("Batalkan Pesanan", onClick = { confirmCancel = true })
                }
                BookingStatus.Upcoming ->
                    StatusNote("Sesi terjadwal. Untuk pembatalan atau refund setelah pembayaran, hubungi admin lewat Bantuan.")
                BookingStatus.Completed ->
                    if (order.myReviewRating == null) {
                        PrimaryButton("Beri Ulasan", onClick = { onReview(order.id) })
                    }
                BookingStatus.Declined -> StatusNote("Guru tidak dapat menerima jadwal ini. Coba jadwal lain atau guru lain.")
                BookingStatus.Cancelled -> StatusNote("Pesanan ini dibatalkan.")
            }
```

**Around line 123** (insert):
ADD:
```kotlin

    if (confirmCancel) {
        ConfirmDialog(
            title = "Batalkan pesanan?",
            text = "Permintaan ini akan dibatalkan.",
            confirmText = "Batalkan",
            onConfirm = { vm.cancel(orderId); confirmCancel = false },
            onDismiss = { confirmCancel = false },
        )
    }
```

### `teacher/data/TeacherModels.kt`
**Around line 33** (delete):
FIND:
```kotlin
/** What the teacher fills in on the "Buat Booking" sheet. */
data class BookingDraft(
    val studentId: String,
    val studentName: String,
    val subject: String,
    val topic: String,
    val level: String,
    val dateLabel: String,
    val timeLabel: String,
    val durationHours: Int,
    val hourlyRate: Int,
) {
    val total: Int get() = hourlyRate * durationHours
}

/** Lifecycle shown in the chat: teacher sends -> student pays -> both see the summary. */
sealed interface BookingState {
    data object None : BookingState
    data class AwaitingPayment(val draft: BookingDraft) : BookingState
    data class Confirmed(val draft: BookingDraft) : BookingState
}

data class TeachingRecord(
    val id: String,
    val student: Student,
    val subject: String,
    val levelGrade: String,
    val method: String,
    val schedule: String,
    val durationLabel: String,
    val sessionFee: Int,
    val serviceFee: Int,
    val paymentMethod: String,
) {
    val total: Int get() = sessionFee + serviceFee
}

```
REPLACE WITH: (nothing, delete)

### `teacher/data/TeacherRepository.kt`
**Around line 3** (insert):
ADD:
```kotlin
import com.learnin.core.data.BookingStore
import com.learnin.core.data.MockIdentity
import com.learnin.core.model.Booking
```

**Around line 8** (insert):
ADD:
```kotlin
import kotlinx.coroutines.flow.Flow
```

**Around line 9** (insert):
ADD:
```kotlin
import kotlinx.coroutines.flow.SharingStarted
```

**Around line 11** (insert):
ADD:
```kotlin
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
```

**Around line 12** (delete):
FIND:
```kotlin
import kotlinx.coroutines.launch
```
REPLACE WITH: (nothing, delete)

**Around line 14** (replace):
FIND:
```kotlin
/** Everything the teacher UI needs from data. Swap [FakeTeacherRepository] for a remote one later. */
```
REPLACE WITH:
```kotlin
/**
 * Everything the teacher UI needs from data. Swap [FakeTeacherRepository] for a remote one later.
 *
 * Booking lifecycle (see core/model/BookingModels.kt): students send requests; the teacher can
 * [acceptBooking] or [declineBooking] them, and [completeBooking] once the session has happened.
 */
```

**Around line 17** (replace):
FIND:
```kotlin
    val history: StateFlow<List<TeachingRecord>>
```
REPLACE WITH:
```kotlin

    /** Every booking addressed to the signed-in teacher, in every status. */
    val bookings: StateFlow<List<Booking>>
```

**Around line 25** (replace):
FIND:
```kotlin
    fun bookingState(studentId: String): StateFlow<BookingState>
    suspend fun createBooking(draft: BookingDraft)
```
REPLACE WITH:
```kotlin
    /** Bookings between the signed-in teacher and one student (shown as cards in that chat). */
    fun bookingsWith(studentId: String): Flow<List<Booking>>
    suspend fun acceptBooking(id: String)
    suspend fun declineBooking(id: String)
    suspend fun completeBooking(id: String)
```

**Around line 29** (delete):
FIND:
```kotlin
    fun record(id: String): TeachingRecord?
```
REPLACE WITH: (nothing, delete)

**Around line 35** (insert):
ADD:
```kotlin
    private val store = BookingStore
```

**Around line 58** (replace):
FIND:
```kotlin
    private val _history = MutableStateFlow(
        listOf(
            TeachingRecord(
                "r1", students[0], "Matematika", "SD Kelas 1", "Tatap Muka (Offline)",
                "Rabu, 14 Okt 2026 | 16:00 - 17:30", "2 Jam", 160_000, 5_000, "GoPay",
            )
        )
    )
    override val history = _history.asStateFlow()
```
REPLACE WITH:
```kotlin
    private fun mine(list: List<Booking>) = list.filter { it.teacherId == MockIdentity.TEACHER_ID }

    override val bookings: StateFlow<List<Booking>> = store.bookings
        .map { mine(it) }
        .stateIn(scope, SharingStarted.Eagerly, mine(store.bookings.value))
```

**Around line 69** (delete):
FIND:
```kotlin
    private val bookingStore = mutableMapOf<String, MutableStateFlow<BookingState>>()
```
REPLACE WITH: (nothing, delete)

**Around line 86** (delete):
FIND:
```kotlin
    private fun bookingFlow(id: String) = bookingStore.getOrPut(id) { MutableStateFlow(BookingState.None) }

```
REPLACE WITH: (nothing, delete)

**Around line 103** (replace):
FIND:
```kotlin
    override fun bookingState(studentId: String): StateFlow<BookingState> = bookingFlow(studentId).asStateFlow()
```
REPLACE WITH:
```kotlin
    override fun bookingsWith(studentId: String): Flow<List<Booking>> =
        bookings.map { list -> list.filter { it.studentId == studentId } }
```

**Around line 105** (replace):
FIND:
```kotlin
    override suspend fun createBooking(draft: BookingDraft) {
        bookingFlow(draft.studentId).value = BookingState.AwaitingPayment(draft)
        sendMessage(draft.studentId, "Booking dibuat: ${draft.subject} (${draft.level}) - ${draft.topic}, ${draft.dateLabel} ${draft.timeLabel}")

        // TODO(backend): remove. The student pays on their device and the server pushes the
        // confirmation. Until then, auto-confirm after a few seconds so the confirmed UI is visible.
        scope.launch {
            delay(4_000)
            val student = students.first { it.id == draft.studentId }
            _history.update {
                listOf(
                    TeachingRecord(
                        "r${it.size + 1}", student, draft.subject, "${draft.level}", "Online",
                        "${draft.dateLabel} | ${draft.timeLabel}", "${draft.durationHours} Jam",
                        draft.total, 0, "GoPay",
                    )
                ) + it
            }
            bookingFlow(draft.studentId).value = BookingState.Confirmed(draft)
        }
    }
```
REPLACE WITH:
```kotlin
    override suspend fun acceptBooking(id: String) = store.accept(id)
    override suspend fun declineBooking(id: String) = store.decline(id)
    override suspend fun completeBooking(id: String) = store.complete(id)
```

**Around line 130** (delete):
FIND:
```kotlin

    override fun record(id: String) = _history.value.firstOrNull { it.id == id }
```
REPLACE WITH: (nothing, delete)

### `teacher/ui/TeacherChatScreen.kt`
**Around line 15** (delete):
FIND:
```kotlin
import androidx.compose.runtime.saveable.rememberSaveable
```
REPLACE WITH: (nothing, delete)

**Around line 23** (delete):
FIND:
```kotlin
import com.learnin.core.model.EducationOptions
```
REPLACE WITH: (nothing, delete)

**Around line 25** (delete):
FIND:
```kotlin
import com.learnin.teacher.data.BookingDraft
import com.learnin.teacher.data.BookingState
```
REPLACE WITH: (nothing, delete)

**Around line 28** (insert):
ADD:
```kotlin
/**
 * Teacher side of the chat. Bookings are started by the student, so the teacher sees them here as
 * cards (tap one to accept, decline or complete it) instead of creating them from this screen.
 */
```

**Around line 33** (insert):
ADD:
```kotlin
    onOpenBooking: (String) -> Unit,
```

**Around line 38** (replace):
FIND:
```kotlin
    val booking by vm.booking.collectAsState()
    val form by vm.form.collectAsState()
```
REPLACE WITH:
```kotlin
    val bookings by vm.bookings.collectAsState()
```

**Around line 42** (delete):
FIND:
```kotlin
    var showBookingButton by remember { mutableStateOf(false) }   // revealed by the "+" button
    var showSheet by remember { mutableStateOf(false) }
    var summaryDismissed by rememberSaveable { mutableStateOf(false) }
```
REPLACE WITH: (nothing, delete)

**Around line 47** (replace):
FIND:
```kotlin
    LaunchedEffect(messages.size, booking) { listState.animateScrollToItem(listState.layoutInfo.totalItemsCount.coerceAtLeast(1) - 1) }
```
REPLACE WITH:
```kotlin
    LaunchedEffect(messages.size, bookings.size) {
        listState.animateScrollToItem(listState.layoutInfo.totalItemsCount.coerceAtLeast(1) - 1)
    }
```

**Around line 67** (replace):
FIND:
```kotlin
            Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(12.dp)) {
                if (showBookingButton && booking is BookingState.None) {
                    OutlinedButton(
                        onClick = { showSheet = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = MaterialTheme.shapes.medium,
                    ) { Text("Buat Booking") }
                    Spacer(Modifier.height(8.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showBookingButton = !showBookingButton }) { Icon(Icons.Outlined.Add, "Lampiran") }
                    OutlinedTextField(
                        value = draft, onValueChange = { draft = it },
                        placeholder = { Text("Ketik pesan...") },
                        modifier = Modifier.weight(1f), shape = RoundedCornerShape(24.dp), singleLine = true,
                    )
                    IconButton(onClick = { vm.send(draft); draft = "" }) { Icon(Icons.AutoMirrored.Filled.Send, "Kirim") }
                }
```
REPLACE WITH:
```kotlin
            Row(
                Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = {}) { Icon(Icons.Outlined.Add, "Lampiran") }
                OutlinedTextField(
                    value = draft, onValueChange = { draft = it },
                    placeholder = { Text("Ketik pesan...") },
                    modifier = Modifier.weight(1f), shape = RoundedCornerShape(24.dp), singleLine = true,
                )
                IconButton(onClick = { vm.send(draft); draft = "" }) { Icon(Icons.AutoMirrored.Filled.Send, "Kirim") }
```

**Around line 96** (replace):
FIND:
```kotlin
            item { BookingStatus(booking) }
        }
    }

    if (showSheet) {
        BookingSheet(
            subjectOptions = vm.subjectOptions.ifEmpty { EducationOptions.subjects },
            form = form,
            onChange = vm::updateForm,
            // Swiping the sheet down discards the draft, as the Figma note describes.
            onDismiss = { showSheet = false; vm.resetForm() },
            onSubmit = { vm.createBooking { showSheet = false; showBookingButton = false; summaryDismissed = false } },
        )
    }

    (booking as? BookingState.Confirmed)?.let { confirmed ->
        if (!summaryDismissed) BookingSummaryDialog(confirmed.draft) { summaryDismissed = true }
    }
}

@Composable
private fun BookingStatus(state: BookingState) {
    when (state) {
        BookingState.None -> Unit
        is BookingState.AwaitingPayment -> {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                OutlinedButton(onClick = {}, enabled = false, shape = MaterialTheme.shapes.medium) { Text("Book Sekarang") }
                Text("Menunggu pembayaran murid", fontSize = 11.sp)
            }
        }
        is BookingState.Confirmed -> {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                OutlinedButton(onClick = {}, enabled = false, shape = MaterialTheme.shapes.medium) { Text("Book Sekarang") }
                Text("Booking Confirmed", fontSize = 11.sp)
```
REPLACE WITH:
```kotlin
            items(bookings, key = { "booking-${it.id}" }) { b ->
                BookingSummaryCard(
                    title = "Booking ${b.subject}",
                    detail = "${b.level} · ${b.topic}",
                    schedule = b.schedule,
                    status = b.status,
                    onClick = { onOpenBooking(b.id) },
                )
```

**Around line 134** (delete):
FIND:
```kotlin

/** Shown to both sides once the student has paid ("ringkasan booking" in the Figma note). */
@Composable
private fun BookingSummaryDialog(d: BookingDraft, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Konfirmasi Booking", fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
        text = {
            OutlinedBox {
                SectionLabel("Ringkasan")
                Spacer(Modifier.height(8.dp))
                LabeledRow("Murid", d.studentName)
                LabeledRow("Pelajaran", d.subject)
                LabeledRow("Jenjang", d.level)
                LabeledRow("Jadwal", "${d.dateLabel}, ${d.timeLabel}")
                LabeledRow("Durasi", "${d.durationHours} jam")
                HorizontalDivider(Modifier.padding(vertical = 6.dp))
                LabeledRow("Total", d.total.rupiah(), bold = true)
            }
        },
        confirmButton = { Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text("Keluar") } },
    )
}
```
REPLACE WITH: (nothing, delete)

### `teacher/ui/TeacherHistoryScreens.kt`
**Around line 16** (insert):
ADD:
```kotlin
import com.learnin.core.model.BookingStatus
```

**Around line 18** (insert):
ADD:
```kotlin
/** "Riwayat Murid": every booking in every status; tap one for the detail and its actions. */
```

**Around line 19** (replace):
FIND:
```kotlin
fun TeacherHistoryScreen(onBack: () -> Unit, onRecordClick: (String) -> Unit, vm: TeacherHistoryViewModel = viewModel()) {
    val records by vm.history.collectAsState()
```
REPLACE WITH:
```kotlin
fun TeacherHistoryScreen(onBack: () -> Unit, onRecordClick: (String) -> Unit, vm: TeacherBookingsViewModel = viewModel()) {
    val records by vm.bookings.collectAsState()
```

**Around line 22** (replace):
FIND:
```kotlin
    val filtered = records.filter { query.isBlank() || it.student.name.contains(query, true) || it.subject.contains(query, true) }
```
REPLACE WITH:
```kotlin
    val filtered = records.filter { query.isBlank() || it.studentName.contains(query, true) || it.subject.contains(query, true) }
```

**Around line 34** (replace):
FIND:
```kotlin
                            Text(r.student.name, fontWeight = FontWeight.Bold)
                            Text("${r.student.level}, ${r.student.location.substringBefore(",")}", style = MaterialTheme.typography.bodySmall)
```
REPLACE WITH:
```kotlin
                            Text(r.studentName, fontWeight = FontWeight.Bold)
                            Text("${r.subject} · ${r.level}", style = MaterialTheme.typography.bodySmall)
```

**Around line 40** (insert):
ADD:
```kotlin
                            StatusChip(r.status)
```

**Around line 49** (insert):
ADD:
```kotlin
private enum class PendingAction { Decline, Complete }

/** Booking detail for the teacher. The buttons at the bottom depend on where the booking is in its lifecycle. */
```

**Around line 50** (replace):
FIND:
```kotlin
fun TeacherRecordDetailScreen(recordId: String, onBack: () -> Unit, vm: TeacherHistoryViewModel = viewModel()) {
    val r = vm.record(recordId)
```
REPLACE WITH:
```kotlin
fun TeacherRecordDetailScreen(recordId: String, onBack: () -> Unit, vm: TeacherBookingsViewModel = viewModel()) {
    val all by vm.bookings.collectAsState()
    val r = all.firstOrNull { it.id == recordId }
    var pending by remember { mutableStateOf<PendingAction?>(null) }

```

**Around line 64** (replace):
FIND:
```kotlin
                Text(r.student.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = {}, label = { Text(r.student.level) })
                AssistChip(onClick = {}, label = { Text(r.student.location) })
```
REPLACE WITH:
```kotlin
                Column {
                    Text(r.studentName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    StatusChip(r.status)
                }
```

**Around line 73** (replace):
FIND:
```kotlin
                Text("Mata Pelajaran: ${r.subject} ${r.levelGrade}", style = MaterialTheme.typography.bodySmall)
```
REPLACE WITH:
```kotlin
                Text("Mata Pelajaran: ${r.subject} · ${r.level}", style = MaterialTheme.typography.bodySmall)
                Text("Topik: ${r.topic}", style = MaterialTheme.typography.bodySmall)
```

**Around line 76** (replace):
FIND:
```kotlin
                Text("Durasi: ${r.durationLabel}", style = MaterialTheme.typography.bodySmall)
```
REPLACE WITH:
```kotlin
                Text("Durasi: ${r.durationHours} Jam", style = MaterialTheme.typography.bodySmall)
```

**Around line 81** (replace):
FIND:
```kotlin
                LabeledRow("Biaya Sesi (${r.durationLabel.lowercase()})", r.sessionFee.rupiah())
```
REPLACE WITH:
```kotlin
                LabeledRow("Biaya Sesi (${r.durationHours} jam)", r.sessionFee.rupiah())
```

**Around line 85** (replace):
FIND:
```kotlin
                LabeledRow("Metode Pembayaran", r.paymentMethod)
```
REPLACE WITH:
```kotlin
                r.paymentMethod?.let { LabeledRow("Metode Pembayaran", it) }
```

**Around line 87** (replace):
FIND:
```kotlin
            Spacer(Modifier.weight(1f, fill = false))
```
REPLACE WITH:
```kotlin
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
                BookingStatus.Requested -> {
                    PrimaryButton("Terima Booking", onClick = { vm.accept(r.id) })
                    SecondaryButton("Tolak", onClick = { pending = PendingAction.Decline })
                }
                BookingStatus.AwaitingPayment ->
                    StatusNote("Booking diterima. Menunggu murid menyelesaikan pembayaran.")
                BookingStatus.Upcoming -> {
                    StatusNote("Pembayaran sudah diterima. Tandai selesai setelah sesi berlangsung.")
                    PrimaryButton("Tandai Sesi Selesai", onClick = { pending = PendingAction.Complete })
                }
                BookingStatus.Completed -> Unit
                BookingStatus.Declined -> StatusNote("Anda menolak booking ini.")
                BookingStatus.Cancelled -> StatusNote("Murid membatalkan booking ini.")
            }
```

**Around line 92** (insert):
ADD:
```kotlin

    val id = r?.id
    when (pending) {
        PendingAction.Decline -> ConfirmDialog(
            title = "Tolak booking ini?",
            text = "Murid akan diberi tahu bahwa booking ditolak.",
            confirmText = "Tolak",
            onConfirm = { if (id != null) vm.decline(id); pending = null },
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
```

### `teacher/ui/TeacherHomeScreens.kt`
**Around line 41** (insert):
ADD:
```kotlin
    onBookingClick: (String) -> Unit,
```

**Around line 42** (insert):
ADD:
```kotlin
    bookingsVm: TeacherBookingsViewModel = viewModel(),
```

**Around line 44** (insert):
ADD:
```kotlin
    val bookings by bookingsVm.bookings.collectAsState()
    // Requests needing an answer first, then payments pending, then upcoming sessions.
    val active = bookings.filter { it.status.isActive }.sortedBy { it.status.ordinal }
```

**Around line 57** (insert):
ADD:
```kotlin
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
```

### `teacher/ui/TeacherViewModels.kt`
**Around line 6** (replace):
FIND:
```kotlin
import com.learnin.core.ui.BookingForm
```
REPLACE WITH:
```kotlin
import com.learnin.core.model.Booking
```

**Around line 53** (delete):
FIND:
```kotlin
const val DEFAULT_DURATION_HOURS = 2

```
REPLACE WITH: (nothing, delete)

**Around line 68** (replace):
FIND:
```kotlin
    val booking: StateFlow<BookingState> = studentId.filterNotNull()
        .flatMapLatest { repo.bookingState(it) }
        .stateIn(viewModelScope, SharingStarted.Lazily, BookingState.None)

    val subjectOptions: List<String> get() = repo.account.value.prefs.subjects.toList()

    private val _form = MutableStateFlow(BookingForm())
    val form: StateFlow<BookingForm> = _form.asStateFlow()
```
REPLACE WITH:
```kotlin
    /** Booking cards shown in this chat. */
    val bookings: StateFlow<List<Booking>> = studentId.filterNotNull()
        .flatMapLatest { repo.bookingsWith(it) }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
```

**Around line 78** (delete):
FIND:
```kotlin
    fun updateForm(transform: (BookingForm) -> BookingForm) = _form.update(transform)
    fun resetForm() { _form.value = BookingForm() }
```
REPLACE WITH: (nothing, delete)

**Around line 86** (delete):
FIND:
```kotlin

    fun createBooking(onDone: () -> Unit) {
        val s = student.value ?: return
        val f = _form.value
        if (!f.isValid) return
        viewModelScope.launch {
            repo.createBooking(
                BookingDraft(
                    s.id, s.name, f.subject, f.topic, f.level, f.dateLabel, f.timeLabel,
                    DEFAULT_DURATION_HOURS, repo.account.value.hourlyRate,
                )
            )
            resetForm()
            onDone()
        }
    }
```
REPLACE WITH: (nothing, delete)

**Around line 104** (replace):
FIND:
```kotlin
class TeacherHistoryViewModel : ViewModel() {
```
REPLACE WITH:
```kotlin
/** All of the teacher's bookings plus the three decisions they can make on one. */
class TeacherBookingsViewModel : ViewModel() {
```

**Around line 106** (replace):
FIND:
```kotlin
    val history: StateFlow<List<TeachingRecord>> = repo.history
    fun record(id: String) = repo.record(id)
```
REPLACE WITH:
```kotlin
    val bookings: StateFlow<List<Booking>> = repo.bookings

    fun accept(id: String) { viewModelScope.launch { repo.acceptBooking(id) } }
    fun decline(id: String) { viewModelScope.launch { repo.declineBooking(id) } }
    fun complete(id: String) { viewModelScope.launch { repo.completeBooking(id) } }
```

