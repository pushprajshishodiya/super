package com.superdevice.core.network.transport

import javax.inject.Qualifier

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class BluetoothLeTransportQualifier

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class WifiDirectTransportQualifier

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class LanMdnsTransportQualifier

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class NearbyConnectionsTransportQualifier
