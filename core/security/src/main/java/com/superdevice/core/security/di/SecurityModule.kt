package com.superdevice.core.security.di

import com.superdevice.core.security.pairing.IdentitySigner
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SecurityModule {

    @Binds
    @Singleton
    abstract fun bindIdentitySigner(impl: KeystoreIdentitySigner): IdentitySigner
}
