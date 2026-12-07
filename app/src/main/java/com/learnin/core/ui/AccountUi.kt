package com.learnin.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Account tab + Edit Profile layouts. The student and teacher Figma screens are identical
 * apart from labels, so both sides render these and only pass in their own data.
 */
@Composable
fun BigAvatar() {
    Box(
        Modifier.size(96.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Outlined.PersonOutline, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary) }
}

@Composable
fun AccountMenuScreen(
    name: String,
    username: String,
    historyLabel: String,
    onTabSelected: (MainTab) -> Unit,
    onEditProfile: () -> Unit,
    onHistory: () -> Unit,
    onLogout: () -> Unit,
) {
    var confirmLogout by remember { mutableStateOf(false) }
    MainScaffold(MainTab.Account, onTabSelected) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).statusBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(24.dp))
            BigAvatar()
            Spacer(Modifier.height(8.dp))
            Text(name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("@$username", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(16.dp))
            FilledTonalButton(onClick = onEditProfile, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text("Edit Profil") }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text("Verifikasi akun") }
            Spacer(Modifier.height(8.dp))

            MenuRow(Icons.Outlined.Inventory2, historyLabel, onHistory)
            MenuRow(Icons.Outlined.Notifications, "Notifikasi") {}
            MenuRow(Icons.Outlined.Lock, "Privasi & Sekuriti") {}
            MenuRow(Icons.Outlined.HeadsetMic, "Pusat Bantuan") {}
            MenuRow(Icons.AutoMirrored.Outlined.Logout, "Keluar") { confirmLogout = true }

            Spacer(Modifier.height(16.dp))
            Text("App version 1.0", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(16.dp))
        }
    }
    if (confirmLogout) {
        ConfirmDialog(
            title = "Keluar dari akun?",
            text = "Anda perlu masuk lagi untuk melanjutkan.",
            confirmText = "Keluar",
            onConfirm = { confirmLogout = false; onLogout() },
            onDismiss = { confirmLogout = false },
        )
    }
}

@Composable
private fun MenuRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null)
            Spacer(Modifier.width(16.dp))
            Text(label)
        }
        HorizontalDivider()
    }
}

@Composable
fun EditProfileContent(
    name: String,
    username: String,
    email: String,
    bio: String,
    phone: String,
    location: String,
    preferencesLabel: String,
    preferencesSummary: String,
    onSave: (email: String, bio: String, phone: String, location: String) -> Unit,
    onBack: () -> Unit,
    onEditPreferences: () -> Unit,
) {
    var emailF by remember(email) { mutableStateOf(email) }
    var bioF by remember(bio) { mutableStateOf(bio) }
    var phoneF by remember(phone) { mutableStateOf(phone) }
    var locationF by remember(location) { mutableStateOf(location) }
    val emailValid = android.util.Patterns.EMAIL_ADDRESS.matcher(emailF).matches()

    Scaffold(topBar = { LearnInTopBar("Edit Profil", onBack) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).imePadding().padding(horizontal = 24.dp)) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BigAvatar()
                Text(name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("@$username", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    emailF, { emailF = it }, label = { Text("Your Email") }, singleLine = true,
                    isError = !emailValid, supportingText = { if (!emailValid) Text("Format email tidak valid") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(bioF, { bioF = it }, label = { Text("Your Bio") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(phoneF, { phoneF = it }, label = { Text("Your Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedCard(onClick = onEditPreferences, Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(preferencesLabel, style = MaterialTheme.typography.labelMedium)
                        Text(preferencesSummary.ifEmpty { "Belum diatur" }, style = MaterialTheme.typography.bodySmall)
                    }
                }
                CityPickerField(locationF, { locationF = it }, label = "Your Location")
            }
            Spacer(Modifier.height(8.dp))
            PrimaryButton("Save", enabled = emailValid, onClick = { onSave(emailF, bioF, phoneF, locationF); onBack() })
            Spacer(Modifier.height(8.dp))
            SecondaryButton("Batalkan", onBack)
            Spacer(Modifier.height(16.dp))
        }
    }
}
