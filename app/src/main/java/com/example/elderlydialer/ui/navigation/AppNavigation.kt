package com.example.elderlydialer.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.elderlydialer.ui.screens.MainPagerScreen
import com.example.elderlydialer.ui.screens.call.CallScreen
import com.example.elderlydialer.ui.screens.settings.SettingsScreen
import kotlinx.coroutines.delay
import com.example.elderlydialer.ui.screens.settings.AdvancedSettingsScreen

@Composable
fun AppNavigation(navController: NavHostController) {
    val mainViewModel: MainNavigationViewModel = hiltViewModel()
    val activeCall by mainViewModel.callManager.activeCall.collectAsState()

    LaunchedEffect(activeCall) {
        if (activeCall != null) {
            if (navController.currentDestination?.route != Screen.CallScreen.route) {
                navController.navigate(Screen.CallScreen.route) {
                    popUpTo(Screen.MainPager.route) { saveState = true }
                    launchSingleTop = true
                }
            }
        } else {
            // Add a small delay to prevent immediate navigation back
            // This helps with outgoing calls that transition quickly
            delay(500)
            if (navController.currentDestination?.route == Screen.CallScreen.route) {
                navController.popBackStack()
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = Screen.MainPager.route
    ) {
        composable(Screen.MainPager.route) {
            MainPagerScreen(
                onOpenSettings = {
                    navController.navigate(Screen.Settings.route)
                }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                onBack = {
                    navController.popBackStack()
                },
                onNavigateToAdvanced = {
                    navController.navigate("advanced_settings")
                }
            )
        }

        composable("advanced_settings") {
            AdvancedSettingsScreen(
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.CallScreen.route) {
            CallScreen()
        }
    }
}