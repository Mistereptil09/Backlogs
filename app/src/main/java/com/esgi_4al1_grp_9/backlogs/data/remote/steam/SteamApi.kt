package com.esgi_4al1_grp_9.backlogs.data.remote.steam

import com.esgi_4al1_grp_9.backlogs.data.remote.steam.dto.OwnedGamesResponseDto
import com.esgi_4al1_grp_9.backlogs.data.remote.steam.dto.PlayerAchievementsResponseDto
import com.esgi_4al1_grp_9.backlogs.data.remote.steam.dto.PlayerSummariesResponseDto
import retrofit2.http.GET
import retrofit2.http.Query

interface SteamApi {

    // Gives the Steam name and avatar of an account
    @GET("ISteamUser/GetPlayerSummaries/v2/")
    suspend fun getPlayerSummaries(@Query("steamids") steamId: String): PlayerSummariesResponseDto

    // Gives every game of the account. include_appinfo=1 adds the game names.
    @GET("IPlayerService/GetOwnedGames/v1/")
    suspend fun getOwnedGames(
        @Query("steamid") steamId: String,
        @Query("include_appinfo") includeAppInfo: Int = 1,
    ): OwnedGamesResponseDto

    // Gives the player's achievements for one game.
    @GET("ISteamUserStats/GetPlayerAchievements/v1/")
    suspend fun getPlayerAchievements(
        @Query("steamid") steamId: String,
        @Query("appid") appId: Int,
    ): PlayerAchievementsResponseDto
}
