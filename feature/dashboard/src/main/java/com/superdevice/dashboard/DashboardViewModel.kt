package com.superdevice.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.superdevice.core.database.dao.TrustedDeviceDao
import com.superdevice.core.database.entity.TrustedDeviceEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * Unified Dashboard: lists every paired device with its last-known status.
 *
 * This is the one screen wired to a real data source (Room, via
 * TrustedDeviceDao) rather than a hardcoded placeholder, to prove the
 * full DI chain -- core:database -> Hilt -> ViewModel -> Compose -- works
 * end to end. Live battery/RAM/storage/online-state per device will come
 * from core:network's PeerTransport status channel once that's built out;
 * for now each row just reflects what's persisted from pairing.
 */
data class DeviceStatusUi(
    val deviceId: String,
    val displayName: String,
    val isTrusted: Boolean = true,
    val lastConnectedEpochMs: Long?,
)

data class DashboardUiState(
    val devices: List<DeviceStatusUi> = emptyList(),
    val statusLine: String = "Scaffold only — live status (battery/RAM/storage) not yet implemented",
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    trustedDeviceDao: TrustedDeviceDao,
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = trustedDeviceDao.observeAll()
        .map { devices -> DashboardUiState(devices = devices.map(TrustedDeviceEntity::toUi)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState())
}

private fun TrustedDeviceEntity.toUi() = DeviceStatusUi(
    deviceId = deviceId,
    displayName = displayName,
    lastConnectedEpochMs = lastConnectedEpochMs,
)
