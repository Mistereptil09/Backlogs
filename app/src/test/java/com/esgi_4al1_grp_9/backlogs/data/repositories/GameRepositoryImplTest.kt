package com.esgi_4al1_grp_9.backlogs.data.repositories

import com.esgi_4al1_grp_9.backlogs.data.local.AppDatabase
import com.esgi_4al1_grp_9.backlogs.data.remote.dto.DeveloperDto
import com.esgi_4al1_grp_9.backlogs.data.remote.dto.PagedResponseDto
import com.esgi_4al1_grp_9.backlogs.testutil.ACTION
import com.esgi_4al1_grp_9.backlogs.testutil.FIXED_CLOCK
import com.esgi_4al1_grp_9.backlogs.testutil.FakeRawgApi
import com.esgi_4al1_grp_9.backlogs.testutil.PC
import com.esgi_4al1_grp_9.backlogs.testutil.PS5
import com.esgi_4al1_grp_9.backlogs.testutil.RPG
import com.esgi_4al1_grp_9.backlogs.testutil.gameDto
import com.esgi_4al1_grp_9.backlogs.testutil.inMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import retrofit2.HttpException
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
class GameRepositoryImplTest {

    private lateinit var db: AppDatabase
    private lateinit var api: FakeRawgApi
    private lateinit var repository: GameRepositoryImpl

    @Before
    fun setUp() {
        db = inMemoryDatabase()
        api = FakeRawgApi()
        // Small pages so pagination is easy to test
        repository = GameRepositoryImpl(api, db.gameDao(), FIXED_CLOCK, pageSize = 2)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun newReleasesOnlineSendsFiltersAndCachesTheGames() = runTest {
        api.games = PagedResponseDto(
            count = 3, next = "page=2",
            results = listOf(gameDto(1, released = "2026-11-20"), gameDto(2, released = "2026-11-10"))
        )

        val page = repository.getNewReleases(page = 1).getOrThrow()

        assertEquals(listOf(1, 2), page.items.map { it.id })
        assertTrue(page.hasMore)
        val call = api.gamesCalls.single()
        assertEquals("2026-10-29,2026-11-28", call.dates)
        assertEquals("-released", call.ordering)
        assertEquals(2, call.pageSize)
        assertNotNull("saved in the cache", repository.observeGame(1).first())
    }

    @Test
    fun newReleasesOfflineFallsBackToTheCache() = runTest {
        // Online once: 3 recent games and an old one get cached
        api.games = PagedResponseDto(
            count = 4,
            results = listOf(
                gameDto(1, released = "2026-11-20"),
                gameDto(2, released = "2026-11-27"),
                gameDto(3, released = "2026-11-01"),
                gameDto(4, released = "2020-01-01")
            )
        )
        repository.searchGames(query = "", page = 1).getOrThrow()

        api.offline = true
        val page1 = repository.getNewReleases(page = 1).getOrThrow()
        val page2 = repository.getNewReleases(page = 2).getOrThrow()

        assertEquals(listOf(2, 1), page1.items.map { it.id })   // newest first, 2 per page
        assertTrue(page1.hasMore)
        assertEquals(listOf(3), page2.items.map { it.id })      // the 2020 game is too old
        assertFalse(page2.hasMore)
    }

    @Test
    fun popularOfflineFails() = runTest {
        api.offline = true

        val result = repository.getPopularGames(page = 1)

        assertTrue(result.exceptionOrNull() is IOException)
    }

    @Test
    fun httpErrorIsReturnedEvenWithACache() = runTest {
        api.games = PagedResponseDto(count = 1, results = listOf(gameDto(1)))
        repository.getNewReleases(page = 1).getOrThrow()

        api.httpErrorCode = 401
        val result = repository.getNewReleases(page = 1)

        assertEquals(401, (result.exceptionOrNull() as HttpException).code())
    }

    @Test
    fun searchSendsOnlyTheFiltersThatAreSet() = runTest {
        repository.searchGames(query = " ", platformIds = listOf(PC.id, PS5.id), page = 1).getOrThrow()

        val call = api.gamesCalls.single()
        assertNull(call.search)
        assertNull(call.genres)
        assertEquals("4,187", call.platforms)
    }

    @Test
    fun searchOfflineUsesTheCache() = runTest {
        api.games = PagedResponseDto(
            count = 2,
            results = listOf(
                gameDto(1, name = "The Witcher 3", genres = listOf(ACTION, RPG)),
                gameDto(2, name = "Portal 2", genres = listOf(ACTION))
            )
        )
        repository.getPopularGames(page = 1).getOrThrow()

        api.offline = true
        val page = repository.searchGames(query = "witcher", genreIds = listOf(RPG.id), page = 1).getOrThrow()

        assertEquals(listOf("The Witcher 3"), page.items.map { it.name })
    }

    @Test
    fun refreshGameAddsDescriptionAndDevelopers() = runTest {
        api.gameDetails = mapOf(1 to gameDto(1, description = "Text", developers = listOf(DeveloperDto(9, "Studio"))))

        repository.refreshGame(1).getOrThrow()

        val game = repository.observeGame(1).first()!!
        assertEquals("Text", game.description)
        assertEquals(listOf("Studio"), game.developers)
        assertTrue(game.imageUrl!!.contains("/crop/600/400/"))
    }

    @Test
    fun refreshPlatformsFollowsEveryPage() = runTest {
        api.platformPages = listOf(listOf(PC), listOf(PS5))

        repository.refreshPlatforms().getOrThrow()

        assertEquals(listOf("PC", "PlayStation 5"), repository.observePlatforms().first().map { it.name })
    }

    @Test
    fun refreshGenresOfflineFailsAndKeepsTheCache() = runTest {
        api.genrePages = listOf(listOf(ACTION, RPG))
        repository.refreshGenres().getOrThrow()

        api.offline = true
        val result = repository.refreshGenres()

        assertTrue(result.exceptionOrNull() is IOException)
        assertEquals(2, repository.observeGenres().first().size)
    }
}
