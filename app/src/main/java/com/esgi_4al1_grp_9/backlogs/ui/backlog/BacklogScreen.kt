package com.esgi_4al1_grp_9.backlogs.ui.backlog

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.esgi_4al1_grp_9.backlogs.domain.model.BacklogEntry
import com.esgi_4al1_grp_9.backlogs.domain.model.BacklogItem
import com.esgi_4al1_grp_9.backlogs.domain.model.GameStatus
import com.esgi_4al1_grp_9.backlogs.ui.components.GameImage
import com.esgi_4al1_grp_9.backlogs.ui.components.GameStatusDisplayOrder
import com.esgi_4al1_grp_9.backlogs.ui.components.label
import com.esgi_4al1_grp_9.backlogs.ui.components.previewGame
import com.esgi_4al1_grp_9.backlogs.ui.theme.BacklogsTheme
import java.time.LocalDate

@Composable
fun BacklogScreen(
    onOpenGame: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BacklogViewModel = viewModel(factory = BacklogViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    BacklogContent(state, viewModel::selectStatus, onOpenGame, modifier)
}

@Composable
private fun BacklogContent(
    state: BacklogUiState,
    onSelectStatus: (GameStatus) -> Unit,
    onOpenGame: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        StatusTabs(state.selectedStatus, onSelectStatus, Modifier.padding(16.dp))
        when {
            state.loading -> Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            state.items.isEmpty() -> Text(
                emptyMessage(state.selectedStatus),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            else -> LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp)) {
                items(state.items, key = { it.game.id }) { item ->
                    BacklogRow(item, onClick = { onOpenGame(item.game.id) })
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun StatusTabs(selected: GameStatus, onSelect: (GameStatus) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth()) {
        GameStatusDisplayOrder.forEach { status ->
            val isSelected = status == selected
            Box(
                Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surface)
                    .clickable(role = Role.Tab) { onSelect(status) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    status.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun BacklogRow(item: BacklogItem, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GameImage(item.game.imageUrl, Modifier.size(48.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                item.game.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                item.subtitle(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun BacklogItem.subtitle(): String = listOfNotNull(
    game.platforms.take(2).joinToString(", ") { it.name }.ifEmpty { null },
    entry.personalRating?.let { "Ma note : $it/5" } ?: "Pas de note",
).joinToString(" · ")

private fun emptyMessage(status: GameStatus): String = when (status) {
    GameStatus.TODO -> "Aucun jeu à faire."
    GameStatus.IN_PROGRESS -> "Aucun jeu en cours."
    GameStatus.DONE -> "Aucun jeu terminé."
    GameStatus.DROPPED -> "Aucun jeu abandonné."
}

@Preview(showBackground = true)
@Composable
private fun BacklogPreview() {
    val items = (1..3).map {
        BacklogItem(
            game = previewGame.copy(id = it, name = "Titre du jeu $it"),
            entry = BacklogEntry(
                gameId = it,
                status = GameStatus.IN_PROGRESS,
                personalRating = if (it == 2) null else it + 1,
                comment = null,
                addedAt = LocalDate.of(2026, 12, 1),
                finishedAt = null,
            ),
        )
    }
    BacklogsTheme {
        BacklogContent(
            state = BacklogUiState(GameStatus.IN_PROGRESS, items, loading = false),
            onSelectStatus = {},
            onOpenGame = {},
        )
    }
}
