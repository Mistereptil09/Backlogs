package com.esgi_4al1_grp_9.backlogs.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.esgi_4al1_grp_9.backlogs.domain.model.Game
import com.esgi_4al1_grp_9.backlogs.ui.components.GameImage
import com.esgi_4al1_grp_9.backlogs.ui.components.GameRow
import com.esgi_4al1_grp_9.backlogs.ui.components.previewGame
import com.esgi_4al1_grp_9.backlogs.ui.theme.BacklogsTheme

/** Content of the "Accueil" tab. Top/bottom bars are provided by the nav host. */
@Composable
fun HomeScreen(
    onOpenGame: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeContent(
        state = state,
        onOpenGame = onOpenGame,
        onRetryTrending = viewModel::loadTrending,
        onLoadMoreNewReleases = viewModel::loadMoreNewReleases,
        onRetryNewReleases = viewModel::loadMoreNewReleases,
        modifier = modifier,
    )
}

/** Number of rows left before the end of "Nouveautés" at which the next page is requested. */
private const val LOAD_MORE_THRESHOLD = 5

@Composable
private fun HomeContent(
    state: HomeUiState,
    onOpenGame: (Int) -> Unit,
    onRetryTrending: () -> Unit,
    onLoadMoreNewReleases: () -> Unit,
    onRetryNewReleases: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 16.dp),
    ) {
        item { SectionTitle("Tendances") }
        item {
            when {
                state.trending.isNotEmpty() -> TrendingRow(state.trending, onOpenGame)
                state.trendingLoading -> LoadingBox(Modifier.height(TRENDING_HEIGHT))
                state.trendingError -> ErrorBox("Impossible de charger les tendances.", onRetryTrending)
                else -> EmptyBox("Aucune tendance pour le moment.")
            }
        }

        item { SectionTitle("Nouveautés", Modifier.padding(top = 24.dp)) }
        itemsIndexed(state.newReleases, key = { _, game -> game.id }) { index, game ->
            if (index >= state.newReleases.size - LOAD_MORE_THRESHOLD) {
                LaunchedEffect(state.newReleases.size) { onLoadMoreNewReleases() }
            }
            Column(Modifier.padding(horizontal = 16.dp)) {
                GameRow(game, onClick = { onOpenGame(game.id) })
                HorizontalDivider()
            }
        }
        item {
            when {
                state.newReleasesLoading -> LoadingBox()
                state.newReleasesError -> ErrorBox("Impossible de charger les nouveautés.", onRetryNewReleases)
                state.newReleases.isEmpty() -> EmptyBox("Aucune sortie ces 30 derniers jours.")
            }
        }
    }
}

private val TRENDING_WIDTH = 120.dp
private val TRENDING_HEIGHT = 200.dp

@Composable
private fun TrendingRow(games: List<Game>, onOpenGame: (Int) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(games, key = { it.id }) { game ->
            Column(
                Modifier
                    .width(TRENDING_WIDTH)
                    .clickable { onOpenGame(game.id) },
            ) {
                GameImage(game.imageUrl, Modifier.fillMaxWidth().aspectRatio(3f / 4f))
                Spacer(Modifier.height(4.dp))
                Text(
                    game.name,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        modifier = modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp),
    )
}

@Composable
private fun LoadingBox(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun ErrorBox(message: String, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(message, style = MaterialTheme.typography.bodyMedium)
        TextButton(onClick = onRetry) { Text("Réessayer") }
    }
}

@Composable
private fun EmptyBox(message: String) {
    Text(
        message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(16.dp),
    )
}

@Preview(showBackground = true)
@Composable
private fun HomeContentPreview() {
    val games = (1..4).map { previewGame.copy(id = it, name = "Titre du jeu $it") }
    BacklogsTheme {
        HomeContent(
            state = HomeUiState(
                trending = games,
                trendingLoading = false,
                newReleases = games,
                newReleasesLoading = false,
            ),
            onOpenGame = {},
            onRetryTrending = {},
            onLoadMoreNewReleases = {},
            onRetryNewReleases = {},
        )
    }
}
