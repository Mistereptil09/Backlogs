package com.esgi_4al1_grp_9.backlogs.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.esgi_4al1_grp_9.backlogs.data.local.GameSummary
import com.esgi_4al1_grp_9.backlogs.data.local.GameWithRelations
import com.esgi_4al1_grp_9.backlogs.data.local.entities.DeveloperEntity
import com.esgi_4al1_grp_9.backlogs.data.local.entities.GameDeveloperEntity
import com.esgi_4al1_grp_9.backlogs.data.local.entities.GameEntity
import com.esgi_4al1_grp_9.backlogs.data.local.entities.GameGenreEntity
import com.esgi_4al1_grp_9.backlogs.data.local.entities.GamePlatformEntity
import com.esgi_4al1_grp_9.backlogs.data.local.entities.GenreEntity
import com.esgi_4al1_grp_9.backlogs.data.local.entities.PlatformEntity
import kotlinx.coroutines.flow.Flow

/** Games cache + genres/platforms/developers */
@Dao
interface GameDao {

    // ---- Reads ----

    // Multiple queries
    @Transaction
    @Query("SELECT * FROM games WHERE id = :id")
    fun observeGame(id: Int): Flow<GameWithRelations?>

    @Query("SELECT * FROM genres ORDER BY name")
    fun observeGenres(): Flow<List<GenreEntity>>

    @Query("SELECT * FROM platforms ORDER BY name")
    fun observePlatforms(): Flow<List<PlatformEntity>>

    // ---- Offline lists: same lists as the API, from cached games ----
    // Dates are epoch days, like games.releaseDate. Pages: offset = (page - 1) * limit.

    /** Every cached game, A to Z. */
    @Transaction
    @Query("SELECT * FROM games ORDER BY name")
    fun observeAllGames(): Flow<List<GameWithRelations>>

    // No offline "popular" list: it is only available with an internet connection
    // (RAWG ranks it by player count, which we don't store).

    /** Games released between [from] and [to] (included), newest first. */
    @Transaction
    @Query(
        """
        SELECT * FROM games
        WHERE releaseDate BETWEEN :from AND :to
        ORDER BY releaseDate DESC
        LIMIT :limit OFFSET :offset
        """
    )
    suspend fun getReleasedBetween(from: Long, to: Long, limit: Int, offset: Int): List<GameWithRelations>

    /** Games releasing after [after], soonest first. */
    @Transaction
    @Query(
        """
        SELECT * FROM games
        WHERE releaseDate > :after
        ORDER BY releaseDate ASC
        LIMIT :limit OFFSET :offset
        """
    )
    suspend fun getReleasedAfter(after: Long, limit: Int, offset: Int): List<GameWithRelations>

    /**
     * Offline search: name contains [query] (case-insensitive), and, when the filter lists
     * are not empty, the game has at least one of [genreIds] and at least one of [platformIds].
     */
    @Transaction
    @Query(
        """
        SELECT * FROM games
        WHERE name LIKE '%' || :query || '%'
          AND (:anyGenre OR id IN (SELECT gameId FROM game_genre WHERE genreId IN (:genreIds)))
          AND (:anyPlatform OR id IN (SELECT gameId FROM game_platform WHERE platformId IN (:platformIds)))
        ORDER BY ratingsCount DESC
        LIMIT :limit OFFSET :offset
        """
    )
    suspend fun searchGamesQuery(
        query: String,
        genreIds: List<Int>,
        anyGenre: Boolean,
        platformIds: List<Int>,
        anyPlatform: Boolean,
        limit: Int,
        offset: Int
    ): List<GameWithRelations>

    /** Empty filter list = no filter on it. */
    suspend fun searchGames(
        query: String,
        genreIds: List<Int>,
        platformIds: List<Int>,
        limit: Int,
        offset: Int
    ): List<GameWithRelations> = searchGamesQuery(
        query = query,
        genreIds = genreIds,
        anyGenre = genreIds.isEmpty(),
        platformIds = platformIds,
        anyPlatform = platformIds.isEmpty(),
        limit = limit,
        offset = offset
    )

    // ---- Saving ----

    /**
     * Saves a page of GET /games results.
     * Keeps each game's cached description and developers (list items don't have them).
     */
    @Transaction
    suspend fun saveGameList(
        games: List<GameSummary>,
        genres: List<GenreEntity>,
        platforms: List<PlatformEntity>,
        genreLinks: List<GameGenreEntity>,
        platformLinks: List<GamePlatformEntity>
    ) {
        upsertGenres(genres)
        upsertPlatforms(platforms)
        upsertGameSummaries(games)

        // update linked data
        val ids = games.map { it.id }
        deleteGenreLinks(ids)
        deletePlatformLinks(ids)
        insertGenreLinks(genreLinks)
        insertPlatformLinks(platformLinks)
    }

    /** Saves GET /games/{id}: the full game, description and developers included. */
    @Transaction
    suspend fun saveGameDetail(
        game: GameEntity,
        genres: List<GenreEntity>,
        platforms: List<PlatformEntity>,
        developers: List<DeveloperEntity>,
        genreLinks: List<GameGenreEntity>,
        platformLinks: List<GamePlatformEntity>,
        developerLinks: List<GameDeveloperEntity>
    ) {
        upsertGenres(genres)
        upsertPlatforms(platforms)
        upsertDevelopers(developers)
        upsertGame(game)

        // update linked data
        val ids = listOf(game.id)
        deleteGenreLinks(ids)
        deletePlatformLinks(ids)
        deleteDeveloperLinks(ids)
        insertGenreLinks(genreLinks)
        insertPlatformLinks(platformLinks)
        insertDeveloperLinks(developerLinks)
    }

    // ---- Building blocks ----

    @Upsert
    suspend fun upsertGame(game: GameEntity)

    /** Partial upsert: updates every column except `description`. */
    @Upsert(entity = GameEntity::class)
    suspend fun upsertGameSummaries(games: List<GameSummary>)

    @Upsert
    suspend fun upsertGenres(genres: List<GenreEntity>)

    @Upsert
    suspend fun upsertPlatforms(platforms: List<PlatformEntity>)

    @Upsert
    suspend fun upsertDevelopers(developers: List<DeveloperEntity>)

    // Link rows are only their primary key: nothing to update, duplicates are skipped
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertGenreLinks(links: List<GameGenreEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlatformLinks(links: List<GamePlatformEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDeveloperLinks(links: List<GameDeveloperEntity>)

    @Query("DELETE FROM game_genre WHERE gameId IN (:gameIds)")
    suspend fun deleteGenreLinks(gameIds: List<Int>)

    @Query("DELETE FROM game_platform WHERE gameId IN (:gameIds)")
    suspend fun deletePlatformLinks(gameIds: List<Int>)

    @Query("DELETE FROM game_developer WHERE gameId IN (:gameIds)")
    suspend fun deleteDeveloperLinks(gameIds: List<Int>)
}
