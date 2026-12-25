package com.gitcove.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.gitcove.app.R
import com.gitcove.app.data.remote.RepositoryDto
import com.gitcove.app.ui.about.AboutScreen
import com.gitcove.app.ui.account.AccountScreen
import com.gitcove.app.ui.feed.FeedScreen
import com.gitcove.app.ui.home.HomeScreen
import com.gitcove.app.ui.issues.IssueDetailScreen
import com.gitcove.app.ui.notifications.NotificationsScreen
import com.gitcove.app.ui.repo.RepoDetailScreen
import com.gitcove.app.ui.search.SearchScreen
import com.gitcove.app.ui.settings.SettingsScreen
import com.gitcove.app.ui.user.UserScreen

object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val NOTIFICATIONS = "notifications"
    const val FEED = "feed"
    const val ME = "me"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
    const val REPO = "repo/{owner}/{repo}"
    const val ISSUE = "issue/{owner}/{repo}/{number}"
    const val USER = "user/{login}"

    fun repo(owner: String, name: String) = "repo/$owner/$name"
    fun issue(owner: String, repo: String, number: Int) = "issue/$owner/$repo/$number"
    fun user(login: String) = "user/$login"
}

private data class BottomTab(val route: String, val labelRes: Int, val icon: ImageVector)

private val BOTTOM_TABS = listOf(
    BottomTab(Routes.HOME, R.string.tab_home, Icons.Default.Home),
    BottomTab(Routes.SEARCH, R.string.tab_search, Icons.Default.Search),
    BottomTab(Routes.NOTIFICATIONS, R.string.tab_notifications, Icons.Default.Notifications),
    BottomTab(Routes.FEED, R.string.tab_feed, Icons.Default.DynamicFeed),
    BottomTab(Routes.ME, R.string.tab_me, Icons.Default.Person)
)

@Composable
fun AppRoot() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = BOTTOM_TABS.any { it.route == currentRoute }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    BOTTOM_TABS.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                if (currentRoute != tab.route) {
                                    navController.navigateTab(tab.route)
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
                            label = { Text(stringResource(tab.labelRes)) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.HOME) {
                HomeScreen(onOpenRepo = { repo -> navController.openRepo(repo) })
            }
            composable(Routes.SEARCH) {
                SearchScreen(
                    onOpenRepo = { repo -> navController.openRepo(repo) },
                    onOpenUser = { login -> navController.navigate(Routes.user(login)) },
                    onOpenIssue = { owner, repo, number -> navController.navigate(Routes.issue(owner, repo, number)) }
                )
            }
            composable(Routes.NOTIFICATIONS) {
                NotificationsScreen(
                    onOpenIssue = { owner, repo, number -> navController.navigate(Routes.issue(owner, repo, number)) },
                    onOpenRepo = { owner, repo -> navController.navigate(Routes.repo(owner, repo)) },
                    onGoLogin = { navController.navigateTab(Routes.ME) }
                )
            }
            composable(Routes.FEED) {
                FeedScreen(onGoLogin = { navController.navigateTab(Routes.ME) })
            }
            composable(Routes.ME) {
                AccountScreen(
                    onOpenRepo = { repo -> navController.openRepo(repo) },
                    onOpenUser = { login -> navController.navigate(Routes.user(login)) },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                )
            }
            composable(
                route = Routes.REPO,
                arguments = listOf(
                    navArgument("owner") { type = NavType.StringType },
                    navArgument("repo") { type = NavType.StringType }
                )
            ) {
                RepoDetailScreen(
                    onBack = { navController.popBackStack() },
                    onOpenIssue = { owner, repo, number -> navController.navigate(Routes.issue(owner, repo, number)) },
                    onOpenUser = { login -> navController.navigate(Routes.user(login)) }
                )
            }
            composable(
                route = Routes.ISSUE,
                arguments = listOf(
                    navArgument("owner") { type = NavType.StringType },
                    navArgument("repo") { type = NavType.StringType },
                    navArgument("number") { type = NavType.IntType }
                )
            ) {
                IssueDetailScreen(
                    onBack = { navController.popBackStack() },
                    onOpenUser = { login -> navController.navigate(Routes.user(login)) }
                )
            }
            composable(
                route = Routes.USER,
                arguments = listOf(navArgument("login") { type = NavType.StringType })
            ) {
                UserScreen(
                    onBack = { navController.popBackStack() },
                    onOpenRepo = { repo -> navController.openRepo(repo) },
                    onOpenUser = { login -> navController.navigate(Routes.user(login)) }
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenAbout = { navController.navigate(Routes.ABOUT) }
                )
            }
            composable(Routes.ABOUT) {
                AboutScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}

private fun NavHostController.openRepo(repo: RepositoryDto) {
    val owner = repo.owner?.login ?: repo.full_name.substringBefore("/")
    if (owner.isBlank() || repo.name.isBlank()) return
    navigate(Routes.repo(owner, repo.name))
}

private fun NavHostController.navigateTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
