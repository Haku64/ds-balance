package io.github.haku64.dsbalance.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.github.haku64.dsbalance.R
import io.github.haku64.dsbalance.ui.home.HomeScreen
import io.github.haku64.dsbalance.ui.keys.AddKeyScreen
import io.github.haku64.dsbalance.ui.keys.KeysScreen
import io.github.haku64.dsbalance.ui.settings.DisclaimerScreen
import io.github.haku64.dsbalance.ui.settings.LicensesScreen
import io.github.haku64.dsbalance.ui.settings.PrivacyScreen
import io.github.haku64.dsbalance.ui.settings.SettingsScreen

object Routes {
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val KEYS = "keys"
    const val ADD_KEY = "keys/add"
    const val PRIVACY = "about/privacy"
    const val DISCLAIMER = "about/disclaimer"
    const val LICENSES = "about/licenses"
}

@Composable
fun DSBalanceRoot() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute == Routes.HOME || currentRoute == Routes.SETTINGS

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                AppBottomBar(currentRoute = currentRoute, navController = navController)
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    onAddKey = { navController.navigate(Routes.ADD_KEY) },
                    onManageKeys = { navController.navigate(Routes.KEYS) },
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    onManageKeys = { navController.navigate(Routes.KEYS) },
                    onPrivacy = { navController.navigate(Routes.PRIVACY) },
                    onDisclaimer = { navController.navigate(Routes.DISCLAIMER) },
                    onLicenses = { navController.navigate(Routes.LICENSES) },
                )
            }
            composable(Routes.KEYS) {
                KeysScreen(
                    onBack = { navController.popBackStack() },
                    onAddKey = { navController.navigate(Routes.ADD_KEY) },
                )
            }
            composable(Routes.ADD_KEY) {
                AddKeyScreen(
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                )
            }
            composable(Routes.PRIVACY) {
                PrivacyScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.DISCLAIMER) {
                DisclaimerScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.LICENSES) {
                LicensesScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}

@Composable
private fun AppBottomBar(currentRoute: String?, navController: NavHostController) {
    NavigationBar {
        NavigationBarItem(
            selected = currentRoute == Routes.HOME,
            onClick = { navController.navigateToTab(Routes.HOME) },
            icon = {
                Icon(painterResource(R.drawable.ic_home), contentDescription = "余额")
            },
            label = { Text("余额") },
        )
        NavigationBarItem(
            selected = currentRoute == Routes.SETTINGS,
            onClick = { navController.navigateToTab(Routes.SETTINGS) },
            icon = {
                Icon(painterResource(R.drawable.ic_settings), contentDescription = "设置")
            },
            label = { Text("设置") },
        )
    }
}

private fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
