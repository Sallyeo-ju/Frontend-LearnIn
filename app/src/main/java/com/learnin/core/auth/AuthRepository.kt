package com.learnin.core.auth

import com.learnin.core.model.UserRole
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * An account and how far through setup it is. Setup is: create account -> choose role -> fill in
 * education/background. [role] stays null until the person picks one, and is permanent afterwards.
 */
data class Account(
    val name: String,
    val email: String,
    val password: String,
    val role: UserRole? = null,
    val onboarded: Boolean = false,
)

/** Where the app has to send someone after they sign in or register. */
sealed interface AuthDestination {
    data object ChooseRole : AuthDestination
    data class Setup(val role: UserRole) : AuthDestination
    data class Home(val role: UserRole) : AuthDestination
}

val Account.destination: AuthDestination
    get() = when {
        role == null -> AuthDestination.ChooseRole
        !onboarded -> AuthDestination.Setup(role)
        else -> AuthDestination.Home(role)
    }

/**
 * TODO(backend): MOCK ONLY. Accounts live in memory, so they are lost when the app process dies.
 * The real backend stores the account, role and onboarding flag, and returns them with the session.
 *
 * Demo shortcut: an email that was never registered still signs in as a ready-made demo account
 * ("guru..." / "teacher..." = teacher, anything else = student), so the seeded data can be explored.
 */
object AuthRepository {
    private val accounts = mutableMapOf<String, Account>()

    private val _current = MutableStateFlow<Account?>(null)
    val current: StateFlow<Account?> = _current.asStateFlow()

    private fun key(email: String) = email.trim().lowercase()

    suspend fun login(email: String, password: String): Result<Account> {
        delay(400)
        if (email.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("Email dan password wajib diisi"))
        }
        val existing = accounts[key(email)]
        val account = when {
            existing == null -> demoAccount(email, password)
            existing.password != password -> return Result.failure(IllegalArgumentException("Email atau password salah"))
            else -> existing
        }
        _current.value = account
        return Result.success(account)
    }

    private fun demoAccount(email: String, password: String): Account {
        val e = key(email)
        val teacher = e.startsWith("guru") || e.startsWith("teacher")
        return Account(
            name = if (teacher) "Andi" else "Jashton", email = e, password = password,
            role = if (teacher) UserRole.Teacher else UserRole.Student, onboarded = true,
        )
    }

    /** TODO(backend): create the account. The role comes next and is saved the moment it is chosen. */
    suspend fun register(name: String, email: String, password: String): Result<Account> {
        delay(400)
        if (name.isBlank() || email.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("Semua kolom wajib diisi"))
        }
        if (accounts.containsKey(key(email))) {
            return Result.failure(IllegalArgumentException("Email ini sudah terdaftar. Silakan masuk."))
        }
        val account = Account(name.trim(), key(email), password)
        accounts[key(email)] = account
        _current.value = account
        return Result.success(account)
    }

    /** TODO(backend): Google / Apple sign-in. Mock: a new social account has no role yet, so it goes to role selection. */
    suspend fun signInWithProvider(provider: String): Result<Account> {
        delay(400)
        val email = "${provider.lowercase()}.user@example.com"
        val account = accounts.getOrPut(email) { Account("Pengguna $provider", email, "") }
        _current.value = account
        return Result.success(account)
    }

    /** Saved immediately and cannot be changed afterwards. */
    fun chooseRole(role: UserRole) {
        val account = _current.value ?: return
        if (account.role != null) return
        update(account.copy(role = role))
    }

    fun completeOnboarding() {
        val account = _current.value ?: return
        if (account.role == null) return
        update(account.copy(onboarded = true))
    }

    fun signOut() { _current.value = null }

    private fun update(account: Account) {
        accounts[key(account.email)] = account
        _current.value = account
    }

    /** TODO(backend): send the reset link. Always succeeds here, like most real APIs (no account enumeration). */
    suspend fun requestPasswordReset(email: String): Result<Unit> {
        delay(400)
        if (email.isBlank()) return Result.failure(IllegalArgumentException("Email wajib diisi"))
        return Result.success(Unit)
    }
}
