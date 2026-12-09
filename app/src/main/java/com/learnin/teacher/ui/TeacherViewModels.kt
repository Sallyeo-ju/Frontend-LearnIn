package com.learnin.teacher.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.learnin.core.model.ChatMessage
import com.learnin.core.model.Booking
import com.learnin.core.model.BookingStatus
import com.learnin.core.model.EducationOptions
import com.learnin.core.model.TeacherUnavailability
import com.learnin.core.model.isOpenRequest
import com.learnin.core.ui.BookingForm
import com.learnin.teacher.data.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class TeacherAccountViewModel : ViewModel() {
    private val repo = TeacherGraph.repository
    val account: StateFlow<TeacherAccount> = repo.account

    /** A newly registered teacher starts with their own name and email and nothing else filled in. */
    fun startNewAccount(name: String, email: String) = viewModelScope.launch {
        repo.updateAccount {
            TeacherAccount(
                name = name, username = email.substringBefore("@"), email = email,
                bio = "", phone = "", location = "", hourlyRate = it.hourlyRate, prefs = TeacherPrefs(),
            )
        }
    }

    fun savePrefs(prefs: TeacherPrefs) = viewModelScope.launch { repo.updateAccount { it.copy(prefs = prefs) } }

    /** Finishes account setup: the background choices plus the chosen city, saved together. */
    fun saveSetup(prefs: TeacherPrefs, city: String) = viewModelScope.launch { repo.updateAccount { it.copy(prefs = prefs, location = city) } }

    fun saveProfile(email: String, bio: String, phone: String, location: String) = viewModelScope.launch {
        repo.updateAccount { it.copy(email = email, bio = bio, phone = phone, location = location) }
    }
}

data class StudentListState(
    val query: String = "",
    val loading: Boolean = true,
    val students: List<Student> = emptyList(),
)

/** Drives both the teacher Home ("Murid yang cocok untukmu") and the Pesan tab. */
class StudentListViewModel : ViewModel() {
    private val repo = TeacherGraph.repository
    private val _state = MutableStateFlow(StudentListState())
    val state: StateFlow<StudentListState> = _state.asStateFlow()

    init { search("") }

    fun search(query: String) {
        _state.update { it.copy(query = query, loading = true) }
        viewModelScope.launch {
            val result = repo.getStudents(query)
            _state.update { if (it.query == query) it.copy(students = result, loading = false) else it }
        }
    }
}

class StudentProfileViewModel : ViewModel() {
    private val repo = TeacherGraph.repository
    private val _student = MutableStateFlow<Student?>(null)
    val student: StateFlow<Student?> = _student.asStateFlow()
    fun load(id: String) = viewModelScope.launch { _student.value = repo.getStudent(id) }
}

@OptIn(ExperimentalCoroutinesApi::class)
class TeacherChatViewModel : ViewModel() {
    private val repo = TeacherGraph.repository
    private val studentId = MutableStateFlow<String?>(null)

    val student: StateFlow<Student?> = studentId.filterNotNull()
        .map { repo.getStudent(it) }
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    val messages: StateFlow<List<ChatMessage>> = studentId.filterNotNull()
        .flatMapLatest { repo.messages(it) }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    /** Booking cards shown in this chat. */
    val bookings: StateFlow<List<Booking>> = studentId.filterNotNull()
        .flatMapLatest { repo.bookingsWith(it) }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _unavailability = MutableStateFlow(TeacherUnavailability())
    /** The teacher's own blocked periods; the booking sheet greys these out. */
    val unavailability: StateFlow<TeacherUnavailability> = _unavailability.asStateFlow()
    /** Called whenever the sheet opens, so slots booked in the meantime show up as taken. */
    fun refreshAvailability() { viewModelScope.launch { _unavailability.value = repo.getMyUnavailability() } }

    private val _form = MutableStateFlow(BookingForm())
    val form: StateFlow<BookingForm> = _form.asStateFlow()
    fun updateForm(transform: (BookingForm) -> BookingForm) = _form.update(transform)
    fun clearForm() { _form.value = BookingForm() }

    /** "+" > Buat Booking is only offered while no request in this chat is open. */
    val canCreateBooking: StateFlow<Boolean> = bookings
        .map { list -> list.none { it.status.isOpenRequest } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val subjectOptions: List<String>
        get() = repo.account.value.prefs.subjects.toList().ifEmpty { EducationOptions.subjects }

    fun load(id: String) { studentId.value = id }

    fun send(text: String) {
        val id = studentId.value ?: return
        if (text.isBlank()) return
        viewModelScope.launch { repo.sendMessage(id, text.trim()) }
    }

    fun submitBooking(onDone: () -> Unit) {
        val id = studentId.value ?: return
        val draft = _form.value.toDraft() ?: return
        viewModelScope.launch {
            repo.submitBooking(id, draft)
            _form.value = BookingForm()
            onDone()
        }
    }

    fun forward(id: String) { viewModelScope.launch { repo.forwardBooking(id) } }
    fun accept(id: String) { viewModelScope.launch { repo.acceptBooking(id) } }
    fun decline(id: String) { viewModelScope.launch { repo.declineBooking(id) } }
}

data class TeacherStatsUiState(
    val totalRevenue: Int = 0,
    val rating: Double = 0.0,
    val completedSessions: Int = 0
)

/** All of the teacher's bookings plus the three decisions they can make on one. */
class TeacherBookingsViewModel : ViewModel() {
    private val repo = TeacherGraph.repository
    val bookings: StateFlow<List<Booking>> = repo.bookings

    val stats: StateFlow<TeacherStatsUiState> = bookings.map { list ->
        val completed = list.filter { it.status == BookingStatus.Completed }
        val rated = completed.mapNotNull { it.review?.rating }
        TeacherStatsUiState(
            totalRevenue = completed.sumOf { bookings ->
                bookings.pricePerHour * bookings.durationHours
            },
            rating = if (rated.isNotEmpty()) rated.average() else 0.0,
            completedSessions = completed.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TeacherStatsUiState()
    )
    fun accept(id: String) { viewModelScope.launch { repo.acceptBooking(id) } }
    fun forward(id: String) { viewModelScope.launch { repo.forwardBooking(id) } }
    fun cancel(id: String) { viewModelScope.launch { repo.cancelBooking(id) } }
    fun decline(id: String) { viewModelScope.launch { repo.declineBooking(id) } }
    fun complete(id: String) { viewModelScope.launch { repo.completeBooking(id) } }
}
