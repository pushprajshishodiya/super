package com.superdevice.core.network.di

import com.superdevice.core.network.transport.BluetoothLeTransport
import com.superdevice.core.network.transport.BluetoothLeTransportQualifier
import com.superdevice.core.network.transport.LanMdnsTransport
import com.superdevice.core.network.transport.LanMdnsTransportQualifier
import com.superdevice.core.network.transport.NearbyConnectionsTransport
import com.superdevice.core.network.transport.NearbyConnectionsTransportQualifier
import com.superdevice.core.network.transport.PeerTransport
import com.superdevice.core.network.transport.WifiDirectTransportQualifier
import com.superdevice.core.network.transport.wifidirect.WifiDirectTransport
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class NetworkModule {

    @Binds
    @Singleton
    @BluetoothLeTransportQualifier
    abstract fun bindBluetoothLeTransport(impl: BluetoothLeTransport): PeerTransport

    @Binds
    @Singleton
    @WifiDirectTransportQualifier
    abstract fun bindWifiDirectTransport(impl: WifiDirectTransport): PeerTransport

    @Binds
    @Singleton
    @LanMdnsTransportQualifier
    abstract fun bindLanMdnsTransport(impl: LanMdnsTransport): PeerTransport

    @Binds
    @Singleton
    @NearbyConnectionsTransportQualifier
    abstract fun bindNearbyConnectionsTransport(impl: NearbyConnectionsTransport): PeerTransport
}
