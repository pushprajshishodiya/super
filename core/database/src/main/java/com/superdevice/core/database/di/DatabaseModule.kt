package com.superdevice.core.database.di

import android.content.Context
import androidx.room.Room
import com.superdevice.core.database.AppDatabase
import com.superdevice.core.database.dao.TrustedDeviceDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private const val DB_NAME = "superdevice.db"

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, DB_NAME)
            // TODO: replace with SupportFactory(SQLiteDatabase.getBytes(passphrase))
            // from SQLCipher once core:security's Keystore-backed passphrase
            // generation lands, per the "encrypted at rest" requirement.
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideTrustedDeviceDao(database: AppDatabase): TrustedDeviceDao =
        database.trustedDeviceDao()
}
