package com.esgi_4al1_grp_9.backlogs.data.local
// game without description
data class GameSummary(
    val id: Int,
    val name: String,
    val imageUrl: String?,
    val releaseDate: Long?,
    val tba: Boolean,
    val rating: Float,
    val ratingsCount: Int,
    val metacriticScore: Int?,
    val cachedAt: Long
)
