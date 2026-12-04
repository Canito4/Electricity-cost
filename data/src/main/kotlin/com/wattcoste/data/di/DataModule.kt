package com.wattcoste.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.wattcoste.data.local.db.ApplianceDao
import com.wattcoste.data.local.db.PvpcDao
import com.wattcoste.data.local.db.WattCosteDatabase
import com.wattcoste.data.local.prefs.DataStoreSettingsRepository
import com.wattcoste.data.repository.RoomApplianceRepository
import com.wattcoste.domain.repository.ApplianceRepository
import com.wattcoste.domain.repository.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

/**
 * Proporciona la base de datos, DataStore y el reloj. Los tests pueden sustituir este módulo
 * (con `@TestInstallIn`) para usar una base de datos en memoria.
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): WattCosteDatabase =
        Room.databaseBuilder(context, WattCosteDatabase::class.java, WattCosteDatabase.NAME).build()

    @Provides
    fun provideApplianceDao(db: WattCosteDatabase): ApplianceDao = db.applianceDao()

    @Provides
    fun providePvpcDao(db: WattCosteDatabase): PvpcDao = db.pvpcDao()

    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("settings") }

    @Provides
    fun provideClock(): Clock = Clock.systemDefaultZone()
}

/** Asocia cada interfaz de repositorio del dominio con su implementación. */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    abstract fun bindApplianceRepository(impl: RoomApplianceRepository): ApplianceRepository

    @Binds
    abstract fun bindSettingsRepository(impl: DataStoreSettingsRepository): SettingsRepository
}
