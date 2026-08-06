package com.superdevice.screenmirroring

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import com.superdevice.core.common.navigation.FeatureApi
import com.superdevice.core.common.navigation.TopLevelDestination

/**
 * Public entry point for the Screen Mirroring feature. The :app module
 * depends on this object (and nothing else in this module) to register
 * the feature's destination + nav graph.
 */
object ScreenMirroringFeature : FeatureApi {
    const val ROUTE = "screenmirroring"

    override val destination = TopLevelDestination(
        route = ROUTE,
        labelRes = R.string.feature_screenmirroring_label,
        icon = Icons.Filled.ScreenShare,
        requiredPermissions = listOf(),
    )
}
