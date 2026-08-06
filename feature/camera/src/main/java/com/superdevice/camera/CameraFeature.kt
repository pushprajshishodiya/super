package com.superdevice.camera

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import com.superdevice.core.common.navigation.FeatureApi
import com.superdevice.core.common.navigation.TopLevelDestination

/**
 * Public entry point for the Shared Camera feature. The :app module
 * depends on this object (and nothing else in this module) to register
 * the feature's destination + nav graph.
 */
object CameraFeature : FeatureApi {
    const val ROUTE = "camera"

    override val destination = TopLevelDestination(
        route = ROUTE,
        labelRes = R.string.feature_camera_label,
        icon = Icons.Filled.CameraAlt,
        requiredPermissions = listOf(android.Manifest.permission.CAMERA),
    )
}
