package com.superdevice.remotecontrol

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import com.superdevice.core.common.navigation.FeatureApi
import com.superdevice.core.common.navigation.TopLevelDestination

/**
 * Public entry point for the Remote Control feature. The :app module
 * depends on this object (and nothing else in this module) to register
 * the feature's destination + nav graph.
 */
object RemoteControlFeature : FeatureApi {
    const val ROUTE = "remotecontrol"

    override val destination = TopLevelDestination(
        route = ROUTE,
        labelRes = R.string.feature_remotecontrol_label,
        icon = Icons.Filled.SettingsRemote,
        requiredPermissions = listOf(),
    )
}
