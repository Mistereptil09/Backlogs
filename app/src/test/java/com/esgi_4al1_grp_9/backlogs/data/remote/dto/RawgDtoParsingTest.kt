package com.esgi_4al1_grp_9.backlogs.data.remote.dto

import com.esgi_4al1_grp_9.backlogs.data.remote.RawgJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Parses real RAWG responses saved in src/test/resources/rawg/. */
class RawgDtoParsingTest {

    private fun read(name: String): String =
        requireNotNull(javaClass.classLoader?.getResource("rawg/$name.json")) { "missing fixture $name" }
            .readText()

    private fun games(name: String) =
        RawgJson.decodeFromString<PagedResponseDto<GameDto>>(read(name))

    @Test
    fun everyGameListFixtureParses() {
        for (name in listOf("games_popular", "games_new_releases", "games_upcoming", "games_search")) {
            val page = games(name)
            assertEquals(name, 5, page.results.size)
            assertNotNull("$name should have a next page", page.next)
        }
    }

    @Test
    fun popularListItemMapsToSummary() {
        val witcher = games("games_popular").results.first { it.id == 3328 }
        val summary = witcher.toSummary(cachedAt = 0)

        assertEquals("The Witcher 3: Wild Hunt", summary.name)
        assertEquals(LocalDate.of(2015, 5, 18).toEpochDay(), summary.releaseDate)
        assertEquals(92, summary.metacriticScore)
        assertTrue(summary.imageUrl!!.startsWith("https://media.rawg.io/media/crop/600/400/"))
        assertNull("list items carry no description", witcher.descriptionRaw)
        assertTrue(witcher.developers.isEmpty())
        assertTrue(witcher.genreLinks().isNotEmpty())
        assertTrue(witcher.platformLinks().all { it.gameId == 3328 })
    }

    @Test
    fun tbaGameHasNoReleaseDate() {
        val tba = games("games_search").results.first { it.tba }
        assertNull(tba.released)
        assertNull(tba.toSummary().releaseDate)
    }

    @Test
    fun upcomingGamesHaveNoMetacriticScore() {
        assertTrue(games("games_upcoming").results.all { it.metacritic == null })
    }

    @Test
    fun detailHasDescriptionAndDevelopers() {
        val game = RawgJson.decodeFromString<GameDto>(read("game_detail"))
        val entity = game.toEntity()

        assertTrue(entity.description!!.startsWith("The third game in a series"))
        assertTrue("description_raw is plain text", !entity.description!!.contains("<p>"))
        assertEquals(listOf("CD PROJEKT RED"), game.developers.map { it.name })
        assertEquals(game.developers.size, game.developerLinks().size)
    }

    @Test
    fun genresAndPlatformsParse() {
        val genres = RawgJson.decodeFromString<PagedResponseDto<GenreDto>>(read("genres"))
        assertEquals(19, genres.results.size)
        assertNull("all genres fit in one page", genres.next)
        assertEquals("Action", genres.results.first { it.id == 4 }.name)

        val platforms = RawgJson.decodeFromString<PagedResponseDto<PlatformDto>>(read("platforms"))
        assertEquals(51, platforms.count)
        assertEquals(40, platforms.results.size)
        assertNotNull("platforms need a second page", platforms.next)
    }

    @Test
    fun nullListsFallBackToEmpty() {
        val game = RawgJson.decodeFromString<GameDto>(
            """{ "id": 1, "name": "X", "platforms": null, "genres": null, "rating": 0 }"""
        )
        assertTrue(game.platforms.isEmpty())
        assertTrue(game.genres.isEmpty())
    }
}
