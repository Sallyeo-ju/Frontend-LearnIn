package com.learnin.teacher.data

import com.learnin.core.data.BookingStore
import com.learnin.core.data.ChatStore
import com.learnin.core.data.MockAvailability
import com.learnin.core.data.MockIdentity
import com.learnin.core.model.Booking
import com.learnin.core.model.BookingDraft
import com.learnin.core.model.TeacherUnavailability
import com.learnin.core.model.ChatMessage
import com.learnin.core.model.UserRole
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

/**
 * Everything the teacher UI needs from data. Swap [FakeTeacherRepository] for a remote one later.
 *
 * Booking lifecycle (see core/model/BookingModels.kt): either side sends a request ([submitBooking] for the
 * teacher). The teacher can [acceptBooking] / [declineBooking] a student's request, then must [forwardBooking]
 * it as a reconfirmation before the student can pay, and [completeBooking] once the session has happened.
 */
interface TeacherRepository {
    val account: StateFlow<TeacherAccount>

    /** Every booking addressed to the signed-in teacher, in every status. */
    val bookings: StateFlow<List<Booking>>

    suspend fun getStudents(query: String): List<Student>
    suspend fun getStudent(id: String): Student?

    fun messages(studentId: String): Flow<List<ChatMessage>>
    suspend fun sendMessage(studentId: String, text: String)

    /** Bookings between the signed-in teacher and one student (shown as cards in that chat). */
    fun bookingsWith(studentId: String): Flow<List<Booking>>
    /** Sends a request from "+" > Buat Booking. Returns false if the chat already has an open request. */
    suspend fun submitBooking(studentId: String, draft: BookingDraft): Boolean
    /** The signed-in teacher's own blocked periods; the booking sheet greys them out for the teacher too. */
    suspend fun getMyUnavailability(): TeacherUnavailability
    suspend fun acceptBooking(id: String)
    suspend fun forwardBooking(id: String)
    suspend fun cancelBooking(id: String)
    suspend fun declineBooking(id: String)
    suspend fun completeBooking(id: String)

    suspend fun updateAccount(transform: (TeacherAccount) -> TeacherAccount)
}

class FakeTeacherRepository : TeacherRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val store = BookingStore

    private val students = listOf(
        Student("s1", "Jashton Tobi Wongso", listOf("Matematika"), "SD", "Kelas 1", "Jakarta Barat",
            "Saya susah fokus saat belajar", listOf("Online"), listOf("Laki-laki", "Perempuan")),
        Student("s2", "Maya Putri", listOf("IPA"), "SMP", "Kelas 2", "Jakarta Selatan",
            "Butuh bantuan persiapan ujian", listOf("Tatap Muka"), listOf("Perempuan")),
        Student("s3", "Rafi Pratama", listOf("B. Inggris"), "SMP", "Kelas 3", "Jakarta Barat",
            "Ingin lancar speaking", listOf("Online", "Tatap Muka"), listOf("Laki-laki")),
    )

    private val _account = MutableStateFlow(
        TeacherAccount(
            name = "Andi", username = "andibest", email = "jashton@email.com",
            bio = "Mantan Dosen @Binus anggrek", phone = "000000000000000", location = "Jakarta",
            hourlyRate = 80_000,
            prefs = TeacherPrefs(
                subjects = setOf("Matematika"), education = setOf("S2"),
                modes = setOf("Online"), studentGenders = setOf("Semua"),
            ),
        )
    )
    override val account = _account.asStateFlow()

    private fun mine(list: List<Booking>) = list.filter { it.teacherId == MockIdentity.TEACHER_ID }

    override val bookings: StateFlow<List<Booking>> = store.bookings
        .map { mine(it) }
        .stateIn(scope, SharingStarted.Eagerly, mine(store.bookings.value))

    override suspend fun getStudents(query: String): List<Student> {
        delay(150)
        val q = query.trim().lowercase()
        if (q.isEmpty()) return students
        return students.filter { s -> s.name.lowercase().contains(q) || s.subjects.any { it.lowercase().contains(q) } }
    }

    override suspend fun getStudent(id: String) = students.firstOrNull { it.id == id }

    override fun messages(studentId: String): Flow<List<ChatMessage>> =
        ChatStore.messages(MockIdentity.TEACHER_ID, studentId, UserRole.Teacher)

    override suspend fun sendMessage(studentId: String, text: String) {
        ChatStore.send(MockIdentity.TEACHER_ID, studentId, UserRole.Teacher, text)
    }

    override fun bookingsWith(studentId: String): Flow<List<Booking>> =
        bookings.map { list -> list.filter { it.studentId == studentId } }

    override suspend fun getMyUnavailability(): TeacherUnavailability = MockAvailability.forTeacher(MockIdentity.TEACHER_ID)

    override suspend fun submitBooking(studentId: String, draft: BookingDraft): Boolean {
        val student = students.firstOrNull { it.id == studentId } ?: return false
        val me = _account.value
        return store.request(
            requestedBy = UserRole.Teacher,
            teacherId = MockIdentity.TEACHER_ID, teacherName = me.name,
            studentId = student.id, studentName = student.name,
            draft = draft, pricePerHour = me.hourlyRate,
        )
    }

    override suspend fun acceptBooking(id: String) = store.accept(id, UserRole.Teacher)
    override suspend fun forwardBooking(id: String) = store.forward(id)
    override suspend fun cancelBooking(id: String) = store.cancel(id)
    override suspend fun declineBooking(id: String) = store.decline(id, UserRole.Teacher)
    override suspend fun completeBooking(id: String) = store.complete(id)

    override suspend fun updateAccount(transform: (TeacherAccount) -> TeacherAccount) {
        _account.update(transform)
    }
}

object TeacherGraph {
    val repository: TeacherRepository by lazy { FakeTeacherRepository() }
}
