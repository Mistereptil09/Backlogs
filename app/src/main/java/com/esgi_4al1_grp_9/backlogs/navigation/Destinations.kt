package com.esgi_4al1_grp_9.backlogs.navigation

object Destinations {
    const val HOME = "home"
    const val SEARCH = "search"
    const val BACKLOG = "backlog"
    const val UPCOMING = "upcoming"
    const val STATS = "stats"
    const val PROFILE = "profile"
    const val STEAM_LOGIN = "steam/login"
    const val GAME_DETAIL = "game/{gameId}"

    fun gameDetail(gameId: Int) = "game/$gameId"
}

/** Bottom bar tabs, in display order. [title] is the screen title shown in the top bar. */
enum class MainTab(val route: String, val label: String, val title: String) {
    HOME(Destinations.HOME, "Accueil", "Accueil"),
    SEARCH(Destinations.SEARCH, "Recherche", "Recherche"),
    BACKLOG(Destinations.BACKLOG, "Backlog", "Backlog"),
    UPCOMING(Destinations.UPCOMING, "Sorties", "Sorties à venir"),
    STATS(Destinations.STATS, "Stats", "Statistiques"),
    ;

    companion object {
        fun fromRoute(route: String?): MainTab? = entries.firstOrNull { it.route == route }
    }
}
