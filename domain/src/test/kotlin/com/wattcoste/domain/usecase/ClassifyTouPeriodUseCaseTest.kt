package com.wattcoste.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.wattcoste.domain.model.TouPeriod
import java.time.LocalDateTime
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class ClassifyTouPeriodUseCaseTest {
    private val useCase = ClassifyTouPeriodUseCase()

    // Miércoles 2 de diciembre de 2026, día laborable.
    @ParameterizedTest(name = "laborable a las {0} h -> {1}")
    @CsvSource(
        "0, OFF_PEAK", "7, OFF_PEAK", "8, FLAT", "9, FLAT", "10, PEAK", "13, PEAK", "14, FLAT",
        "17, FLAT", "18, PEAK", "21, PEAK", "22, FLAT", "23, FLAT",
    )
    fun `horario de un dia laborable`(hour: Int, expected: TouPeriod) {
        assertThat(useCase(LocalDateTime.of(2026, 12, 2, hour, 30))).isEqualTo(expected)
    }

    @Test
    fun `fines de semana son valle todo el dia`() {
        assertThat(useCase(LocalDateTime.of(2026, 12, 5, 11, 0))).isEqualTo(TouPeriod.OFF_PEAK) // sábado
        assertThat(useCase(LocalDateTime.of(2026, 12, 6, 19, 0))).isEqualTo(TouPeriod.OFF_PEAK) // domingo
    }

    @Test
    fun `festivos nacionales son valle todo el dia`() {
        assertThat(useCase(LocalDateTime.of(2026, 12, 8, 11, 0))).isEqualTo(TouPeriod.OFF_PEAK) // Inmaculada (martes)
        assertThat(useCase(LocalDateTime.of(2026, 12, 25, 19, 0))).isEqualTo(TouPeriod.OFF_PEAK) // Navidad (viernes)
    }

    @Test
    fun `el Viernes Santo no cuenta como festivo en 2_0TD`() {
        // 3 de abril de 2026 es Viernes Santo: fecha variable, la CNMC no lo considera.
        assertThat(useCase(LocalDateTime.of(2026, 4, 3, 11, 0))).isEqualTo(TouPeriod.PEAK)
    }
}
