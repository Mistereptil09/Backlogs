package com.esgi_4al1_grp_9.backlogs.data.remote.dto

import com.esgi_4al1_grp_9.backlogs.data.local.entities.GenreEntity
import kotlinx.serialization.Serializable

/** From GET /genres, and nested in games. */
@Serializable
data class GenreDto(
    val id: Int,
    val name: String
) {
    fun toEntity() = GenreEntity(id = id, name = name)
}
