package com.esgi_4al1_grp_9.backlogs.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.esgi_4al1_grp_9.backlogs.ui.backlog.BacklogScreen
import com.esgi_4al1_grp_9.backlogs.ui.components.BacklogsTopBar
import com.esgi_4al1_grp_9.backlogs.ui.components.BacklogsBottomBar
import com.esgi_4al1_grp_9.backlogs.ui.home.HomeScreen
import com.esgi_4al1_grp_9.backlogs.ui.detail.GameDetailScreen
import com.esgi_4al1_grp_9.backlogs.ui.detail.GameDetailViewModel
import com.esgi_4al1_grp_9.backlogs.ui.profile.ProfileScreen
import com.esgi_4al1_grp_9.backlogs.ui.search.SearchScreen
import com.esgi_4al1_grp_9.backlogs.ui.stats.StatsScreen
import com.esgi_4al1_grp_9.backlogs.ui.upcoming.UpcomingScreen

@Composable
fun BacklogsNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentTab = MainTab.fromRoute(backStackEntry?.destination?.route)

    val openGame: (Int) -> Unit = { gameId -> navController.navigate(Destinations.gameDetail(gameId)) }
    val openProfile: () -> Unit = { navController.navigate(Destinations.PROFILE) { launchSingleTop = true } }
    val goBack: () -> Unit = { navController.popBackStack() }
    val selectTab: (MainTab) -> Unit = { tab ->
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        bottomBar = {
            if (currentTab != null) BacklogsBottomBar(selectedTab = currentTab, onSelectTab = selectTab)
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Destinations.HOME,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
        ) {
            composable(Destinations.HOME) {
                TabScreen(MainTab.HOME, openProfile) { HomeScreen(onOpenGame = openGame) }
            }
            composable(Destinations.SEARCH) {
                TabScreen(MainTab.SEARCH, openProfile) { SearchScreen(onOpenGame = openGame) }
            }
            composable(Destinations.BACKLOG) {
                TabScreen(MainTab.BACKLOG, openProfile) { BacklogScreen(onOpenGame = openGame) }
            }
            composable(Destinations.UPCOMING) {
                TabScreen(MainTab.UPCOMING, openProfile) { UpcomingScreen(onOpenGame = openGame) }
            }
            composable(Destinations.STATS) {
                TabScreen(MainTab.STATS, openProfile) { StatsScreen() }
            }
            composable(Destinations.PROFILE) {
                PushedScreen(title = "Profil", onBack = goBack) { ProfileScreen() }
            }
            composable(
                route = Destinations.GAME_DETAIL,
                arguments = listOf(navArgument(GameDetailViewModel.GAME_ID_ARG) { type = NavType.IntType }),
            ) {
                PushedScreen(title = "Détail", onBack = goBack) { GameDetailScreen() }
            }
        }
    }
}

@Composable
private fun TabScreen(tab: MainTab, onProfile: () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        BacklogsTopBar(title = tab.title, onProfile = onProfile)
        content()
    }
}

@Composable
private fun PushedScreen(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        BacklogsTopBar(title = title, onBack = onBack)
        content()
    }
}
