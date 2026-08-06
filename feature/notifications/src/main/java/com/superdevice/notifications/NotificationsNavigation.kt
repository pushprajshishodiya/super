package com.superdevice.notifications

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavController
import androidx.navigation.compose.composable

fun NavGraphBuilder.notificationsGraph(navController: NavController) {
    composable(NotificationsFeature.ROUTE) {
        NotificationsRoute(onBack = { navController.popBackStack() })
    }
}
