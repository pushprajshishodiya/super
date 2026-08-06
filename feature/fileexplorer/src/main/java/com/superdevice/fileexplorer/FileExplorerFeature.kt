package com.superdevice.fileexplorer

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import com.superdevice.core.common.navigation.FeatureApi
import com.superdevice.core.common.navigation.TopLevelDestination

/**
 * Public entry point for the File Explorer feature. The :app module
 * depends on this object (and nothing else in this module) to register
 * the feature's destination + nav graph.
 */
object FileExplorerFeature : FeatureApi {
    const val ROUTE = "fileexplorer"

    override val destination = TopLevelDestination(
        route = ROUTE,
        labelRes = R.string.feature_fileexplorer_label,
        icon = Icons.Filled.Folder,
        requiredPermissions = listOf(),
    )
}
