package com.example.elderlydialer.ui.navigation

sealed class Screen(val route: String) {
    data object MainPager : Screen("main_pager") // Pages 1, 2, 3
    data object Settings : Screen("settings")    // Page 4
    data object AdvancedSettings : Screen("advanced_settings")
    data object CallScreen : Screen("call_screen") // Page 5
}