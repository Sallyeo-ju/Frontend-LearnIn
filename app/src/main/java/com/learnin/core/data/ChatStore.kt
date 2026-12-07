package com.learnin.core.data

import com.learnin.core.model.ChatMessage
import com.learnin.core.model.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** A message as stored: who sent it, not who is looking at it. */
data class StoredMessage(val id: Long, val text: String, val sender: UserRole, val time: String)

/**
 * TODO(backend): MOCK ONLY. One conversation per teacher/student pair, shared by both sides, so a
 * message sent by the student shows up on the teacher's screen and the other way round.
 */
object ChatStore {
    private val chats = mutableMapOf<String, MutableStateFlow<List<StoredMessage>>>()

    private fun flow(teacherId: String, studentId: String) = chats.getOrPut("$teacherId|$studentId") {
        MutableStateFlow(
            listOf(
                StoredMessage(1, "Halo Pak, apakah bisa les matematika untuk kelas 8?", UserRole.Student, "10:30"),
                StoredMessage(2, "Halo, tentu bisa. Mau belajar online atau tatap muka?", UserRole.Teacher, "10:31"),
                StoredMessage(3, "Online, Pak. Besok sore jam 4 bisa?", UserRole.Student, "10:32"),
                StoredMessage(4, "Baik. Kita atur jadwalnya lewat menu \"+\" ya. Pembayaran lewat aplikasi supaya mudah kalau perlu refund.", UserRole.Teacher, "10:33"),
            )
        )
    }

    /** The conversation as [viewer] sees it: their own messages are "fromMe". */
    fun messages(teacherId: String, studentId: String, viewer: UserRole): Flow<List<ChatMessage>> =
        flow(teacherId, studentId).asStateFlow().map { list ->
            list.map { ChatMessage(it.id, it.text, it.sender == viewer, it.time) }
        }

    fun send(teacherId: String, studentId: String, sender: UserRole, text: String) {
        flow(teacherId, studentId).update { it + StoredMessage(it.size + 1L, text, sender, "now") }
    }
}
