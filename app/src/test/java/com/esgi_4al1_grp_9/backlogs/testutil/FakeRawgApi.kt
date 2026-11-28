package com.esgi_4al1_grp_9.backlogs.testutil

import com.esgi_4al1_grp_9.backlogs.data.remote.RawgApi
import com.esgi_4al1_grp_9.backlogs.data.remote.dto.GameDto
import com.esgi_4al1_grp_9.backlogs.data.remote.dto.GenreDto
import com.esgi_4al1_grp_9.backlogs.data.remote.dto.PagedResponseDto
import com.esgi_4al1_grp_9.backlogs.data.remote.dto.PlatformDto
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/** A RawgApi that returns what the test sets, and records the calls it receives. */
class FakeRawgApi : RawgApi {

    /** true: every call throws IOException, like a phone without network. */
    var offline = false

    /** Set to e.g. 401: every call throws HttpException with that code. */
    var httpErrorCode: Int? = null

    var games = PagedResponseDto<GameDto>(count = 0)
    var gameDetails: Map<Int, GameDto> = emptyMap()
    var genrePages: List<List<GenreDto>> = listOf(emptyList())
    var platformPages: List<List<PlatformDto>> = listOf(emptyList())

    data class GamesCall(
        val page: Int,
        val pageSize: Int,
        val ordering: String?,
        val dates: String?,
        val search: String?,
        val genres: String?,
        val platforms: String?
    )

    val gamesCalls = mutableListOf<GamesCall>()

    private fun failIfNeeded() {
        if (offline) throw IOException("offline")
        httpErrorCode?.let { throw HttpException(Response.error<Any>(it, "".toResponseBody())) }
    }

    /** Page [page] of [pages], with a `next` value while more pages follow. */
    private fun <T> paged(pages: List<List<T>>, page: Int) = PagedResponseDto(
        count = pages.sumOf { it.size },
        next = if (page < pages.size) "page=${page + 1}" else null,
        results = pages[page - 1]
    )

    override suspend fun getGames(
        page: Int,
        pageSize: Int,
        ordering: String?,
        dates: String?,
        search: String?,
        genres: String?,
        platforms: String?
    ): PagedResponseDto<GameDto> {
        failIfNeeded()
        gamesCalls += GamesCall(page, pageSize, ordering, dates, search, genres, platforms)
        return games
    }

    override suspend fun getGame(id: Int): GameDto {
        failIfNeeded()
        return gameDetails.getValue(id)
    }

    override suspend fun getGenres(page: Int, pageSize: Int): PagedResponseDto<GenreDto> {
        failIfNeeded()
        return paged(genrePages, page)
    }

    override suspend fun getPlatforms(page: Int, pageSize: Int): PagedResponseDto<PlatformDto> {
        failIfNeeded()
        return paged(platformPages, page)
    }
}
