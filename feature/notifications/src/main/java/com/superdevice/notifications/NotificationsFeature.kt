package com.superdevice.notifications

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import com.superdevice.core.common.navigation.FeatureApi
import com.superdevice.core.common.navigation.TopLevelDestination

/**
 * Public entry point for the Notifications feature. The :app module
 * depends on this object (and nothing else in this module) to register
 * the feature's destination + nav graph.
 */
object NotificationsFeature : FeatureApi {
    const val ROUTE = "notifications"

    override val destination = TopLevelDestination(
        route = ROUTE,
        labelRes = R.string.feature_notifications_label,
        icon = Icons.Filled.Notifications,
        requiredPermissions = listOf(android.Manifest.permission.POST_NOTIFICATIONS),
    )
}
