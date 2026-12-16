package com.esgi_4al1_grp_9.backlogs.domain.repositories

import com.esgi_4al1_grp_9.backlogs.domain.model.SteamAccount
import com.esgi_4al1_grp_9.backlogs.domain.model.SteamGame
import kotlinx.coroutines.flow.StateFlow

interface SteamRepository {

    val account: StateFlow<SteamAccount?>
    suspend fun login(params: Map<String, String>): SteamAccount?
    suspend fun refreshProfile()
    suspend fun getOwnedGames(): List<SteamGame>?
    suspend fun hasAllAchievements(appId: Int): Boolean
    fun logout()
}
