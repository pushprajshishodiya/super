package com.superdevice.core.common.navigation

import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Describes a feature that wants a top-level entry in the app's navigation
 * drawer / nav-rail. Each feature module exposes exactly one of these as a
 * public `val` so the :app module can assemble the full destination list
 * without depending on any feature module's internals.
 *
 * Feature -> core:common (never the reverse). The :app module is the only
 * place that depends on every feature module, which is what lets each
 * feature be built, tested, and even Gradle-excluded independently.
 */
data class TopLevelDestination(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
    val requiredPermissions: List<String> = emptyList(),
)

/**
 * Implemented by each feature module's public API object
 * (e.g. `PairingFeature`, `DashboardFeature`) so :app can register the
 * feature's Compose nav graph and top-level destination in one call.
 */
interface FeatureApi {
    val destination: TopLevelDestination
}
