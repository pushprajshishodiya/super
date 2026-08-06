package com.superdevice.keyboardmouse

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavController
import androidx.navigation.compose.composable

fun NavGraphBuilder.keyboardmouseGraph(navController: NavController) {
    composable(KeyboardMouseFeature.ROUTE) {
        KeyboardMouseRoute(onBack = { navController.popBackStack() })
    }
}
