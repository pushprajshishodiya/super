package com.superdevice.hotspot

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavController
import androidx.navigation.compose.composable

fun NavGraphBuilder.hotspotGraph(navController: NavController) {
    composable(HotspotFeature.ROUTE) {
        HotspotRoute(onBack = { navController.popBackStack() })
    }
}
