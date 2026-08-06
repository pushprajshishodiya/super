package com.superdevice.sms

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import com.superdevice.core.common.navigation.FeatureApi
import com.superdevice.core.common.navigation.TopLevelDestination

/**
 * Public entry point for the SMS Sync feature. The :app module
 * depends on this object (and nothing else in this module) to register
 * the feature's destination + nav graph.
 */
object SmsFeature : FeatureApi {
    const val ROUTE = "sms"

    override val destination = TopLevelDestination(
        route = ROUTE,
        labelRes = R.string.feature_sms_label,
        icon = Icons.Filled.Sms,
        requiredPermissions = listOf(android.Manifest.permission.READ_SMS, android.Manifest.permission.SEND_SMS),
    )
}
