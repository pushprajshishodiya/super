package com.superdevice.pairing

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavController
import androidx.navigation.compose.composable

fun NavGraphBuilder.pairingGraph(navController: NavController) {
    composable(PairingFeature.ROUTE) {
        PairingRoute(onBack = { navController.popBackStack() })
    }
}
