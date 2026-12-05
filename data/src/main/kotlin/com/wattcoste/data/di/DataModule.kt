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
import com.wattcoste.data.remote.ReeApi
import com.wattcoste.data.repository.CachedPvpcRepository
import com.wattcoste.data.repository.RoomApplianceRepository
import com.wattcoste.domain.repository.ApplianceRepository
import com.wattcoste.domain.repository.PvpcRepository
import com.wattcoste.domain.repository.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import java.util.concurrent.TimeUnit
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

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

/** Cliente HTTP y Retrofit para la API de REE (solo se usa en la pantalla Mejor hora). */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun provideReeApi(): ReeApi {
        val json = Json { ignoreUnknownKeys = true }
        val client = OkHttpClient.Builder()
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
        return Retrofit.Builder()
            .baseUrl(ReeApi.BASE_URL)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(ReeApi::class.java)
    }

    private const val TIMEOUT_SECONDS = 15L
}

/** Asocia cada interfaz de repositorio del dominio con su implementación. */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    abstract fun bindApplianceRepository(impl: RoomApplianceRepository): ApplianceRepository

    @Binds
    abstract fun bindPvpcRepository(impl: CachedPvpcRepository): PvpcRepository

    @Binds
    abstract fun bindSettingsRepository(impl: DataStoreSettingsRepository): SettingsRepository
}
