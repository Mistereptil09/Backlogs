package com.esgi_4al1_grp_9.backlogs.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.esgi_4al1_grp_9.backlogs.BacklogsApplication
import com.esgi_4al1_grp_9.backlogs.domain.model.BacklogEntry
import com.esgi_4al1_grp_9.backlogs.domain.model.Game
import com.esgi_4al1_grp_9.backlogs.domain.model.GameStatus
import com.esgi_4al1_grp_9.backlogs.domain.repositories.BacklogRepository
import com.esgi_4al1_grp_9.backlogs.domain.repositories.GameRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the user typed in the "Mon backlog" box, not saved yet. */
data class BacklogForm(
    val status: GameStatus = GameStatus.TODO,
    val ratingText: String = "",
    val comment: String = "",
) {
    /** Empty = no rating. */
    val rating: Int? get() = ratingText.trim().toIntOrNull()
    val ratingValid: Boolean get() = ratingText.isBlank() || rating in MIN_RATING..MAX_RATING

    companion object {
        const val MIN_RATING = 0
        const val MAX_RATING = 5

        fun from(entry: BacklogEntry?) = BacklogForm(
            status = entry?.status ?: GameStatus.TODO,
            ratingText = entry?.personalRating?.toString().orEmpty(),
            comment = entry?.comment.orEmpty(),
        )
    }
}

data class GameDetailUiState(
    /** From the cache: shown right away, then updated when the refresh finishes. */
    val game: Game? = null,
    val refreshing: Boolean = true,
    val refreshFailed: Boolean = false,
    /** Null = not in the backlog. */
    val entry: BacklogEntry? = null,
    val form: BacklogForm = BacklogForm(),
    val saving: Boolean = false,
    val justSaved: Boolean = false,
) {
    val inBacklog: Boolean get() = entry != null
    val canSave: Boolean get() = game != null && form.ratingValid && !saving
}

class GameDetailViewModel(
    private val gameId: Int,
    private val games: GameRepository,
    private val backlog: BacklogRepository,
) : ViewModel() {

    private data class Refresh(val running: Boolean = true, val failed: Boolean = false)
    private data class FormState(
        val form: BacklogForm = BacklogForm(),
        /** True once the user changed something: database updates no longer overwrite the form. */
        val edited: Boolean = false,
        val saving: Boolean = false,
        val justSaved: Boolean = false,
    )

    private val refresh = MutableStateFlow(Refresh())
    private val formState = MutableStateFlow(FormState())
    private val entry = MutableStateFlow<BacklogEntry?>(null)

    val uiState: StateFlow<GameDetailUiState> =
        combine(games.observeGame(gameId), entry, refresh, formState) { game, entry, refresh, form ->
            GameDetailUiState(
                game = game,
                refreshing = refresh.running,
                refreshFailed = refresh.failed,
                entry = entry,
                form = form.form,
                saving = form.saving,
                justSaved = form.justSaved,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GameDetailUiState())

    init {
        viewModelScope.launch {
            backlog.observeEntry(gameId).collect { newEntry ->
                entry.value = newEntry
                formState.update { if (it.edited) it else it.copy(form = BacklogForm.from(newEntry)) }
            }
        }
        refresh()
    }

    /** Downloads description and developers; the cached game is shown meanwhile. */
    fun refresh() {
        refresh.value = Refresh(running = true)
        viewModelScope.launch {
            val result = games.refreshGame(gameId)
            refresh.value = Refresh(running = false, failed = result.isFailure)
        }
    }

    fun onStatusChange(status: GameStatus) = edit { it.copy(status = status) }

    fun onRatingChange(text: String) = edit { it.copy(ratingText = text.filter(Char::isDigit).take(1)) }

    fun onCommentChange(text: String) = edit { it.copy(comment = text) }

    private fun edit(change: (BacklogForm) -> BacklogForm) {
        formState.update { it.copy(form = change(it.form), edited = true, justSaved = false) }
    }

    fun save() {
        val state = uiState.value
        if (!state.canSave) return
        val form = state.form
        formState.update { it.copy(saving = true) }
        viewModelScope.launch {
            val current = entry.value
            when {
                current == null -> backlog.addToBacklog(gameId, form.status)
                current.status != form.status -> backlog.updateStatus(gameId, form.status)
            }
            backlog.updateReview(gameId, form.rating, form.comment.trim().ifEmpty { null })
            formState.value = FormState(form = form, edited = false, saving = false, justSaved = true)
        }
    }

    fun removeFromBacklog() {
        viewModelScope.launch {
            backlog.removeFromBacklog(gameId)
            // Not edited anymore: the null entry coming from the database resets the form
            formState.value = FormState(form = BacklogForm.from(null))
        }
    }

    companion object {
        /** Must match the argument name of Destinations.GAME_DETAIL. */
        const val GAME_ID_ARG = "gameId"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as BacklogsApplication
                val gameId = checkNotNull(createSavedStateHandle().get<Int>(GAME_ID_ARG)) {
                    "GameDetailViewModel needs a $GAME_ID_ARG navigation argument"
                }
                GameDetailViewModel(gameId, app.container.gameRepository, app.container.backlogRepository)
            }
        }
    }
}
