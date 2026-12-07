package com.learnin.teacher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.learnin.core.model.EducationOptions
import com.learnin.core.ui.*
import com.learnin.teacher.data.TeacherOptions

private fun Set<String>.toggle(v: String) = if (v in this) this - v else this + v

/**
 * "Your Background" (first-time setup) and "Your Preferences" (edit from Settings).
 * The Figma edit screen reuses the student's options (Jenjang/Kelas/Gender Guru), which look like a
 * copy-paste from the student file, so both modes use the teacher background options.
 */
@Composable
fun TeacherBackgroundScreen(
    onboarding: Boolean,
    onDone: () -> Unit,
    onCancel: () -> Unit,
    vm: TeacherAccountViewModel = viewModel(),
) {
    val account by vm.account.collectAsState()
    var prefs by remember { mutableStateOf(account.prefs) }
    var city by remember { mutableStateOf(account.location) }
    // First-time setup is mandatory: no way back, and at least a subject, an education and a city.
    BackHandler(enabled = onboarding) { }
    val canSave = !onboarding || (prefs.subjects.isNotEmpty() && prefs.education.isNotEmpty() && city.isNotBlank())

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(32.dp))
            if (onboarding) {
                Text("Langkah 3 dari 3", style = MaterialTheme.typography.labelMedium, modifier = Modifier.align(Alignment.CenterHorizontally))
                Spacer(Modifier.height(8.dp))
            }
            Text(
                if (onboarding) "Your Background" else "Your Preferences",
                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Text("Pilih Preferensi Pengajaran Anda", style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(24.dp))

            if (onboarding) {
                // Later changes to the city go through Edit Profil.
                SectionLabel("Kota")
                Spacer(Modifier.height(8.dp))
                CityPickerField(city, { city = it }, label = "Pilih kota")
                Spacer(Modifier.height(16.dp))
            }
            Section("Mata Pelajaran", EducationOptions.subjects, prefs.subjects) { prefs = prefs.copy(subjects = prefs.subjects.toggle(it)) }
            Section("Edukasi Terakhir", TeacherOptions.educations, prefs.education) { prefs = prefs.copy(education = prefs.education.toggle(it)) }
            Section("Lokasi", EducationOptions.modes, prefs.modes) { prefs = prefs.copy(modes = prefs.modes.toggle(it)) }
            Section("Gender Murid", TeacherOptions.studentGenders, prefs.studentGenders) { prefs = prefs.copy(studentGenders = prefs.studentGenders.toggle(it)) }
        }

        Spacer(Modifier.height(8.dp))
        // Figma's onboarding button says "Mulai Cari Guru" (the student wording); a teacher "starts teaching".
        if (!canSave) {
            Text("Pilih kota, minimal satu mata pelajaran, dan satu pendidikan terakhir.", style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(8.dp))
        }
        PrimaryButton(if (onboarding) "Mulai Mengajar" else "Save", onClick = { if (onboarding) vm.saveSetup(prefs, city) else vm.savePrefs(prefs); onDone() }, enabled = canSave)
        if (!onboarding) {
            Spacer(Modifier.height(8.dp))
            SecondaryButton("Batalkan", onCancel)
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun Section(title: String, options: List<String>, selected: Set<String>, onToggle: (String) -> Unit) {
    SectionLabel(title)
    Spacer(Modifier.height(8.dp))
    ChipGroup(options, selected, onToggle)
    Spacer(Modifier.height(16.dp))
}
