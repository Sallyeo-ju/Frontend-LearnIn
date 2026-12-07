package com.learnin.core.model

enum class UserRole { Student, Teacher }

data class ChatMessage(
    val id: Long,
    val text: String,
    val fromMe: Boolean,
    val time: String,
)

/** Option lists shared by both the student and teacher sides (labels come straight from Figma). */
object EducationOptions {
    val subjects = listOf("Matematika", "IPA", "IPS", "B. Inggris", "B. Indonesia")
    val levels = listOf("SD", "SMP", "SMA")
    /** Kelas follow the national numbering, so each label belongs to exactly one jenjang. */
    val gradesByLevel: Map<String, List<String>> = mapOf(
        "SD" to (1..6).map { "Kelas $it" },
        "SMP" to (7..9).map { "Kelas $it" },
        "SMA" to (10..12).map { "Kelas $it" },
    )
    val modes = listOf("Online", "Tatap Muka")
    val genders = listOf("Laki-laki", "Perempuan")
    val bookingLevels = listOf("SD", "SMP", "SMA", "Umum / Mahasiswa")
    val paymentMethods = listOf("QRIS")
    val timeSlots = listOf("09:00", "10:00", "11:00", "14:00", "15:00", "16:00")

    /** Kota choices for account setup and profile. TODO(backend): serve this list so cities can be added without an app update. */
    val cities = listOf(
        "Jakarta", "Bogor", "Depok", "Tangerang", "Bekasi", "Bandung", "Cimahi", "Cirebon", "Serang",
        "Semarang", "Surakarta", "Yogyakarta", "Surabaya", "Malang", "Sidoarjo", "Denpasar", "Mataram", "Kupang",
        "Medan", "Banda Aceh", "Pekanbaru", "Batam", "Padang", "Jambi", "Palembang", "Bengkulu", "Bandar Lampung",
        "Pontianak", "Banjarmasin", "Balikpapan", "Samarinda",
        "Makassar", "Manado", "Palu", "Kendari", "Ambon", "Jayapura",
    )
}
