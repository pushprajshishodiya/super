package com.superdevice.calling

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import com.superdevice.core.common.navigation.FeatureApi
import com.superdevice.core.common.navigation.TopLevelDestination

/**
 * Public entry point for the Cross-Device Calling feature. The :app module
 * depends on this object (and nothing else in this module) to register
 * the feature's destination + nav graph.
 */
object CallingFeature : FeatureApi {
    const val ROUTE = "calling"

    override val destination = TopLevelDestination(
        route = ROUTE,
        labelRes = R.string.feature_calling_label,
        icon = Icons.Filled.Call,
        requiredPermissions = listOf(android.Manifest.permission.READ_PHONE_STATE, android.Manifest.permission.READ_CALL_LOG),
    )
}
