package com.learnin.student.data.repository

import com.learnin.core.data.BookingStore
import com.learnin.core.data.ChatStore
import com.learnin.core.data.MockAvailability
import com.learnin.core.data.MockIdentity
import com.learnin.core.model.Booking
import com.learnin.core.model.ChatMessage
import com.learnin.core.model.TeacherUnavailability
import com.learnin.core.model.UserRole
import com.learnin.student.data.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** In-memory mock data mirroring the Figma screens. */
class FakeLearnInRepository : LearnInRepository {

    private val teachers = listOf(
        Teacher(
            id = "t1", name = "Andi Saputra, S.Pd.",
            subjects = listOf("Matematika"), levels = listOf("SD", "SMP", "SMA"),
            rating = 4.9, reviewCount = 120, pricePerHour = 80_000,
            about = "Guru matematika dengan pengalaman 5 tahun. Belajar mudah, menyenangkan, dan terarah.",
            reviews = listOf(
                Review("Citra", 5, "Penjelasannya jelas! Jadi lebih mudah memahami matematika."),
                Review("Rizky", 5, "Gurunya sabar, ramah, dan membantu saya mengerjakan soal sulit."),
            ),
        ),
        Teacher(
            id = "t2", name = "Siti Rahma, S.Pd.",
            subjects = listOf("IPA"), levels = listOf("SD", "SMP"),
            rating = 4.8, reviewCount = 98, pricePerHour = 75_000,
            about = "Pengajar IPA yang suka eksperimen sederhana di rumah.",
            reviews = listOf(Review("Dewi", 5, "Eksperimennya seru dan mudah diikuti.")),
        ),
        Teacher(
            id = "t3", name = "Budi Santoso, S.Pd.",
            subjects = listOf("B. Inggris"), levels = listOf("SMP", "SMA"),
            rating = 4.9, reviewCount = 85, pricePerHour = 90_000,
            about = "Fokus pada percakapan dan persiapan ujian bahasa Inggris.",
            reviews = listOf(Review("Naufal", 4, "Latihan speaking-nya sangat membantu.")),
        ),
    )

    private val _profile = MutableStateFlow(
        StudentProfile(
            name = "Jashton", username = "thebestJashton",
            email = "jashton@email.com",
            bio = "Butuh bantuan belajar, saya susah fokus",
            phone = "000000000000000",
            location = "Jakarta",
            prefs = EducationPrefs(
                subjects = setOf("Matematika"), levels = setOf("SD"), grades = setOf("Kelas 1"),
                modes = setOf("Online"), teacherGenders = setOf("Laki-laki"),
            ),
        )
    )
    override val profile = _profile.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val store = BookingStore

    private fun toOrders(list: List<Booking>): List<Order> = list
        .filter { it.studentId == MockIdentity.STUDENT_ID }
        .mapNotNull { b -> teachers.firstOrNull { it.id == b.teacherId }?.let { b.toOrder(it) } }

    private fun Booking.toOrder(teacher: Teacher) = Order(
        id = id, teacher = teacher, subject = subject, topic = topic, levelGrade = level, method = method,
        schedule = schedule, durationLabel = "$durationHours Jam", sessionFee = sessionFee, serviceFee = serviceFee,
        paymentMethod = paymentMethod, status = status, requestedBy = requestedBy,
        myReviewRating = review?.rating, myReviewText = review?.text, location = location,
    )

    override val orders: StateFlow<List<Order>> = store.bookings
        .map { toOrders(it) }
        .stateIn(scope, SharingStarted.Eagerly, toOrders(store.bookings.value))

    override suspend fun getTeachers(query: String): List<Teacher> {
        delay(150)
        val q = query.trim().lowercase()
        if (q.isEmpty()) return teachers
        return teachers.filter { t ->
            t.name.lowercase().contains(q) || t.subjects.any { it.lowercase().contains(q) }
        }
    }

    override suspend fun getTeacher(id: String) = teachers.firstOrNull { it.id == id }

    override suspend fun getUnavailability(teacherId: String): TeacherUnavailability = MockAvailability.forTeacher(teacherId)

    override fun messages(teacherId: String): Flow<List<ChatMessage>> =
        ChatStore.messages(teacherId, MockIdentity.STUDENT_ID, UserRole.Student)

    override suspend fun sendMessage(teacherId: String, text: String) {
        ChatStore.send(teacherId, MockIdentity.STUDENT_ID, UserRole.Student, text)
    }

    override fun ordersWith(teacherId: String): Flow<List<Order>> = orders.map { list -> list.filter { it.teacher.id == teacherId } }

    override suspend fun submitBooking(request: BookingRequest): Boolean = store.request(
        requestedBy = UserRole.Student,
        teacherId = request.teacherId, teacherName = request.teacherName,
        studentId = MockIdentity.STUDENT_ID, studentName = _profile.value.name,
        draft = request.draft, pricePerHour = request.pricePerHour,
    )

    override suspend fun acceptOrder(orderId: String) = store.accept(orderId, UserRole.Student)
    override suspend fun declineOrder(orderId: String) = store.decline(orderId, UserRole.Student)

    override suspend fun cancelOrder(orderId: String) = store.cancel(orderId)

    // TODO(backend): the QRIS payment is confirmed by the payment provider's callback, not by the app.
    override suspend fun payOrder(orderId: String, method: String) {
        delay(300)
        store.pay(orderId, method)
    }

    override suspend fun submitReview(orderId: String, rating: Int, text: String) = store.review(orderId, rating, text)

    override suspend fun updateProfile(transform: (StudentProfile) -> StudentProfile) {
        _profile.update(transform)
    }

    override fun order(id: String) = orders.value.firstOrNull { it.id == id }
}

/** Poor-man's DI: one place to swap the fake repo for the real one later. */
object AppGraph {
    val repository: LearnInRepository by lazy { FakeLearnInRepository() }
}
