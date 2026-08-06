package com.superdevice.continuity

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import com.superdevice.core.common.navigation.FeatureApi
import com.superdevice.core.common.navigation.TopLevelDestination

/**
 * Public entry point for the App Continuity feature. The :app module
 * depends on this object (and nothing else in this module) to register
 * the feature's destination + nav graph.
 */
object ContinuityFeature : FeatureApi {
    const val ROUTE = "continuity"

    override val destination = TopLevelDestination(
        route = ROUTE,
        labelRes = R.string.feature_continuity_label,
        icon = Icons.Filled.SyncAlt,
        requiredPermissions = listOf(),
    )
}
