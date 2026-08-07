package com.superdevice.clipboard

import android.app.Service
import android.content.Intent
import android.os.IBinder

/**
 * Foreground service (`foregroundServiceType="dataSync"` in the app
 * manifest) that will host background clipboard sync once
 * feature:clipboard is implemented for real -- see the top-level
 * README's "what's real vs. stubbed" table.
 *
 * Declared and implemented as a minimal stub now (rather than left
 * manifest-only) so Android Lint's MissingClass check doesn't fail the
 * build -- see [com.superdevice.screenmirroring.ScreenCaptureService]'s
 * KDoc for the full rationale, which applies identically here.
 *
 * Real implementation should, roughly:
 * 1. Register a `ClipboardManager.OnPrimaryClipChangedListener` (this
 *    needs a foreground service on modern Android, since clipboard
 *    access from the background is otherwise restricted).
 * 2. On change, encrypt the clip contents with the active pairing
 *    session's key (`core:security`'s `AesGcmCipher`) and send it over
 *    the connected `PeerTransport`.
 * 3. Respect `UserPreferencesDataSource.clipboardAutoSyncEnabled` --
 *    don't sync if the user has turned auto-sync off.
 */
class ClipboardSyncService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // TODO: implement real clipboard observation + sync (see class KDoc).
        stopSelf()
        return START_NOT_STICKY
    }
}
