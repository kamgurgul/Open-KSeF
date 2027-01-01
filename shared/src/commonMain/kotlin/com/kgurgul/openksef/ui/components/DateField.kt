/*
 * Copyright KG Soft
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.kgurgul.openksef.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kgurgul.openksef.common.UiText
import com.kgurgul.openksef.common.asString
import com.kgurgul.openksef.domain.date.DateFormatter
import com.kgurgul.openksef.domain.date.DatePickerMillis
import openksef.shared.generated.resources.Res
import openksef.shared.generated.resources.action_cancel
import openksef.shared.generated.resources.action_clear
import openksef.shared.generated.resources.action_ok
import openksef.shared.generated.resources.action_select_date
import org.jetbrains.compose.resources.stringResource

/**
 * A form field whose date is picked from a calendar. The date is shown in the display format of
 * [DateFormatter], while [isoDate] and [onDateChanged] always use ISO-8601 (`yyyy-MM-dd`), the
 * format KSeF requires.
 *
 * @param clearable whether the date is optional: the calendar then offers to clear it, which calls
 *   [onDateChanged] with a blank string.
 */
@Composable
fun DateField(
    isoDate: String,
    onDateChanged: (String) -> Unit,
    label: String,
    error: UiText?,
    modifier: Modifier = Modifier,
    clearable: Boolean = false,
) {
    var showPicker by rememberSaveable { mutableStateOf(false) }
    val selectDateLabel = stringResource(Res.string.action_select_date)
    val errorText = error?.asString()

    OutlinedTextField(
        value = DateFormatter.format(isoDate),
        onValueChange = {},
        readOnly = true,
        label = { Text(label) },
        // A button, so that the calendar can also be opened from the keyboard.
        trailingIcon = {
            IconButton(onClick = { showPicker = true }) {
                Icon(Icons.Default.DateRange, contentDescription = selectDateLabel)
            }
        },
        isError = errorText != null,
        supportingText = errorText?.let { { Text(it) } },
        singleLine = true,
        modifier =
            modifier
                .errorSemantics(errorText)
                // The text field consumes clicks, so they are observed before they reach it.
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(pass = PointerEventPass.Initial)
                        if (waitForUpOrCancellation(pass = PointerEventPass.Initial) != null) {
                            showPicker = true
                        }
                    }
                }
                .semantics {
                    onClick(label = selectDateLabel) {
                        showPicker = true
                        true
                    }
                },
    )

    if (showPicker) {
        IsoDatePickerDialog(
            isoDate = isoDate,
            onDateSelected = onDateChanged,
            onDismiss = { showPicker = false },
            onClear = if (clearable && isoDate.isNotBlank()) ({ onDateChanged("") }) else null,
        )
    }
}

/**
 * A calendar dialog that takes and returns ISO-8601 dates (`yyyy-MM-dd`). It calls [onDismiss]
 * after every choice.
 *
 * @param onClear shows a button that clears the date, unless `null`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IsoDatePickerDialog(
    isoDate: String,
    onDateSelected: (String) -> Unit,
    onDismiss: () -> Unit,
    onClear: (() -> Unit)? = null,
) {
    val state =
        rememberDatePickerState(initialSelectedDateMillis = DatePickerMillis.fromIsoDate(isoDate))
    val selectedMillis = state.selectedDateMillis

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    selectedMillis?.let { onDateSelected(DatePickerMillis.toIsoDate(it)) }
                    onDismiss()
                },
                enabled = selectedMillis != null,
            ) {
                Text(stringResource(Res.string.action_ok))
            }
        },
        dismissButton = {
            // One row, as the dialog would lay separate buttons out in reverse order.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onClear != null) {
                    TextButton(
                        onClick = {
                            onClear()
                            onDismiss()
                        }
                    ) {
                        Text(stringResource(Res.string.action_clear))
                    }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) }
            }
        },
    ) {
        // Scrolls when the window is too short for the whole month, e.g. a phone in landscape.
        DatePicker(state = state, modifier = Modifier.verticalScroll(rememberScrollState()))
    }
}
