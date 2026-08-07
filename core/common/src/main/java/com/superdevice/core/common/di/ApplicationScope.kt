package com.superdevice.core.common.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import javax.inject.Qualifier
import javax.inject.Singleton

/**
 * Marks the process-lifetime [CoroutineScope] below, as opposed to a
 * screen-lifetime `viewModelScope`. Used for work that must keep running
 * whether or not any particular screen is visible -- a transport's
 * socket read loop, a background sync service, and so on. Anything
 * launched here is responsible for its own cancellation (e.g. on
 * `disconnect()`); nothing cancels this scope itself except process death.
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope

@Module
@InstallIn(SingletonComponent::class)
object CoroutineScopeModule {

    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(dispatcherProvider: DispatcherProvider): CoroutineScope =
        CoroutineScope(SupervisorJob() + dispatcherProvider.default)
}
