package com.esgi_4al1_grp_9.backlogs.data.repositories

import android.content.SharedPreferences
import com.esgi_4al1_grp_9.backlogs.data.remote.steam.SteamApi
import com.esgi_4al1_grp_9.backlogs.data.remote.steam.SteamOpenId
import com.esgi_4al1_grp_9.backlogs.data.remote.steam.SteamOpenIdVerifier
import com.esgi_4al1_grp_9.backlogs.domain.model.SteamAccount
import com.esgi_4al1_grp_9.backlogs.domain.model.SteamGame
import com.esgi_4al1_grp_9.backlogs.domain.repositories.SteamRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** The account is saved in SharedPreferences, like the theme. */
class SteamRepositoryImpl(
    private val prefs: SharedPreferences,
    private val verifier: SteamOpenIdVerifier,
    private val api: SteamApi,
) : SteamRepository {

    override val account = MutableStateFlow(loadAccount())

    override suspend fun login(params: Map<String, String>): SteamAccount? {
        val steamId = SteamOpenId.getSteamId(params) ?: return null

        // Ask Steam if the answer is real
        try {
            if (!verifier.isValid(params)) return null
        } catch (e: Exception) {
            return null   // no network
        }

        saveAccount(SteamAccount(steamId))
        refreshProfile()
        return account.value
    }

    override suspend fun refreshProfile() {
        val steamId = account.value?.steamId ?: return
        try {
            val players = api.getPlayerSummaries(steamId).response.players
            if (players.isEmpty()) return
            saveAccount(SteamAccount(steamId, players[0].name, players[0].avatarUrl))
        } catch (e: Exception) {
            // No network: keep the name and avatar we already have
        }
    }

    override suspend fun getOwnedGames(): List<SteamGame>? {
        val steamId = account.value?.steamId ?: return null
        try {
            val games = api.getOwnedGames(steamId).response.games
            return games.map { SteamGame(it.appId, it.name, it.playtimeMinutes) }
        } catch (e: Exception) {
            return null
        }
    }

    override suspend fun hasAllAchievements(appId: Int): Boolean {
        val steamId = account.value?.steamId ?: return false
        try {
            val achievements = api.getPlayerAchievements(steamId, appId).playerstats.achievements
            return achievements.isNotEmpty() && achievements.all { it.achieved == 1 }
        } catch (e: Exception) {
            return false   // no network, or a game without achievements (HTTP 400)
        }
    }

    override fun logout() {
        prefs.edit().clear().apply()
        account.value = null
    }

    private fun saveAccount(steamAccount: SteamAccount) {
        prefs.edit()
            .putString("steam_id", steamAccount.steamId)
            .putString("name", steamAccount.name)
            .putString("avatar_url", steamAccount.avatarUrl)
            .apply()
        account.value = steamAccount
    }

    private fun loadAccount(): SteamAccount? {
        val steamId = prefs.getString("steam_id", null) ?: return null
        return SteamAccount(steamId, prefs.getString("name", null), prefs.getString("avatar_url", null))
    }
}
