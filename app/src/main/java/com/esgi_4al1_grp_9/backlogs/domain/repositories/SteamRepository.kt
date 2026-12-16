package com.esgi_4al1_grp_9.backlogs.domain.repositories

import com.esgi_4al1_grp_9.backlogs.domain.model.SteamAccount
import kotlinx.coroutines.flow.StateFlow

interface SteamRepository {

    /** The linked account, or null if there is none. */
    val account: StateFlow<SteamAccount?>

    /** Checks Steam's answer and saves the account. Returns null if the login failed. */
    suspend fun login(params: Map<String, String>): SteamAccount?

    /** Gets the Steam name and avatar again (they may have changed on Steam). */
    suspend fun refreshProfile()

    fun logout()
}
