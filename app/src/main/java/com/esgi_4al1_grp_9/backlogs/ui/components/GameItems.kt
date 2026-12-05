package com.esgi_4al1_grp_9.backlogs.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.esgi_4al1_grp_9.backlogs.domain.model.Game
import com.esgi_4al1_grp_9.backlogs.domain.model.Genre
import com.esgi_4al1_grp_9.backlogs.domain.model.Platform
import com.esgi_4al1_grp_9.backlogs.ui.theme.BacklogsTheme

/** "Genre · Plateforme" line from the mockups: first genre, first two platforms. */
fun Game.genrePlatformLine(): String =
    listOfNotNull(
        genres.firstOrNull()?.name,
        platforms.take(2).joinToString(", ") { it.name }.ifEmpty { null },
    ).joinToString(" · ")

/** Game image on a grey placeholder (shown while loading, or when the game has no image). */
@Composable
fun GameImage(imageUrl: String?, modifier: Modifier = Modifier) {
    AsyncImage(
        model = imageUrl,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    )
}

/** List row: thumbnail, title, "Genre · Plateforme". Used by Accueil, Recherche, Sorties. */
@Composable
fun GameRow(game: Game, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GameImage(game.imageUrl, Modifier.size(48.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                game.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle = game.genrePlatformLine()
            if (subtitle.isNotEmpty()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

internal val previewGame = Game(
    id = 1,
    name = "Titre du jeu",
    imageUrl = null,
    releaseDate = null,
    tba = false,
    rating = 4.2f,
    ratingsCount = 100,
    metacriticScore = null,
    genres = listOf(Genre(4, "Action")),
    platforms = listOf(Platform(4, "PC"), Platform(187, "PlayStation 5")),
)

@Preview(showBackground = true)
@Composable
private fun GameRowPreview() {
    BacklogsTheme { GameRow(previewGame, onClick = {}, Modifier.padding(horizontal = 16.dp)) }
}
