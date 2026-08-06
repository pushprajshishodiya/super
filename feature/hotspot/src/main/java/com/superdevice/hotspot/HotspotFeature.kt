package com.superdevice.hotspot

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import com.superdevice.core.common.navigation.FeatureApi
import com.superdevice.core.common.navigation.TopLevelDestination

/**
 * Public entry point for the Shared Hotspot feature. The :app module
 * depends on this object (and nothing else in this module) to register
 * the feature's destination + nav graph.
 */
object HotspotFeature : FeatureApi {
    const val ROUTE = "hotspot"

    override val destination = TopLevelDestination(
        route = ROUTE,
        labelRes = R.string.feature_hotspot_label,
        icon = Icons.Filled.Wifi,
        requiredPermissions = listOf(),
    )
}
