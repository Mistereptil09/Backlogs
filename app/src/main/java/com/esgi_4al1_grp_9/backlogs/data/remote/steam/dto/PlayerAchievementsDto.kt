package com.esgi_4al1_grp_9.backlogs.data.remote.steam.dto

import kotlinx.serialization.Serializable

@Serializable
data class PlayerAchievementsResponseDto(
    val playerstats: PlayerStatsDto
)

@Serializable
data class PlayerStatsDto(
    val achievements: List<AchievementDto> = emptyList()
)

@Serializable
data class AchievementDto(
    val achieved: Int,   // 1 = finished, 0 = not yet
)
