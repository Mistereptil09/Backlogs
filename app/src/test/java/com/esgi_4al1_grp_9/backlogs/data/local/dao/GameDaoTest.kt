package com.esgi_4al1_grp_9.backlogs.data.local.dao

import android.database.sqlite.SQLiteConstraintException
import com.esgi_4al1_grp_9.backlogs.data.local.AppDatabase
import com.esgi_4al1_grp_9.backlogs.data.local.entities.BacklogEntryEntity
import com.esgi_4al1_grp_9.backlogs.data.remote.dto.DeveloperDto
import com.esgi_4al1_grp_9.backlogs.testutil.ACTION
import com.esgi_4al1_grp_9.backlogs.testutil.PC
import com.esgi_4al1_grp_9.backlogs.testutil.PS5
import com.esgi_4al1_grp_9.backlogs.testutil.RPG
import com.esgi_4al1_grp_9.backlogs.testutil.TODAY
import com.esgi_4al1_grp_9.backlogs.testutil.cacheDetail
import com.esgi_4al1_grp_9.backlogs.testutil.cacheList
import com.esgi_4al1_grp_9.backlogs.testutil.gameDto
import com.esgi_4al1_grp_9.backlogs.testutil.inMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class GameDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var gameDao: GameDao
    private lateinit var backlogDao: BacklogDao

    @Before
    fun setUp() {
        db = inMemoryDatabase()
        gameDao = db.gameDao()
        backlogDao = db.backlogDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun entry(gameId: Int) = BacklogEntryEntity(
        gameId = gameId, status = "TODO", personalRating = null, comment = null,
        addedAt = TODAY.toEpochDay(), finishedAt = null
    )

    private suspend fun searchIds(query: String, genres: List<Int> = emptyList(), platforms: List<Int> = emptyList()) =
        gameDao.searchGames(query, genres, platforms, limit = 20, offset = 0).map { it.game.id }.toSet()

    @Test
    fun listSaveKeepsCachedDescriptionAndDevelopers() = runTest {
        gameDao.cacheDetail(gameDto(1, description = "Long text", developers = listOf(DeveloperDto(9, "Studio"))))

        gameDao.cacheList(gameDto(1, name = "Renamed"))

        val game = gameDao.observeGame(1).first()!!
        assertEquals("Renamed", game.game.name)            // list fields are updated
        assertEquals("Long text", game.game.description)   // description is kept
        assertEquals(listOf("Studio"), game.developers.map { it.name })
    }

    @Test
    fun resavingReplacesLinks() = runTest {
        gameDao.cacheList(gameDto(1, platforms = listOf(PC, PS5)))

        gameDao.cacheList(gameDto(1, platforms = listOf(PC)))

        assertEquals(listOf(PC.id), gameDao.observeGame(1).first()!!.platforms.map { it.id })
    }

    @Test
    fun resavingAGameInTheBacklogKeepsItsEntry() = runTest {
        gameDao.cacheList(gameDto(1))
        backlogDao.insert(entry(1))

        // With @Insert(REPLACE) these would delete the game row and fail on the RESTRICT foreign key
        gameDao.cacheList(gameDto(1, name = "New name"))
        gameDao.cacheDetail(gameDto(1, name = "New name", description = "Text"))

        assertNotNull(backlogDao.observeEntry(1).first())
        assertEquals("New name", backlogDao.observeAll().first().single().game.game.name)
    }

    @Test
    fun backlogRefusesAGameThatIsNotCached() = runTest {
        val result = runCatching { backlogDao.insert(entry(99)) }

        assertTrue(result.exceptionOrNull() is SQLiteConstraintException)
    }

    @Test
    fun searchFiltersByNameGenreAndPlatform() = runTest {
        gameDao.cacheList(
            gameDto(1, name = "The Witcher 3", genres = listOf(ACTION, RPG), platforms = listOf(PC, PS5)),
            gameDto(2, name = "Portal 2", genres = listOf(ACTION), platforms = listOf(PC)),
            gameDto(3, name = "Witcher Racing", genres = listOf(ACTION), platforms = listOf(PS5))
        )

        assertEquals(setOf(1, 3), searchIds("witcher"))
        assertEquals(setOf(1, 3), searchIds("WITCHER"))
        assertEquals(setOf(1, 2, 3), searchIds(""))
        assertEquals(setOf(1), searchIds("", genres = listOf(RPG.id)))
        assertEquals(setOf(1, 3), searchIds("", platforms = listOf(PS5.id)))
        assertEquals(setOf(1, 2), searchIds("", genres = listOf(ACTION.id), platforms = listOf(PC.id)))
        assertEquals(setOf(1), searchIds("witcher", genres = listOf(RPG.id), platforms = listOf(PS5.id)))
        assertEquals(emptySet<Int>(), searchIds("portal", platforms = listOf(PS5.id)))
    }

    @Test
    fun releaseDateQueries() = runTest {
        gameDao.cacheList(
            gameDto(1, released = "2026-11-20"),
            gameDto(2, released = "2026-11-27"),
            gameDto(3, released = "2025-01-01"),
            gameDto(4, released = "2026-12-15"),
            gameDto(5, released = null)
        )
        val today = TODAY.toEpochDay()

        val newReleases = gameDao.getReleasedBetween(today - 30, today, limit = 20, offset = 0)
        assertEquals(listOf(2, 1), newReleases.map { it.game.id })   // newest first

        val upcoming = gameDao.getReleasedAfter(today, limit = 20, offset = 0)
        assertEquals(listOf(4), upcoming.map { it.game.id })         // TBA games have no date
    }
}
