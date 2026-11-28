package com.esgi_4al1_grp_9.backlogs.data.remote.dto

import com.esgi_4al1_grp_9.backlogs.data.local.entities.DeveloperEntity
import kotlinx.serialization.Serializable

/** Only present in GET /games/{id}. */
@Serializable
data class DeveloperDto(
    val id: Int,
    val name: String
) {
    fun toEntity() = DeveloperEntity(id = id, name = name)
}
