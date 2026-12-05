package com.esgi_4al1_grp_9.backlogs.ui.upcoming

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.esgi_4al1_grp_9.backlogs.BacklogsApplication
import com.esgi_4al1_grp_9.backlogs.domain.model.Game
import com.esgi_4al1_grp_9.backlogs.domain.repositories.GameRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UpcomingUiState(
    val games: List<Game> = emptyList(),
    val loading: Boolean = true,
    val error: Boolean = false,
    val hasMore: Boolean = false,
)

class UpcomingViewModel(private val games: GameRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(UpcomingUiState())
    val uiState: StateFlow<UpcomingUiState> = _uiState.asStateFlow()

    private var nextPage = 1

    init {
        loadPage()
    }

    fun loadMore() {
        val state = _uiState.value
        if (state.loading || !(state.hasMore || state.error)) return
        loadPage()
    }

    private fun loadPage() {
        val page = nextPage
        _uiState.update { it.copy(loading = true, error = false) }
        viewModelScope.launch {
            games.getUpcomingGames(page)
                .onSuccess { result ->
                    nextPage = page + 1
                    _uiState.update {
                        it.copy(
                            games = (it.games + result.items).distinctBy { game -> game.id },
                            loading = false,
                            hasMore = result.hasMore,
                        )
                    }
                }
                .onFailure { _uiState.update { it.copy(loading = false, error = true) } }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as BacklogsApplication
                UpcomingViewModel(app.container.gameRepository)
            }
        }
    }
}
