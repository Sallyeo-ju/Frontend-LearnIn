package com.learnin.student.ui.screens.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.learnin.core.ui.AccountMenuScreen
import com.learnin.core.ui.EditProfileContent
import com.learnin.core.ui.MainTab

@Composable
fun AccountScreen(
    onTabSelected: (MainTab) -> Unit,
    onEditProfile: () -> Unit,
    onHistory: () -> Unit,
    onLogout: () -> Unit,
    vm: AccountViewModel = viewModel(),
) {
    val profile by vm.profile.collectAsState()
    AccountMenuScreen(profile.name, profile.username, "Riwayat Pemesanan", onTabSelected, onEditProfile, onHistory, onLogout)
}

@Composable
fun EditProfileScreen(
    onBack: () -> Unit,
    onEditEducation: () -> Unit,
    vm: AccountViewModel = viewModel(),
) {
    val profile by vm.profile.collectAsState()
    val p = profile.prefs
    EditProfileContent(
        name = profile.name, username = profile.username,
        email = profile.email, bio = profile.bio, phone = profile.phone, location = profile.location,
        preferencesLabel = "Your Education",
        preferencesSummary = (p.subjects + p.levels + p.grades + p.modes + p.teacherGenders).joinToString(" · "),
        onSave = vm::saveProfile, onBack = onBack, onEditPreferences = onEditEducation,
    )
}
