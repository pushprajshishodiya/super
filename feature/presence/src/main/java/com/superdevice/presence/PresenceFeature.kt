package com.superdevice.presence

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import com.superdevice.core.common.navigation.FeatureApi
import com.superdevice.core.common.navigation.TopLevelDestination

/**
 * Public entry point for the Nearby Presence feature. The :app module
 * depends on this object (and nothing else in this module) to register
 * the feature's destination + nav graph.
 */
object PresenceFeature : FeatureApi {
    const val ROUTE = "presence"

    override val destination = TopLevelDestination(
        route = ROUTE,
        labelRes = R.string.feature_presence_label,
        icon = Icons.Filled.NearMe,
        requiredPermissions = listOf(android.Manifest.permission.BLUETOOTH_SCAN),
    )
}
