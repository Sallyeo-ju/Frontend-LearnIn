package com.learnin.teacher.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.learnin.core.ui.*
import com.learnin.teacher.data.Student

@Composable
fun StudentProfileScreen(
    studentId: String,
    onBack: () -> Unit,
    onContact: () -> Unit,
    vm: StudentProfileViewModel = viewModel(),
) {
    LaunchedEffect(studentId) { vm.load(studentId) }
    val student by vm.student.collectAsState()

    Scaffold(
        topBar = {
            LearnInTopBar("Profil Murid", onBack, actions = {
                IconButton(onClick = {}) { Icon(Icons.Outlined.BookmarkBorder, "Simpan") }
            })
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Box(Modifier.navigationBarsPadding().padding(16.dp)) { PrimaryButton("Hubungi Murid", onContact) }
            }
        },
    ) { padding ->
        val s = student
        if (s == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(56.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(s.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                OutlinedBox {
                    SectionLabel("Tentang Murid")
                    Text(s.about, style = MaterialTheme.typography.bodySmall)
                }
                SectionLabel("Detail Murid")
                Details(s)
            }
        }
    }
}

@Composable
private fun Details(s: Student) {
    OutlinedBox {
        DetailGroup("Mata Pelajaran", s.subjects)
        DetailGroup("Tingkat Sekolah", listOfNotNull(s.level, s.grade))
        DetailGroup("Metode", s.modes)
        DetailGroup("Preferensi Gender Guru", s.preferredTeacherGenders)
    }
}

@Composable
private fun DetailGroup(title: String, chips: List<String>) {
    Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
    Spacer(Modifier.height(4.dp))
    // Read-only display: selected, non-clickable chips
    ChipGroup(options = chips, selected = chips.toSet(), onToggle = {})
    Spacer(Modifier.height(10.dp))
}
