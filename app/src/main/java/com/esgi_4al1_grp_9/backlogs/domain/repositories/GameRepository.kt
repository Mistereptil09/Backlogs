package com.esgi_4al1_grp_9.backlogs.domain.repositories

import com.esgi_4al1_grp_9.backlogs.domain.model.Game
import com.esgi_4al1_grp_9.backlogs.domain.model.Genre
import com.esgi_4al1_grp_9.backlogs.domain.model.Page
import com.esgi_4al1_grp_9.backlogs.domain.model.Platform
import kotlinx.coroutines.flow.Flow

/**
 * Every game the API returns is saved in the local cache, so it can be shown offline
 * and added to the backlog later.
 */
interface GameRepository {

    // ---- Lists (home, research, releases) ----
    // Pages start at 1. Load page + 1 while Page.hasMore is true.

    /** Online only: fails without a connection. */
    suspend fun getPopularGames(page: Int): Result<Page<Game>>

    /** Released in the last 30 days. Falls back to cached games when offline. */
    suspend fun getNewReleases(page: Int): Result<Page<Game>>

    /** Releasing after today. Falls back to cached games when offline. */
    suspend fun getUpcomingGames(page: Int): Result<Page<Game>>

    /**
     * Empty [genreIds] / [platformIds] = no filter.
     * Falls back to cached games when offline.
     */
    suspend fun searchGames(
        query: String,
        genreIds: List<Int> = emptyList(),
        platformIds: List<Int> = emptyList(),
        page: Int
    ): Result<Page<Game>>

    /** Every cached game, A to Z. Works offline. */
    fun observeAllGames(): Flow<List<Game>>

    // ---- One game: observe the cache, refresh separately ----

    fun observeGame(id: Int): Flow<Game?>

    /** Fetches GET /games/{id}: adds description and developers. */
    suspend fun refreshGame(id: Int): Result<Unit>

    // ---- Filter values: observe the cache, refresh separately ----

    fun observeGenres(): Flow<List<Genre>>
    fun observePlatforms(): Flow<List<Platform>>

    suspend fun refreshGenres(): Result<Unit>

    /** RAWG returns platforms on several pages: fetches them all. */
    suspend fun refreshPlatforms(): Result<Unit>
}
