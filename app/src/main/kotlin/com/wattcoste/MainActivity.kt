package com.wattcoste

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.wattcoste.ui.navigation.WattCosteNavHost
import com.wattcoste.ui.theme.WattCosteTheme
import dagger.hilt.android.AndroidEntryPoint

/** Única actividad de la app: aloja toda la navegación de Compose. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            WattCosteTheme {
                WattCosteNavHost()
            }
        }
    }
}
