package com.esgi_4al1_grp_9.backlogs.data.remote.dto

import kotlinx.serialization.Serializable

/** Wrapper RAWG list routes: /games, /genres, /platforms. */
@Serializable
data class PagedResponseDto<T>(
    val count: Int,
    val next: String? = null,       // null on the last page
    val previous: String? = null,
    val results: List<T> = emptyList()
)
