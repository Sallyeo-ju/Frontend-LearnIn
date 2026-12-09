package com.learnin.core.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.learnin.core.model.UserRole
import com.learnin.core.ui.PrimaryButton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val loading: Boolean = false,
    val error: String? = null,
)

class LoginViewModel : ViewModel() {
    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun onEmail(v: String) = _state.run { value = value.copy(email = v, error = null) }
    fun onPassword(v: String) = _state.run { value = value.copy(password = v, error = null) }

    fun signInWith(provider: String, onSuccess: (Account) -> Unit) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            AuthRepository.signInWithProvider(provider)
                .onSuccess { _state.value = _state.value.copy(loading = false); onSuccess(it) }
                .onFailure { _state.value = _state.value.copy(loading = false, error = it.message) }
        }
    }

    fun signIn(onSuccess: (Account) -> Unit) {
        val s = _state.value
        viewModelScope.launch {
            _state.value = s.copy(loading = true, error = null)
            AuthRepository.login(s.email, s.password)
                .onSuccess { _state.value = _state.value.copy(loading = false); onSuccess(it) }
                .onFailure { _state.value = _state.value.copy(loading = false, error = it.message) }
        }
    }
}

@Composable
fun LoginScreen(
    onSignedIn: (Account) -> Unit,
    onGetStarted: () -> Unit,
    onForgotPassword: () -> Unit,
    vm: LoginViewModel = viewModel(),
) {
    val state by vm.state.collectAsState()
    var showPassword by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(Modifier.height(24.dp))
        Text("LearnIn", fontSize = 36.sp, fontWeight = FontWeight.Light)
        Spacer(Modifier.height(32.dp))
        Text("Welcome Back", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Enter your details below", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(20.dp))

        OutlinedTextField(
            value = state.email, onValueChange = vm::onEmail,
            label = { Text("Email Address") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = state.password, onValueChange = vm::onPassword,
            label = { Text("Password") }, singleLine = true,
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                        if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = "Tampilkan password",
                    )
                }
            },
            isError = state.error != null,
            supportingText = state.error?.let { { Text(it) } },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        PrimaryButton(
            text = if (state.loading) "Memproses..." else "Sign in",
            onClick = { vm.signIn(onSignedIn) }, enabled = !state.loading,
        )
        TextButton(onClick = onForgotPassword) { Text("Forgot your password?") }

        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            HorizontalDivider(Modifier.weight(1f))
            Text("  Or sign in with  ", style = MaterialTheme.typography.bodySmall)
            HorizontalDivider(Modifier.weight(1f))
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // TODO: replace with real Google / Apple brand assets when available
            OutlinedButton(onClick = { vm.signInWith("Google", onSignedIn) }, enabled = !state.loading, modifier = Modifier.weight(1f).height(48.dp)) { Text("Google") }
            OutlinedButton(onClick = { vm.signInWith("Apple", onSignedIn) }, enabled = !state.loading, modifier = Modifier.weight(1f).height(48.dp)) { Text("Apple ID") }
        }
        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically) {
            Text("Belum punya akun?", style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = onGetStarted) { Text("Get started") }
        }
    }
}

/**
 * Step 2 of 3, right after the account is created. Mandatory: nothing is preselected, there is no back
 * button, and the system back gesture is blocked. The choice is saved by the caller as soon as it is made.
 */
@Composable
fun RoleSelectScreen(onContinue: (UserRole) -> Unit) {
    var selected by remember { mutableStateOf<UserRole?>(null) }
    BackHandler(enabled = true) { /* the role has to be chosen */ }
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(Modifier.height(16.dp))
        Text("Langkah 2 dari 3", style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(32.dp))
        Text("Ayo selesaikan setup", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(24.dp))
        Text("Saya adalah...", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Pilih peran Anda", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(24.dp))

        RoleCard("Murid", "Saya ingin mencari guru", Icons.Outlined.PersonOutline, selected == UserRole.Student) { selected = UserRole.Student }
        Spacer(Modifier.height(16.dp))
        RoleCard("Guru", "Saya ingin mengajar", Icons.Outlined.School, selected == UserRole.Teacher) { selected = UserRole.Teacher }

        Spacer(Modifier.weight(1f))
        Text("Peran tidak bisa diubah setelah dipilih.", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(8.dp))
        PrimaryButton("Lanjutkan", onClick = { selected?.let(onContinue) }, enabled = selected != null)
    }
}

@Composable
private fun RoleCard(
    title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean, onClick: () -> Unit,
) {
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        ),
    ) {
        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, modifier = Modifier.size(32.dp))
            Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        }
    }
}
