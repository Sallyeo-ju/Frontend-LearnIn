package com.learnin.core.data

import com.learnin.core.model.BookingStatus
import com.learnin.core.model.EducationOptions
import com.learnin.core.model.TeacherUnavailability
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * TODO(backend): MOCK ONLY. The real endpoint returns each teacher's blocked periods (days off, working hours,
 * sessions already booked). Here: every Sunday is off, tomorrow is blocked at 09:00 / 15:00 / 16:00, three days out
 * is fully blocked, plus whatever slots this teacher already has paid or waiting for payment in [BookingStore].
 */
object MockAvailability {
    private const val DAYS_AHEAD = 90L

    fun forTeacher(teacherId: String): TeacherUnavailability {
        val today = LocalDate.now()
        val blocked = mutableMapOf<LocalDate, Set<String>>()
        val all = EducationOptions.timeSlots.toSet()

        for (i in 0..DAYS_AHEAD) {
            val d = today.plusDays(i)
            if (d.dayOfWeek == DayOfWeek.SUNDAY) blocked[d] = all
        }
        blocked[today.plusDays(1)] = setOf("09:00", "15:00", "16:00")
        blocked[today.plusDays(3)] = all

        BookingStore.bookings.value
            .filter { it.teacherId == teacherId && it.date != null && it.status in occupying }
            .forEach { b -> blocked[b.date!!] = blocked[b.date!!].orEmpty() + b.slots }

        return TeacherUnavailability(blocked)
    }

    /** A request still being negotiated does not hold the slot; one that is confirmed or waiting for payment does. */
    private val occupying = setOf(BookingStatus.Accepted, BookingStatus.AwaitingPayment, BookingStatus.Upcoming)
}
