// ABOUTME: Defines the Room database and cache entities used for HouseLights structures, rooms, and lights.
// ABOUTME: Stores last-known provider data so the app can render recent state when live providers are unavailable.
package com.yikes.houselights.core.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "structures")
data class CachedStructureEntity(
    @PrimaryKey val id: String,
    val name: String,
)

@Entity(
    tableName = "rooms",
    indices = [
        Index(value = ["structureId"]),
    ],
)
data class CachedRoomEntity(
    @PrimaryKey val id: String,
    val structureId: String,
    val name: String,
)

@Entity(
    tableName = "lights",
    indices = [
        Index(value = ["structureId"]),
        Index(value = ["roomId"]),
    ],
)
data class CachedLightEntity(
    @PrimaryKey val id: String,
    val structureId: String,
    val roomId: String?,
    val name: String,
    val manufacturer: String?,
    val model: String?,
    val canOnOff: Boolean,
    val canDim: Boolean,
    val canColorTemperature: Boolean,
    val canColor: Boolean,
    val minColorTemperatureKelvin: Int?,
    val maxColorTemperatureKelvin: Int?,
    val isOn: Boolean?,
    val brightnessPercent: Int?,
    val colorTemperatureKelvin: Int?,
    val hue: Float?,
    val saturation: Float?,
    val connectivity: String,
    val lastUpdatedEpochMs: Long?,
)

@Dao
interface StructureDao {
    @Query("SELECT * FROM structures ORDER BY name")
    fun observeAll(): Flow<List<CachedStructureEntity>>

    @Upsert
    suspend fun upsertAll(structures: List<CachedStructureEntity>)

    @Query("DELETE FROM structures")
    suspend fun deleteAll()
}

@Dao
interface RoomDao {
    @Query("SELECT * FROM rooms WHERE structureId = :structureId ORDER BY name")
    fun observeByStructure(structureId: String): Flow<List<CachedRoomEntity>>

    @Upsert
    suspend fun upsertAll(rooms: List<CachedRoomEntity>)

    @Query("DELETE FROM rooms WHERE structureId = :structureId")
    suspend fun deleteByStructure(structureId: String)
}

@Dao
interface LightDao {
    @Query(
        """
        SELECT * FROM lights
        WHERE structureId = :structureId
        ORDER BY name
        """,
    )
    fun observeByStructure(structureId: String): Flow<List<CachedLightEntity>>

    @Query(
        """
        SELECT * FROM lights
        WHERE structureId = :structureId AND roomId = :roomId
        ORDER BY name
        """,
    )
    fun observeByRoom(
        structureId: String,
        roomId: String,
    ): Flow<List<CachedLightEntity>>

    @Query("SELECT * FROM lights WHERE id = :lightId")
    fun observeById(lightId: String): Flow<CachedLightEntity?>

    @Upsert
    suspend fun upsert(light: CachedLightEntity)

    @Upsert
    suspend fun upsertAll(lights: List<CachedLightEntity>)

    @Query("DELETE FROM lights WHERE structureId = :structureId")
    suspend fun deleteByStructure(structureId: String)
}

@Database(
    entities = [
        CachedStructureEntity::class,
        CachedRoomEntity::class,
        CachedLightEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class HouseLightsDatabase : RoomDatabase() {
    abstract fun structureDao(): StructureDao
    abstract fun roomDao(): RoomDao
    abstract fun lightDao(): LightDao
}
