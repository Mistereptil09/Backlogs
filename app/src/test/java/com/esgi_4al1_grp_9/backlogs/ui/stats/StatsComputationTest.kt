package com.esgi_4al1_grp_9.backlogs.ui.stats

import com.esgi_4al1_grp_9.backlogs.domain.model.BacklogEntry
import com.esgi_4al1_grp_9.backlogs.domain.model.BacklogItem
import com.esgi_4al1_grp_9.backlogs.domain.model.Game
import com.esgi_4al1_grp_9.backlogs.domain.model.GameStatus
import com.esgi_4al1_grp_9.backlogs.domain.model.Genre
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class StatsComputationTest {

    private fun item(id: Int, status: GameStatus, vararg genres: String) = BacklogItem(
        game = Game(
            id = id,
            name = "Game $id",
            imageUrl = null,
            releaseDate = null,
            tba = false,
            rating = 0f,
            ratingsCount = 0,
            metacriticScore = null,
            genres = genres.mapIndexed { i, name -> Genre(i, name) },
            platforms = emptyList(),
        ),
        entry = BacklogEntry(id, status, null, null, LocalDate.of(2026, 12, 1), null),
    )

    @Test
    fun `empty backlog gives zero counts for every status`() {
        val stats = StatsViewModel.computeStats(emptyList())

        assertEquals(0, stats.total)
        assertEquals(0, stats.done)
        assertEquals(listOf("À faire", "En cours", "Terminé", "Abandonné"), stats.byStatus.map { it.label })
        assertEquals(listOf(0, 0, 0, 0), stats.byStatus.map { it.count })
        assertEquals(emptyList<StatBar>(), stats.byGenre)
    }

    @Test
    fun `counts statuses in display order`() {
        val stats = StatsViewModel.computeStats(
            listOf(
                item(1, GameStatus.DONE),
                item(2, GameStatus.DONE),
                item(3, GameStatus.TODO),
                item(4, GameStatus.DROPPED),
            ),
        )

        assertEquals(4, stats.total)
        assertEquals(2, stats.done)
        assertEquals(listOf(1, 0, 2, 1), stats.byStatus.map { it.count })
    }

    @Test
    fun `genres are sorted by count then name and limited to the top ones`() {
        val stats = StatsViewModel.computeStats(
            listOf(
                item(1, GameStatus.TODO, "RPG", "Action"),
                item(2, GameStatus.TODO, "Action"),
                item(3, GameStatus.TODO, "Indie", "Puzzle", "Racing", "Sports", "Shooter"),
            ),
        )

        assertEquals(StatsViewModel.TOP_GENRES, stats.byGenre.size)
        assertEquals(StatBar("Action", 2), stats.byGenre[0])
        assertEquals(listOf("Indie", "Puzzle", "RPG", "Racing"), stats.byGenre.drop(1).map { it.label })
    }
}
