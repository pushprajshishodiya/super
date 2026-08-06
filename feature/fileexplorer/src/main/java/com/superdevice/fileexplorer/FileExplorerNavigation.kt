package com.superdevice.fileexplorer

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavController
import androidx.navigation.compose.composable

fun NavGraphBuilder.fileexplorerGraph(navController: NavController) {
    composable(FileExplorerFeature.ROUTE) {
        FileExplorerRoute(onBack = { navController.popBackStack() })
    }
}
