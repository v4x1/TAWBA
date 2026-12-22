package com.v4x1.tawba.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v4x1.tawba.R
import com.v4x1.tawba.domain.Dhikr
import com.v4x1.tawba.ui.theme.Amiri

/** Adds a dhikr of the user's own, or changes [existing]. */
@Composable
fun DhikrEditor(
    existing: Dhikr?,
    onSave: (arabic: String, translation: String, repeat: Int, source: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var arabic by rememberSaveable { mutableStateOf(existing?.arabic.orEmpty()) }
    var translation by rememberSaveable { mutableStateOf(existing?.translation("").orEmpty()) }
    var source by rememberSaveable { mutableStateOf(existing?.source.orEmpty()) }
    var repeat by rememberSaveable { mutableStateOf((existing?.repeat ?: 1).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (existing == null) R.string.add_dhikr else R.string.edit_dhikr)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = arabic,
                    onValueChange = { arabic = it },
                    label = { Text(stringResource(R.string.field_arabic)) },
                    textStyle = TextStyle(fontFamily = Amiri, fontSize = 22.sp, textDirection = TextDirection.Rtl),
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = translation,
                    onValueChange = { translation = it },
                    label = { Text(stringResource(R.string.field_translation)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = source,
                    onValueChange = { source = it },
                    label = { Text(stringResource(R.string.field_source)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = repeat,
                    onValueChange = { new -> repeat = new.filter { it in '0'..'9' }.take(4) },
                    label = { Text(stringResource(R.string.field_repeat)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = arabic.isNotBlank(),
                onClick = { onSave(arabic, translation, repeat.toIntOrNull() ?: 1, source) },
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
