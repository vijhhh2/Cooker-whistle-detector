package com.example.cookerwhistledetector

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable

enum class Screen {
    AUDIO_RECORDING,
    AUDIO_VISUALIZE
}

sealed class NavigationItem(val route: String) {
    object AudioRecording : NavigationItem(Screen.AUDIO_RECORDING.name)
    object AudioVisualize : NavigationItem(Screen.AUDIO_VISUALIZE.name)
}

@Composable
fun AppNavHost(
    context: Context,
    modifier: Modifier = Modifier,
    navController: NavHostController,
    startDestination: String = NavigationItem.AudioRecording.route
) {
    NavHost(
        navController = navController,
        modifier = modifier,
        startDestination = startDestination
    ) {
        composable(NavigationItem.AudioRecording.route) {
            AudioRecordingScreen(navController, context)
        }
        composable(NavigationItem.AudioVisualize.route) {
            AudioVisualizeScreen(navController, context)
        }
    }
}