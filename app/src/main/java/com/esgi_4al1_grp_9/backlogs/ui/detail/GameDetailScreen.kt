package com.esgi_4al1_grp_9.backlogs.ui.detail

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.esgi_4al1_grp_9.backlogs.domain.model.Game
import com.esgi_4al1_grp_9.backlogs.domain.model.GameStatus
import com.esgi_4al1_grp_9.backlogs.ui.components.GameImage
import com.esgi_4al1_grp_9.backlogs.ui.components.GameStatusDisplayOrder
import com.esgi_4al1_grp_9.backlogs.ui.components.label
import com.esgi_4al1_grp_9.backlogs.ui.components.previewGame
import com.esgi_4al1_grp_9.backlogs.ui.theme.BacklogsTheme
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Content of the "Détail" screen. The top bar ("Retour") is provided by the nav host. */
@Composable
fun GameDetailScreen(
    modifier: Modifier = Modifier,
    viewModel: GameDetailViewModel = viewModel(factory = GameDetailViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    GameDetailContent(
        state = state,
        onRetry = viewModel::refresh,
        onStatusChange = viewModel::onStatusChange,
        onRatingChange = viewModel::onRatingChange,
        onCommentChange = viewModel::onCommentChange,
        onSave = viewModel::save,
        onRemove = viewModel::removeFromBacklog,
        modifier = modifier,
    )
}

@Composable
private fun GameDetailContent(
    state: GameDetailUiState,
    onRetry: () -> Unit,
    onStatusChange: (GameStatus) -> Unit,
    onRatingChange: (String) -> Unit,
    onCommentChange: (String) -> Unit,
    onSave: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val game = state.game
    if (game == null) {
        // Nothing cached yet: wait for the download, or offer to retry
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (state.refreshing) {
                CircularProgressIndicator()
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Impossible de charger ce jeu.")
                    TextButton(onClick = onRetry) { Text("Réessayer") }
                }
            }
        }
        return
    }

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        GameImage(game.imageUrl, Modifier.fillMaxWidth().aspectRatio(3f / 2f))
        Spacer(Modifier.height(16.dp))
        Text(game.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        val meta = game.metaLine()
        if (meta.isNotEmpty()) {
            Text(
                meta,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(12.dp))
        Description(game.description, state.refreshing, state.refreshFailed, onRetry)
        Spacer(Modifier.height(16.dp))
        BacklogBox(state, onStatusChange, onRatingChange, onCommentChange, onSave, onRemove)
    }
}

@Composable
private fun Description(text: String?, refreshing: Boolean, failed: Boolean, onRetry: () -> Unit) {
    when {
        !text.isNullOrBlank() -> {
            var expanded by rememberSaveable { mutableStateOf(false) }
            Text(
                text,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = if (expanded) Int.MAX_VALUE else DESCRIPTION_LINES,
                overflow = TextOverflow.Ellipsis,
            )
            TextButton(onClick = { expanded = !expanded }) {
                Text(if (expanded) "Voir moins" else "Voir plus")
            }
        }
        refreshing -> CircularProgressIndicator(Modifier.padding(8.dp))
        failed -> Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Description indisponible.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onRetry) { Text("Réessayer") }
        }
        else -> Text(
            "Pas de description.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private const val DESCRIPTION_LINES = 5

/** The "Mon backlog" box: status, rating out of 5, comment, save. */
@Composable
private fun BacklogBox(
    state: GameDetailUiState,
    onStatusChange: (GameStatus) -> Unit,
    onRatingChange: (String) -> Unit,
    onCommentChange: (String) -> Unit,
    onSave: () -> Unit,
    onRemove: () -> Unit,
) {
    val form = state.form
    Column(
        Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.extraSmall)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Mon backlog", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        if (!state.inBacklog) {
            Text(
                "Ce jeu n'est pas encore dans ton backlog.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        StatusDropdown(form.status, onStatusChange)
        OutlinedTextField(
            value = form.ratingText,
            onValueChange = onRatingChange,
            label = { Text("Ma note sur 5") },
            isError = !form.ratingValid,
            supportingText = if (form.ratingValid) null else {
                { Text("Entre une note de ${BacklogForm.MIN_RATING} à ${BacklogForm.MAX_RATING}.") }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = form.comment,
            onValueChange = onCommentChange,
            label = { Text("Commentaire") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp),
        )
        Button(onClick = onSave, enabled = state.canSave, modifier = Modifier.fillMaxWidth()) {
            Text(if (state.inBacklog) "Enregistrer" else "Ajouter au backlog")
        }
        if (state.justSaved) {
            Text(
                "Enregistré.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (state.inBacklog) {
            TextButton(onClick = onRemove, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Retirer du backlog", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StatusDropdown(selected: GameStatus, onSelect: (GameStatus) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected.label,
            onValueChange = {},
            readOnly = true,
            label = { Text("Statut") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            GameStatusDisplayOrder.forEach { status ->
                DropdownMenuItem(
                    text = { Text(status.label) },
                    onClick = {
                        onSelect(status)
                        expanded = false
                    },
                )
            }
        }
    }
}

private val DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.FRANCE)

/** "Genres · Plateformes · Date de sortie · Note" line from the mockup. */
private fun Game.metaLine(): String = listOfNotNull(
    genres.joinToString(", ") { it.name }.ifEmpty { null },
    platforms.joinToString(", ") { it.name }.ifEmpty { null },
    when {
        releaseDate != null -> releaseDate.format(DATE_FORMAT)
        tba -> "Date à venir"
        else -> null
    },
    if (ratingsCount > 0) "★ " + String.format(Locale.FRANCE, "%.1f", rating) + "/5" else null,
).joinToString(" · ")

@Preview(showBackground = true, heightDp = 1100)
@Composable
private fun GameDetailPreview() {
    BacklogsTheme {
        GameDetailContent(
            state = GameDetailUiState(
                game = previewGame.copy(description = "Description du jeu fournie par l'API, sur quelques lignes."),
                refreshing = false,
            ),
            onRetry = {},
            onStatusChange = {},
            onRatingChange = {},
            onCommentChange = {},
            onSave = {},
            onRemove = {},
        )
    }
}
