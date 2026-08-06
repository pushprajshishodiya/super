package com.superdevice.automation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavController
import androidx.navigation.compose.composable

fun NavGraphBuilder.automationGraph(navController: NavController) {
    composable(AutomationFeature.ROUTE) {
        AutomationRoute(onBack = { navController.popBackStack() })
    }
}
