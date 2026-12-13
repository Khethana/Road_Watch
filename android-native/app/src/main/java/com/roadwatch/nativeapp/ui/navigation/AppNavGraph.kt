package com.roadwatch.nativeapp.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.height
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.roadwatch.nativeapp.ui.auth.AuthState
import com.roadwatch.nativeapp.ui.auth.AuthViewModel
import com.roadwatch.nativeapp.ui.auth.LoginScreen
import com.roadwatch.nativeapp.ui.auth.RegisterScreen
import com.roadwatch.nativeapp.ui.main.MainScreen
@Composable
fun AppNavGraph(
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val authState by authViewModel.authState.collectAsState()

    when (val state = authState) {
        is AuthState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                androidx.compose.foundation.layout.Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = com.roadwatch.nativeapp.ui.theme.RoadWatchTheme.colors.primary)
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(16.dp))
                    androidx.compose.material3.Text(
                        "Connecting to Firebase...",
                        color = com.roadwatch.nativeapp.ui.theme.RoadWatchTheme.colors.textPrimary
                    )
                }
            }
        }
        is AuthState.Unauthenticated -> {
            NavHost(navController = navController, startDestination = "login") {
                composable("login") {
                    LoginScreen(
                        viewModel = authViewModel,
                        onNavigateToRegister = { navController.navigate("register") }
                    )
                }
                composable("register") {
                    RegisterScreen(
                        viewModel = authViewModel,
                        onNavigateToLogin = { navController.popBackStack() }
                    )
                }
            }
        }
        is AuthState.Authenticated -> {
            MainScreen(user = state.user, onLogout = { authViewModel.logout() })
        }
        is AuthState.Error -> {
            // Can show a global error state here if needed
        }
    }
}
