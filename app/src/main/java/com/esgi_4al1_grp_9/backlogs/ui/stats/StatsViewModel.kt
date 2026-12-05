package com.esgi_4al1_grp_9.backlogs.ui.stats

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
import com.esgi_4al1_grp_9.backlogs.ui.components.GameStatusDisplayOrder
import com.esgi_4al1_grp_9.backlogs.ui.components.label
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class StatBar(val label: String, val count: Int)

data class StatsUiState(
    val loading: Boolean = true,
    val total: Int = 0,
    val done: Int = 0,
    val byStatus: List<StatBar> = emptyList(),
    val byGenre: List<StatBar> = emptyList(),
)

class StatsViewModel(backlog: BacklogRepository) : ViewModel() {

    val uiState: StateFlow<StatsUiState> = backlog.observeBacklog()
        .map(::computeStats)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState())

    companion object {
        const val TOP_GENRES = 5

        fun computeStats(items: List<BacklogItem>): StatsUiState {
            val countByStatus = items.groupingBy { it.entry.status }.eachCount()
            val byGenre = items
                .flatMap { item -> item.game.genres.map { it.name }.distinct() }
                .groupingBy { it }
                .eachCount()
                .entries
                .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
                .take(TOP_GENRES)
                .map { StatBar(it.key, it.value) }
            return StatsUiState(
                loading = false,
                total = items.size,
                done = countByStatus[GameStatus.DONE] ?: 0,
                byStatus = GameStatusDisplayOrder.map { StatBar(it.label, countByStatus[it] ?: 0) },
                byGenre = byGenre,
            )
        }

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as BacklogsApplication
                StatsViewModel(app.container.backlogRepository)
            }
        }
    }
}
