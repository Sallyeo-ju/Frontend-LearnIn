package com.learnin.student.ui.screens.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.learnin.student.data.model.EducationPrefs
import com.learnin.student.data.model.StudentProfile
import com.learnin.student.data.repository.AppGraph
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AccountViewModel : ViewModel() {
    private val repo = AppGraph.repository
    val profile: StateFlow<StudentProfile> = repo.profile

    /** A newly registered student starts with their own name and email and nothing else filled in. */
    fun startNewProfile(name: String, email: String) = viewModelScope.launch {
        repo.updateProfile {
            StudentProfile(
                name = name, username = email.substringBefore("@"), email = email,
                bio = "", phone = "", location = "", prefs = EducationPrefs(),
            )
        }
    }

    fun savePrefs(prefs: EducationPrefs) = viewModelScope.launch {
        repo.updateProfile { it.copy(prefs = prefs) }
    }

    /** Finishes account setup: the education choices plus the chosen city, saved together. */
    fun saveSetup(prefs: EducationPrefs, city: String) = viewModelScope.launch {
        repo.updateProfile { it.copy(prefs = prefs, location = city) }
    }

    fun saveProfile(email: String, bio: String, phone: String, location: String) = viewModelScope.launch {
        repo.updateProfile { it.copy(email = email, bio = bio, phone = phone, location = location) }
    }
}
