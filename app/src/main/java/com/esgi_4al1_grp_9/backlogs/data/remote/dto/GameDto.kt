package com.esgi_4al1_grp_9.backlogs.data.remote.dto

import com.esgi_4al1_grp_9.backlogs.data.local.GameSummary
import com.esgi_4al1_grp_9.backlogs.data.remote.rawgCroppedImageUrl
import com.esgi_4al1_grp_9.backlogs.data.local.entities.GameDeveloperEntity
import com.esgi_4al1_grp_9.backlogs.data.local.entities.GameEntity
import com.esgi_4al1_grp_9.backlogs.data.local.entities.GameGenreEntity
import com.esgi_4al1_grp_9.backlogs.data.local.entities.GamePlatformEntity
import com.esgi_4al1_grp_9.backlogs.domain.model.Game
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import java.time.LocalDate

/**
 * A game, as returned by both:
 * - GET /games (list items): no description, no developers
 * - GET /games/{id} (detail): everything
 */
@Serializable
data class GameDto(
    val id: Int,
    val name: String,
    @SerialName("background_image") val backgroundImage: String? = null,
    val released: String? = null,               // "yyyy-MM-dd", null when tba
    val tba: Boolean = false,
    val rating: Float = 0f,
    @SerialName("ratings_count") val ratingsCount: Int = 0,
    val metacritic: Int? = null,
    val genres: List<GenreDto> = emptyList(),
    val platforms: List<PlatformEntryDto> = emptyList(),

    // Detail only (GET /games/{id})
    @SerialName("description_raw") val descriptionRaw: String? = null,
    val developers: List<DeveloperDto> = emptyList()
) {
    /** 600x400 version of the image, light enough for the whole app. */
    @Transient
    private val imageUrl: String? = backgroundImage?.let(::rawgCroppedImageUrl)

    @Transient
    private val releaseEpochDay: Long? =
        released?.let { runCatching { LocalDate.parse(it).toEpochDay() }.getOrNull() }

    /** For list results: leaves the cached description untouched when saved. */
    fun toSummary(cachedAt: Long = System.currentTimeMillis()) = GameSummary(
        id = id,
        name = name,
        imageUrl = imageUrl,
        releaseDate = releaseEpochDay,
        tba = tba,
        rating = rating,
        ratingsCount = ratingsCount,
        metacriticScore = metacritic,
        cachedAt = cachedAt
    )

    /** For GET /games/{id}: the full row, description included. */
    fun toEntity(cachedAt: Long = System.currentTimeMillis()) = GameEntity(
        id = id,
        name = name,
        imageUrl = imageUrl,
        releaseDate = releaseEpochDay,
        tba = tba,
        rating = rating,
        ratingsCount = ratingsCount,
        metacriticScore = metacritic,
        description = descriptionRaw,
        cachedAt = cachedAt
    )

    /** For showing API results directly, without reading them back from the database. */
    fun toDomain() = Game(
        id = id,
        name = name,
        imageUrl = imageUrl,
        releaseDate = releaseEpochDay?.let(LocalDate::ofEpochDay),
        tba = tba,
        rating = rating,
        ratingsCount = ratingsCount,
        metacriticScore = metacritic,
        genres = genres.map { it.toDomain() },
        platforms = platforms.map { it.platform.toDomain() },
        description = descriptionRaw,
        developers = developers.map { it.name }
    )

    fun genreLinks() = genres.map { GameGenreEntity(gameId = id, genreId = it.id) }
    fun platformLinks() = platforms.map { GamePlatformEntity(gameId = id, platformId = it.platform.id) }
    fun developerLinks() = developers.map { GameDeveloperEntity(gameId = id, developerId = it.id) }
}