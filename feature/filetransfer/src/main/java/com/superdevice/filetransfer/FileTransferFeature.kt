package com.superdevice.filetransfer

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import com.superdevice.core.common.navigation.FeatureApi
import com.superdevice.core.common.navigation.TopLevelDestination

/**
 * Public entry point for the File Transfer feature. The :app module
 * depends on this object (and nothing else in this module) to register
 * the feature's destination + nav graph.
 */
object FileTransferFeature : FeatureApi {
    const val ROUTE = "filetransfer"

    override val destination = TopLevelDestination(
        route = ROUTE,
        labelRes = R.string.feature_filetransfer_label,
        icon = Icons.Filled.SwapHoriz,
        requiredPermissions = listOf(android.Manifest.permission.READ_MEDIA_IMAGES),
    )
}
