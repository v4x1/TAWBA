package com.v4x1.tawba.ui.components

import androidx.annotation.StringRes
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.v4x1.tawba.R
import com.v4x1.tawba.ui.theme.Cream
import com.v4x1.tawba.ui.theme.Ember
import com.v4x1.tawba.ui.theme.Gold
import com.v4x1.tawba.ui.theme.LocalSeason
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

@Composable
fun SettingsSection(@StringRes title: Int?, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        if (title != null) Text(
            stringResource(title),
            color = Gold,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier
                .found(stringResource(title))
                .padding(start = 8.dp, bottom = 6.dp)
                .semantics { heading() },
        )
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(LocalSeason.current.surface)
                // Lines that come or go open and close the box smoothly.
                .animateContentSize()
                .padding(vertical = 6.dp),
        ) { content() }
    }
}

/** A settings line with its current value; tapping it runs [onClick]. */
@Composable
fun SettingsRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .found(label)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(label, modifier = Modifier.weight(1f))
        FadingText(value, Modifier.widthIn(max = 170.dp), Alignment.CenterEnd) {
            Text(it, color = Gold, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End)
        }
        // Points towards the end of the line, to the left in Arabic.
        Icon(
            painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = Gold,
            modifier = Modifier.size(16.dp),
        )
    }
}

/** A settings line that opens a list of exclusive choices. */
@Composable
fun <T> ChoiceRow(label: String, options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    SettingsRow(label, options.firstOrNull { it.first == selected }?.second.orEmpty()) { open = true }
    if (open) ChoiceDialog(label, options, selected, onDismiss = { open = false }, onSelect = onSelect)
}

/** A list of exclusive choices; picking one closes it. */
@Composable
fun <T> ChoiceDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onDismiss: () -> Unit,
    onSelect: (T) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
        text = {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .selectableGroup(),
            ) {
                options.forEach { (option, name) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(selected = option == selected, role = Role.RadioButton) {
                                onSelect(option)
                                onDismiss()
                            }
                            .heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = option == selected, onClick = null)
                        Text(name, modifier = Modifier.padding(start = 12.dp))
                    }
                }
            }
        },
    )
}

/** Minus and plus buttons around a value. Numbers and signs are not mirrored. */
@Composable
fun Stepper(label: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1f))
        val less = stringResource(R.string.action_decrease, label)
        val more = stringResource(R.string.action_increase, label)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = onMinus,
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = less },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                ) { Text("−") }
                RollingText(value, LocalTextStyle.current, Modifier.padding(horizontal = 10.dp))
                OutlinedButton(
                    onClick = onPlus,
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = more },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                ) { Text("+") }
            }
        }
    }
}

/** The switch of the design. It only shows the state; the line around it takes the touch. */
@Composable
fun GoldSwitch(checked: Boolean) {
    val place by animateFloatAsState(if (checked) 1f else 0f, label = "switch")
    Box(
        Modifier
            .size(width = 52.dp, height = 30.dp)
            .clip(CircleShape)
            .background(SolidColor(Cream.copy(alpha = 0.22f)))
            // The gold comes in as the knob crosses.
            .background(Brush.horizontalGradient(listOf(Gold, Ember)), alpha = place.coerceIn(0f, 1f))
            .padding(3.dp),
    ) {
        Box(
            Modifier
                // Moves towards the end of the line when on.
                .offset { IntOffset((22.dp.toPx() * place).roundToInt(), 0) }
                .size(24.dp)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}

/** A settings line with an on/off switch; the whole line is the touch target. */
@Composable
fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .found(label)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(label, modifier = Modifier.weight(1f))
        GoldSwitch(checked)
    }
}

/** The name of the line a search has led to. */
val LocalFound = compositionLocalOf<String?> { null }

/** The line a search has led to is brought into view and lit for a moment. */
@Composable
fun Modifier.found(name: String): Modifier {
    if (LocalFound.current != name) return this
    val view = remember { BringIntoViewRequester() }
    val light = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        // After the page has slid in.
        delay(350)
        view.bringIntoView()
        light.animateTo(1f, tween(250))
        delay(1600)
        light.animateTo(0f, tween(900))
    }
    return bringIntoViewRequester(view).drawWithContent {
        drawRect(Gold, alpha = 0.22f * light.value)
        drawContent()
    }
}
