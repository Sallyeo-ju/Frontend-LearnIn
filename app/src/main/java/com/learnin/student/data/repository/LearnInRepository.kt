package com.learnin.student.data.repository

import com.learnin.core.model.ChatMessage
import com.learnin.core.model.TeacherUnavailability
import com.learnin.student.data.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * The only thing the UI knows about data. Today it is backed by [FakeLearnInRepository];
 * when the backend is ready, write a `RemoteLearnInRepository` (Retrofit + Room) that
 * implements this interface and swap it in [AppGraph]. No screen code needs to change.
 *
 * Booking lifecycle (see core/model/BookingModels.kt):
 * either side sends a request -> the other side accepts ([acceptOrder] for the student) -> teacher forwards it ->
 * student [payOrder] (QRIS) -> teacher completes -> student [submitReview].
 */
interface LearnInRepository {
    val profile: StateFlow<StudentProfile>
    val orders: StateFlow<List<Order>>

    suspend fun getTeachers(query: String): List<Teacher>
    suspend fun getTeacher(id: String): Teacher?

    /** Periods this teacher can't take, so the booking sheet can grey them out. */
    suspend fun getUnavailability(teacherId: String): TeacherUnavailability

    fun messages(teacherId: String): Flow<List<ChatMessage>>
    suspend fun sendMessage(teacherId: String, text: String)

    /** Orders between the signed-in student and one teacher (shown as cards in that chat). */
    fun ordersWith(teacherId: String): Flow<List<Order>>
    /** Sends a request from "+" > Buat Booking. Returns false if the chat already has an open request. */
    suspend fun submitBooking(request: BookingRequest): Boolean
    /** Student answers a request the teacher sent. */
    suspend fun acceptOrder(orderId: String)
    suspend fun declineOrder(orderId: String)
    suspend fun cancelOrder(orderId: String)
    suspend fun payOrder(orderId: String, method: String)
    suspend fun submitReview(orderId: String, rating: Int, text: String)

    suspend fun updateProfile(transform: (StudentProfile) -> StudentProfile)
    fun order(id: String): Order?
}
