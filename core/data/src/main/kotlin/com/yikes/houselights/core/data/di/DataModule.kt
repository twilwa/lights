// ABOUTME: Provides Room, DataStore, and repository bindings for the HouseLights application graph.
// ABOUTME: Centralizes data-layer dependency wiring so feature code only depends on stable interfaces.
package com.yikes.houselights.core.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import com.yikes.houselights.core.data.local.HouseLightsDatabase
import com.yikes.houselights.core.data.repository.LightRepository
import com.yikes.houselights.core.data.repository.LightRepositoryImpl
import com.yikes.houselights.core.data.repository.ProviderStatusRepository
import com.yikes.houselights.core.data.repository.ProviderStatusRepositoryImpl
import com.yikes.houselights.core.data.repository.RoomRepository
import com.yikes.houselights.core.data.repository.RoomRepositoryImpl
import com.yikes.houselights.core.data.repository.SettingsRepository
import com.yikes.houselights.core.data.repository.SettingsRepositoryImpl
import com.yikes.houselights.core.data.repository.StructureRepository
import com.yikes.houselights.core.data.repository.StructureRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataStorageModule {
    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
    ): HouseLightsDatabase =
        Room.databaseBuilder(
            context,
            HouseLightsDatabase::class.java,
            "house-lights.db",
        ).build()

    @Provides
    @Singleton
    fun providePreferencesDataStore(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(
            produceFile = { context.preferencesDataStoreFile("house_lights_settings.preferences_pb") },
        )
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindSettingsRepository(
        repository: SettingsRepositoryImpl,
    ): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindProviderStatusRepository(
        repository: ProviderStatusRepositoryImpl,
    ): ProviderStatusRepository

    @Binds
    @Singleton
    abstract fun bindStructureRepository(
        repository: StructureRepositoryImpl,
    ): StructureRepository

    @Binds
    @Singleton
    abstract fun bindRoomRepository(
        repository: RoomRepositoryImpl,
    ): RoomRepository

    @Binds
    @Singleton
    abstract fun bindLightRepository(
        repository: LightRepositoryImpl,
    ): LightRepository
}
