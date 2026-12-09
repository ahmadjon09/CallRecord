package uz.ovozdaftar.app.ui.navigation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import uz.ovozdaftar.app.R
import uz.ovozdaftar.app.ui.screens.ContactsScreen
import uz.ovozdaftar.app.ui.screens.DiagnosticsScreen
import uz.ovozdaftar.app.ui.screens.RecordingsScreen
import uz.ovozdaftar.app.ui.screens.SearchScreen
import uz.ovozdaftar.app.ui.screens.SettingsScreen
import uz.ovozdaftar.app.ui.viewmodel.RootViewModel

private data class Destination(val route: String, val title: Int, val icon: ImageVector)

private val destinations = listOf(
    Destination("recordings", R.string.nav_recordings, Icons.Outlined.Call),
    Destination("contacts", R.string.nav_contacts, Icons.Outlined.Contacts),
    Destination("search", R.string.nav_search, Icons.Outlined.Search),
    Destination("settings", R.string.nav_settings, Icons.Outlined.Settings),
)

@Composable
fun AppNavigation(rootViewModel: RootViewModel, initialShortcut: String?) {
    val navController = rememberNavController()
    val startDestination = if (initialShortcut == "search") "search" else "recordings"
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val expanded = maxWidth >= 600.dp
        if (expanded) {
            Row(Modifier.fillMaxSize()) {
                val backStackEntry by navController.currentBackStackEntryAsState()
                NavigationRail {
                    destinations.forEach { destination ->
                        val selected = backStackEntry?.destination?.hierarchy?.any { it.route == destination.route } == true
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navController.navigateTopLevel(destination.route) },
                            icon = { Icon(destination.icon, contentDescription = stringResource(destination.title)) },
                            label = { Text(stringResource(destination.title)) },
                        )
                    }
                }
                NavGraph(
                    modifier = Modifier.weight(1f),
                    navController = navController,
                    rootViewModel = rootViewModel,
                    startDestination = startDestination,
                )
            }
        } else {
            val backStackEntry by navController.currentBackStackEntryAsState()
            Scaffold(
                bottomBar = {
                    NavigationBar {
                        destinations.forEach { destination ->
                            val selected = backStackEntry?.destination?.hierarchy?.any { it.route == destination.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navController.navigateTopLevel(destination.route) },
                                icon = { Icon(destination.icon, contentDescription = stringResource(destination.title)) },
                                label = { Text(stringResource(destination.title)) },
                                alwaysShowLabel = true,
                            )
                        }
                    }
                },
            ) { insets ->
                NavGraph(
                    modifier = Modifier.fillMaxSize().padding(insets),
                    navController = navController,
                    rootViewModel = rootViewModel,
                    startDestination = startDestination,
                )
            }
        }
    }
}

@Composable
private fun NavGraph(
    modifier: Modifier,
    navController: androidx.navigation.NavHostController,
    rootViewModel: RootViewModel,
    startDestination: String,
) {
    NavHost(navController = navController, startDestination = startDestination, modifier = modifier) {
        composable("recordings") {
            val viewModel: uz.ovozdaftar.app.ui.viewmodel.RecordingsViewModel = hiltViewModel()
            RecordingsScreen(viewModel = viewModel)
        }
        composable("contacts") {
            val viewModel: uz.ovozdaftar.app.ui.viewmodel.ContactsViewModel = hiltViewModel()
            ContactsScreen(viewModel = viewModel)
        }
        composable("search") {
            val viewModel: uz.ovozdaftar.app.ui.viewmodel.SearchViewModel = hiltViewModel()
            val recordingsViewModel: uz.ovozdaftar.app.ui.viewmodel.RecordingsViewModel = hiltViewModel()
            SearchScreen(viewModel = viewModel, recordingsViewModel = recordingsViewModel)
        }
        composable("settings") {
            val recordingsViewModel: uz.ovozdaftar.app.ui.viewmodel.RecordingsViewModel = hiltViewModel()
            SettingsScreen(
                rootViewModel = rootViewModel,
                recordingsViewModel = recordingsViewModel,
                onDiagnostics = { navController.navigate("diagnostics") },
            )
        }
        composable("diagnostics") {
            DiagnosticsScreen(onBack = { navController.popBackStack() })
        }
    }
}

private fun androidx.navigation.NavHostController.navigateTopLevel(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
