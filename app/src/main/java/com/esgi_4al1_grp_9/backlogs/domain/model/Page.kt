package com.esgi_4al1_grp_9.backlogs.domain.model

/**
 * One page of a paginated list, for infinite scroll.
 * Load the next page while [hasMore] is true.
 */
data class Page<T>(
    val items: List<T>,
    val hasMore: Boolean
)
