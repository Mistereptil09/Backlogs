package com.esgi_4al1_grp_9.backlogs.data.remote.dto

import com.esgi_4al1_grp_9.backlogs.data.local.entities.PlatformEntity
import com.esgi_4al1_grp_9.backlogs.domain.model.Platform
import kotlinx.serialization.Serializable

/** From GET /platforms, and nested in games. */
@Serializable
data class PlatformDto(
    val id: Int,
    val name: String
) {
    fun toEntity() = PlatformEntity(id = id, name = name)
    fun toDomain() = Platform(id = id, name = name)
}

/**
 * In a game, each platform is wrapped:
 * `"platforms": [{ "platform": { "id": 4, "name": "PC" }, "released_at": ..., "requirements": ... }]`
 */
@Serializable
data class PlatformEntryDto(
    val platform: PlatformDto
)
