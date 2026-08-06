package com.superdevice.automation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import com.superdevice.core.common.navigation.FeatureApi
import com.superdevice.core.common.navigation.TopLevelDestination

/**
 * Public entry point for the Automation feature. The :app module
 * depends on this object (and nothing else in this module) to register
 * the feature's destination + nav graph.
 */
object AutomationFeature : FeatureApi {
    const val ROUTE = "automation"

    override val destination = TopLevelDestination(
        route = ROUTE,
        labelRes = R.string.feature_automation_label,
        icon = Icons.Filled.AutoAwesome,
        requiredPermissions = listOf(),
    )
}
