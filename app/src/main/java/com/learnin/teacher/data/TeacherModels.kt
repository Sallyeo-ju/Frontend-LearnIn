package com.learnin.teacher.data

data class Student(
    val id: String,
    val name: String,
    val subjects: List<String>,
    val level: String,            // "SD", "SMP", ...
    val grade: String?,           // "Kelas 1"
    val location: String,         // "Jakarta Barat"
    val about: String,
    val modes: List<String>,
    val preferredTeacherGenders: List<String>,
)

data class TeacherPrefs(
    val subjects: Set<String> = emptySet(),
    val education: Set<String> = emptySet(),
    val modes: Set<String> = emptySet(),
    val studentGenders: Set<String> = emptySet(),
)

data class TeacherAccount(
    val name: String,
    val username: String,
    val email: String,
    val bio: String,
    val phone: String,
    val location: String,
    val hourlyRate: Int,
    val prefs: TeacherPrefs,
)

object TeacherOptions {
    val educations = listOf("SD", "SMP", "SMA", "S1", "S2", "S3")
    val studentGenders = listOf("Semua", "Laki-laki", "Perempuan")
}
