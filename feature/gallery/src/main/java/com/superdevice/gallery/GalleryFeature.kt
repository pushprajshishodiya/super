package com.superdevice.gallery

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import com.superdevice.core.common.navigation.FeatureApi
import com.superdevice.core.common.navigation.TopLevelDestination

/**
 * Public entry point for the Shared Gallery feature. The :app module
 * depends on this object (and nothing else in this module) to register
 * the feature's destination + nav graph.
 */
object GalleryFeature : FeatureApi {
    const val ROUTE = "gallery"

    override val destination = TopLevelDestination(
        route = ROUTE,
        labelRes = R.string.feature_gallery_label,
        icon = Icons.Filled.PhotoLibrary,
        requiredPermissions = listOf(android.Manifest.permission.READ_MEDIA_IMAGES),
    )
}
