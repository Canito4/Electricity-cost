package com.wattcoste

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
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

/** Test de UI: en Ajustes, elegir una tarifa típica rellena el precio. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class, sdk = [35], qualifiers = "es-rES")
class TariffPresetFlowTest {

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
    fun choosingTypicalTariffFillsThePrice() {
        composeRule.onNodeWithText(composeRule.activity.getString(R.string.nav_settings)).performClick()
        composeRule.onNodeWithTag(TestTags.TARIFF_PRESETS_BUTTON).performClick()
        composeRule.onNodeWithTag(TestTags.tariffPreset("fixed_mid")).performScrollTo().performClick()

        // Los ajustes se guardan en DataStore en segundo plano: se espera a que el campo cambie.
        fun price() = composeRule.onNodeWithTag(TestTags.SETTINGS_SIMPLE_PRICE).fetchSemanticsNode()
            .config[SemanticsProperties.EditableText].text
        composeRule.waitUntil(timeoutMillis = 5_000) { price() == "0,13" }
        assertThat(price()).isEqualTo("0,13")
    }
}
