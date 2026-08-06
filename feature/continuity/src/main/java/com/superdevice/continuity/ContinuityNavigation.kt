package com.superdevice.continuity

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavController
import androidx.navigation.compose.composable

fun NavGraphBuilder.continuityGraph(navController: NavController) {
    composable(ContinuityFeature.ROUTE) {
        ContinuityRoute(onBack = { navController.popBackStack() })
    }
}
