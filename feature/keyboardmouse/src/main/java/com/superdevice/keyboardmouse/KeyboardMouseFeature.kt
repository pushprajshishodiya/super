package com.superdevice.keyboardmouse

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import com.superdevice.core.common.navigation.FeatureApi
import com.superdevice.core.common.navigation.TopLevelDestination

/**
 * Public entry point for the Keyboard & Mouse feature. The :app module
 * depends on this object (and nothing else in this module) to register
 * the feature's destination + nav graph.
 */
object KeyboardMouseFeature : FeatureApi {
    const val ROUTE = "keyboardmouse"

    override val destination = TopLevelDestination(
        route = ROUTE,
        labelRes = R.string.feature_keyboardmouse_label,
        icon = Icons.Filled.Keyboard,
        requiredPermissions = listOf(),
    )
}
