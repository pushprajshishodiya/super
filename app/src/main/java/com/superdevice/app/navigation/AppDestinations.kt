package com.superdevice.app.navigation

import com.superdevice.audio.AudioFeature
import com.superdevice.automation.AutomationFeature
import com.superdevice.calling.CallingFeature
import com.superdevice.camera.CameraFeature
import com.superdevice.clipboard.ClipboardFeature
import com.superdevice.continuity.ContinuityFeature
import com.superdevice.core.common.navigation.TopLevelDestination
import com.superdevice.dashboard.DashboardFeature
import com.superdevice.fileexplorer.FileExplorerFeature
import com.superdevice.filetransfer.FileTransferFeature
import com.superdevice.gallery.GalleryFeature
import com.superdevice.hotspot.HotspotFeature
import com.superdevice.keyboardmouse.KeyboardMouseFeature
import com.superdevice.notifications.NotificationsFeature
import com.superdevice.pairing.PairingFeature
import com.superdevice.presence.PresenceFeature
import com.superdevice.remotecontrol.RemoteControlFeature
import com.superdevice.screenmirroring.ScreenMirroringFeature
import com.superdevice.sms.SmsFeature

/**
 * Single source of truth for every top-level destination in the app,
 * assembled from each feature module's public *Feature object. This is
 * the only file in the whole project that depends on all 18 feature
 * modules at once -- exactly the fan-in point Clean Architecture calls for.
 *
 * Dashboard is listed first and is the app's start destination.
 */
val topLevelDestinations: List<TopLevelDestination> = listOf(
    DashboardFeature.destination,
    PairingFeature.destination,
    ClipboardFeature.destination,
    FileTransferFeature.destination,
    NotificationsFeature.destination,
    ScreenMirroringFeature.destination,
    RemoteControlFeature.destination,
    GalleryFeature.destination,
    FileExplorerFeature.destination,
    ContinuityFeature.destination,
    AudioFeature.destination,
    CallingFeature.destination,
    SmsFeature.destination,
    CameraFeature.destination,
    KeyboardMouseFeature.destination,
    PresenceFeature.destination,
    AutomationFeature.destination,
    HotspotFeature.destination,
)
