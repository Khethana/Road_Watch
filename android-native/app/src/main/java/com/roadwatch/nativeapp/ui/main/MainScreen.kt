package com.roadwatch.nativeapp.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.roadwatch.nativeapp.data.model.User
import com.roadwatch.nativeapp.ui.admin.AdminScreen
import com.roadwatch.nativeapp.ui.analytics.AnalyticsScreen
import com.roadwatch.nativeapp.ui.dashboard.DashboardScreen
import com.roadwatch.nativeapp.ui.report.ReportScreen
import com.roadwatch.nativeapp.ui.theme.LocalThemeManager
import com.roadwatch.nativeapp.ui.theme.RoadWatchTheme
import kotlinx.coroutines.launch

sealed class Screen(val route: String, val title: String, val outlinedIcon: androidx.compose.ui.graphics.vector.ImageVector, val filledIcon: androidx.compose.ui.graphics.vector.ImageVector) {
    object Dashboard : Screen("dashboard", "Dashboard", Icons.Outlined.Dashboard, Icons.Filled.Dashboard)
    object Report : Screen("report", "Report", Icons.Outlined.AddCircleOutline, Icons.Filled.AddCircle)
    object Analytics : Screen("analytics", "Analytics", Icons.Outlined.BarChart, Icons.Filled.BarChart)
    object Admin : Screen("admin", "Admin", Icons.Outlined.Shield, Icons.Filled.Shield)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    user: User,
    onLogout: () -> Unit
) {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val themeManager = LocalThemeManager.current

    val items = mutableListOf(
        Screen.Dashboard,
        Screen.Report,
        Screen.Analytics
    )
    
    if (user.role == "admin") {
        items.add(Screen.Admin)
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(280.dp),
                drawerContainerColor = RoadWatchTheme.colors.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(RoadWatchTheme.colors.primary.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (user.avatar.isNotEmpty()) {
                                AsyncImage(
                                    model = user.avatar,
                                    contentDescription = "Avatar",
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = "User",
                                    tint = RoadWatchTheme.colors.primary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                text = user.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = RoadWatchTheme.colors.textPrimary
                            )
                            Text(
                                text = user.role.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() },
                                style = MaterialTheme.typography.bodySmall,
                                color = RoadWatchTheme.colors.textMuted
                            )
                        }
                    }
                }
                HorizontalDivider(color = RoadWatchTheme.colors.border)
                Spacer(modifier = Modifier.height(16.dp))
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Dark Mode",
                        style = MaterialTheme.typography.bodyLarge,
                        color = RoadWatchTheme.colors.textPrimary
                    )
                    Switch(
                        checked = themeManager.isDark.value,
                        onCheckedChange = { themeManager.toggleTheme() }
                    )
                }
                
                HorizontalDivider(color = RoadWatchTheme.colors.border)
                
                NavigationDrawerItem(
                    icon = { Icon(Icons.Outlined.Logout, contentDescription = "Log Out") },
                    label = { Text("Log Out") },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        onLogout()
                    },
                    colors = NavigationDrawerItemDefaults.colors(
                        unselectedIconColor = RoadWatchTheme.colors.danger,
                        unselectedTextColor = RoadWatchTheme.colors.danger
                    )
                )
            }
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(
                                imageVector = Icons.Filled.Menu,
                                contentDescription = "Menu",
                                tint = RoadWatchTheme.colors.textPrimary
                            )
                        }
                    },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(RoadWatchTheme.colors.primary)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Road Watch",
                                style = MaterialTheme.typography.titleLarge,
                                color = RoadWatchTheme.colors.textPrimary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = RoadWatchTheme.colors.surface
                    )
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = RoadWatchTheme.colors.surface,
                    modifier = Modifier.border(width = 1.dp, color = RoadWatchTheme.colors.border)
                ) {
                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val currentDestination = navBackStackEntry?.destination
                    
                    items.forEach { screen ->
                        val selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true
                        NavigationBarItem(
                            icon = {
                                Icon(
                                    imageVector = if (selected) screen.filledIcon else screen.outlinedIcon,
                                    contentDescription = screen.title
                                )
                            },
                            label = { Text(screen.title) },
                            selected = selected,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = RoadWatchTheme.colors.primary,
                                selectedTextColor = RoadWatchTheme.colors.primary,
                                unselectedIconColor = RoadWatchTheme.colors.textMuted,
                                unselectedTextColor = RoadWatchTheme.colors.textMuted,
                                indicatorColor = RoadWatchTheme.colors.primary.copy(alpha = 0.1f)
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            NavHost(navController, startDestination = Screen.Dashboard.route, Modifier.padding(innerPadding).fillMaxSize()) {
                composable(Screen.Dashboard.route) { DashboardScreen() }
                composable(Screen.Report.route) { ReportScreen() }
                composable(Screen.Analytics.route) { AnalyticsScreen() }
                composable(Screen.Admin.route) { 
                    if (user.role == "admin") AdminScreen() else DashboardScreen() 
                }
            }
        }
    }
}
