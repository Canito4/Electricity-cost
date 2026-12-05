package com.wattcoste.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Consultas sobre la tabla `appliances`. */
@Dao
interface ApplianceDao {
    /** Todos los aparatos, en orden de creación; se vuelve a emitir con cada cambio. */
    @Query("SELECT * FROM appliances ORDER BY createdAt ASC, id ASC")
    fun observeAll(): Flow<List<ApplianceEntity>>

    /** Un aparato por id (o `null`). */
    @Query("SELECT * FROM appliances WHERE id = :id")
    fun observe(id: Long): Flow<ApplianceEntity?>

    /** Inserta o actualiza. Devuelve el id insertado, o -1 si era una actualización. */
    @Upsert
    suspend fun upsert(entity: ApplianceEntity): Long

    @Query("DELETE FROM appliances WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM appliances")
    suspend fun deleteAll()

    @Insert
    suspend fun insertAll(entities: List<ApplianceEntity>)

    /** Borra todo e inserta [entities] en una única transacción (importación). */
    @Transaction
    suspend fun replaceAll(entities: List<ApplianceEntity>) {
        deleteAll()
        insertAll(entities)
    }
}
