package com.wattcoste.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.wattcoste.R
import com.wattcoste.domain.model.ValidationError

/**
 * Campo de texto numérico con mensaje de error accesible.
 *
 * @param error error de validación a mostrar bajo el campo, o `null`.
 * @param decimal `true` para teclado decimal, `false` para enteros.
 * @param info texto de ayuda; si se indica, aparece un botón "i" dentro del campo que lo muestra.
 */
@Composable
fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    @StringRes label: Int,
    modifier: Modifier = Modifier,
    error: ValidationError? = null,
    decimal: Boolean = true,
    supportingText: String? = null,
    testTag: String? = null,
    @StringRes info: Int? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(label)) },
        trailingIcon = info?.let { { InfoButton(title = stringResource(label), text = stringResource(it)) } },
        isError = error != null,
        supportingText = when {
            error != null -> ({ Text(stringResource(error.messageRes)) })
            supportingText != null -> ({ Text(supportingText) })
            else -> null
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number,
            imeAction = ImeAction.Next,
        ),
        modifier = modifier.then(if (testTag != null) Modifier.testTagCompat(testTag) else Modifier),
    )
}

/**
 * Título de sección, marcado como encabezado para lectores de pantalla.
 *
 * @param info texto de ayuda; si se indica, aparece un botón "i" junto al título.
 */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, @StringRes info: Int? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.padding(top = 8.dp, bottom = 4.dp)) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        if (info != null) InfoButton(title = text, text = stringResource(info))
    }
}

/**
 * Botón "i" que abre un diálogo con una explicación breve.
 *
 * @param title título del diálogo (normalmente la etiqueta del campo).
 * @param text explicación que se muestra.
 */
@Composable
fun InfoButton(title: String, text: String, modifier: Modifier = Modifier) {
    var open by rememberSaveable { mutableStateOf(false) }
    IconButton(onClick = { open = true }, modifier = modifier) {
        Icon(
            Icons.Outlined.Info,
            contentDescription = stringResource(R.string.info_more_about, title),
            tint = MaterialTheme.colorScheme.primary,
        )
    }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            icon = { Icon(Icons.Outlined.Info, contentDescription = null) },
            title = { Text(title) },
            text = { Text(text) },
            confirmButton = {
                TextButton(onClick = { open = false }) { Text(stringResource(R.string.info_ok)) }
            },
        )
    }
}

/** Aviso informativo (p. ej. "precios de ejemplo"). */
@Composable
fun InfoNote(text: String, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(12.dp),
        ) {
            // Decorativo: el texto ya transmite la información.
            Icon(Icons.Outlined.Info, contentDescription = null)
            Text(text, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Fila etiqueta/valor alineada a ambos lados. */
@Composable
fun LabelValueRow(label: String, value: String, modifier: Modifier = Modifier, emphasize: Boolean = false) {
    Row(modifier = modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        val style = if (emphasize) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge
        Text(label, style = style)
        Text(value, style = style)
    }
}

/** Tarjeta con relleno estándar. */
@Composable
fun ContentCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) { content() }
    }
}

/** Mensaje traducido para cada error de validación. */
@get:StringRes
val ValidationError.messageRes: Int
    get() = when (this) {
        ValidationError.REQUIRED -> R.string.error_required
        ValidationError.NOT_A_NUMBER -> R.string.error_not_a_number
        ValidationError.NEGATIVE -> R.string.error_negative
        ValidationError.NOT_POSITIVE -> R.string.error_not_positive
        ValidationError.HOURS_OUT_OF_RANGE -> R.string.error_hours_range
        ValidationError.MINUTES_OUT_OF_RANGE -> R.string.error_minutes_range
        ValidationError.DAYS_OUT_OF_RANGE -> R.string.error_days_range
        ValidationError.PERCENT_OUT_OF_RANGE -> R.string.error_percent_range
        ValidationError.PERCENTAGES_DO_NOT_ADD_UP -> R.string.error_percent_sum
        ValidationError.HOUR_OF_DAY_OUT_OF_RANGE -> R.string.error_hour_of_day
        ValidationError.NOT_AN_INTEGER -> R.string.error_integer
    }
