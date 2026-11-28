package com.esgi_4al1_grp_9.backlogs.testutil

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.esgi_4al1_grp_9.backlogs.data.local.AppDatabase
import com.esgi_4al1_grp_9.backlogs.data.local.dao.GameDao
import com.esgi_4al1_grp_9.backlogs.data.remote.dto.DeveloperDto
import com.esgi_4al1_grp_9.backlogs.data.remote.dto.GameDto
import com.esgi_4al1_grp_9.backlogs.data.remote.dto.GenreDto
import com.esgi_4al1_grp_9.backlogs.data.remote.dto.PlatformDto
import com.esgi_4al1_grp_9.backlogs.data.remote.dto.PlatformEntryDto
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** A fresh empty database in memory, deleted when closed. Needs Robolectric. */
fun inMemoryDatabase(): AppDatabase =
    Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
        .allowMainThreadQueries()
        .build()

/** "Today" is always 2026-11-28 in tests. */
val TODAY: LocalDate = LocalDate.of(2026, 11, 28)
val FIXED_CLOCK: Clock = Clock.fixed(Instant.parse("2026-11-28T12:00:00Z"), ZoneOffset.UTC)

val ACTION = GenreDto(id = 4, name = "Action")
val RPG = GenreDto(id = 5, name = "RPG")
val PC = PlatformDto(id = 4, name = "PC")
val PS5 = PlatformDto(id = 187, name = "PlayStation 5")

/** A game as the API would send it, with only the fields a test cares about. */
fun gameDto(
    id: Int,
    name: String = "Game $id",
    released: String? = "2026-11-20",
    genres: List<GenreDto> = listOf(ACTION),
    platforms: List<PlatformDto> = listOf(PC),
    ratingsCount: Int = 0,
    description: String? = null,
    developers: List<DeveloperDto> = emptyList()
) = GameDto(
    id = id,
    name = name,
    backgroundImage = "https://media.rawg.io/media/games/abc/$id.jpg",
    released = released,
    tba = released == null,
    ratingsCount = ratingsCount,
    genres = genres,
    platforms = platforms.map { PlatformEntryDto(it) },
    descriptionRaw = description,
    developers = developers
)

/** Saves games the way a list result is saved. */
suspend fun GameDao.cacheList(vararg games: GameDto) {
    saveGameList(
        games = games.map { it.toSummary(cachedAt = 0) },
        genres = games.flatMap { it.genres }.distinctBy { it.id }.map { it.toEntity() },
        platforms = games.flatMap { it.platforms }.map { it.platform }.distinctBy { it.id }.map { it.toEntity() },
        genreLinks = games.flatMap { it.genreLinks() },
        platformLinks = games.flatMap { it.platformLinks() }
    )
}

/** Saves a game the way the detail route is saved. */
suspend fun GameDao.cacheDetail(game: GameDto) {
    saveGameDetail(
        game = game.toEntity(cachedAt = 0),
        genres = game.genres.map { it.toEntity() },
        platforms = game.platforms.map { it.platform.toEntity() },
        developers = game.developers.map { it.toEntity() },
        genreLinks = game.genreLinks(),
        platformLinks = game.platformLinks(),
        developerLinks = game.developerLinks()
    )
}
