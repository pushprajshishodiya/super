package com.superdevice.notifications

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Mirrors this device's notifications to paired devices once
 * feature:notifications is implemented for real -- see the top-level
 * README's "what's real vs. stubbed" table.
 *
 * Declared and implemented as a minimal stub now (rather than left
 * manifest-only) so Android Lint's MissingClass check doesn't fail the
 * build -- see [com.superdevice.screenmirroring.ScreenCaptureService]'s
 * KDoc for the full rationale, which applies identically here.
 *
 * Unlike a normal runtime permission, notification access can't be
 * requested via a system dialog -- the user has to manually enable it
 * for this app in Settings > Apps > Special app access > Notification
 * access. The real implementation should detect whether access is
 * granted (`NotificationManagerCompat.getEnabledListenerPackages`) and
 * guide the user there rather than assume this service is receiving
 * callbacks.
 *
 * Real implementation should, roughly:
 * 1. In [onNotificationPosted], filter by
 *    `UserPreferencesDataSource.notificationMirrorAppFilter`, then
 *    forward the notification's content to paired devices over an
 *    authenticated `PeerTransport` session.
 * 2. In [onNotificationRemoved], forward the dismissal so mirrored
 *    copies on other devices clear too.
 * 3. Support inline reply/dismiss actions being triggered *from* a
 *    paired device, replaying them back through this service's
 *    `NotificationManager` APIs.
 */
class SuperDeviceNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        // TODO: forward to paired devices (see class KDoc).
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        // TODO: forward dismissal to paired devices (see class KDoc).
    }
}
