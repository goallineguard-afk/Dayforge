package com.habitvault.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.habitvault.presentation.calendar.CalendarScreen
import com.habitvault.presentation.goals.GoalsScreen
import com.habitvault.presentation.home.HomeScreen
import com.habitvault.presentation.journal.JournalScreen
import com.habitvault.presentation.stats.StatsScreen
import com.habitvault.presentation.settings.SettingsScreen

import com.habitvault.presentation.onboarding.OnboardingScreen

@Composable
fun NavGraph(
    navController: NavHostController,
    startDestination: String = Screen.Home.route,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable(Screen.Onboarding.route) {
            OnboardingScreen(
                onFinishOnboarding = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                    }
                }
            )
        }
        composable(Screen.Home.route) { 
            HomeScreen(
                onSettingsClick = { navController.navigate(Screen.Settings.route) },
                onHabitClick = { habitId -> navController.navigate("habit_detail/$habitId") }
            ) 
        }
        composable(Screen.Journal.route) { JournalScreen() }
        composable(Screen.Calendar.route) { CalendarScreen() }
        composable(Screen.Goals.route) { GoalsScreen() }
        composable(Screen.Stats.route) { StatsScreen() }
        composable(Screen.Settings.route) { SettingsScreen(onNavigateBack = { navController.popBackStack() }) }
        composable(
            route = Screen.HabitDetail.route,
            arguments = listOf(androidx.navigation.navArgument("habitId") { type = androidx.navigation.NavType.StringType })
        ) {
            com.habitvault.presentation.detail.HabitDetailScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}

sealed class Screen(val route: String, val label: String) {
    data object Onboarding : Screen("onboarding", "Onboarding")
    data object Home : Screen("home", "Home")
    data object Journal : Screen("journal", "Journal")
    data object Calendar : Screen("calendar", "Calendar")
    data object Goals : Screen("goals", "Goals")
    data object Stats : Screen("stats", "Stats")
    data object Settings : Screen("settings", "Settings")
    data class HabitDetail(val habitId: String) : Screen("habit_detail/$habitId", "Habit Detail") {
        companion object {
            const val route = "habit_detail/{habitId}"
        }
    }
}
