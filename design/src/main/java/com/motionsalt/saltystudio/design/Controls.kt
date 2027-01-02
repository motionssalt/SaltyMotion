package com.motionsalt.saltystudio.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions

@Composable
fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit, tag: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        SaltyText(label, Modifier.weight(1f), TextKind.LABEL)
        Switch(checked, onChange, Modifier.testTag(tag))
    }
}

/** minus / value / plus. */
@Composable
fun Stepper(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit, tag: String) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Space.s), Alignment.CenterVertically) {
        SaltyText(label, Modifier.weight(1f), TextKind.LABEL)
        SaltyButton("\u2212", { onChange((value - 1).coerceIn(range)) }, Modifier.testTag("${tag}_minus"), ButtonKind.TONAL, value > range.first)
        SaltyText("$value", Modifier.testTag("${tag}_value"), TextKind.HEADING)
        SaltyButton("+", { onChange((value + 1).coerceIn(range)) }, Modifier.testTag("${tag}_plus"), ButtonKind.TONAL, value < range.last)
    }
}

@Composable
fun SaltySlider(
    value: Float, onChange: (Float) -> Unit, modifier: Modifier = Modifier, range: ClosedFloatingPointRange<Float> = 0f..1f,
    onDone: () -> Unit = {},
) = Slider(value, onChange, modifier, valueRange = range, onValueChangeFinished = onDone)

@Composable
fun SaltyTextField(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier, number: Boolean = false) {
    OutlinedTextField(
        value, onChange, modifier, label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Text),
    )
}
