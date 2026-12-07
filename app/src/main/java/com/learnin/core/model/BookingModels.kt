package com.learnin.core.model

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * One booking, seen by both roles. Either side can send the request; the teacher always does the last step.
 *
 *   Requested --(the OTHER side taps Terima)--> Accepted --(teacher forwards it again)--> AwaitingPayment
 *       |                                                                                    |
 *       +-- Tolak -> Declined (the two keep talking and send a new request from "+")         +-- student pays (QRIS) -> Upcoming
 *       +-- sender / student cancels -> Cancelled                                                 --teacher marks done--> Completed
 *
 * Cancelling or refunding after payment is handled by the app admins, not in-app.
 */
enum class BookingStatus { Requested, Accepted, AwaitingPayment, Upcoming, Completed, Declined, Cancelled }

/** A request that is still being negotiated or waiting for payment. A chat can only hold one at a time. */
val BookingStatus.isOpenRequest: Boolean
    get() = this == BookingStatus.Requested || this == BookingStatus.Accepted || this == BookingStatus.AwaitingPayment

data class BookingReview(val rating: Int, val text: String)

data class Booking(
    val id: String,
    val teacherId: String,
    val teacherName: String,
    val studentId: String,
    val studentName: String,
    val requestedBy: UserRole,
    val subject: String,
    val topic: String,
    val level: String,
    val dateLabel: String,
    val timeLabel: String,
    val durationHours: Int,
    val pricePerHour: Int,
    val status: BookingStatus,
    val method: String = "Online",
    val serviceFee: Int = 0,
    val paymentMethod: String? = null,
    val review: BookingReview? = null,
    /** Where the two meet (free text, may be auto-detected on the student's device). */
    val location: String = "",
    /** Structured copy of [dateLabel] / [timeLabel]; null on seed data that predates multi-slot booking. */
    val date: LocalDate? = null,
    /** The 1-hour slots booked on [date], e.g. ["10:00", "11:00", "14:00"]. */
    val slots: List<String> = emptyList(),
) {
    val sessionFee: Int get() = pricePerHour * durationHours
    val total: Int get() = sessionFee + serviceFee
    val schedule: String get() = "$dateLabel | $timeLabel"
}

private val bookingDateFormatter = DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale("id", "ID"))

/** "Rabu, 16 Des 2026" */
fun LocalDate.bookingLabel(): String = format(bookingDateFormatter)

/**
 * Turns 1-hour slots into a readable label. Back-to-back slots merge into one range:
 * ["10:00","11:00","14:00"] -> "10:00 - 12:00, 14:00". A lone slot stays "14:00".
 */
fun slotRangesLabel(slots: Collection<String>): String {
    val hours = slots.map { it.substringBefore(":").toInt() }.distinct().sorted()
    if (hours.isEmpty()) return ""
    val runs = mutableListOf<IntRange>()
    var start = hours.first()
    var prev = start
    for (h in hours.drop(1)) {
        if (h != prev + 1) { runs += start..prev; start = h }
        prev = h
    }
    runs += start..prev
    fun hh(h: Int) = "%02d:00".format(h)
    return runs.joinToString(", ") { if (it.first == it.last) hh(it.first) else "${hh(it.first)} - ${hh(it.last + 1)}" }
}

/**
 * What the "Buat Booking" sheet hands to the repositories: one date, one or more 1-hour slots on it, and a meeting place.
 * Each slot is one hour, so [durationHours] is the slot count.
 */
data class BookingDraft(
    val subject: String,
    val topic: String,
    val level: String,
    val date: LocalDate,
    val slots: List<String>,
    val location: String,
) {
    val dateLabel: String get() = date.bookingLabel()
    val timeLabel: String get() = slotRangesLabel(slots)
    val durationHours: Int get() = slots.size
}

/**
 * Periods a teacher can NOT take, per day (slots use the same "09:00" labels as [EducationOptions.timeSlots]).
 * TODO(backend): return this for the next ~90 days from the teacher's availability settings, minus what is already booked.
 * The booking sheet greys out these slots, and any day that has none left.
 */
data class TeacherUnavailability(val blocked: Map<LocalDate, Set<String>> = emptyMap()) {
    fun on(date: LocalDate): Set<String> = blocked[date].orEmpty()
    fun isFullyBlocked(date: LocalDate): Boolean = on(date).containsAll(EducationOptions.timeSlots)
}
