package com.esgi_4al1_grp_9.backlogs.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.esgi_4al1_grp_9.backlogs.BacklogsApplication
import com.esgi_4al1_grp_9.backlogs.data.repositories.SteamLibrarySync
import com.esgi_4al1_grp_9.backlogs.domain.model.SteamAccount
import com.esgi_4al1_grp_9.backlogs.domain.model.ThemeMode
import com.esgi_4al1_grp_9.backlogs.domain.model.UserProfile
import com.esgi_4al1_grp_9.backlogs.domain.repositories.BacklogRepository
import com.esgi_4al1_grp_9.backlogs.domain.repositories.ProfileRepository
import com.esgi_4al1_grp_9.backlogs.domain.repositories.SettingsRepository
import com.esgi_4al1_grp_9.backlogs.domain.repositories.SteamRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileUiState(
    val loading: Boolean = true,
    val profile: UserProfile? = null,
    val backlogCount: Int = 0,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val steamAccount: SteamAccount? = null,
    val steamMessage: String? = null,
)

class ProfileViewModel(
    private val profiles: ProfileRepository,
    backlog: BacklogRepository,
    private val settings: SettingsRepository,
    private val steam: SteamRepository,
    private val steamSync: SteamLibrarySync,
) : ViewModel() {

    private val steamMessage = MutableStateFlow<String?>(null)
    private var syncing = false

    val uiState: StateFlow<ProfileUiState> =
        combine(
            profiles.observeProfile(),
            backlog.observeBacklog().map { it.size },
            settings.themeMode,
            steam.account,
            steamMessage,
        ) { profile, count, theme, steamAccount, message ->
            ProfileUiState(
                loading = false,
                profile = profile,
                backlogCount = count,
                themeMode = theme,
                steamAccount = steamAccount,
                steamMessage = message,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    init {
        // The Steam name or avatar may have changed since last time
        viewModelScope.launch { steam.refreshProfile() }
    }

    fun saveUsername(input: String) {
        val username = normalizeUsername(input) ?: return
        viewModelScope.launch { setUsername(username) }
    }

    private suspend fun setUsername(username: String) {
        val profile = profiles.observeProfile().first()
        if (profile == null) {
            profiles.createProfile(username)
        } else {
            profiles.changeUsername(username)
        }
    }

    fun setThemeMode(mode: ThemeMode) = settings.setThemeMode(mode)

    // Called by the Steam login screen. The Steam name becomes the username.
    fun steamLogin(params: Map<String, String>) {
        steamMessage.value = null
        viewModelScope.launch {
            val account = steam.login(params)
            if (account == null) {
                steamMessage.value = "La connexion Steam a échoué. Réessaie."
            } else if (account.name != null) {
                setUsername(account.name.take(USERNAME_MAX_LENGTH))
            }
        }
    }

    fun steamLogout() {
        steam.logout()
        steamMessage.value = null
    }

    fun syncSteamLibrary() {
        if (syncing) return   // already running
        syncing = true
        viewModelScope.launch {
            val result = steamSync.sync { done, total ->
                steamMessage.value = "Synchronisation : $done / $total jeux. Reste sur cette page."
            }
            steamMessage.value = when {
                result == null -> "Impossible de lire ta bibliothèque Steam. Vérifie ta connexion."
                result.steamGames == 0 ->
                    "Aucun jeu trouvé. Ta bibliothèque Steam est peut-être privée : " +
                        "mets « Détails des jeux » en public dans tes paramètres de confidentialité Steam."
                else ->
                    "Synchronisation terminée : ${result.added} jeux ajoutés, " +
                        "${result.alreadyInBacklog} déjà dans le backlog, ${result.notFound} introuvables."
            }
            syncing = false
        }
    }

    companion object {
        const val USERNAME_MAX_LENGTH = 20

        fun normalizeUsername(input: String): String? =
            input.trim().takeIf { it.isNotEmpty() && it.length <= USERNAME_MAX_LENGTH }

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as BacklogsApplication).container
                ProfileViewModel(
                    container.profileRepository,
                    container.backlogRepository,
                    container.settingsRepository,
                    container.steamRepository,
                    container.steamLibrarySync,
                )
            }
        }
    }
}
