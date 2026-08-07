package com.superdevice.screenmirroring

import android.app.Service
import android.content.Intent
import android.os.IBinder

/**
 * Foreground service (`foregroundServiceType="mediaProjection"` in the
 * app manifest) that will host the actual MediaProjection capture
 * session once screen mirroring is implemented for real -- see the
 * top-level README's "what's real vs. stubbed" table.
 *
 * Declared and implemented as a minimal stub now (rather than left
 * manifest-only) so the class Android's manifest merger expects
 * actually exists -- a manifest `<service>` entry pointing at a
 * nonexistent class fails Android Lint's MissingClass check and blocks
 * release builds, even though it's harmless at runtime until something
 * actually starts this service.
 *
 * Real implementation should, roughly:
 * 1. Receive the `Intent`/result code from `MediaProjectionManager`'s
 *    permission request (captured by whatever screen calls
 *    `startForegroundService` here).
 * 2. Call `startForeground()` with a visible notification -- required
 *    before creating the `MediaProjection`, per Android's foreground
 *    service rules for this type.
 * 3. Create a `VirtualDisplay` from the `MediaProjection` and feed
 *    frames into the WebRTC/hardware encoder pipeline described in
 *    `core/network/README.md`.
 */
class ScreenCaptureService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // TODO: implement real MediaProjection capture (see class KDoc).
        stopSelf()
        return START_NOT_STICKY
    }
}
