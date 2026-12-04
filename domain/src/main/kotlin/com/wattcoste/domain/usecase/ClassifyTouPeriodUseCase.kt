package com.wattcoste.domain.usecase

import com.wattcoste.domain.model.TouPeriod
import com.wattcoste.domain.tariff.TouCalendar
import java.time.LocalDateTime
import javax.inject.Inject

/**
 * Devuelve el tramo 2.0TD (punta, llano o valle) de un instante concreto, teniendo en cuenta
 * fines de semana y festivos nacionales (ver [TouCalendar]).
 */
class ClassifyTouPeriodUseCase @Inject constructor() {
    operator fun invoke(dateTime: LocalDateTime): TouPeriod = if (TouCalendar.isOffPeakDay(dateTime.toLocalDate())) {
        TouPeriod.OFF_PEAK
    } else {
        TouCalendar.periodForWorkdayHour(dateTime.hour)
    }
}
