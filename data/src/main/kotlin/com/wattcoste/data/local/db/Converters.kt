package com.wattcoste.data.local.db

import androidx.room.TypeConverter
import java.math.BigDecimal

/**
 * Conversores de tipos para Room: guarda [BigDecimal] como texto exacto (`toPlainString`).
 */
class Converters {
    @TypeConverter
    fun fromBigDecimal(value: BigDecimal?): String? = value?.toPlainString()

    @TypeConverter
    fun toBigDecimal(value: String?): BigDecimal? = value?.let(::BigDecimal)
}
