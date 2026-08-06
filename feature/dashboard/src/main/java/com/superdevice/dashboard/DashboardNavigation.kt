package com.superdevice.dashboard

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavController
import androidx.navigation.compose.composable

fun NavGraphBuilder.dashboardGraph(navController: NavController) {
    composable(DashboardFeature.ROUTE) {
        DashboardRoute()
    }
}
