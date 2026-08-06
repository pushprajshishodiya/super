package com.superdevice.camera

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavController
import androidx.navigation.compose.composable

fun NavGraphBuilder.cameraGraph(navController: NavController) {
    composable(CameraFeature.ROUTE) {
        CameraRoute(onBack = { navController.popBackStack() })
    }
}
