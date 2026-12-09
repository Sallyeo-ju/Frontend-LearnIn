package com.learnin.teacher.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.learnin.core.ui.AccountMenuScreen
import com.learnin.core.ui.EditProfileContent
import com.learnin.core.ui.MainTab

@Composable
fun TeacherAccountScreen(
    onTabSelected: (MainTab) -> Unit,
    onEditProfile: () -> Unit,
    onHistory: () -> Unit,
    onLogout: () -> Unit,
    vm: TeacherAccountViewModel = viewModel(),
) {
    val a by vm.account.collectAsState()
    AccountMenuScreen(a.name, a.username, "Riwayat Mengajar", onTabSelected, onEditProfile, onHistory, onLogout)
}

@Composable
fun TeacherEditProfileScreen(
    onBack: () -> Unit,
    onEditPreferences: () -> Unit,
    vm: TeacherAccountViewModel = viewModel(),
) {
    val a by vm.account.collectAsState()
    val p = a.prefs
    EditProfileContent(
        name = a.name, username = a.username,
        email = a.email, bio = a.bio, phone = a.phone, location = a.location,
        preferencesLabel = "Your Preferences",
        preferencesSummary = (p.subjects + p.education + p.modes + p.studentGenders).joinToString(" · "),
        onSave = vm::saveProfile, onBack = onBack, onEditPreferences = onEditPreferences,
    )
}
