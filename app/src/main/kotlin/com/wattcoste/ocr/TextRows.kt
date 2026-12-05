package com.wattcoste.ocr

/** Trozo de texto reconocido con su posición en la imagen (en píxeles). */
data class TextPiece(val text: String, val left: Int, val top: Int, val bottom: Int) {
    val centerY: Int get() = (top + bottom) / 2
    val height: Int get() = bottom - top
}

/**
 * Reconstruye las filas de una factura a partir de los trozos de texto del OCR.
 *
 * El OCR suele devolver cada columna de una tabla como un bloque aparte («Consumo punta», «52 kWh»,
 * «0,1973 €/kWh»...). Para que el concepto y su precio queden en la misma línea, se agrupan los
 * trozos cuyo centro vertical está a menos de media altura de línea y se ordenan de izquierda a
 * derecha.
 */
object TextRows {
    fun join(pieces: List<TextPiece>): String {
        val rows = mutableListOf<MutableList<TextPiece>>()
        pieces.sortedBy { it.centerY }.forEach { piece ->
            val row = rows.lastOrNull()
            val reference = row?.first()
            val tolerance = maxOf(reference?.height ?: 0, piece.height) / 2
            if (reference != null && piece.centerY - reference.centerY <= tolerance) {
                row.add(piece)
            } else {
                rows.add(mutableListOf(piece))
            }
        }
        return rows.joinToString("\n") { row -> row.sortedBy { it.left }.joinToString(" ") { it.text } }
    }
}
