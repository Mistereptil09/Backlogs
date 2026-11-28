package com.esgi_4al1_grp_9.backlogs.data.repositories

import com.esgi_4al1_grp_9.backlogs.data.local.GameWithRelations
import com.esgi_4al1_grp_9.backlogs.data.local.dao.GameDao
import com.esgi_4al1_grp_9.backlogs.data.remote.RawgApi
import com.esgi_4al1_grp_9.backlogs.data.remote.dto.GameDto
import com.esgi_4al1_grp_9.backlogs.data.remote.dto.PagedResponseDto
import com.esgi_4al1_grp_9.backlogs.domain.model.Game
import com.esgi_4al1_grp_9.backlogs.domain.model.Genre
import com.esgi_4al1_grp_9.backlogs.domain.model.Page
import com.esgi_4al1_grp_9.backlogs.domain.model.Platform
import com.esgi_4al1_grp_9.backlogs.domain.repositories.GameRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.Clock
import java.time.LocalDate

/**
 * - Lists: network first. Every page from the API is saved in the cache.
 *   Without a connection (IOException), the same page is read from the cache instead,
 *   except for the popular list. Other errors (HttpException: bad key, server down...) are returned as is.
 * - One game, genres, platforms: cache first. Screens observe the database,
 *   refresh functions download and save, and the Flow emits the new value by itself.
 */
class GameRepositoryImpl(
    private val api: RawgApi,
    private val gameDao: GameDao,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val pageSize: Int = DEFAULT_PAGE_SIZE
) : GameRepository {

    // ---- Lists ----

    override suspend fun getPopularGames(page: Int): Result<Page<Game>> =
        networkFirst(
            page = page,
            remote = { api.getGames(page = page, pageSize = pageSize, ordering = "-added") },
            local = null   // no offline version: RAWG's popularity isn't stored
        )

    override suspend fun getNewReleases(page: Int): Result<Page<Game>> {
        val today = LocalDate.now(clock)
        val from = today.minusDays(NEW_RELEASES_DAYS)
        return networkFirst(
            page = page,
            remote = {
                api.getGames(page = page, pageSize = pageSize, ordering = "-released", dates = "$from,$today")
            },
            local = { offset ->
                gameDao.getReleasedBetween(from.toEpochDay(), today.toEpochDay(), pageSize, offset)
            }
        )
    }

    override suspend fun getUpcomingGames(page: Int): Result<Page<Game>> {
        val today = LocalDate.now(clock)
        return networkFirst(
            page = page,
            remote = {
                api.getGames(
                    page = page,
                    pageSize = pageSize,
                    ordering = "released",
                    dates = "${today.plusDays(1)},${today.plusYears(1)}"
                )
            },
            local = { offset -> gameDao.getReleasedAfter(today.toEpochDay(), pageSize, offset) }
        )
    }

    override suspend fun searchGames(
        query: String,
        genreIds: List<Int>,
        platformIds: List<Int>,
        page: Int
    ): Result<Page<Game>> =
        networkFirst(
            page = page,
            remote = {
                api.getGames(
                    page = page,
                    pageSize = pageSize,
                    search = query.ifBlank { null },
                    genres = genreIds.joinToString(",").ifEmpty { null },
                    platforms = platformIds.joinToString(",").ifEmpty { null }
                )
            },
            local = { offset -> gameDao.searchGames(query, genreIds, platformIds, pageSize, offset) }
        )

    override fun observeAllGames(): Flow<List<Game>> =
        gameDao.observeAllGames().map { games -> games.map { it.toDomain() } }

    // ---- One game ----

    override fun observeGame(id: Int): Flow<Game?> =
        gameDao.observeGame(id).map { it?.toDomain() }

    override suspend fun refreshGame(id: Int): Result<Unit> = catching {
        val game = api.getGame(id)
        gameDao.saveGameDetail(
            game = game.toEntity(cachedAt = clock.millis()),
            genres = game.genres.map { it.toEntity() },
            platforms = game.platforms.map { it.platform.toEntity() },
            developers = game.developers.map { it.toEntity() },
            genreLinks = game.genreLinks(),
            platformLinks = game.platformLinks(),
            developerLinks = game.developerLinks()
        )
    }

    // ---- Genres and platforms ----

    override fun observeGenres(): Flow<List<Genre>> =
        gameDao.observeGenres().map { genres -> genres.map { it.toDomain() } }

    override fun observePlatforms(): Flow<List<Platform>> =
        gameDao.observePlatforms().map { platforms -> platforms.map { it.toDomain() } }

    override suspend fun refreshGenres(): Result<Unit> = catching {
        val genres = fetchAllPages { page -> api.getGenres(page = page) }
        gameDao.upsertGenres(genres.map { it.toEntity() })
    }

    override suspend fun refreshPlatforms(): Result<Unit> = catching {
        val platforms = fetchAllPages { page -> api.getPlatforms(page = page) }
        gameDao.upsertPlatforms(platforms.map { it.toEntity() })
    }

    // ---- Helpers ----

    /**
     * Tries [remote]; on success saves the page and returns it.
     * On IOException (no connection), returns the same page from [local], or the failure if [local] is null.
     */
    private suspend fun networkFirst(
        page: Int,
        remote: suspend () -> PagedResponseDto<GameDto>,
        local: (suspend (offset: Int) -> List<GameWithRelations>)?
    ): Result<Page<Game>> {
        require(page >= 1) { "Pages start at 1, got $page" }
        return try {
            val response = remote()
            saveList(response.results)
            Result.success(Page(response.results.map { it.toDomain() }, hasMore = response.next != null))
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            if (local == null) return Result.failure(e)
            catching {
                val cached = local((page - 1) * pageSize)
                // A full page means there may be more cached games after it
                Page(cached.map { it.toDomain() }, hasMore = cached.size == pageSize)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun saveList(games: List<GameDto>) {
        gameDao.saveGameList(
            games = games.map { it.toSummary(cachedAt = clock.millis()) },
            // The same genre or platform appears in many games: save each once
            genres = games.flatMap { it.genres }.distinctBy { it.id }.map { it.toEntity() },
            platforms = games.flatMap { it.platforms }.map { it.platform }.distinctBy { it.id }.map { it.toEntity() },
            genreLinks = games.flatMap { it.genreLinks() },
            platformLinks = games.flatMap { it.platformLinks() }
        )
    }

    /** Calls [fetch] with page 1, 2, 3... while RAWG says there is a next page. */
    private suspend fun <T> fetchAllPages(fetch: suspend (page: Int) -> PagedResponseDto<T>): List<T> {
        val all = mutableListOf<T>()
        var page = 1
        do {
            val response = fetch(page)
            all += response.results
            page++
        } while (response.next != null)
        return all
    }

    /** Like runCatching, but lets coroutine cancellation through instead of turning it into a failure. */
    private suspend fun <T> catching(block: suspend () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    companion object {
        const val DEFAULT_PAGE_SIZE = 20
        const val NEW_RELEASES_DAYS = 30L
    }
}
