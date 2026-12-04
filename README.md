# WattCoste

App Android nativa que calcula cuánto cuesta la electricidad de cada electrodoméstico de un hogar
y permite comparar usos y modelos para ahorrar. Pensada para el mercado eléctrico español
(tarifa de acceso 2.0TD, PVPC).

> **Estado:** fase 1 de 4 terminada (dominio y tests de cálculo). La app Android llega en las fases 2 a 4.

> **Aviso:** los precios por defecto (0,15 €/kWh y los precios por tramo) son **de ejemplo** y
> los consumos de los presets son **estimaciones**. Ajústalos con los datos de tu factura y de tus aparatos.

## Índice

- [Funcionalidades](#funcionalidades)
- [Arquitectura](#arquitectura)
- [Fórmulas](#fórmulas)
- [Cómo compilar y ejecutar los tests](#cómo-compilar-y-ejecutar-los-tests)
- [Decisiones de diseño](#decisiones-de-diseño)
- [Limitaciones conocidas](#limitaciones-conocidas)
- [Hoja de ruta](#hoja-de-ruta)

## Funcionalidades

| Funcionalidad | Estado |
| --- | --- |
| Cálculo de kWh y coste por día, semana, mes y año (energía, standby, impuestos) | Dominio ✔ |
| Modo etiqueta energética (kWh/año) | Dominio ✔ |
| 24 presets de electrodomésticos editables | Dominio ✔ |
| Tarifa simple y 2.0TD con reparto por % o por hora de inicio | Dominio ✔ |
| Impuesto eléctrico e IVA configurables | Dominio ✔ |
| Comparador de escenarios y de modelos (ahorro y retorno de inversión) | Dominio ✔ |
| Resumen del hogar, ranking, CO₂ y consejos de ahorro | Dominio ✔ |
| Franja más barata del PVPC | Dominio ✔ (descarga en fase 4) |
| Validación de entradas | Dominio ✔ |
| Interfaz Compose, persistencia, gráficos, exportar/importar, i18n | Fases 2-4 |

## Arquitectura

Arquitectura limpia en tres capas, cada una en su módulo Gradle. Las dependencias van siempre
hacia dentro: `:app` → `:data` → `:domain`.

```text
┌──────────────────────────────┐
│ :app   (Jetpack Compose, MVVM, Hilt)   ← fases 2-4
│   ui/home, ui/editor, ui/result, ui/compare, ui/settings, ui/pvpc
└──────────────┬───────────────┘
               │ usa casos de uso
┌──────────────▼───────────────┐
│ :data  (Room, DataStore, Retrofit)     ← fases 2-4
│   implementa los repositorios del dominio
└──────────────┬───────────────┘
               │ implementa interfaces
┌──────────────▼───────────────┐
│ :domain (Kotlin puro, sin Android)     ← fase 1 ✔
│   model/      Appliance, Tariff, TaxConfig, CostBreakdown...
│   usecase/    un caso de uso por cálculo
│   tariff/     TouCalendar (horario 2.0TD y festivos)
│   preset/     PresetCatalog (24 presets)
│   repository/ interfaces de acceso a datos
│   util/       Decimals (BigDecimal)
└──────────────────────────────┘
```

### Módulo `:domain`

No depende de Android, así que sus tests corren en la JVM en segundos. Usa `javax.inject.Inject`
para que Hilt pueda crear los casos de uso sin acoplar el dominio a Android.

Casos de uso (paquete `com.wattcoste.domain.usecase`):

| Caso de uso | Qué hace |
| --- | --- |
| `CalculateDailyEnergyUseCase` | kWh de un día de uso (activo y standby) |
| `CalculatePeriodEnergyUseCase` | kWh por día, semana, mes y año |
| `ClassifyTouPeriodUseCase` | tramo 2.0TD de una fecha y hora |
| `SplitEnergyByTouPeriodUseCase` | reparto de la energía entre punta, llano y valle |
| `CalculateEnergyCostUseCase` | coste de la energía sin impuestos |
| `ApplyTaxesUseCase` | impuesto eléctrico e IVA |
| `CalculateApplianceCostUseCase` | informe completo de un aparato (combina los anteriores) |
| `CompareScenariosUseCase` | compara usos del mismo aparato y marca el más barato |
| `CompareModelsUseCase` | modelo viejo frente a nuevo: ahorro anual y años de retorno |
| `CalculateHouseholdSummaryUseCase` | totales del hogar, reparto, ranking y CO₂ |
| `CalculateCo2EmissionsUseCase` | kg de CO₂ a partir de los kWh |
| `FindCheapestWindowUseCase` | N horas consecutivas más baratas del PVPC |
| `GenerateSavingTipsUseCase` | consejos de ahorro por reglas |
| `ValidateApplianceInputUseCase` | valida el formulario y crea el `Appliance` |

### Dinero y precisión

Todos los cálculos usan `BigDecimal` (nunca `Double`). Sumas y multiplicaciones son exactas; las
divisiones conservan 16 decimales con redondeo `HALF_EVEN`. Solo la UI redondea a 2 decimales al mostrar.

## Fórmulas

- kWh_día_activo = (potencia_W / 1000) × horas_uso_día × (ciclo_trabajo / 100)
- kWh_día_standby = (standby_W / 1000) × horas_standby_día
- Con etiqueta energética: kWh_día = kWh_año / 365
- kWh_semana = kWh_día_activo × días_uso_semana + kWh_día_standby × 7
- Mes = semana × 52 / 12 y año = semana × 52
- coste_energía = Σ (kWh_tramo × precio_tramo)
- coste_total = coste_energía × (1 + IE) × (1 + IVA), con IE = 5,11269632 % e IVA = 21 % por defecto

Ejemplo comprobado en los tests: 2000 W × 1 h × 100 % a 0,15 €/kWh = 2 kWh → 0,30 € de energía →
0,30 × 1,0511269632 × 1,21 = **0,3816 €**, que se muestra como **0,38 €**.

## Cómo compilar y ejecutar los tests

Requisitos: JDK 17 o superior. El wrapper de Gradle descarga la versión correcta (Gradle 9.9.3).

```bash
# Todos los tests unitarios
./gradlew test

# Solo los tests del dominio
./gradlew :domain:test

# Comprobar y corregir el formato (ktlint)
./gradlew ktlintCheck
./gradlew ktlintFormat
```

Desde la fase 2 también hará falta el Android SDK (Android Studio lo instala); el SDK se indica
con la variable `ANDROID_HOME` o con `sdk.dir` en `local.properties`.

### Versiones principales

Kotlin 2.5.0 · Gradle 9.9.3 · Android Gradle Plugin 9.5.3 · JUnit 6 (Jupiter) · Truth 1.4.5.

## Decisiones de diseño

Cuando el enunciado era ambiguo se eligió la opción más sencilla:

1. **Tarifa global.** La tarifa, los impuestos y el factor de CO₂ son únicos para toda la app
   (Ajustes). Cada aparato solo guarda cómo reparte su uso entre tramos.
2. **Reparto por hora de inicio.** El aparato funciona en horas seguidas desde la hora de inicio un
   día laborable (si pasa de medianoche, sigue a las 0 h). Si se usa más de 5 días a la semana, los
   días que exceden de 5 se tratan como fin de semana y van enteros a valle. Los festivos no entran
   en este reparto.
3. **Standby.** Se reparte de forma uniforme en las 168 h de la semana: 40 h punta, 40 h llano y 88 h valle.
4. **Reparto por defecto.** Si el usuario no indica nada, el uso activo se reparte en la misma
   proporción que las horas de la semana (23,81 % punta, 23,81 % llano y 52,38 % valle).
5. **Etiqueta energética.** Se ignoran horas, ciclo y días (la etiqueta ya da el consumo anual) y se
   asume uso diario. Con reparto por hora de inicio se supone 1 hora de uso.
6. **Festivos.** Solo los nacionales de fecha fija (1/1, 6/1, 1/5, 15/8, 12/10, 1/11, 6/12, 8/12 y
   25/12), como establece la CNMC para la 2.0TD. El Viernes Santo no cuenta porque su fecha es variable.
7. **Impuestos en el desglose.** Se calculan sobre la suma de energía activa y standby; el desglose
   muestra energía, standby e impuestos (IE + IVA) por separado.
8. **Comparador.** El ahorro y el retorno usan el coste anual con impuestos. Si el modelo nuevo no
   ahorra, no hay periodo de retorno.

## Limitaciones conocidas

- Solo horario peninsular de la 2.0TD; Canarias, Baleares, Ceuta y Melilla no se modelan aparte.
- No se incluye el término de potencia, el alquiler del contador ni el bono social: la app calcula el
  coste de la energía consumida por cada aparato, no la factura completa.
- El consumo real depende del modelo, del programa y del uso; los presets son orientativos.
- El factor de CO₂ (0,15 kg/kWh por defecto) es una media y varía según el mix de generación.

## Hoja de ruta

- [x] **Fase 1:** dominio y tests de cálculo.
- [ ] **Fase 2:** Room, DataStore, Hilt, calculadora y Mi hogar.
- [ ] **Fase 3:** tarifas por tramos, comparador y gráficos.
- [ ] **Fase 4:** PVPC, exportar/importar, compartir, catalán y accesibilidad.
