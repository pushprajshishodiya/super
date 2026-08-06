package com.superdevice.gallery

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavController
import androidx.navigation.compose.composable

fun NavGraphBuilder.galleryGraph(navController: NavController) {
    composable(GalleryFeature.ROUTE) {
        GalleryRoute(onBack = { navController.popBackStack() })
    }
}
