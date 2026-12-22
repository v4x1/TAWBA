package com.v4x1.tawba.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v4x1.tawba.R
import com.v4x1.tawba.data.TasbihDhikr
import com.v4x1.tawba.ui.components.ScreenScaffold
import com.v4x1.tawba.ui.components.SunsetHeader
import com.v4x1.tawba.ui.theme.ArefRuqaa
import com.v4x1.tawba.ui.theme.Cream
import com.v4x1.tawba.ui.theme.Gold
import kotlin.math.abs
import kotlinx.coroutines.launch

private val Targets = listOf(33, 99, 100)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TasbihScreen(viewModel: TasbihViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val tasbih = settings.tasbih
    val chosen = viewModel.dhikr.firstOrNull { it.id == tasbih.dhikrId } ?: viewModel.dhikr.firstOrNull()

    // The number inside the current round: after 33 of 33 the next bead is 1 of 33.
    val inRound = if (tasbih.count == 0) 0 else (tasbih.count - 1) % tasbih.target + 1
    val rounds = if (tasbih.count == 0) 0 else tasbih.count / tasbih.target

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resetText = stringResource(R.string.counter_reset)
    val undo = stringResource(R.string.action_undo)
    var choosing by rememberSaveable { mutableStateOf(false) }
    var custom by rememberSaveable { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        ScreenScaffold(
            header = { DhikrHeader(chosen) { choosing = true } },
        ) {
            val description = stringResource(R.string.tasbih_count_description, inRound.toString(), tasbih.target.toString())
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.action_count),
                        onClick = viewModel::count,
                    )
                    .semantics { contentDescription = description },
            ) {
                Text(inRound.toString(), fontSize = 76.sp, color = Cream)
                Text(stringResource(R.string.of_target, tasbih.target.toString()), color = Gold, fontSize = 17.sp)
                if (rounds > 0) {
                    Text(
                        stringResource(R.string.rounds_done, rounds.toString()),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Beads(count = tasbih.count, onCount = viewModel::count)
            Text(stringResource(R.string.tap_beads), style = MaterialTheme.typography.bodyMedium)

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                Targets.forEach { target ->
                    TargetButton(target.toString(), tasbih.target == target) { viewModel.setTarget(target) }
                }
                TargetButton(
                    if (tasbih.target in Targets) stringResource(R.string.target_custom) else tasbih.target.toString(),
                    tasbih.target !in Targets,
                ) { custom = true }
                OutlinedButton(
                    modifier = Modifier.heightIn(min = 48.dp),
                    onClick = {
                        val before = tasbih.count
                        if (before == 0) return@OutlinedButton
                        viewModel.reset()
                        scope.launch {
                            val result = snackbar.showSnackbar(resetText, undo, duration = SnackbarDuration.Long)
                            if (result == SnackbarResult.ActionPerformed) viewModel.restore(before)
                        }
                    },
                ) { Text(stringResource(R.string.action_reset)) }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }

    if (choosing) {
        AlertDialog(
            onDismissRequest = { choosing = false },
            title = { Text(stringResource(R.string.choose_dhikr)) },
            confirmButton = {
                TextButton(onClick = { choosing = false }) { Text(stringResource(R.string.action_cancel)) }
            },
            text = {
                Column {
                    viewModel.dhikr.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.RadioButton) {
                                    if (item.id != chosen?.id) viewModel.choose(item.id)
                                    choosing = false
                                }
                                .heightIn(min = 52.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = item.id == chosen?.id, onClick = null)
                            Text(item.arabic, fontFamily = ArefRuqaa, fontSize = 20.sp, modifier = Modifier.padding(start = 12.dp))
                        }
                    }
                }
            },
        )
    }

    if (custom) {
        var text by rememberSaveable { mutableStateOf("") }
        val value = text.toIntOrNull()?.takeIf { it in 1..10_000 }
        AlertDialog(
            onDismissRequest = { custom = false },
            title = { Text(stringResource(R.string.target_custom)) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { new -> text = new.filter { it in '0'..'9' }.take(5) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = value != null,
                    onClick = {
                        value?.let(viewModel::setTarget)
                        custom = false
                    },
                ) { Text(stringResource(R.string.action_done)) }
            },
            dismissButton = {
                TextButton(onClick = { custom = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun DhikrHeader(dhikr: TasbihDhikr?, onChoose: () -> Unit) {
    SunsetHeader(minHeight = 150.dp) {
        Text(
            text = dhikr?.arabic ?: stringResource(R.string.tasbih_title),
            fontFamily = ArefRuqaa,
            fontSize = 34.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 56.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClickLabel = stringResource(R.string.choose_dhikr), onClick = onChoose)
                .padding(horizontal = 16.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun TargetButton(label: String, selected: Boolean, onClick: () -> Unit) {
    if (selected) {
        Button(onClick = onClick, modifier = Modifier.heightIn(min = 48.dp)) { Text(label) }
    } else {
        OutlinedButton(onClick = onClick, modifier = Modifier.heightIn(min = 48.dp)) { Text(label) }
    }
}

// Bead positions along the string. One bead crosses the gap in the middle at each count.
private val Slots = floatArrayOf(-0.03f, 0.07f, 0.17f, 0.27f, 0.37f, 0.63f, 0.73f, 0.83f, 0.93f, 1.03f)

/** Beads on a curved string. A tap or a swipe slides one bead across. */
@Composable
private fun Beads(count: Int, onCount: () -> Unit) {
    val slide = remember { Animatable(1f) }
    var last by remember { mutableStateOf(count) }
    LaunchedEffect(count) {
        val counted = count > last
        last = count
        if (counted) {
            slide.snapTo(0f)
            slide.animateTo(1f, tween(220))
        }
    }
    val countNow by rememberUpdatedState(onCount)
    val label = stringResource(R.string.action_count)

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(130.dp)
            .clickable(onClickLabel = label, role = Role.Button) { countNow() }
            .pointerInput(Unit) {
                var moved = 0f
                detectHorizontalDragGestures(
                    onDragStart = { moved = 0f },
                    onDragEnd = { if (abs(moved) > 24.dp.toPx()) countNow() },
                ) { change, amount ->
                    change.consume()
                    moved += amount
                }
            },
    ) {
        val string = Path().apply {
            moveTo(0f, size.height * 0.15f)
            quadraticTo(size.width / 2, size.height * 1.25f, size.width, size.height * 0.15f)
        }
        drawPath(string, Gold.copy(alpha = 0.8f), style = Stroke(2.dp.toPx()))
        val p = slide.value
        for (i in 1 until Slots.size) {
            // At rest (p = 1 or 0) the beads sit exactly on the same positions.
            val t = if (p >= 1f) Slots[i] else Slots[i] + (Slots[i - 1] - Slots[i]) * p
            bead(t)
        }
    }
}

private fun DrawScope.bead(t: Float) {
    if (t < 0f || t > 1f) return
    // The same quadratic curve as the string.
    val x = size.width * t
    val start = size.height * 0.15f
    val control = size.height * 1.25f
    val y = (1 - t) * (1 - t) * start + 2 * (1 - t) * t * control + t * t * start
    val radius = 15.dp.toPx()
    val counted = t < 0.5f
    val colors = if (counted) {
        listOf(Color(0xFFFFEBC8), Color(0xFFF09A5C))
    } else {
        listOf(Color(0xFFB0704A), Color(0xFF4C2138))
    }
    val center = Offset(x, y)
    drawCircle(Brush.radialGradient(colors, center - Offset(radius * 0.35f, radius * 0.35f), radius * 1.5f), radius, center)
}
