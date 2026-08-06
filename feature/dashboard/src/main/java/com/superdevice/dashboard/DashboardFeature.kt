package com.superdevice.dashboard

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import com.superdevice.core.common.navigation.FeatureApi
import com.superdevice.core.common.navigation.TopLevelDestination

/**
 * Public entry point for the Dashboard feature. The :app module
 * depends on this object (and nothing else in this module) to register
 * the feature's destination + nav graph.
 */
object DashboardFeature : FeatureApi {
    const val ROUTE = "dashboard"

    override val destination = TopLevelDestination(
        route = ROUTE,
        labelRes = R.string.feature_dashboard_label,
        icon = Icons.Filled.Devices,
        requiredPermissions = listOf(),
    )
}
