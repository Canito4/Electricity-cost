package com.wattcoste.ocr

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class TextRowsTest {
    @Test
    fun joinsColumnsOfTheSameRowFromLeftToRight() {
        // El OCR devuelve la tabla por columnas: primero los conceptos y después los precios.
        val pieces = listOf(
            TextPiece("Consumo Punta", left = 10, top = 100, bottom = 120),
            TextPiece("Consumo Valle", left = 10, top = 130, bottom = 150),
            TextPiece("0,0874 €/kWh", left = 400, top = 131, bottom = 151),
            TextPiece("0,1973 €/kWh", left = 400, top = 102, bottom = 122),
            TextPiece("52 kWh", left = 200, top = 99, bottom = 119),
        )

        assertThat(TextRows.join(pieces)).isEqualTo(
            "Consumo Punta 52 kWh 0,1973 €/kWh\nConsumo Valle 0,0874 €/kWh",
        )
    }

    @Test
    fun emptyInputGivesEmptyText() {
        assertThat(TextRows.join(emptyList())).isEmpty()
    }
}
