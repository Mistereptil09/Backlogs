package com.esgi_4al1_grp_9.backlogs.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.esgi_4al1_grp_9.backlogs.BacklogsApplication
import com.esgi_4al1_grp_9.backlogs.domain.model.ThemeMode
import com.esgi_4al1_grp_9.backlogs.domain.model.UserProfile
import com.esgi_4al1_grp_9.backlogs.domain.repositories.BacklogRepository
import com.esgi_4al1_grp_9.backlogs.domain.repositories.ProfileRepository
import com.esgi_4al1_grp_9.backlogs.domain.repositories.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileUiState(
    val loading: Boolean = true,
    val profile: UserProfile? = null,
    val backlogCount: Int = 0,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
)

class ProfileViewModel(
    private val profiles: ProfileRepository,
    backlog: BacklogRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    val uiState: StateFlow<ProfileUiState> =
        combine(
            profiles.observeProfile(),
            backlog.observeBacklog().map { it.size },
            settings.themeMode,
        ) { profile, count, theme ->
            ProfileUiState(loading = false, profile = profile, backlogCount = count, themeMode = theme)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    fun saveUsername(input: String) {
        val username = normalizeUsername(input) ?: return
        viewModelScope.launch {
            if (uiState.value.profile == null) {
                profiles.createProfile(username)
            } else {
                profiles.changeUsername(username)
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) = settings.setThemeMode(mode)

    companion object {
        const val USERNAME_MAX_LENGTH = 20

        fun normalizeUsername(input: String): String? =
            input.trim().takeIf { it.isNotEmpty() && it.length <= USERNAME_MAX_LENGTH }

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as BacklogsApplication).container
                ProfileViewModel(container.profileRepository, container.backlogRepository, container.settingsRepository)
            }
        }
    }
}
