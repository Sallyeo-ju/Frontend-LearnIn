package com.learnin.core.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.learnin.core.ui.LearnInTopBar
import com.learnin.core.ui.PrimaryButton
import com.learnin.core.ui.SecondaryButton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private fun isEmail(value: String) = android.util.Patterns.EMAIL_ADDRESS.matcher(value).matches()

data class RegisterUiState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val confirm: String = "",
    val loading: Boolean = false,
    val error: String? = null,
) {
    val emailValid: Boolean get() = isEmail(email)
    val passwordValid: Boolean get() = password.length >= 8
    val confirmValid: Boolean get() = confirm == password
    val canSubmit: Boolean get() = name.isNotBlank() && emailValid && passwordValid && confirmValid && !loading
}

class RegisterViewModel : ViewModel() {
    private val _state = MutableStateFlow(RegisterUiState())
    val state: StateFlow<RegisterUiState> = _state.asStateFlow()

    fun edit(transform: (RegisterUiState) -> RegisterUiState) = _state.update { transform(it).copy(error = null) }

    fun submit(onSuccess: () -> Unit) {
        val s = _state.value
        if (!s.canSubmit) return
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            AuthRepository.register(s.name.trim(), s.email.trim(), s.password)
                .onSuccess { _state.update { it.copy(loading = false) }; onSuccess() }
                .onFailure { e -> _state.update { it.copy(loading = false, error = e.message) } }
        }
    }
}

/** Step 1 of 3: create the account. Role selection and education setup follow, and cannot be skipped. */
@Composable
fun RegisterScreen(onRegistered: () -> Unit, onBack: () -> Unit, vm: RegisterViewModel = viewModel()) {
    val s by vm.state.collectAsState()

    Scaffold(topBar = { LearnInTopBar("Buat Akun", onBack) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            Text("Langkah 1 dari 3", style = MaterialTheme.typography.labelMedium)
            Text("Selamat datang di LearnIn", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Isi data diri Anda untuk membuat akun", style = MaterialTheme.typography.bodySmall)

            OutlinedTextField(
                value = s.name, onValueChange = { v -> vm.edit { it.copy(name = v) } },
                label = { Text("Nama Lengkap") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = s.email, onValueChange = { v -> vm.edit { it.copy(email = v) } },
                label = { Text("Email Address") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                isError = s.email.isNotEmpty() && !s.emailValid,
                supportingText = { if (s.email.isNotEmpty() && !s.emailValid) Text("Format email tidak valid") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = s.password, onValueChange = { v -> vm.edit { it.copy(password = v) } },
                label = { Text("Password") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                isError = s.password.isNotEmpty() && !s.passwordValid,
                supportingText = { Text("Minimal 8 karakter") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = s.confirm, onValueChange = { v -> vm.edit { it.copy(confirm = v) } },
                label = { Text("Konfirmasi Password") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                isError = s.confirm.isNotEmpty() && !s.confirmValid,
                supportingText = { if (s.confirm.isNotEmpty() && !s.confirmValid) Text("Password tidak sama") },
                modifier = Modifier.fillMaxWidth(),
            )
            s.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

            Spacer(Modifier.height(4.dp))
            PrimaryButton(
                text = if (s.loading) "Memproses..." else "Daftar",
                onClick = { vm.submit(onRegistered) }, enabled = s.canSubmit,
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

/** Enter an email, then confirm that a reset link was sent. */
@Composable
fun ForgotPasswordScreen(onBack: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var sent by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val valid = isEmail(email)

    Scaffold(topBar = { LearnInTopBar("Lupa Password", onBack) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).imePadding().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Spacer(Modifier.height(24.dp))
            if (sent) {
                Icon(Icons.Outlined.Email, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
                Text("Cek email Anda", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    "Kami mengirim tautan untuk mengatur ulang password ke $email.",
                    style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                )
                Spacer(Modifier.weight(1f))
                PrimaryButton("Kembali ke Login", onClick = onBack)
                Spacer(Modifier.height(16.dp))
            } else {
                Text("Atur ulang password", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    "Masukkan email akun Anda. Kami akan mengirim tautan untuk membuat password baru.",
                    style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                )
                OutlinedTextField(
                    value = email, onValueChange = { email = it; error = null },
                    label = { Text("Email Address") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    isError = error != null || (email.isNotEmpty() && !valid),
                    supportingText = {
                        val msg = error ?: if (email.isNotEmpty() && !valid) "Format email tidak valid" else null
                        if (msg != null) Text(msg)
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.weight(1f))
                PrimaryButton(
                    text = if (loading) "Memproses..." else "Kirim Tautan Reset",
                    enabled = valid && !loading,
                    onClick = {
                        scope.launch {
                            loading = true
                            AuthRepository.requestPasswordReset(email.trim())
                                .onSuccess { sent = true }
                                .onFailure { error = it.message }
                            loading = false
                        }
                    },
                )
                SecondaryButton("Batal", onClick = onBack)
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
