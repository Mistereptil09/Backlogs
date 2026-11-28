package com.esgi_4al1_grp_9.backlogs.data.remote

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException

/** Runs RawgApi against a local fake server that answers with the saved RAWG responses. */
class RawgApiTest {

    private lateinit var server: MockWebServer
    private lateinit var api: RawgApi

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = RawgApiFactory.create(apiKey = "test-key", baseUrl = server.url("/api/").toString())
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun respondWith(fixture: String) {
        val body = requireNotNull(javaClass.classLoader?.getResource("rawg/$fixture.json")).readText()
        server.enqueue(MockResponse().setBody(body).setHeader("Content-Type", "application/json"))
    }

    @Test
    fun getGamesSendsFiltersAndKey() = runBlocking {
        respondWith("games_search")

        val page = api.getGames(page = 2, pageSize = 20, search = "witcher", genres = "4,5", platforms = "4")

        val url = server.takeRequest().requestUrl!!
        assertEquals("/api/games", url.encodedPath)
        assertEquals("2", url.queryParameter("page"))
        assertEquals("20", url.queryParameter("page_size"))
        assertEquals("witcher", url.queryParameter("search"))
        assertEquals("4,5", url.queryParameter("genres"))
        assertEquals("4", url.queryParameter("platforms"))
        assertEquals("test-key", url.queryParameter("key"))
        assertEquals(5, page.results.size)
    }

    @Test
    fun nullParametersAreLeftOut() = runBlocking {
        respondWith("games_popular")

        api.getGames(page = 1, pageSize = 20, ordering = "-added")

        val url = server.takeRequest().requestUrl!!
        assertEquals(setOf("page", "page_size", "ordering", "key"), url.queryParameterNames)
    }

    @Test
    fun getGameParsesDetail() = runBlocking {
        respondWith("game_detail")

        val game = api.getGame(3328)

        assertEquals("/api/games/3328", server.takeRequest().requestUrl!!.encodedPath)
        assertEquals("The Witcher 3: Wild Hunt", game.name)
        assertTrue(game.descriptionRaw!!.isNotBlank())
        assertEquals(listOf("CD PROJEKT RED"), game.developers.map { it.name })
    }

    @Test
    fun genresAndPlatformsParse() = runBlocking {
        respondWith("genres")
        respondWith("platforms")

        val genres = api.getGenres(page = 1)
        val platforms = api.getPlatforms(page = 1)

        assertEquals(19, genres.results.size)
        assertNull(genres.next)
        val genresUrl = server.takeRequest().requestUrl!!
        assertEquals("1", genresUrl.queryParameter("page"))
        assertEquals("40", genresUrl.queryParameter("page_size"))
        assertEquals(40, platforms.results.size)
        assertEquals("1", server.takeRequest().requestUrl!!.queryParameter("page"))
    }

    @Test
    fun wrongKeyThrowsHttpException() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"error": "The key parameter is not provided"}"""))

        try {
            api.getGames(page = 1, pageSize = 20)
            fail("expected an HttpException")
        } catch (e: HttpException) {
            assertEquals(401, e.code())
        }
    }
}
