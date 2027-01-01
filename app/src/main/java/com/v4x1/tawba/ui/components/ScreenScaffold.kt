package com.v4x1.tawba.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v4x1.tawba.ui.theme.Gold
import com.v4x1.tawba.ui.theme.LocalSeason
import com.v4x1.tawba.ui.theme.headingFont

/** A scrolling screen with the page gradient, a full-width header and a centred body. */
@Composable
fun ScreenScaffold(
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    /** Lets the body reach both edges of the screen; it then adds its own margins. */
    edgeToEdge: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalSeason.current
    // On the five tabs the sky and the page colour lie behind the pages.
    val slot = LocalTabSlot.current
    val scroll = rememberScrollState()
    if (slot != null) SideEffect { slot.sky.follows(slot.page, scroll) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (slot == null) {
                    Modifier.background(Brush.verticalGradient(listOf(palette.backgroundTop, palette.backgroundBottom)))
                } else {
                    Modifier
                },
            )
            .verticalScroll(scroll),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().arriving(slot, rise = 16) { sky, page -> sky.header(page) }) { header() }
        val body = Modifier.arriving(slot, rise = 36) { sky, page -> sky.body(page) }
        Column(
            modifier = if (edgeToEdge) {
                body.fillMaxWidth().padding(vertical = 12.dp)
            } else {
                body
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

/** After a tap on the bar, a page's things rise [rise] dp into place. */
private inline fun Modifier.arriving(slot: TabSlot?, rise: Int, crossinline part: (TabSky, Int) -> Float): Modifier =
    if (slot == null) {
        this
    } else {
        graphicsLayer {
            val shown = part(slot.sky, slot.page)
            alpha = shown
            translationY = (1f - shown) * rise.dp.toPx()
        }
    }

/** Header with a title and a line under it. */
@Composable
fun TitleHeader(title: String, subtitle: String) {
    SunsetHeader(minHeight = 150.dp) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp, start = 16.dp, end = 16.dp, bottom = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                fontFamily = headingFont,
                fontSize = 36.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(text = subtitle, color = Gold, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
