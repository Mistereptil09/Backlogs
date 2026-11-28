package com.esgi_4al1_grp_9.backlogs.data.remote

import com.esgi_4al1_grp_9.backlogs.data.remote.dto.GameDto
import com.esgi_4al1_grp_9.backlogs.data.remote.dto.GenreDto
import com.esgi_4al1_grp_9.backlogs.data.remote.dto.PagedResponseDto
import com.esgi_4al1_grp_9.backlogs.data.remote.dto.PlatformDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * RAWG routes used by the app. The API key is added to every call by [RawgApiFactory].
 * A `null` parameter is left out of the URL. Pages start at 1, RAWG allows at most 40 per page.
 * Failed calls throw: [retrofit2.HttpException] for an HTTP error, [java.io.IOException] for no network.
 */
interface RawgApi {

    /**
     * GET /games: popular, new releases, upcoming and search are all this route with different filters.
     * @param ordering e.g. "-added" (popular), "-released" (newest first), "released" (soonest first)
     * @param dates "yyyy-MM-dd,yyyy-MM-dd", both included
     * @param genres comma-separated genre ids, e.g. "4,5"
     * @param platforms comma-separated platform ids, e.g. "4,187"
     */
    @GET("games")
    suspend fun getGames(
        @Query("page") page: Int,
        @Query("page_size") pageSize: Int,
        @Query("ordering") ordering: String? = null,
        @Query("dates") dates: String? = null,
        @Query("search") search: String? = null,
        @Query("genres") genres: String? = null,
        @Query("platforms") platforms: String? = null
    ): PagedResponseDto<GameDto>

    /** GET /games/{id}: the only route with description and developers. */
    @GET("games/{id}")
    suspend fun getGame(@Path("id") id: Int): GameDto

    /** GET /genres: 19 genres today (one page), but follow `next` until it is null in case RAWG adds more. */
    @GET("genres")
    suspend fun getGenres(
        @Query("page") page: Int,
        @Query("page_size") pageSize: Int = MAX_PAGE_SIZE
    ): PagedResponseDto<GenreDto>

    /** GET /platforms: about 50 platforms, so 2 pages. Follow `next` until it is null. */
    @GET("platforms")
    suspend fun getPlatforms(
        @Query("page") page: Int,
        @Query("page_size") pageSize: Int = MAX_PAGE_SIZE
    ): PagedResponseDto<PlatformDto>

    companion object {
        const val BASE_URL = "https://api.rawg.io/api/"
        const val MAX_PAGE_SIZE = 40
    }
}
