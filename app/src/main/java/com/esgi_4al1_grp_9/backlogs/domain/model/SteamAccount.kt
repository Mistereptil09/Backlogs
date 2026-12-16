package com.esgi_4al1_grp_9.backlogs.domain.model

// name and avatarUrl stay null if Steam couldn't be reached right after the login
data class SteamAccount(
    val steamId: String,
    val name: String? = null,
    val avatarUrl: String? = null,
)
