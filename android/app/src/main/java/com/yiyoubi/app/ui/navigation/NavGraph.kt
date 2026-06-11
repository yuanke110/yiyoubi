package com.yiyoubi.app.ui.navigation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.yiyoubi.app.R
import com.yiyoubi.app.data.local.AppDatabase
import com.yiyoubi.app.ui.screens.ai.AIScreen
import com.yiyoubi.app.ui.screens.budget.BudgetScreen
import com.yiyoubi.app.ui.screens.home.HomeScreen
import com.yiyoubi.app.ui.screens.importdata.ImportScreen
import com.yiyoubi.app.ui.screens.profile.ProfileScreen
import com.yiyoubi.app.ui.screens.record.RecordScreen
import com.yiyoubi.app.ui.screens.reports.ReportsScreen
import com.yiyoubi.app.ui.screens.savings.SavingsScreen
import com.yiyoubi.app.ui.screens.smartrules.SmartRulesScreen
import com.yiyoubi.app.ui.screens.transactions.TransactionListScreen
import com.yiyoubi.app.ui.screens.transactiondetail.TransactionDetailScreen

data class BottomNavItem(val label: String, val icon: ImageVector, val screen: Screen)

val bottomNavItems = listOf(
    BottomNavItem("首页", Icons.Filled.Home, Screen.Home),
    BottomNavItem("记账", Icons.Filled.AddCircle, Screen.Record),
    BottomNavItem("报表", Icons.Filled.Assessment, Screen.Reports),
    BottomNavItem("AI", Icons.Filled.Psychology, Screen.AI),
    BottomNavItem("我的", Icons.Filled.Person, Screen.Profile),
)

val topLevelRoutes = bottomNavItems.map { it.screen.route }.toSet()

// Screens where the bottom navigation bar should be visible
private val bottomBarScreens = setOf(Screen.Home.route, Screen.Record.route, Screen.Reports.route, Screen.AI.route, Screen.Profile.route)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NavGraph(db: AppDatabase, modifier: Modifier = Modifier, darkMode: Boolean = false, onDarkModeChange: (Boolean) -> Unit = {}) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute in bottomBarScreens

    Box(modifier = modifier.fillMaxSize()) {
        // Background image
        Image(
            painter = painterResource(R.drawable.bg_app),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )

        // Semi-transparent overlay for readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White.copy(alpha = 0.50f))
        )

        Scaffold(
            bottomBar = { if (showBottomBar) AppBottomBar(navController) },
            containerColor = Color.Transparent,
        ) { innerPadding ->
            NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Screen.Home.route) { HomeScreen(db, navController) }
            composable(Screen.Record.route) {
                RecordScreen(
                    db = db,
                    onBack = { navController.popBackStack() },
                    onSuccess = { navController.navigate(Screen.Home.route) { popUpTo(Screen.Home.route) { inclusive = true } } },
                    onNavigateToAi = { navController.navigate(Screen.AI.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    } },
                )
            }
            composable(Screen.Reports.route) { ReportsScreen(db) }
            composable(Screen.AI.route) { AIScreen(db, navController) }
            composable(Screen.Profile.route) { ProfileScreen(db, navController, darkMode, onDarkModeChange) }
            composable(Screen.Import.route) { ImportScreen(db) { navController.popBackStack() } }
            composable(Screen.SmartRules.route) { SmartRulesScreen(db, navController) }
            composable(Screen.Budget.route) { BudgetScreen(db, navController) }
            composable(Screen.Savings.route) { SavingsScreen(db, navController) }
            composable(Screen.TransactionList.route) { TransactionListScreen(db, navController) }
            composable(Screen.TransactionDetail.route) { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id")?.toIntOrNull() ?: return@composable
                TransactionDetailScreen(db, id, navController)
            }
        }
    }
    }
}

@Composable
private fun AppBottomBar(navController: NavHostController) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    NavigationBar {
        bottomNavItems.forEach { item ->
            val selected = currentDestination?.hierarchy?.any { it.route == item.screen.route } == true
            NavigationBarItem(
                icon = { Icon(item.icon, contentDescription = item.label) },
                label = { Text(item.label, style = MaterialTheme.typography.labelSmall) },
                selected = selected,
                onClick = {
                    if (currentDestination?.route != item.screen.route) {
                        navController.navigate(item.screen.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
            )
        }
    }
}
