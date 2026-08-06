package com.superdevice.presence

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavController
import androidx.navigation.compose.composable

fun NavGraphBuilder.presenceGraph(navController: NavController) {
    composable(PresenceFeature.ROUTE) {
        PresenceRoute(onBack = { navController.popBackStack() })
    }
}
