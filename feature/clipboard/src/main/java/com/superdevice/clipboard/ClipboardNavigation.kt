package com.superdevice.clipboard

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavController
import androidx.navigation.compose.composable

fun NavGraphBuilder.clipboardGraph(navController: NavController) {
    composable(ClipboardFeature.ROUTE) {
        ClipboardRoute(onBack = { navController.popBackStack() })
    }
}
