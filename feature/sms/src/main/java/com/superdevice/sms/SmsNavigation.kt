package com.superdevice.sms

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavController
import androidx.navigation.compose.composable

fun NavGraphBuilder.smsGraph(navController: NavController) {
    composable(SmsFeature.ROUTE) {
        SmsRoute(onBack = { navController.popBackStack() })
    }
}
