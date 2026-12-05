package com.esgi_4al1_grp_9.backlogs.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.esgi_4al1_grp_9.backlogs.domain.model.Genre
import com.esgi_4al1_grp_9.backlogs.domain.model.Platform
import com.esgi_4al1_grp_9.backlogs.ui.components.GameRow
import com.esgi_4al1_grp_9.backlogs.ui.components.previewGame
import com.esgi_4al1_grp_9.backlogs.ui.theme.BacklogsTheme

/** Content of the "Recherche" tab. Top/bottom bars are provided by the nav host. */
@Composable
fun SearchScreen(
    onOpenGame: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = viewModel(factory = SearchViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SearchContent(
        state = state,
        actions = SearchActions(
            onQueryChange = viewModel::onQueryChange,
            onToggleGenre = viewModel::toggleGenre,
            onTogglePlatform = viewModel::togglePlatform,
            onClearGenres = viewModel::clearGenres,
            onClearPlatforms = viewModel::clearPlatforms,
            onLoadMore = viewModel::loadMore,
            onOpenGame = onOpenGame,
        ),
        modifier = modifier,
    )
}

private class SearchActions(
    val onQueryChange: (String) -> Unit,
    val onToggleGenre: (Int) -> Unit,
    val onTogglePlatform: (Int) -> Unit,
    val onClearGenres: () -> Unit,
    val onClearPlatforms: () -> Unit,
    val onLoadMore: () -> Unit,
    val onOpenGame: (Int) -> Unit,
)

private enum class OpenFilter { GENRE, PLATFORM }

/** Rows left before the end of the list at which the next page is requested. */
private const val LOAD_MORE_THRESHOLD = 5

@Composable
private fun SearchContent(state: SearchUiState, actions: SearchActions, modifier: Modifier = Modifier) {
    var openFilter by rememberSaveable { mutableStateOf<OpenFilter?>(null) }
    val focusManager = LocalFocusManager.current
    val results = state.results

    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item {
            OutlinedTextField(
                value = state.query,
                onValueChange = actions.onQueryChange,
                label = { Text("Rechercher un jeu") },
                placeholder = { Text("Nom du jeu") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterButton("Genre", state.selectedGenreIds.size) { openFilter = OpenFilter.GENRE }
                FilterButton("Plateforme", state.selectedPlatformIds.size) { openFilter = OpenFilter.PLATFORM }
            }
        }

        if (results.idle) {
            item { Hint("Tape le nom d'un jeu ou choisis un genre ou une plateforme.") }
            return@LazyColumn
        }

        item {
            Text(
                "Résultats",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
        itemsIndexed(results.items, key = { _, game -> game.id }) { index, game ->
            if (index >= results.items.size - LOAD_MORE_THRESHOLD) {
                LaunchedEffect(results.items.size) { actions.onLoadMore() }
            }
            GameRow(game, onClick = { actions.onOpenGame(game.id) })
            HorizontalDivider()
        }
        item {
            when {
                results.loading -> Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                results.error -> Column(
                    Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Impossible de charger les résultats.")
                    TextButton(onClick = actions.onLoadMore) { Text("Réessayer") }
                }
                results.items.isEmpty() -> Hint("Aucun jeu trouvé.")
            }
        }
    }

    when (openFilter) {
        OpenFilter.GENRE -> FilterDialog(
            title = "Genres",
            options = state.genres.map { it.id to it.name },
            selected = state.selectedGenreIds,
            onToggle = actions.onToggleGenre,
            onClear = actions.onClearGenres,
            onDismiss = { openFilter = null },
        )
        OpenFilter.PLATFORM -> FilterDialog(
            title = "Plateformes",
            options = state.platforms.map { it.id to it.name },
            selected = state.selectedPlatformIds,
            onToggle = actions.onTogglePlatform,
            onClear = actions.onClearPlatforms,
            onDismiss = { openFilter = null },
        )
        null -> Unit
    }
}

/** Outlined button from the mockup; shows how many values are picked, e.g. "Genre (2)". */
@Composable
private fun FilterButton(label: String, selectedCount: Int, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, shape = MaterialTheme.shapes.extraSmall) {
        Text(
            if (selectedCount > 0) "$label ($selectedCount)" else label,
            fontWeight = if (selectedCount > 0) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

/** Checkbox list; each tap updates the search right away. */
@Composable
private fun FilterDialog(
    title: String,
    options: List<Pair<Int, String>>,
    selected: Set<Int>,
    onToggle: (Int) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            if (options.isEmpty()) {
                Text("Liste indisponible pour le moment. Vérifie ta connexion.")
            } else {
                LazyColumn(Modifier.heightIn(max = 400.dp)) {
                    items(options, key = { it.first }) { (id, name) ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Checkbox) { onToggle(id) },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = id in selected, onCheckedChange = null, modifier = Modifier.padding(12.dp))
                            Text(name)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("OK") } },
        dismissButton = {
            if (selected.isNotEmpty()) TextButton(onClick = onClear) { Text("Tout effacer") }
        },
    )
}

@Composable
private fun Hint(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 16.dp),
    )
}

@Preview(showBackground = true)
@Composable
private fun SearchPreview() {
    val games = (1..4).map { previewGame.copy(id = it, name = "Titre du jeu $it") }
    BacklogsTheme {
        SearchContent(
            state = SearchUiState(
                query = "zelda",
                selectedGenreIds = setOf(4),
                genres = listOf(Genre(4, "Action")),
                platforms = listOf(Platform(4, "PC")),
                results = SearchResults(items = games, idle = false),
            ),
            actions = SearchActions({}, {}, {}, {}, {}, {}, {}),
        )
    }
}
