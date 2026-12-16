package com.esgi_4al1_grp_9.backlogs.data.remote.steam.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Steam's answer looks like: {"response":{"players":[{"steamid":"...","personaname":"...","avatarfull":"..."}]}}

@Serializable
data class PlayerSummariesResponseDto(
    val response: PlayersDto
)

@Serializable
data class PlayersDto(
    val players: List<PlayerDto>
)

@Serializable
data class PlayerDto(
    @SerialName("steamid") val steamId: String,
    @SerialName("personaname") val name: String,
    @SerialName("avatarfull") val avatarUrl: String,
)
