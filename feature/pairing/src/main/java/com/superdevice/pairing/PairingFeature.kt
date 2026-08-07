package com.superdevice.pairing

import android.Manifest
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import com.superdevice.core.common.navigation.FeatureApi
import com.superdevice.core.common.navigation.TopLevelDestination

/**
 * Public entry point for the Device Pairing feature. The :app module
 * depends on this object (and nothing else in this module) to register
 * the feature's destination + nav graph.
 */
object PairingFeature : FeatureApi {
    const val ROUTE = "pairing"

    override val destination = TopLevelDestination(
        route = ROUTE,
        labelRes = R.string.feature_pairing_label,
        icon = Icons.Filled.Link,
        requiredPermissions = listOf(Manifest.permission.CAMERA),
    )
}
