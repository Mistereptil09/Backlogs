package com.esgi_4al1_grp_9.backlogs.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.esgi_4al1_grp_9.backlogs.BacklogsApplication
import com.esgi_4al1_grp_9.backlogs.domain.model.Game
import com.esgi_4al1_grp_9.backlogs.domain.model.Genre
import com.esgi_4al1_grp_9.backlogs.domain.model.Platform
import com.esgi_4al1_grp_9.backlogs.domain.repositories.GameRepository
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the search is run with. Nothing typed and no filter = no search. */
data class SearchParams(
    val query: String = "",
    val genreIds: Set<Int> = emptySet(),
    val platformIds: Set<Int> = emptySet(),
) {
    val isEmpty: Boolean get() = query.isBlank() && genreIds.isEmpty() && platformIds.isEmpty()
}

data class SearchResults(
    val items: List<Game> = emptyList(),
    val loading: Boolean = false,
    val error: Boolean = false,
    val hasMore: Boolean = false,
    /** True when there is nothing to search for yet. */
    val idle: Boolean = true,
)

data class SearchUiState(
    val query: String = "",
    val selectedGenreIds: Set<Int> = emptySet(),
    val selectedPlatformIds: Set<Int> = emptySet(),
    val genres: List<Genre> = emptyList(),
    val platforms: List<Platform> = emptyList(),
    val results: SearchResults = SearchResults(),
)

@OptIn(FlowPreview::class)
class SearchViewModel(private val games: GameRepository) : ViewModel() {

    private val query = MutableStateFlow("")
    private val genreIds = MutableStateFlow(emptySet<Int>())
    private val platformIds = MutableStateFlow(emptySet<Int>())
    private val results = MutableStateFlow(SearchResults())

    private var params = SearchParams()
    private var nextPage = 1
    private var loadMoreJob: Job? = null

    private val filters = combine(query, genreIds, platformIds, ::SearchParams)

    val uiState: StateFlow<SearchUiState> =
        combine(filters, games.observeGenres(), games.observePlatforms(), results) { f, genres, platforms, r ->
            SearchUiState(
                query = f.query,
                selectedGenreIds = f.genreIds,
                selectedPlatformIds = f.platformIds,
                genres = genres,
                platforms = platforms,
                results = r,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState())

    init {
        // Filter values come from the cache; refresh it in the background (stays as is when offline)
        viewModelScope.launch { games.refreshGenres() }
        viewModelScope.launch { games.refreshPlatforms() }

        viewModelScope.launch {
            // Wait for the user to stop typing; filter taps go through the same short delay
            combine(query.debounce(TYPING_DELAY_MS), genreIds, platformIds) { q, g, p ->
                SearchParams(q.trim(), g, p)
            }
                .distinctUntilChanged()
                .collectLatest { newParams ->
                    // collectLatest cancels the previous search when the params change
                    loadMoreJob?.cancel()
                    params = newParams
                    nextPage = 1
                    if (newParams.isEmpty) {
                        results.value = SearchResults(idle = true)
                    } else {
                        results.value = SearchResults(idle = false)
                        loadPage()
                    }
                }
        }
    }

    fun onQueryChange(text: String) {
        query.value = text
    }

    fun toggleGenre(id: Int) = genreIds.update { if (id in it) it - id else it + id }
    fun togglePlatform(id: Int) = platformIds.update { if (id in it) it - id else it + id }
    fun clearGenres() { genreIds.value = emptySet() }
    fun clearPlatforms() { platformIds.value = emptySet() }

    /** Next page near the end of the list; also "Réessayer" after a failed page (first one included). */
    fun loadMore() {
        val r = results.value
        if (r.idle || r.loading || !(r.hasMore || r.error)) return
        loadMoreJob = viewModelScope.launch { loadPage() }
    }

    private suspend fun loadPage() {
        val page = nextPage
        val searched = params
        results.update { it.copy(loading = true, error = false) }
        games.searchGames(
            query = searched.query,
            genreIds = searched.genreIds.toList(),
            platformIds = searched.platformIds.toList(),
            page = page,
        )
            .onSuccess { result ->
                if (searched != params) return   // a newer search started meanwhile
                nextPage = page + 1
                results.update {
                    it.copy(
                        items = (it.items + result.items).distinctBy { game -> game.id },
                        loading = false,
                        hasMore = result.hasMore,
                    )
                }
            }
            .onFailure {
                if (searched != params) return
                results.update { it.copy(loading = false, error = true) }
            }
    }

    companion object {
        private const val TYPING_DELAY_MS = 400L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as BacklogsApplication
                SearchViewModel(app.container.gameRepository)
            }
        }
    }
}
