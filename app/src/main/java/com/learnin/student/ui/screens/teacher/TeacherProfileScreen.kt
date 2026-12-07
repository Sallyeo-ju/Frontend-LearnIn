package com.learnin.student.ui.screens.teacher

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.learnin.core.model.TeacherUnavailability
import com.learnin.student.data.model.BookingRequest
import com.learnin.student.data.model.Teacher
import com.learnin.student.data.repository.AppGraph
import com.learnin.core.ui.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TeacherProfileViewModel : ViewModel() {
    private val repo = AppGraph.repository
    private val _teacher = MutableStateFlow<Teacher?>(null)
    val teacher: StateFlow<Teacher?> = _teacher.asStateFlow()
    private val _form = MutableStateFlow(BookingForm())
    val form: StateFlow<BookingForm> = _form.asStateFlow()

    private val _unavailability = MutableStateFlow(TeacherUnavailability())
    /** Periods the teacher can't take; the booking sheet greys these out. */
    val unavailability: StateFlow<TeacherUnavailability> = _unavailability.asStateFlow()

    fun load(id: String) = viewModelScope.launch { _teacher.value = repo.getTeacher(id) }

    /** Called whenever the sheet opens, so slots booked in the meantime show up as taken. */
    fun refreshAvailability() {
        val id = _teacher.value?.id ?: return
        viewModelScope.launch { _unavailability.value = repo.getUnavailability(id) }
    }

    fun update(transform: (BookingForm) -> BookingForm) = _form.update(transform)

    fun submit(onDone: () -> Unit) {
        val t = _teacher.value ?: return
        val draft = _form.value.toDraft() ?: return
        viewModelScope.launch {
            repo.submitBooking(BookingRequest(t.id, t.name.substringBefore(","), draft, pricePerHour = t.pricePerHour))
            _form.value = BookingForm()
            onDone()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherProfileScreen(
    teacherId: String,
    onBack: () -> Unit,
    onBookingSent: () -> Unit,
    vm: TeacherProfileViewModel = viewModel(),
) {
    LaunchedEffect(teacherId) { vm.load(teacherId) }
    val teacher by vm.teacher.collectAsState()
    val form by vm.form.collectAsState()
    val unavailability by vm.unavailability.collectAsState()
    var showSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            LearnInTopBar("Profil Guru", onBack, actions = {
                IconButton(onClick = {}) { Icon(Icons.Outlined.BookmarkBorder, "Simpan") }
            })
        },
        bottomBar = {
            teacher?.let { t ->
                Surface(tonalElevation = 3.dp) {
                    Row(
                        Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${t.pricePerHour.rupiah()} / jam", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Button(onClick = { showSheet = true }, shape = MaterialTheme.shapes.medium) { Text("Hubungi Guru") }
                    }
                }
            }
        },
    ) { padding ->
        val t = teacher
        if (t == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { Header(t) }
                item {
                    OutlinedBox {
                        SectionLabel("Tentang Guru")
                        Text(t.about, style = MaterialTheme.typography.bodySmall)
                    }
                }
                item { SectionLabel("Ulasan Murid") }
                items(t.reviews) { r ->
                    OutlinedBox {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(r.author, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(8.dp))
                            RatingStars(r.rating)
                        }
                        Text(r.text, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }

    LaunchedEffect(showSheet, teacher?.id) { if (showSheet) vm.refreshAvailability() }
    if (showSheet && teacher != null) {
        BookingSheet(
            subjectOptions = teacher!!.subjects, form = form, unavailability = unavailability, onChange = vm::update,
            onDismiss = { showSheet = false },
            onSubmit = { vm.submit { showSheet = false; onBookingSent() } },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Header(t: Teacher) {
    Row(verticalAlignment = Alignment.Top) {
        Avatar(56.dp)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(t.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("${t.subjects.joinToString()} · ${t.levels.joinToString()}", style = MaterialTheme.typography.bodySmall)
            Text("★ ${t.rating} (${t.reviewCount} ulasan)", style = MaterialTheme.typography.bodySmall)
        }
    }
    Spacer(Modifier.height(8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AssistChip(onClick = {}, label = { Text("Berpengalaman") })
        t.levels.forEach { AssistChip(onClick = {}, label = { Text(it) }) }
    }
}
