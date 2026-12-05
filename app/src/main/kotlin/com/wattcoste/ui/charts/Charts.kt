package com.wattcoste.ui.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.math.BigDecimal
import java.math.MathContext

/*
 * Gráficos sencillos hechos con Compose (sin librerías externas):
 * - BarChart: barras horizontales con etiqueta y valor, la más barata resaltada.
 * - PieChart: gráfico circular (anillo) con leyenda.
 * Cada fila o porción lleva texto visible, así que el gráfico es legible con lector de pantalla.
 */

/**
 * Un valor del gráfico.
 *
 * @property label texto que identifica la barra o porción.
 * @property value valor numérico (no negativo).
 * @property formattedValue valor ya formateado para mostrar (p. ej. "87,50 €").
 */
data class ChartEntry(val label: String, val value: BigDecimal, val formattedValue: String)

/**
 * Barras horizontales proporcionales al valor.
 *
 * @param highlightIndices índices de las barras a resaltar (p. ej. la opción más barata).
 * @param highlightLabel texto que se añade a la barra resaltada (p. ej. "Más barato").
 */
@Composable
fun BarChart(
    entries: List<ChartEntry>,
    modifier: Modifier = Modifier,
    highlightIndices: Set<Int> = emptySet(),
    highlightLabel: String = "",
) {
    val max = entries.maxOfOrNull { it.value }?.takeIf { it.signum() > 0 } ?: BigDecimal.ONE
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        entries.forEachIndexed { index, entry ->
            val highlighted = index in highlightIndices
            val barColor = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
            val fraction = entry.value.divide(max, MathContext.DECIMAL64).toFloat().coerceIn(0f, 1f)
            val description = buildString {
                append(entry.label).append(": ").append(entry.formattedValue)
                if (highlighted && highlightLabel.isNotEmpty()) append(". ").append(highlightLabel)
            }
            Column(Modifier.semantics(mergeDescendants = true) { contentDescription = description }) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        if (highlighted &&
                            highlightLabel.isNotEmpty()
                        ) {
                            "${entry.label} · $highlightLabel"
                        } else {
                            entry.label
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Normal,
                    )
                    Text(
                        entry.formattedValue,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Normal,
                    )
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(20.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Box(
                        Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fraction)
                            .background(barColor),
                    )
                }
            }
        }
    }
}

/**
 * Gráfico circular en forma de anillo con leyenda.
 *
 * Muestra como máximo [maxSlices] porciones; el resto se agrupa en una porción "[othersLabel]".
 *
 * @param percentFormatter convierte un porcentaje (0-100) en texto.
 */
@Composable
fun PieChart(
    entries: List<ChartEntry>,
    othersLabel: String,
    percentFormatter: (BigDecimal) -> String,
    modifier: Modifier = Modifier,
    maxSlices: Int = 6,
) {
    val total = entries.fold(BigDecimal.ZERO) { acc, e -> acc + e.value }
    if (total.signum() == 0) return
    val sorted = entries.sortedByDescending { it.value }
    val slices = if (sorted.size <= maxSlices) {
        sorted
    } else {
        val rest = sorted.drop(maxSlices - 1)
        sorted.take(maxSlices - 1) + ChartEntry(
            othersLabel,
            rest.fold(BigDecimal.ZERO) { acc, e -> acc + e.value },
            "",
        )
    }
    val colors = pieColors()

    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        // El dibujo es decorativo: la leyenda de al lado tiene los mismos datos en texto.
        Canvas(Modifier.size(140.dp).padding(8.dp)) {
            val strokeWidth = size.minDimension * 0.28f
            val diameter = size.minDimension - strokeWidth
            val topLeft = androidx.compose.ui.geometry.Offset(
                (size.width - diameter) / 2,
                (size.height - diameter) / 2,
            )
            var start = -90f
            slices.forEachIndexed { index, slice ->
                val sweep = slice.value.divide(total, MathContext.DECIMAL64).toFloat() * 360f
                drawArc(
                    color = colors[index % colors.size],
                    startAngle = start,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = Size(diameter, diameter),
                    style = Stroke(width = strokeWidth),
                )
                start += sweep
            }
        }
        Column(Modifier.padding(start = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            slices.forEachIndexed { index, slice ->
                val pct = slice.value.multiply(BigDecimal(100)).divide(total, MathContext.DECIMAL64)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.semantics(mergeDescendants = true) {
                    },
                ) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(colors[index % colors.size]))
                    Text(
                        "${slice.label} · ${percentFormatter(pct)}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }
        }
    }
}

/** Paleta de colores del gráfico circular, derivada del tema para respetar el modo oscuro. */
@Composable
private fun pieColors(): List<Color> = with(MaterialTheme.colorScheme) {
    listOf(primary, tertiary, secondary, error, primaryContainer, tertiaryContainer)
}
