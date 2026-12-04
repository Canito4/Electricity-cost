package com.wattcoste.domain.usecase

import com.wattcoste.domain.model.CheapestWindow
import com.wattcoste.domain.model.HourlyPrice
import com.wattcoste.domain.util.Decimals
import com.wattcoste.domain.util.sumDecimals
import java.math.BigDecimal
import javax.inject.Inject

/**
 * Busca, dentro de los precios horarios de un día (PVPC), las [hours] horas consecutivas
 * con el precio medio más bajo. No cruza la medianoche. Si hay empate, gana la franja más temprana.
 */
class FindCheapestWindowUseCase @Inject constructor() {
    /**
     * @return la franja más barata, o `null` si [hours] no está entre 1 y el número de precios.
     */
    operator fun invoke(prices: List<HourlyPrice>, hours: Int): CheapestWindow? {
        val sorted = prices.sortedBy { it.hour }
        if (hours < 1 || hours > sorted.size) return null

        var bestStart = 0
        var bestSum: BigDecimal? = null
        for (start in 0..sorted.size - hours) {
            val sum = sorted.subList(start, start + hours).map { it.pricePerKwh }.sumDecimals()
            if (bestSum == null || sum < bestSum) {
                bestSum = sum
                bestStart = start
            }
        }
        val first = sorted[bestStart].hour
        return CheapestWindow(
            startHour = first,
            endHourExclusive = first + hours,
            averagePrice = Decimals.divide(bestSum!!, BigDecimal(hours)),
        )
    }
}
