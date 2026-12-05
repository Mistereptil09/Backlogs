package com.esgi_4al1_grp_9.backlogs.ui.upcoming

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.esgi_4al1_grp_9.backlogs.ui.components.GameRow
import com.esgi_4al1_grp_9.backlogs.ui.components.previewGame
import com.esgi_4al1_grp_9.backlogs.ui.theme.BacklogsTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun UpcomingScreen(
    onOpenGame: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: UpcomingViewModel = viewModel(factory = UpcomingViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    UpcomingContent(state, onOpenGame, viewModel::loadMore, modifier)
}

private const val LOAD_MORE_THRESHOLD = 5

@Composable
private fun UpcomingContent(
    state: UpcomingUiState,
    onOpenGame: (Int) -> Unit,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        itemsIndexed(state.games, key = { _, game -> game.id }) { index, game ->
            if (index >= state.games.size - LOAD_MORE_THRESHOLD) {
                LaunchedEffect(state.games.size) { onLoadMore() }
            }
            GameRow(
                game,
                onClick = { onOpenGame(game.id) },
                leading = { DateBox(game.releaseDate, today) },
            )
            HorizontalDivider()
        }
        item {
            when {
                state.loading -> Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                state.error -> Column(
                    Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Impossible de charger les sorties à venir.")
                    TextButton(onClick = onLoadMore) { Text("Réessayer") }
                }
                state.games.isEmpty() -> Text(
                    "Aucune sortie prévue pour le moment.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            }
        }
    }
}

private val MONTH = DateTimeFormatter.ofPattern("MMM", Locale.FRANCE)
private val MONTH_YEAR = DateTimeFormatter.ofPattern("MMM yy", Locale.FRANCE)
private val FULL_DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRANCE)

@Composable
private fun DateBox(date: LocalDate?, today: LocalDate) {
    Box(
        Modifier
            .size(48.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.extraSmall)
            .semantics { contentDescription = date?.format(FULL_DATE) ?: "Date inconnue" },
        contentAlignment = Alignment.Center,
    ) {
        if (date == null) {
            Text("?", style = MaterialTheme.typography.titleMedium)
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    date.format(if (date.year == today.year) MONTH else MONTH_YEAR),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun UpcomingPreview() {
    val today = LocalDate.of(2026, 12, 5)
    val games = listOf(12L, 40L, 400L).mapIndexed { i, days ->
        previewGame.copy(id = i, name = "Titre du jeu ${i + 1}", releaseDate = today.plusDays(days))
    }
    BacklogsTheme {
        UpcomingContent(
            state = UpcomingUiState(games = games, loading = false),
            onOpenGame = {},
            onLoadMore = {},
            today = today,
        )
    }
}
