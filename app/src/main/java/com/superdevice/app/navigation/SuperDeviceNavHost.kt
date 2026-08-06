package com.superdevice.app.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import com.superdevice.audio.audioGraph
import com.superdevice.automation.automationGraph
import com.superdevice.calling.callingGraph
import com.superdevice.camera.cameraGraph
import com.superdevice.clipboard.clipboardGraph
import com.superdevice.continuity.continuityGraph
import com.superdevice.dashboard.DashboardFeature
import com.superdevice.dashboard.dashboardGraph
import com.superdevice.fileexplorer.fileexplorerGraph
import com.superdevice.filetransfer.filetransferGraph
import com.superdevice.gallery.galleryGraph
import com.superdevice.hotspot.hotspotGraph
import com.superdevice.keyboardmouse.keyboardmouseGraph
import com.superdevice.notifications.notificationsGraph
import com.superdevice.pairing.pairingGraph
import com.superdevice.presence.presenceGraph
import com.superdevice.remotecontrol.remotecontrolGraph
import com.superdevice.screenmirroring.screenmirroringGraph
import com.superdevice.sms.smsGraph

/**
 * Registers every feature module's nav graph onto one NavHost. Adding a
 * new feature module means adding one line here plus one line in
 * [topLevelDestinations] -- nothing else in :app needs to change.
 */
@Composable
fun SuperDeviceNavHost(navController: NavHostController) {
    NavHost(
        navController = navController,
        startDestination = DashboardFeature.ROUTE,
    ) {
        dashboardGraph(navController)
        pairingGraph(navController)
        clipboardGraph(navController)
        filetransferGraph(navController)
        notificationsGraph(navController)
        screenmirroringGraph(navController)
        remotecontrolGraph(navController)
        galleryGraph(navController)
        fileexplorerGraph(navController)
        continuityGraph(navController)
        audioGraph(navController)
        callingGraph(navController)
        smsGraph(navController)
        cameraGraph(navController)
        keyboardmouseGraph(navController)
        presenceGraph(navController)
        automationGraph(navController)
        hotspotGraph(navController)
    }
}
