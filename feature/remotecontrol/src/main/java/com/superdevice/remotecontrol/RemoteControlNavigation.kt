package com.superdevice.remotecontrol

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavController
import androidx.navigation.compose.composable

fun NavGraphBuilder.remotecontrolGraph(navController: NavController) {
    composable(RemoteControlFeature.ROUTE) {
        RemoteControlRoute(onBack = { navController.popBackStack() })
    }
}
