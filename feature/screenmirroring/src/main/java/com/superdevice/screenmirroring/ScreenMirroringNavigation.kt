package com.superdevice.screenmirroring

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavController
import androidx.navigation.compose.composable

fun NavGraphBuilder.screenmirroringGraph(navController: NavController) {
    composable(ScreenMirroringFeature.ROUTE) {
        ScreenMirroringRoute(onBack = { navController.popBackStack() })
    }
}
