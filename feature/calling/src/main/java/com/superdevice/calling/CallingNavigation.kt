package com.superdevice.calling

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavController
import androidx.navigation.compose.composable

fun NavGraphBuilder.callingGraph(navController: NavController) {
    composable(CallingFeature.ROUTE) {
        CallingRoute(onBack = { navController.popBackStack() })
    }
}
