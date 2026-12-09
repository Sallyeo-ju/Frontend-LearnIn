package com.learnin.core.data

import com.learnin.core.model.Booking
import com.learnin.core.model.BookingDraft
import com.learnin.core.model.BookingReview
import com.learnin.core.model.BookingStatus
import com.learnin.core.model.UserRole
import com.learnin.core.model.isOpenRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate

/** Who is "logged in" in the mock. The real backend gets this from the session token. */
object MockIdentity {
    const val STUDENT_ID = "s1"
    const val TEACHER_ID = "t1"
}

/**
 * TODO(backend): MOCK ONLY. Both fake repositories read and write this one in-memory list so the
 * student and teacher sides can be demoed end to end on a single device (log in as a student, send a
 * request, log out, log in as the teacher, accept it...). Replace with real API calls; the
 * status transitions below are the contract the endpoints need to enforce.
 */
object BookingStore {
    private val _bookings = MutableStateFlow(seed())
    val bookings: StateFlow<List<Booking>> = _bookings.asStateFlow()

    /** True while this teacher/student pair has a request that is not yet paid, declined or cancelled. */
    fun hasOpenRequest(teacherId: String, studentId: String): Boolean =
        _bookings.value.any { it.teacherId == teacherId && it.studentId == studentId && it.status.isOpenRequest }

    /**
     * Either role can send a request ("+" > Buat Booking). Returns false, and creates nothing, when the
     * chat already has an open request.
     */
    fun request(
        requestedBy: UserRole,
        teacherId: String, teacherName: String, studentId: String, studentName: String,
        draft: BookingDraft, pricePerHour: Int,
    ): Boolean {
        if (hasOpenRequest(teacherId, studentId)) return false
        val booking = Booking(
            id = "b${_bookings.value.size + 1}",
            teacherId = teacherId, teacherName = teacherName, studentId = studentId, studentName = studentName,
            requestedBy = requestedBy,
            subject = draft.subject, topic = draft.topic, level = draft.level,
            dateLabel = draft.dateLabel, timeLabel = draft.timeLabel, durationHours = draft.durationHours,
            pricePerHour = pricePerHour, status = BookingStatus.Requested,
            location = draft.location, date = draft.date, slots = draft.slots,
        )
        _bookings.update { listOf(booking) + it }
        return true
    }

    /** The side that did NOT send the request taps Terima. The teacher then still has to forward it. */
    fun accept(id: String, by: UserRole) =
        move(id, setOf(BookingStatus.Requested), by) { it.copy(status = BookingStatus.Accepted) }

    /** Tolak: the request is closed and the two keep talking; either can send a new one. */
    fun decline(id: String, by: UserRole) =
        move(id, setOf(BookingStatus.Requested), by) { it.copy(status = BookingStatus.Declined) }

    /** Teacher forwards the accepted request as a reconfirmation; this is what unlocks payment for the student. */
    fun forward(id: String) = move(id, setOf(BookingStatus.Accepted), null) { it.copy(status = BookingStatus.AwaitingPayment) }

    /** The sender withdraws a pending request, or the student cancels before paying. After payment it goes through the admins. */
    fun cancel(id: String) =
        move(id, setOf(BookingStatus.Requested, BookingStatus.Accepted, BookingStatus.AwaitingPayment), null) { it.copy(status = BookingStatus.Cancelled) }

    fun pay(id: String, method: String) =
        move(id, setOf(BookingStatus.AwaitingPayment), null) { it.copy(status = BookingStatus.Upcoming, paymentMethod = method) }

    fun complete(id: String) = move(id, setOf(BookingStatus.Upcoming), null) { it.copy(status = BookingStatus.Completed) }

    fun review(id: String, rating: Int, text: String) =
        move(id, setOf(BookingStatus.Completed), null) { if (it.review == null) it.copy(review = BookingReview(rating, text)) else it }

    /** [by] is only checked for accept/decline: the sender of a request cannot answer their own request. */
    private fun move(id: String, from: Set<BookingStatus>, by: UserRole?, change: (Booking) -> Booking) {
        _bookings.update { list ->
            list.map { if (it.id == id && it.status in from && (by == null || it.requestedBy != by)) change(it) else it }
        }
    }

    // Seed data: every role has something to act on right after login.
    //  student s1: b6 (teacher t2 sent it: Terima/Tolak), b5 (pay it), b3 (upcoming; t1 marks done, then s1 reviews), b1 (completed)
    //  teacher t1: b2 (student sent it: Terima/Tolak), b7 (already accepted: Teruskan), b3 + b4 (mark done), b1 (completed)

//    private fun seed(): List<Booking> = emptyList()
    private fun seed() = listOf(
        Booking(
            id = "b7", teacherId = "t1", teacherName = "Andi Saputra", studentId = "s3", studentName = "Rafi Pratama",
            requestedBy = UserRole.Student,
            subject = "Matematika", topic = "Geometri", level = "SMP Kelas 3",
            dateLabel = "Senin, 14 Des 2026", timeLabel = "15:00", durationHours = 1, pricePerHour = 80_000,
            status = BookingStatus.Accepted,
            date = LocalDate.of(2026, 12, 14), slots = listOf("15:00"),
        ),
        Booking(
            id = "b6", teacherId = "t2", teacherName = "Siti Rahma", studentId = "s1", studentName = "Jashton",
            requestedBy = UserRole.Teacher,
            subject = "IPA", topic = "Eksperimen sederhana", level = "SD Kelas 1",
            dateLabel = "Minggu, 13 Des 2026", timeLabel = "10:00", durationHours = 1, pricePerHour = 75_000,
            status = BookingStatus.Requested,
        ),
        Booking(
            id = "b5", teacherId = "t3", teacherName = "Budi Santoso", studentId = "s1", studentName = "Jashton", requestedBy = UserRole.Student,
            subject = "B. Inggris", topic = "Speaking untuk ujian", level = "SMP Kelas 1",
            dateLabel = "Jumat, 11 Des 2026", timeLabel = "15:00", durationHours = 1, pricePerHour = 90_000,
            status = BookingStatus.AwaitingPayment,
            date = LocalDate.of(2026, 12, 11), slots = listOf("15:00"),
        ),
        Booking(
            id = "b4", teacherId = "t1", teacherName = "Andi Saputra", studentId = "s3", studentName = "Rafi Pratama", requestedBy = UserRole.Student,
            subject = "Matematika", topic = "Pecahan", level = "SMP Kelas 3",
            dateLabel = "Kamis, 10 Des 2026", timeLabel = "16:00", durationHours = 2, pricePerHour = 80_000,
            status = BookingStatus.Upcoming, paymentMethod = "QRIS",
            date = LocalDate.of(2026, 12, 10), slots = listOf("16:00", "17:00"),
        ),
        Booking(
            id = "b3", teacherId = "t1", teacherName = "Andi Saputra", studentId = "s1", studentName = "Jashton", requestedBy = UserRole.Student,
            subject = "Matematika", topic = "Aljabar lanjutan", level = "SD Kelas 1",
            dateLabel = "Rabu, 9 Des 2026", timeLabel = "14:00", durationHours = 1, pricePerHour = 80_000,
            status = BookingStatus.Upcoming, paymentMethod = "QRIS",
            date = LocalDate.of(2026, 12, 9), slots = listOf("14:00"),
        ),
        Booking(
            id = "b2", teacherId = "t1", teacherName = "Andi Saputra", studentId = "s2", studentName = "Maya Putri", requestedBy = UserRole.Student,
            subject = "Matematika", topic = "Persamaan linear", level = "SMP Kelas 2",
            dateLabel = "Sabtu, 12 Des 2026", timeLabel = "10:00", durationHours = 1, pricePerHour = 80_000,
            status = BookingStatus.Requested,
        ),
        Booking(
            id = "b1", teacherId = "t1", teacherName = "Andi Saputra", studentId = "s1", studentName = "Jashton", requestedBy = UserRole.Student,
            subject = "Matematika", topic = "Aljabar dasar", level = "SMP Kelas 1",
            dateLabel = "Rabu, 14 Okt 2026", timeLabel = "16:00 - 18:00", durationHours = 2, pricePerHour = 80_000,
            status = BookingStatus.Completed, method = "Tatap Muka (Offline)", serviceFee = 5_000, paymentMethod = "QRIS",
            review = BookingReview(4, "Gurunya sangat baik, saya dibuat permen, dan saya jadi lebih rajin belajar matematika"),
        ),
    )
}
