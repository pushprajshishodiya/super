package com.superdevice.audio

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavController
import androidx.navigation.compose.composable

fun NavGraphBuilder.audioGraph(navController: NavController) {
    composable(AudioFeature.ROUTE) {
        AudioRoute(onBack = { navController.popBackStack() })
    }
}
