package com.superdevice.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Root Application class. Annotating with @HiltAndroidApp generates the
 * top-level Hilt component that every module (core:* and feature:*) hangs
 * its own Hilt modules off of via @InstallIn(SingletonComponent::class).
 */
@HiltAndroidApp
class SuperDeviceApplication : Application()
