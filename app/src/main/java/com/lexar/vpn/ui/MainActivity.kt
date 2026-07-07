package com.lexar.vpn.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.lexar.vpn.ui.addserver.AddServerScreen
import com.lexar.vpn.ui.main.MainScreen
import com.lexar.vpn.ui.main.MainViewModel
import com.lexar.vpn.ui.servers.ServersScreen
import com.lexar.vpn.ui.settings.SettingsScreen
import com.lexar.vpn.ui.splash.SplashScreen
import com.lexar.vpn.ui.theme.LexarVpnTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LexarVpnTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    LexarVpnNavigation()
                }
            }
        }
    }
}

@Composable
fun LexarVpnNavigation() {
    val navController = rememberNavController()
    val mainViewModel: MainViewModel = hiltViewModel()
    val showSplash by mainViewModel.showSplash.collectAsState()

    if (showSplash) {
        SplashScreen(onSplashComplete = { mainViewModel.onSplashComplete() })
    } else {
        NavHost(
            navController = navController,
            startDestination = "main"
        ) {
            composable("main") {
                MainScreen(
                    onNavigateToServers = { navController.navigate("servers") },
                    onNavigateToSettings = { navController.navigate("settings") },
                    viewModel = mainViewModel
                )
            }

            composable("servers") {
                ServersScreen(
                    onNavigateToAddServer = { navController.navigate("add_server") },
                    onSelectServer = { configId ->
                        mainViewModel.selectConfig(configId)
                        navController.popBackStack()
                    }
                )
            }

            composable("add_server") {
                AddServerScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable("settings") {
                SettingsScreen()
            }
        }
    }
}
