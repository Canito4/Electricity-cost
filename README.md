# WattCoste

App Android nativa que calcula cuánto cuesta la electricidad de cada electrodoméstico de un hogar
y permite comparar usos y modelos para ahorrar. Pensada para el mercado eléctrico español
(tarifa de acceso 2.0TD, PVPC).

> **Estado:** las 4 fases están terminadas. 114 tests en verde con `./gradlew test`.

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

| Pantalla | Qué hace |
| --- | --- |
| **Mi hogar** | lista de electrodomésticos con coste mensual y anual, total del hogar, gráfico circular del consumo, ranking de los que más gastan, CO₂ estimado y consejos de ahorro |
| **Añadir / editar** | buscador de 24 presets editables; potencia en W o kW o consumo de la etiqueta energética; horas y minutos, días por semana, ciclo de trabajo, standby y reparto por tramos (porcentajes u hora de inicio); validación con mensajes claros |
| **Resultado** | kWh y coste por día, semana, mes y año, desglosado en energía, standby e impuestos; compartir como texto o como imagen |
| **Comparador** | escenarios de uso del mismo aparato (hasta 4) o modelo viejo frente a nuevo con ahorro anual y años de retorno; gráfico de barras y tabla con la opción más barata resaltada |
| **Mejor hora** | PVPC del día desde la API de REE, franja de N horas más barata y coste estimado para un aparato; funciona sin conexión con el último dato guardado |
| **Ajustes** | tarifa simple o 2.0TD, impuesto eléctrico, IVA y factor de CO₂ (se aplican al momento); lista de tarifas típicas para rellenar los precios; exportar a JSON o CSV e importar |
| **Leer factura** | foto de la factura (cámara o galería), lectura del texto en el móvil con ML Kit y propuesta del precio único o de punta, llano y valle; el usuario los revisa y corrige antes de guardarlos |

Además: Material 3 con Dynamic Color y modo oscuro, español y catalán, formato de número y moneda
según el idioma, textos escalables y `contentDescription` en los iconos con significado.

Criterios de aceptación cubiertos:

- Nevera desde preset con coste anual en 3 toques (+, «Nevera», Guardar). Lo comprueba `AddApplianceFlowTest`.
- Al cambiar la tarifa en Ajustes todo se recalcula al momento (los ViewModels combinan el `Flow` de ajustes). Lo comprueba `CompareViewModelTest`.
- El comparador muestra ahorro anual y años de retorno.
- Todo funciona sin conexión salvo la descarga del PVPC (que además usa la caché).

## Arquitectura

Arquitectura limpia en tres capas, cada una en su módulo Gradle. Las dependencias van siempre
hacia dentro: `:app` → `:data` → `:domain`.

```text
┌──────────────────────────────┐
│ :app   (Jetpack Compose, MVVM, Hilt)
│   ui/home, ui/editor, ui/result, ui/compare, ui/pvpc, ui/settings, ui/bill
│   ocr/  (ML Kit: texto de la foto de la factura)
└──────────────┬───────────────┘
               │ usa casos de uso
┌──────────────▼───────────────┐
│ :data  (Room, DataStore, Retrofit)
│   implementa los repositorios del dominio
└──────────────┬───────────────┘
               │ implementa interfaces
┌──────────────▼───────────────┐
│ :domain (Kotlin puro, sin Android)
│   model/      Appliance, Tariff, TaxConfig, CostBreakdown...
│   usecase/    un caso de uso por cálculo
│   tariff/     TouCalendar (horario 2.0TD y festivos), TariffPresetCatalog (tarifas típicas)
│   preset/     PresetCatalog (24 presets)
│   repository/ interfaces de acceso a datos
│   util/       Decimals (BigDecimal)
└──────────────────────────────┘
```

### Módulo `:app`

MVVM: cada pantalla tiene un `ViewModel` con Hilt que expone un `StateFlow` de estado inmutable y
una función `@Composable` sin estado que lo pinta (fácil de previsualizar y probar).

| Paquete | Contenido |
| --- | --- |
| `ui/home` | Mi hogar: totales, lista, ranking, CO₂ y consejos |
| `ui/editor` | alta y edición con buscador de presets y validación en línea |
| `ui/result` | coste por día, semana, mes y año con desglose |
| `ui/compare` | comparador de escenarios y de modelos (ahorro y años de retorno) |
| `ui/charts` | gráfico de barras y gráfico circular hechos con Compose |
| `ui/pvpc` | Mejor hora: precios PVPC y franja más barata |
| `ui/settings` | tarifa simple o 2.0TD, impuestos y CO₂ (se guardan al momento); tarifas típicas; copia de seguridad |
| `ui/bill` | Leer factura: elegir o hacer la foto, revisar los precios leídos y guardarlos |
| `ocr` | `BillTextRecognizer` con ML Kit (en el dispositivo) y `TextRows`, que rehace las filas de la tabla |
| `share` | compartir resultado como texto o imagen PNG (`FileProvider`) |
| `ui/navigation` | rutas tipadas y barra inferior |
| `ui/format` | formato de moneda y números según el idioma |
| `ui/components` | campos numéricos, tarjetas, iconos de categoría |

Mi hogar y el resultado combinan el `Flow` de los aparatos con el de los ajustes; por eso, al
cambiar la tarifa en Ajustes, todos los costes se recalculan al instante.

### Módulo `:data`

- **Room** (`WattCosteDatabase`): tablas `appliances` y `pvpc_prices`. Los `BigDecimal` se guardan como texto.
- **DataStore** (`DataStoreSettingsRepository`): tarifa, impuestos y CO₂.
- **Retrofit + kotlinx.serialization** (`remote/`): API de REE. `CachedPvpcRepository` guarda cada
  descarga en Room y, sin conexión, devuelve el último día guardado (se conservan 7 días).
- **Exportar/importar** (`io/BackupCodec`): JSON con aparatos y ajustes, o CSV solo con aparatos.
  Los decimales se escriben con punto y sin redondear para que la importación sea exacta.
- **Hilt** (`DataModule.kt`): proporciona base de datos, DataStore, Retrofit y repositorios.

### Idiomas

Todos los textos están en `app/src/main/res/values/strings.xml` (español, idioma por defecto) y
`values-ca/strings.xml` (catalán). Para añadir inglés basta con crear `values-en/strings.xml` con
las mismas claves y añadir `<locale android:name="en" />` a `res/xml/locales_config.xml`.
Android Lint avisa si falta alguna traducción.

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
| `ParseBillTextUseCase` | busca el precio €/kWh (único o por tramos) en el texto de una factura |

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

Requisitos: JDK 17 o superior y el Android SDK con la plataforma 37.1 (Android Studio lo instala solo).
Indica la ruta del SDK con la variable `ANDROID_HOME` o con `sdk.dir` en `local.properties`.
El wrapper descarga la versión correcta de Gradle (9.9.3).

```bash
# Todos los tests (dominio, datos y el test de UI con Robolectric). No hace falta emulador.
./gradlew test

# Compilar e instalar la app en un móvil o emulador conectado
./gradlew :app:installDebug

# Formato (ktlint) y análisis estático (Android Lint)
./gradlew ktlintCheck      # o ktlintFormat para corregir
./gradlew :app:lintDebug
```

### Tests

| Módulo | Qué se prueba | Herramientas |
| --- | --- | --- |
| `:domain` | todos los casos de uso de cálculo, calendario 2.0TD, presets, tarifas típicas, lectura de facturas y validación | JUnit 6 + Truth |
| `:data` | Room, DataStore, exportar/importar JSON y CSV, parser del PVPC y caché sin conexión | JUnit 4 + Robolectric |
| `:app` | flujo «añadir una nevera desde el preset y ver el coste anual» en 3 toques; elegir una tarifa típica en Ajustes; Leer factura (con OCR simulado); filas del OCR; comparador (ahorro, retorno y recálculo al cambiar la tarifa); Mejor hora | Compose UI Test + Hilt + Robolectric |

### Versiones principales

Kotlin 2.4.21 · Gradle 9.9.3 · Android Gradle Plugin 9.5.3 · Compose BOM 2026.12.00 · Hilt 2.61 ·
Room 2.8.5 · DataStore 1.3.0 · Navigation 2.10.2 · `minSdk` 26 · `targetSdk` 37.

Kotlin se queda en 2.4 porque Hilt 2.61 aún no lee los metadatos de Kotlin 2.5.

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
   ahorra, no hay periodo de retorno. Los escenarios no se guardan: viven mientras la pantalla está abierta.
9. **Gráficos con Compose, sin Vico.** Las barras y el circular son sencillos, así que se dibujan con
   Compose (`ui/charts`). Así no hay otra dependencia y cada barra tiene su texto para lectores de pantalla.
10. **Mejor hora.** La franja no cruza la medianoche. El coste estimado usa la energía activa de un día
    de uso al precio medio de la franja, con impuestos. Los precios PVPC no sustituyen a los de Ajustes.
11. **Importar sustituye.** Importar reemplaza todos los aparatos (y los ajustes si el fichero es JSON),
    para que el resultado sea predecible. La app avisa antes en pantalla.
12. **Mes y año con etiqueta energética.** El año se calcula como semana × 52 (364 días), igual que en
    el modo por potencia, así que una etiqueta de 365 kWh da 364 kWh/año en la app.

13. **Tarifas típicas.** Son perfiles genéricos (precio único bajo, medio y alto, media del PVPC y
    dos 2.0TD), no ofertas de comercializadoras concretas, porque cambian a menudo. Llevan el mes de
    referencia (noviembre de 2026) y la app avisa si tienen más de 6 meses. Al elegir una se cambian
    el modo y los precios; los impuestos y el CO₂ se conservan. Se actualizan en `TariffPresetCatalog`.
14. **Leer factura.** OCR con ML Kit en el dispositivo (modelo incluido en la app, sin conexión y sin
    enviar la imagen). Solo cuenta importes seguidos de «€/kWh» y descarta peajes y cargos, potencia,
    descuentos, impuestos, alquiler y excedentes. El tramo se reconoce por punta/llano/valle (o
    pla/vall en catalán) y P1/P2/P3. Si los tres tramos tienen el mismo precio, se propone precio
    único. El usuario siempre revisa los valores antes de guardarlos.

## Limitaciones conocidas

- Solo horario peninsular de la 2.0TD; Canarias, Baleares, Ceuta y Melilla no se modelan aparte.
- No se incluye el término de potencia, el alquiler del contador ni el bono social: la app calcula el
  coste de la energía consumida por cada aparato, no la factura completa.
- El consumo real depende del modelo, del programa y del uso; los presets son orientativos.
- El factor de CO₂ (0,15 kg/kWh por defecto) es una media y varía según el mix de generación.
- **PVPC:** el formato de la API de REE se ha implementado según su documentación pública (serie
  `1001`, precios en €/MWh) y se prueba con respuestas simuladas; no se ha podido probar contra el
  servidor real desde el entorno de desarrollo. Si REE cambia el formato, solo hay que tocar
  `data/remote/PvpcParser.kt`.
- Los escenarios del comparador no se guardan.
- **Leer factura:** cada comercializadora maqueta la factura a su manera, así que la lectura puede
  fallar o confundir precios con fotos torcidas o poco nítidas. En las facturas del PVPC el precio
  aparece repartido entre peajes y energía, y la app no los suma: para el PVPC es mejor usar la
  tarifa típica o la pantalla Mejor hora. Solo lee imágenes; un PDF hay que pasarlo a captura.
- Los precios de las tarifas típicas son orientativos y envejecen; hay que actualizarlos a mano.
- El horario 2.0TD de la pantalla Mejor hora usa la hora local del dispositivo.

## Hoja de ruta

- [x] **Fase 1:** dominio y tests de cálculo.
- [x] **Fase 2:** Room, DataStore, Hilt, calculadora y Mi hogar.
- [x] **Fase 3:** tarifas por tramos, comparador y gráficos.
- [x] **Fase 4:** PVPC, exportar/importar, compartir, catalán y accesibilidad.
- [x] **Tarifas típicas y Leer factura** (OCR en el dispositivo con pantalla de confirmación).
