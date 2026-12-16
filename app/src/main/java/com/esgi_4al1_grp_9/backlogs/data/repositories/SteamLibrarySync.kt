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
)

/**
 * Adds every Steam game that isn't in the backlog yet.
 *
 * The backlog only holds RAWG games, so each Steam game is searched on RAWG by its name.
 * Games already in the backlog are skipped and never changed, so syncing again only adds new games.
 */
class SteamLibrarySync(
    private val steam: SteamRepository,
    private val games: GameRepository,
    private val backlog: BacklogRepository,
) {

    private enum class Outcome { ADDED, ALREADY_IN_BACKLOG, NOT_FOUND }

    suspend fun sync(onProgress: (done: Int, total: Int) -> Unit): SteamSyncResult? {
        val steamGames = steam.getOwnedGames() ?: return null

        // What's already in the backlog, by RAWG id and by name. Both grow as games are added.
        val backlogGames = backlog.observeBacklog().first().map { it.game }
        val ids = backlogGames.map { it.id }.toMutableSet()
        val names = backlogGames.map { simplifyName(it.name) }.toMutableSet()

        val outcomes = mutableListOf<Outcome>()
        for ((index, steamGame) in steamGames.withIndex()) {
            onProgress(index, steamGames.size)
            outcomes.add(addIfMissing(steamGame.name, ids, names))
        }
        onProgress(steamGames.size, steamGames.size)

        return SteamSyncResult(
            steamGames = steamGames.size,
            added = outcomes.count { it == Outcome.ADDED },
            alreadyInBacklog = outcomes.count { it == Outcome.ALREADY_IN_BACKLOG },
            notFound = outcomes.count { it == Outcome.NOT_FOUND },
        )
    }

    private suspend fun addIfMissing(steamName: String, ids: MutableSet<Int>, names: MutableSet<String>): Outcome {
        val name = simplifyName(steamName)

        // Dedup based on name to avoid an api call
        if (name in names) return Outcome.ALREADY_IN_BACKLOG

        val game = findOnRawg(steamName) ?: return Outcome.NOT_FOUND

        // Already in the backlog
        if (game.id in ids) return Outcome.ALREADY_IN_BACKLOG

        backlog.addToBacklog(game.id, GameStatus.TODO)
        ids.add(game.id)
        names.add(name)
        return Outcome.ADDED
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

/**
 * Name used to compare games: lowercase, letters, digits and single spaces only.
 * "Tom Clancy's Rainbow Six® Siege" and "Tom Clancy's Rainbow Six Siege"
 * both become "tom clancys rainbow six siege".
 */
private fun simplifyName(name: String): String =
    name.lowercase()
        .filter { it.isLetterOrDigit() || it == ' ' }
        .split(" ")
        .filter { it.isNotEmpty() }
        .joinToString(" ")
