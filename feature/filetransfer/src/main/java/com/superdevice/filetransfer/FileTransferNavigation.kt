package com.superdevice.filetransfer

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavController
import androidx.navigation.compose.composable

fun NavGraphBuilder.filetransferGraph(navController: NavController) {
    composable(FileTransferFeature.ROUTE) {
        FileTransferRoute(onBack = { navController.popBackStack() })
    }
}
