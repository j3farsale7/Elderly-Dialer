package com.example.elderlydialer.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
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
fun AppNavigation(
    navController: NavHostController,
    navigateToCall: Boolean = false,
    onNavigateToCallConsumed: () -> Unit = {}
) {
    val mainViewModel: MainNavigationViewModel = hiltViewModel()
    val activeCall by mainViewModel.callManager.activeCall.collectAsState()

    // Handle Notification Deep Link
    LaunchedEffect(navigateToCall, activeCall) {
        if (navigateToCall && activeCall != null) {
            if (navController.currentDestination?.route != Screen.CallScreen.route) {
                navController.navigate(Screen.CallScreen.route) {
                    popUpTo(Screen.MainPager.route) { saveState = true }
                    launchSingleTop = true
                }
            }
            onNavigateToCallConsumed()
        }
    }

    // Existing active call observer
    LaunchedEffect(activeCall) {
        if (activeCall != null) {
            if (navController.currentDestination?.route != Screen.CallScreen.route) {
                navController.navigate(Screen.CallScreen.route) {
                    popUpTo(Screen.MainPager.route) { saveState = true }
                    launchSingleTop = true
                }
            }
        } else {
            delay(500)
            navController.popBackStack(Screen.CallScreen.route, inclusive = true)
        }
    }

    // Transitions: secondary screens slide in from the reading side; the call screen rises
    // from the bottom (it is "on top of everything"). Short (300ms) so the app feels quick.
    val dir = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1
    val duration = 300

    NavHost(
        navController = navController,
        startDestination = Screen.MainPager.route,
        enterTransition = {
            if (targetState.destination.route == Screen.CallScreen.route) {
                slideInVertically(tween(duration)) { it / 3 } + fadeIn(tween(duration))
            } else {
                slideInHorizontally(tween(duration)) { dir * it } + fadeIn(tween(duration))
            }
        },
        exitTransition = {
            if (targetState.destination.route == Screen.CallScreen.route) {
                fadeOut(tween(duration))
            } else {
                slideOutHorizontally(tween(duration)) { -dir * it / 4 } + fadeOut(tween(duration))
            }
        },
        popEnterTransition = {
            if (initialState.destination.route == Screen.CallScreen.route) {
                fadeIn(tween(duration))
            } else {
                slideInHorizontally(tween(duration)) { -dir * it / 4 } + fadeIn(tween(duration))
            }
        },
        popExitTransition = {
            if (initialState.destination.route == Screen.CallScreen.route) {
                slideOutVertically(tween(duration)) { it / 3 } + fadeOut(tween(duration))
            } else {
                slideOutHorizontally(tween(duration)) { dir * it } + fadeOut(tween(duration))
            }
        }
    ) {
        // WHITE SCREEN FIX:
        // A plain popBackStack() pops "whatever is on top". The old screen stays visible (and
        // clickable) during the ~0.7 s exit animation, so a second quick tap on its back arrow
        // popped the main screen too, leaving an empty NavHost = blank white screen that never
        // recovers. Every back action now pops only its *own* destination (a no-op if already
        // gone), and every forward action only fires from the screen that is actually current.
        composable(Screen.MainPager.route) {
            MainPagerScreen(
                onOpenSettings = {
                    navController.navigateFrom(Screen.MainPager.route, Screen.Settings.route)
                }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                onBack = {
                    navController.popBackStack(Screen.Settings.route, inclusive = true)
                },
                onNavigateToAdvanced = {
                    navController.navigateFrom(Screen.Settings.route, Screen.AdvancedSettings.route)
                }
            )
        }

        composable(Screen.AdvancedSettings.route) {
            AdvancedSettingsScreen(
                onBack = {
                    navController.popBackStack(Screen.AdvancedSettings.route, inclusive = true)
                }
            )
        }

        composable(Screen.CallScreen.route) {
            CallScreen()
        }
    }
}

/** Navigates only if [from] is really the current screen (ignores taps on a screen that is animating away). */
private fun NavHostController.navigateFrom(from: String, to: String) {
    if (currentDestination?.route == from) {
        navigate(to) { launchSingleTop = true }
    }
}
