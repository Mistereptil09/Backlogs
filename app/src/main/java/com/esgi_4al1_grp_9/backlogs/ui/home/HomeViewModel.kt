package com.esgi_4al1_grp_9.backlogs.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.esgi_4al1_grp_9.backlogs.BacklogsApplication
import com.esgi_4al1_grp_9.backlogs.domain.model.Game
import com.esgi_4al1_grp_9.backlogs.domain.repositories.GameRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The two sections load separately: "Tendances" needs the network,
 * "Nouveautés" falls back to the cache when offline.
 */
data class HomeUiState(
    val trending: List<Game> = emptyList(),
    val trendingLoading: Boolean = true,
    val trendingError: Boolean = false,
    val newReleases: List<Game> = emptyList(),
    val newReleasesLoading: Boolean = true,
    val newReleasesError: Boolean = false,
    val newReleasesHasMore: Boolean = false,
)

class HomeViewModel(private val games: GameRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var trendingJob: Job? = null
    private var newReleasesJob: Job? = null
    private var nextNewReleasesPage = 1

    init {
        loadTrending()
        reloadNewReleases()
    }

    fun loadTrending() {
        trendingJob?.cancel()
        _uiState.update { it.copy(trendingLoading = true, trendingError = false) }
        trendingJob = viewModelScope.launch {
            games.getPopularGames(page = 1)
                .onSuccess { page ->
                    _uiState.update {
                        it.copy(trending = page.items.take(TRENDING_COUNT), trendingLoading = false)
                    }
                }
                .onFailure { _uiState.update { it.copy(trendingLoading = false, trendingError = true) } }
        }
    }

    /** Starts the list again from page 1. */
    fun reloadNewReleases() {
        newReleasesJob?.cancel()
        nextNewReleasesPage = 1
        _uiState.update { it.copy(newReleases = emptyList(), newReleasesHasMore = false) }
        loadNewReleasesPage()
    }

    /** Called when the list nears its end; also the "Réessayer" action after a failed page. */
    fun loadMoreNewReleases() {
        val state = _uiState.value
        if (state.newReleasesLoading) return
        if (!state.newReleasesHasMore && !state.newReleasesError) return
        loadNewReleasesPage()
    }

    private fun loadNewReleasesPage() {
        val page = nextNewReleasesPage
        _uiState.update { it.copy(newReleasesLoading = true, newReleasesError = false) }
        newReleasesJob = viewModelScope.launch {
            games.getNewReleases(page)
                .onSuccess { result ->
                    nextNewReleasesPage = page + 1
                    _uiState.update {
                        it.copy(
                            // RAWG pages can overlap when its data changes between calls
                            newReleases = (it.newReleases + result.items).distinctBy { game -> game.id },
                            newReleasesLoading = false,
                            newReleasesHasMore = result.hasMore,
                        )
                    }
                }
                .onFailure { _uiState.update { it.copy(newReleasesLoading = false, newReleasesError = true) } }
        }
    }

    companion object {
        private const val TRENDING_COUNT = 10

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as BacklogsApplication
                HomeViewModel(app.container.gameRepository)
            }
        }
    }
}
