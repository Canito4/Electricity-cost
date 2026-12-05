package com.wattcoste.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

/** Consultas sobre la caché de precios PVPC. */
@Dao
interface PvpcDao {
    /** Precios guardados de un día, ordenados por hora. */
    @Query("SELECT * FROM pvpc_prices WHERE date = :date ORDER BY hour")
    suspend fun pricesFor(date: String): List<PvpcPriceEntity>

    /** Último día con precios guardados, o `null` si la caché está vacía. */
    @Query("SELECT MAX(date) FROM pvpc_prices")
    suspend fun latestDate(): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(prices: List<PvpcPriceEntity>)

    /** Borra los días anteriores a [date] para que la caché no crezca sin límite. */
    @Query("DELETE FROM pvpc_prices WHERE date < :date")
    suspend fun deleteOlderThan(date: String)
}
