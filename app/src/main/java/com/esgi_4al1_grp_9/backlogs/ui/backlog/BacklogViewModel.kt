package com.esgi_4al1_grp_9.backlogs.ui.backlog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.esgi_4al1_grp_9.backlogs.BacklogsApplication
import com.esgi_4al1_grp_9.backlogs.domain.model.BacklogItem
import com.esgi_4al1_grp_9.backlogs.domain.model.GameStatus
import com.esgi_4al1_grp_9.backlogs.domain.repositories.BacklogRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

data class BacklogUiState(
    val selectedStatus: GameStatus = GameStatus.TODO,
    val items: List<BacklogItem> = emptyList(),
    val loading: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
class BacklogViewModel(private val backlog: BacklogRepository) : ViewModel() {

    private val selectedStatus = MutableStateFlow(GameStatus.TODO)

    val uiState: StateFlow<BacklogUiState> =
        selectedStatus.flatMapLatest { status ->
            backlog.observeBacklogByStatus(status)
                .map { items -> BacklogUiState(status, items, loading = false) }
                .onStart { emit(BacklogUiState(status, loading = true)) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BacklogUiState())

    fun selectStatus(status: GameStatus) {
        selectedStatus.value = status
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as BacklogsApplication
                BacklogViewModel(app.container.backlogRepository)
            }
        }
    }
}
