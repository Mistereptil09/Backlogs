package com.esgi_4al1_grp_9.backlogs.data.remote.steam.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class OwnedGamesResponseDto(
    val response: OwnedGamesDto
)

@Serializable
data class OwnedGamesDto(
    val games: List<OwnedGameDto> = emptyList()
)

@Serializable
data class OwnedGameDto(
    @SerialName("appid") val appId: Int,
    val name: String = "",
    @SerialName("playtime_forever") val playtimeMinutes: Int = 0,
)
