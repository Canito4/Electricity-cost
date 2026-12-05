package com.wattcoste.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * Base de datos Room de la app. Versión 1: aparatos y caché del PVPC.
 *
 * Si se cambia el esquema hay que subir [version] y añadir una migración; el esquema de cada
 * versión se exporta a `data/schemas/`.
 */
@Database(
    entities = [ApplianceEntity::class, PvpcPriceEntity::class],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class WattCosteDatabase : RoomDatabase() {
    abstract fun applianceDao(): ApplianceDao

    abstract fun pvpcDao(): PvpcDao

    companion object {
        const val NAME = "wattcoste.db"
    }
}
