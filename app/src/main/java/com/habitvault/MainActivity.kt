package com.habitvault

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.habitvault.presentation.common.theme.AppThemeChoice
import com.habitvault.presentation.common.theme.HabitVaultTheme
import com.habitvault.presentation.navigation.NavGraph
import com.habitvault.presentation.navigation.Screen
import com.habitvault.data.repository.UserPreferencesRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var userPreferencesRepository: UserPreferencesRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val selectedTheme by userPreferencesRepository.selectedTheme.collectAsState(
                initial = AppThemeChoice.EMERALD
            )
            val hasCompletedOnboarding by userPreferencesRepository.hasCompletedOnboarding.collectAsState(
                initial = true
            )
            
            HabitVaultTheme(themeChoice = selectedTheme) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    MainScreen(hasCompletedOnboarding = hasCompletedOnboarding)
                }
            }
        }
    }
}

@Composable
private fun MainScreen(hasCompletedOnboarding: Boolean) {
    val navController = rememberNavController()
    val screens = listOf(Screen.Home, Screen.Journal, Screen.Calendar, Screen.Goals, Screen.Stats)
    val currentDestination = navController.currentBackStackEntryAsState().value?.destination?.route

    val startDestination = if (hasCompletedOnboarding) Screen.Home.route else Screen.Onboarding.route
    val showBottomBar = currentDestination != Screen.Onboarding.route && 
            currentDestination != Screen.Settings.route && 
            (currentDestination?.startsWith("habit_detail") == false)

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    screens.forEach { screen ->
                        NavigationBarItem(
                            icon = {
                                when (screen) {
                                    Screen.Home -> Icon(Icons.Default.Home, contentDescription = "Home")
                                    Screen.Journal -> Icon(Icons.Default.MenuBook, contentDescription = "Journal")
                                    Screen.Calendar -> Icon(Icons.Default.CalendarMonth, contentDescription = "Calendar")
                                    Screen.Goals -> Icon(Icons.Default.EmojiEvents, contentDescription = "Goals")
                                    Screen.Stats -> Icon(Icons.Default.Analytics, contentDescription = "Stats")
                                    Screen.Settings -> Icon(Icons.Default.Settings, contentDescription = "Settings")
                                    Screen.Onboarding -> Icon(Icons.Default.Home, contentDescription = "Onboarding")
                                    is Screen.HabitDetail -> Icon(Icons.Default.Home, contentDescription = "Detail")
                                }
                            },
                            label = { Text(screen.label) },
                            selected = currentDestination == screen.route,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.startDestinationId) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavGraph(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(padding)
        )
    }
}
