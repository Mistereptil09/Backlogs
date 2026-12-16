package com.esgi_4al1_grp_9.backlogs.data.repositories

import com.esgi_4al1_grp_9.backlogs.domain.model.Game
import com.esgi_4al1_grp_9.backlogs.domain.model.GameStatus
import com.esgi_4al1_grp_9.backlogs.domain.repositories.BacklogRepository
import com.esgi_4al1_grp_9.backlogs.domain.repositories.GameRepository
import com.esgi_4al1_grp_9.backlogs.domain.repositories.SteamRepository
import kotlinx.coroutines.flow.first

data class SteamSyncResult(
    val steamGames: Int,        // games in the Steam library
    val added: Int,             // added to the backlog
    val alreadyInBacklog: Int,  // skipped: already there
    val notFound: Int,          // no game with the same name on RAWG
    val movedToInProgress: Int, // played on Steam: moved from "to do" to "in progress"
    val movedToDone: Int,       // every achievement unlocked: moved to "done"
)

/**
 * Adds every Steam game that isn't in the backlog yet.
 * The backlog only holds RAWG games, so each Steam game is searched on RAWG by its name.
 */
class SteamLibrarySync(
    private val steam: SteamRepository,
    private val games: GameRepository,
    private val backlog: BacklogRepository,
) {

    private enum class Outcome { ADDED, ALREADY_IN_BACKLOG, NOT_FOUND }

    /** What happened to one Steam game, and its RAWG id when there is one. */
    private class GameSync(val outcome: Outcome, val gameId: Int? = null)

    suspend fun sync(onProgress: (done: Int, total: Int) -> Unit): SteamSyncResult? {
        val steamGames = steam.getOwnedGames() ?: return null

        // What's already in the backlog: RAWG id of each game, by name. Grows as games are added.
        val idsByName = backlog.observeBacklog().first()
            .associate { simplifyName(it.game.name) to it.game.id }
            .toMutableMap()

        // 1. Add the missing games
        val outcomes = mutableListOf<Outcome>()
        val playedGames = mutableMapOf<Int, Int>()   // RAWG id -> Steam appid, for the played games
        for ((index, steamGame) in steamGames.withIndex()) {
            onProgress(index, steamGames.size)
            val result = addIfMissing(steamGame.name, idsByName)
            outcomes.add(result.outcome)
            if (result.gameId != null && steamGame.playtimeMinutes > 0) {
                playedGames[result.gameId] = steamGame.appId
            }
        }
        onProgress(steamGames.size, steamGames.size)

        // 2. Sort them
        val moved = moveToInProgress(playedGames.keys)

        // 3. Every achievement unlocked: the game is finished
        val finished = moveFinishedToDone(playedGames, onProgress)

        return SteamSyncResult(
            steamGames = steamGames.size,
            added = outcomes.count { it == Outcome.ADDED },
            alreadyInBacklog = outcomes.count { it == Outcome.ALREADY_IN_BACKLOG },
            notFound = outcomes.count { it == Outcome.NOT_FOUND },
            movedToInProgress = moved,
            movedToDone = finished,
        )
    }

    private suspend fun addIfMissing(steamName: String, idsByName: MutableMap<String, Int>): GameSync {
        val name = simplifyName(steamName)

        // Dedup based on name to avoid an api call
        val idInBacklog = idsByName[name]
        if (idInBacklog != null) return GameSync(Outcome.ALREADY_IN_BACKLOG, idInBacklog)

        val game = findOnRawg(steamName) ?: return GameSync(Outcome.NOT_FOUND)

        // Already in the backlog
        if (game.id in idsByName.values) return GameSync(Outcome.ALREADY_IN_BACKLOG, game.id)

        backlog.addToBacklog(game.id, GameStatus.TODO)
        idsByName[name] = game.id
        return GameSync(Outcome.ADDED, game.id)
    }

    /**
     * Moves the given games from "to do" to "in progress". Games with another status stay as they are.
     * Returns how many games were moved.
     */
    private suspend fun moveToInProgress(gameIds: Set<Int>): Int {
        val toMove = backlog.observeBacklog().first()
            .filter { it.entry.status == GameStatus.TODO && it.game.id in gameIds }
        for (item in toMove) {
            backlog.updateStatus(item.game.id, GameStatus.IN_PROGRESS)
        }
        return toMove.size
    }

    private suspend fun moveFinishedToDone(
        playedGames: Map<Int, Int>,
        onProgress: (done: Int, total: Int) -> Unit,
    ): Int {
        val toCheck = backlog.observeBacklog().first().filter {
            val status = it.entry.status
            (status == GameStatus.TODO || status == GameStatus.IN_PROGRESS) && it.game.id in playedGames
        }

        var moved = 0
        for ((index, item) in toCheck.withIndex()) {
            onProgress(index, toCheck.size)
            val appId = playedGames.getValue(item.game.id)
            if (steam.hasAllAchievements(appId)) {
                backlog.updateStatus(item.game.id, GameStatus.DONE)
                moved++
            }
        }
        onProgress(toCheck.size, toCheck.size)
        return moved
    }

    /**
     * The RAWG game with exactly the same name, or null.
     */
    private suspend fun findOnRawg(steamName: String): Game? {
        val results = games.searchGames(query = steamName, page = 1).getOrNull()?.items ?: return null
        val name = simplifyName(steamName)
        return results.firstOrNull { simplifyName(it.name) == name }
    }
}

private fun simplifyName(name: String): String =
    name.lowercase()
        .filter { it.isLetterOrDigit() || it == ' ' }
        .split(" ")
        .filter { it.isNotEmpty() }
        .joinToString(" ")
