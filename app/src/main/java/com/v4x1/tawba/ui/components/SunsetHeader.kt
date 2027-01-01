package com.v4x1.tawba.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp

/**
 * The top of a screen: the living sky behind [content]. It grows when large font sizes need more
 * room, so text is never clipped. On the five tabs one sky lies behind all of them, and this only
 * says how much room it wants.
 */
@Composable
fun SunsetHeader(
    minHeight: Dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val slot = LocalTabSlot.current
    val room = Modifier
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.statusBars)
        .heightIn(min = minHeight)
    if (slot != null) {
        Box(
            modifier = modifier.onSizeChanged { slot.sky.measured(slot.page, it.height) }.then(room),
            content = content,
        )
    } else {
        Box(modifier.fillMaxWidth().clipToBounds()) {
            LivingSky(Modifier.matchParentSize())
            Box(room, content = content)
        }
    }
}
