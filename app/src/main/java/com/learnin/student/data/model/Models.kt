package com.learnin.student.data.model

import com.learnin.core.model.BookingDraft
import com.learnin.core.model.BookingStatus
import com.learnin.core.model.UserRole

data class Review(
    val author: String,
    val rating: Int,
    val text: String,
)

data class Teacher(
    val id: String,
    val name: String,
    val subjects: List<String>,
    val levels: List<String>,
    val rating: Double,
    val reviewCount: Int,
    val pricePerHour: Int,
    val about: String = "",
    val reviews: List<Review> = emptyList(),
    val isOnline: Boolean = true,
)

/** Request created from the "Buat Booking" sheet, before the teacher answers or the student pays. */
data class BookingRequest(
    val teacherId: String,
    val teacherName: String,
    val draft: BookingDraft,
    val pricePerHour: Int,
) {
    val total: Int get() = pricePerHour * draft.durationHours
}

data class Order(
    val id: String,
    val teacher: Teacher,
    val subject: String,
    val topic: String,
    val levelGrade: String,
    val method: String,
    val schedule: String,
    val durationLabel: String,
    val sessionFee: Int,
    val serviceFee: Int,
    val paymentMethod: String?,   // null until paid
    val status: BookingStatus,
    val requestedBy: UserRole,
    val myReviewRating: Int? = null,
    val myReviewText: String? = null,
    val location: String = "",
) {
    val total: Int get() = sessionFee + serviceFee
}

data class EducationPrefs(
    val subjects: Set<String> = emptySet(),
    val levels: Set<String> = emptySet(),
    val grades: Set<String> = emptySet(),
    val modes: Set<String> = emptySet(),
    val teacherGenders: Set<String> = emptySet(),
)

data class StudentProfile(
    val name: String,
    val username: String,
    val email: String,
    val bio: String,
    val phone: String,
    val location: String,
    val prefs: EducationPrefs,
)

