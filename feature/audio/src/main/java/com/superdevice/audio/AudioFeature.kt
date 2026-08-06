package com.superdevice.audio

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import com.superdevice.core.common.navigation.FeatureApi
import com.superdevice.core.common.navigation.TopLevelDestination

/**
 * Public entry point for the Shared Audio feature. The :app module
 * depends on this object (and nothing else in this module) to register
 * the feature's destination + nav graph.
 */
object AudioFeature : FeatureApi {
    const val ROUTE = "audio"

    override val destination = TopLevelDestination(
        route = ROUTE,
        labelRes = R.string.feature_audio_label,
        icon = Icons.Filled.VolumeUp,
        requiredPermissions = listOf(android.Manifest.permission.MODIFY_AUDIO_SETTINGS),
    )
}
