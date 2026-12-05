package com.wattcoste

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.wattcoste.ui.components.TestTags
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import java.util.Locale
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Test de UI del flujo "añadir y ver el coste": desde Mi hogar, añadir una nevera con su preset
 * y ver el coste anual en 3 toques (+, Nevera, Guardar).
 *
 * Se ejecuta en la JVM con Robolectric, así que forma parte de `./gradlew test`.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class, sdk = [35], qualifiers = "es-rES")
class AddApplianceFlowTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        Locale.setDefault(Locale.forLanguageTag("es-ES"))
        hiltRule.inject()
    }

    @Test
    fun addFridgeFromPresetShowsAnnualCostInThreeTaps() {
        // Toque 1: botón +.
        composeRule.onNodeWithTag(TestTags.ADD_BUTTON).performClick()
        // Toque 2: preset "Nevera".
        composeRule.onNodeWithTag(TestTags.preset("fridge")).performScrollTo().performClick()
        // Toque 3: guardar.
        composeRule.onNodeWithTag(TestTags.SAVE_BUTTON).performClick()

        // Nevera: 150 W × 24 h × 35 % = 1,26 kWh/día -> 458,64 kWh/año × 0,15 € con IE e IVA = 87,50 €.
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasTestTag(TestTags.ANNUAL_COST)).fetchSemanticsNodes().isNotEmpty()
        }
        val shown = composeRule.onNodeWithTag(TestTags.ANNUAL_COST).fetchSemanticsNode()
            .config[SemanticsProperties.Text].joinToString { it.text }
        // El formato de moneda usa un espacio duro entre el número y el símbolo; lo normalizamos.
        assertThat(shown.replace('\u00A0', ' ').replace('\u202F', ' ')).isEqualTo("87,50 €")
    }
}
