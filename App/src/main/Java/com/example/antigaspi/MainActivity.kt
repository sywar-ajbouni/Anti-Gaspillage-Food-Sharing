package com.example.antigaspi

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 26)
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(NotificationChannel("ag", "Anti-Gaspillage", NotificationManager.IMPORTANCE_HIGH))
        if (Build.VERSION.SDK_INT >= 33)
            registerForActivityResult(ActivityResultContracts.RequestPermission()) {}.launch(Manifest.permission.POST_NOTIFICATIONS)

        setContent {
            val vm: AppVM = viewModel()
            val dark = when (vm.themeMode) { "dark" -> true; "light" -> false; else -> isSystemInDarkTheme() }
            AppTheme(dark) {
                val nav = rememberNavController()
                NavHost(nav, startDestination = if (vm.isLogged) "home" else "auth") {
                    composable("auth") { AuthScreen(vm) { nav.navigate("home") { popUpTo("auth") { inclusive = true } } } }
                    composable("home") { HomeScreen(vm, nav) }
                    composable("offer/{id}") { OfferEditScreen(vm, nav, it.arguments?.getString("id") ?: "new") }
                    composable("profile") { ProfileScreen(vm, nav) { nav.navigate("auth") { popUpTo(0) } } }
                }
            }
        }
    }
}
