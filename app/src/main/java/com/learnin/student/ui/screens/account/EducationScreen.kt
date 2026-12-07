package com.learnin.student.ui.screens.account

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
import com.learnin.student.data.model.EducationPrefs
import com.learnin.core.ui.ChipGroup
import com.learnin.core.ui.CityPickerField
import com.learnin.core.ui.PrimaryButton
import com.learnin.core.ui.SecondaryButton
import com.learnin.core.ui.SectionLabel

private fun Set<String>.toggle(v: String) = if (v in this) this - v else this + v

/**
 * Shared by onboarding ("Mulai Cari Guru") and Settings > Edit Pelajaran ("Save" + "Batalkan").
 */
@Composable
fun EducationScreen(
    onboarding: Boolean,
    onDone: () -> Unit,
    onCancel: () -> Unit,
    vm: AccountViewModel = viewModel(),
) {
    val profile by vm.profile.collectAsState()
    var prefs by remember { mutableStateOf(profile.prefs) }
    var city by remember { mutableStateOf(profile.location) }
    // First-time setup is mandatory: no way back, and at least a subject, a level and a city.
    BackHandler(enabled = onboarding) { }
    val canSave = !onboarding || (prefs.subjects.isNotEmpty() && prefs.levels.isNotEmpty() && city.isNotBlank())

    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp),
    ) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(32.dp))
            if (onboarding) {
                Text("Langkah 3 dari 3", style = MaterialTheme.typography.labelMedium, modifier = Modifier.align(Alignment.CenterHorizontally))
                Spacer(Modifier.height(8.dp))
            }
            Text("Your Education", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterHorizontally))
            Text("Pilih kebutuhan belajar kamu", style = MaterialTheme.typography.bodySmall,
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
            Section("Jenjang Sekolah", EducationOptions.levels, prefs.levels) { level ->
                val removing = level in prefs.levels
                prefs = prefs.copy(
                    levels = prefs.levels.toggle(level),
                    // Unticking a jenjang also drops the kelas that belonged to it.
                    grades = if (removing) prefs.grades - EducationOptions.gradesByLevel[level].orEmpty().toSet() else prefs.grades,
                )
            }
            // Kelas only shows for the chosen jenjang(s): SD 1-6, SMP 7-9, SMA 10-12.
            EducationOptions.levels.filter { it in prefs.levels && it in EducationOptions.gradesByLevel }.forEach { level ->
                Section("Kelas $level", EducationOptions.gradesByLevel.getValue(level), prefs.grades) { prefs = prefs.copy(grades = prefs.grades.toggle(it)) }
            }
            Section("Preferensi", EducationOptions.modes, prefs.modes) { prefs = prefs.copy(modes = prefs.modes.toggle(it)) }
            Section("Gender Guru", EducationOptions.genders, prefs.teacherGenders) { prefs = prefs.copy(teacherGenders = prefs.teacherGenders.toggle(it)) }
        }

        Spacer(Modifier.height(8.dp))
        if (!canSave) {
            Text("Pilih kota, minimal satu mata pelajaran, dan satu jenjang.", style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(8.dp))
        }
        PrimaryButton(
            text = if (onboarding) "Mulai Cari Guru" else "Save",
            onClick = { if (onboarding) vm.saveSetup(prefs, city) else vm.savePrefs(prefs); onDone() },
            enabled = canSave,
        )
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
