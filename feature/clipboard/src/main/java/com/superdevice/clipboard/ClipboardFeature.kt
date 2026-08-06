package com.superdevice.clipboard

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import com.superdevice.core.common.navigation.FeatureApi
import com.superdevice.core.common.navigation.TopLevelDestination

/**
 * Public entry point for the Clipboard Sync feature. The :app module
 * depends on this object (and nothing else in this module) to register
 * the feature's destination + nav graph.
 */
object ClipboardFeature : FeatureApi {
    const val ROUTE = "clipboard"

    override val destination = TopLevelDestination(
        route = ROUTE,
        labelRes = R.string.feature_clipboard_label,
        icon = Icons.Filled.ContentPaste,
        requiredPermissions = listOf(),
    )
}
