package com.esgi_4al1_grp_9.backlogs.data.remote.steam

import com.esgi_4al1_grp_9.backlogs.data.remote.steam.dto.PlayerSummariesResponseDto
import retrofit2.http.GET
import retrofit2.http.Query

interface SteamApi {

    // Gives the Steam name and avatar of an account
    @GET("ISteamUser/GetPlayerSummaries/v2/")
    suspend fun getPlayerSummaries(@Query("steamids") steamId: String): PlayerSummariesResponseDto
}
