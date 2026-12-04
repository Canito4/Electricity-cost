package com.wattcoste

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import com.wattcoste.data.di.DatabaseModule
import com.wattcoste.data.local.db.ApplianceDao
import com.wattcoste.data.local.db.PvpcDao
import com.wattcoste.data.local.db.WattCosteDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import java.io.File
import java.time.Clock
import javax.inject.Singleton

/**
 * Sustituye [DatabaseModule] en los tests: base de datos en memoria y DataStore en un fichero
 * temporal nuevo, para que cada test empiece sin datos.
 */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [DatabaseModule::class])
object TestDatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): WattCosteDatabase =
        Room.inMemoryDatabaseBuilder(context, WattCosteDatabase::class.java).allowMainThreadQueries().build()

    @Provides
    fun provideApplianceDao(db: WattCosteDatabase): ApplianceDao = db.applianceDao()

    @Provides
    fun providePvpcDao(db: WattCosteDatabase): PvpcDao = db.pvpcDao()

    @Provides
    @Singleton
    fun provideDataStore(): DataStore<Preferences> = PreferenceDataStoreFactory.create {
        File.createTempFile("settings", ".preferences_pb").also { it.delete() }
    }

    @Provides
    fun provideClock(): Clock = Clock.systemUTC()
}
