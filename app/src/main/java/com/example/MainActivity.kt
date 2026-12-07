package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.DataStoreHabitRepository
import com.example.ui.HabitViewModel
import com.example.ui.TimerNavigationEvent
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FocusTimerScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.theme.AdatyTheme

object AppRoutes {
    const val ROUTE_DASHBOARD = "dashboard"
    const val ROUTE_STATS = "stats"
    const val ROUTE_TIMER = "timer/{habitId}"

    fun timerRoute(habitId: String): String = "timer/$habitId"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT,
            ),
        )
        val repository = DataStoreHabitRepository(applicationContext)
        setContent {
            AdatyTheme {
                val habitViewModel: HabitViewModel = viewModel(
                    factory = HabitViewModel.Factory(repository),
                )
                AdatyApp(viewModel = habitViewModel)
            }
        }
    }
}

@Composable
fun AdatyApp(viewModel: HabitViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val dashboardState by viewModel.dashboardUiState.collectAsStateWithLifecycle()
    val timerState by viewModel.timerUiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.navigationEvents.collect { event ->
            when (event) {
                TimerNavigationEvent.CompletedAndClosed,
                TimerNavigationEvent.EarlyEndedAndClosed -> {
                    if (navController.currentDestination?.route?.startsWith("timer") == true) {
                        navController.popBackStack()
                    }
                }
            }
        }
    }

    val showTopLevelNav = currentRoute == AppRoutes.ROUTE_DASHBOARD ||
        currentRoute == AppRoutes.ROUTE_STATS

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (showTopLevelNav && !useNavigationRail) {
                    NavigationBar(
                        containerColor = com.example.ui.theme.WarmIvorySurface,
                        tonalElevation = 2.dp,
                    ) {
                        NavigationBarItem(
                            selected = currentRoute == AppRoutes.ROUTE_DASHBOARD,
                            onClick = {
                                navController.navigate(AppRoutes.ROUTE_DASHBOARD) {
                                    popUpTo(AppRoutes.ROUTE_DASHBOARD) { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == AppRoutes.ROUTE_DASHBOARD) {
                                        Icons.Rounded.CheckCircle
                                    } else {
                                        Icons.Outlined.CheckCircle
                                    },
                                    contentDescription = stringResource(R.string.nav_habits),
                                )
                            },
                            label = { Text(stringResource(R.string.nav_habits)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                indicatorColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier.testTag("nav_habits_tab"),
                        )
                        NavigationBarItem(
                            selected = currentRoute == AppRoutes.ROUTE_STATS,
                            onClick = {
                                navController.navigate(AppRoutes.ROUTE_STATS) {
                                    popUpTo(AppRoutes.ROUTE_DASHBOARD) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == AppRoutes.ROUTE_STATS) {
                                        Icons.Rounded.BarChart
                                    } else {
                                        Icons.Outlined.BarChart
                                    },
                                    contentDescription = stringResource(R.string.nav_stats),
                                )
                            },
                            label = { Text(stringResource(R.string.nav_stats)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                indicatorColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier.testTag("nav_stats_tab"),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (showTopLevelNav && useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        NavigationRailItem(
                            selected = currentRoute == AppRoutes.ROUTE_DASHBOARD,
                            onClick = {
                                navController.navigate(AppRoutes.ROUTE_DASHBOARD) {
                                    popUpTo(AppRoutes.ROUTE_DASHBOARD) { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = stringResource(R.string.nav_habits),
                                )
                            },
                            label = { Text(stringResource(R.string.nav_habits)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                indicatorColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                        NavigationRailItem(
                            selected = currentRoute == AppRoutes.ROUTE_STATS,
                            onClick = {
                                navController.navigate(AppRoutes.ROUTE_STATS) {
                                    popUpTo(AppRoutes.ROUTE_DASHBOARD) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.BarChart,
                                    contentDescription = stringResource(R.string.nav_stats),
                                )
                            },
                            label = { Text(stringResource(R.string.nav_stats)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                indicatorColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AppRoutes.ROUTE_DASHBOARD,
                    modifier = Modifier.weight(1f),
                ) {
                    composable(AppRoutes.ROUTE_DASHBOARD) {
                        DashboardScreen(
                            uiState = dashboardState,
                            onStartHabit = { habit ->
                                navController.navigate(AppRoutes.timerRoute(habit.id))
                            },
                            onOpenStats = {
                                navController.navigate(AppRoutes.ROUTE_STATS) {
                                    popUpTo(AppRoutes.ROUTE_DASHBOARD) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onAddCustomHabit = { title, category, durationMinutes ->
                                viewModel.addCustomHabit(title, category, durationMinutes)
                            },
                            onAdjustHabitCount = { habitId, delta ->
                                viewModel.adjustHabitCount(habitId, delta)
                            },
                            onUpdateHabitDuration = { habitId, durationMinutes ->
                                viewModel.updateHabitDuration(habitId, durationMinutes)
                            },
                            onRemoveHabit = { habitId ->
                                viewModel.removeHabit(habitId)
                            },
                            onRestoreDefaultHabits = {
                                viewModel.restoreDefaultHabits()
                            },
                        )
                    }

                    composable(
                        route = AppRoutes.ROUTE_TIMER,
                        arguments = listOf(navArgument("habitId") { type = NavType.StringType }),
                    ) { entry ->
                        val habitId = entry.arguments?.getString("habitId").orEmpty()
                        val habit = viewModel.findHabitById(habitId)
                            ?: dashboardState.primaryHabits.first().habit
                        FocusTimerScreen(
                            habit = habit,
                            timerState = timerState,
                            onAutoStart = { selectedHabit ->
                                viewModel.startFocusTimer(selectedHabit)
                            },
                            onEarlyEnd = {
                                viewModel.earlyEndTimer()
                            },
                        )
                    }

                    composable(AppRoutes.ROUTE_STATS) {
                        StatsScreen(
                            uiState = dashboardState,
                            onResetStats = { viewModel.resetAllAchievements() },
                        )
                    }
                }
            }
        }
    }
}
