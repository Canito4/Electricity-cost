package com.wattcoste.data.io

import com.wattcoste.data.local.db.ApplianceEntity
import com.wattcoste.data.repository.toDomain
import com.wattcoste.data.repository.toEntity
import com.wattcoste.domain.model.Appliance
import com.wattcoste.domain.model.EnergySettings
import com.wattcoste.domain.model.Tariff
import com.wattcoste.domain.model.TariffMode
import com.wattcoste.domain.model.TaxConfig
import java.math.BigDecimal
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Formatos de exportación. */
enum class BackupFormat(val mimeType: String, val extension: String) {
    /** Copia completa: aparatos y ajustes. */
    JSON("application/json", "json"),

    /** Solo aparatos, una fila por aparato (se abre con una hoja de cálculo). */
    CSV("text/csv", "csv"),
}

/** Datos importados. [settings] es `null` si el fichero no los trae (CSV). */
data class BackupData(val appliances: List<Appliance>, val settings: EnergySettings?)

/** Error al leer un fichero de importación. */
class BackupFormatException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Convierte los datos de la app a JSON o CSV y viceversa.
 *
 * Los decimales se escriben siempre con punto y sin redondear, para que la importación sea exacta.
 */
object BackupCodec {
    private const val VERSION = 1
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    /** Columnas del CSV, en orden. No cambiar sin subir la versión del formato. */
    val CSV_COLUMNS = listOf(
        "name", "category", "presetId", "inputMode", "powerW", "annualKwh", "usageMinutesPerDay", "daysPerWeek",
        "dutyCyclePct", "standbyW", "standbyHoursPerDay", "touMode", "peakPct", "flatPct", "offPeakPct", "startHour",
        "purchasePrice",
    )

    // ---------- JSON ----------

    fun toJson(appliances: List<Appliance>, settings: EnergySettings): String = json.encodeToString(
        BackupDto.serializer(),
        BackupDto(
            version = VERSION,
            settings = SettingsDto.from(settings),
            appliances = appliances.map { ApplianceDto.from(it.toEntity(0, 0)) },
        ),
    )

    fun fromJson(text: String): BackupData {
        val dto = try {
            json.decodeFromString(BackupDto.serializer(), text)
        } catch (e: IllegalArgumentException) {
            throw BackupFormatException("JSON no válido", e)
        }
        return try {
            BackupData(dto.appliances.map { it.toEntity().toDomain() }, dto.settings?.toDomain())
        } catch (e: NumberFormatException) {
            throw BackupFormatException("Número no válido en el JSON", e)
        }
    }

    // ---------- CSV ----------

    fun toCsv(appliances: List<Appliance>): String = buildString {
        appendLine(CSV_COLUMNS.joinToString(","))
        appliances.forEach { appliance ->
            val e = appliance.toEntity(0, 0)
            val row = listOf(
                e.name, e.category, e.presetId, e.inputMode, e.powerW, e.annualKwh, e.usageMinutesPerDay, e.daysPerWeek,
                e.dutyCyclePct, e.standbyW, e.standbyHoursPerDay, e.touMode, e.peakPct, e.flatPct, e.offPeakPct,
                e.startHour, e.purchasePrice,
            ).map { value ->
                when (value) {
                    null -> ""
                    is BigDecimal -> value.toPlainString()
                    else -> value.toString()
                }
            }
            appendLine(row.joinToString(",") { csvEscape(it) })
        }
    }

    fun fromCsv(text: String): BackupData {
        val lines = parseCsv(text).filter { row -> row.any { it.isNotBlank() } }
        if (lines.isEmpty()) throw BackupFormatException("CSV vacío")
        val header = lines.first().map { it.trim() }
        val index = CSV_COLUMNS.associateWith { header.indexOf(it) }
        if (index.getValue("name") < 0 || index.getValue("inputMode") < 0) {
            throw BackupFormatException("Faltan columnas en el CSV")
        }
        val appliances = lines.drop(1).mapIndexed { rowNumber, row ->
            fun cell(column: String): String? =
                index.getValue(column).takeIf { it >= 0 }?.let { row.getOrNull(it) }?.trim()
                    ?.takeIf { it.isNotEmpty() }
            fun decimal(column: String): BigDecimal? = cell(column)?.let {
                it.toBigDecimalOrNull()
                    ?: throw BackupFormatException("Fila ${rowNumber + 2}: '$column' no es un número")
            }
            fun integer(column: String): Int? = cell(column)?.let {
                it.toIntOrNull() ?: throw BackupFormatException("Fila ${rowNumber + 2}: '$column' no es un entero")
            }
            ApplianceEntity(
                name = cell("name") ?: throw BackupFormatException("Fila ${rowNumber + 2}: falta el nombre"),
                category = cell("category") ?: "OTHER",
                presetId = cell("presetId"),
                inputMode = cell("inputMode") ?: "POWER",
                powerW = decimal("powerW"),
                annualKwh = decimal("annualKwh"),
                usageMinutesPerDay = integer("usageMinutesPerDay") ?: 0,
                daysPerWeek = integer("daysPerWeek") ?: 7,
                dutyCyclePct = decimal("dutyCyclePct") ?: BigDecimal(100),
                standbyW = decimal("standbyW") ?: BigDecimal.ZERO,
                standbyHoursPerDay = decimal("standbyHoursPerDay") ?: BigDecimal.ZERO,
                touMode = cell("touMode") ?: "PERCENT",
                peakPct = decimal("peakPct"),
                flatPct = decimal("flatPct"),
                offPeakPct = decimal("offPeakPct"),
                startHour = integer("startHour"),
                purchasePrice = decimal("purchasePrice"),
                createdAt = 0,
                updatedAt = 0,
            ).toDomain()
        }
        return BackupData(appliances, settings = null)
    }

    /** Entrecomilla un valor si contiene comas, comillas o saltos de línea (RFC 4180). */
    private fun csvEscape(value: String): String = if (value.any {
            it == ',' || it == '"' || it == '\n' || it == '\r'
        }
    ) {
        "\"" + value.replace("\"", "\"\"") + "\""
    } else {
        value
    }

    /** Lector CSV mínimo compatible con RFC 4180 (comillas dobles y saltos de línea dentro de comillas). */
    private fun parseCsv(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            when {
                inQuotes && c == '"' && text.getOrNull(i + 1) == '"' -> {
                    field.append('"')
                    i++
                }
                c == '"' -> inQuotes = !inQuotes
                !inQuotes && c == ',' -> {
                    row.add(field.toString())
                    field.clear()
                }
                !inQuotes && (c == '\n' || c == '\r') -> {
                    if (c == '\r' && text.getOrNull(i + 1) == '\n') i++
                    row.add(field.toString())
                    field.clear()
                    rows.add(row)
                    row = mutableListOf()
                }
                else -> field.append(c)
            }
            i++
        }
        if (field.isNotEmpty() || row.isNotEmpty()) {
            row.add(field.toString())
            rows.add(row)
        }
        return rows
    }
}

// ---------- DTO del JSON (los decimales van como texto para no perder precisión) ----------

@Serializable
private data class BackupDto(
    val version: Int,
    val settings: SettingsDto? = null,
    val appliances: List<ApplianceDto> = emptyList(),
)

@Serializable
private data class SettingsDto(
    val tariffMode: String,
    val simplePrice: String,
    val peakPrice: String,
    val flatPrice: String,
    val offPeakPrice: String,
    val electricityTaxPct: String,
    val vatPct: String,
    val co2KgPerKwh: String,
) {
    fun toDomain() = EnergySettings(
        tariffMode = TariffMode.entries.firstOrNull { it.name == tariffMode } ?: TariffMode.SIMPLE,
        simpleTariff = Tariff.Simple(BigDecimal(simplePrice)),
        touTariff = Tariff.TimeOfUse(BigDecimal(peakPrice), BigDecimal(flatPrice), BigDecimal(offPeakPrice)),
        taxes = TaxConfig(BigDecimal(electricityTaxPct), BigDecimal(vatPct)),
        co2KgPerKwh = BigDecimal(co2KgPerKwh),
    )

    companion object {
        fun from(s: EnergySettings) = SettingsDto(
            tariffMode = s.tariffMode.name,
            simplePrice = s.simpleTariff.pricePerKwh.toPlainString(),
            peakPrice = s.touTariff.peakPrice.toPlainString(),
            flatPrice = s.touTariff.flatPrice.toPlainString(),
            offPeakPrice = s.touTariff.offPeakPrice.toPlainString(),
            electricityTaxPct = s.taxes.electricityTaxPct.toPlainString(),
            vatPct = s.taxes.vatPct.toPlainString(),
            co2KgPerKwh = s.co2KgPerKwh.toPlainString(),
        )
    }
}

@Serializable
private data class ApplianceDto(
    val name: String,
    val category: String,
    val presetId: String? = null,
    val inputMode: String,
    val powerW: String? = null,
    val annualKwh: String? = null,
    val usageMinutesPerDay: Int = 0,
    val daysPerWeek: Int = 7,
    val dutyCyclePct: String = "100",
    val standbyW: String = "0",
    val standbyHoursPerDay: String = "0",
    val touMode: String = "PERCENT",
    val peakPct: String? = null,
    val flatPct: String? = null,
    val offPeakPct: String? = null,
    val startHour: Int? = null,
    val purchasePrice: String? = null,
) {
    fun toEntity() = ApplianceEntity(
        name = name,
        category = category,
        presetId = presetId,
        inputMode = inputMode,
        powerW = powerW?.let(::BigDecimal),
        annualKwh = annualKwh?.let(::BigDecimal),
        usageMinutesPerDay = usageMinutesPerDay,
        daysPerWeek = daysPerWeek,
        dutyCyclePct = BigDecimal(dutyCyclePct),
        standbyW = BigDecimal(standbyW),
        standbyHoursPerDay = BigDecimal(standbyHoursPerDay),
        touMode = touMode,
        peakPct = peakPct?.let(::BigDecimal),
        flatPct = flatPct?.let(::BigDecimal),
        offPeakPct = offPeakPct?.let(::BigDecimal),
        startHour = startHour,
        purchasePrice = purchasePrice?.let(::BigDecimal),
        createdAt = 0,
        updatedAt = 0,
    )

    companion object {
        fun from(e: ApplianceEntity) = ApplianceDto(
            name = e.name,
            category = e.category,
            presetId = e.presetId,
            inputMode = e.inputMode,
            powerW = e.powerW?.toPlainString(),
            annualKwh = e.annualKwh?.toPlainString(),
            usageMinutesPerDay = e.usageMinutesPerDay,
            daysPerWeek = e.daysPerWeek,
            dutyCyclePct = e.dutyCyclePct.toPlainString(),
            standbyW = e.standbyW.toPlainString(),
            standbyHoursPerDay = e.standbyHoursPerDay.toPlainString(),
            touMode = e.touMode,
            peakPct = e.peakPct?.toPlainString(),
            flatPct = e.flatPct?.toPlainString(),
            offPeakPct = e.offPeakPct?.toPlainString(),
            startHour = e.startHour,
            purchasePrice = e.purchasePrice?.toPlainString(),
        )
    }
}
