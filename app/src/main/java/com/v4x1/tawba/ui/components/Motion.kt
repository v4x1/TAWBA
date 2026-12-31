package com.v4x1.tawba.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.v4x1.tawba.ui.theme.SkyArt

/** How long most changes take: long enough to be seen, short enough never to be waited for. */
const val MOTION = 260

/** A tap target that sinks a little under the finger and springs back. */
fun Modifier.pressable(shape: Shape, role: Role = Role.Button, onClick: () -> Unit): Modifier = composed {
    val touch = remember { MutableInteractionSource() }
    val pressed by touch.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.96f else 1f,
        spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "press",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
        .clip(shape)
        .clickable(interactionSource = touch, indication = LocalIndication.current, role = role, onClick = onClick)
}

/** Fades and rises into place when it first appears; with [play] false it is simply there. */
fun Modifier.appear(play: Boolean = true, key: Any? = Unit): Modifier = composed {
    val shown = remember(key) { Animatable(if (play) 0f else 1f) }
    LaunchedEffect(shown) { shown.animateTo(1f, tween(MOTION + 60)) }
    graphicsLayer {
        alpha = shown.value
        translationY = (1f - shown.value) * 14.dp.toPx()
    }
}

/**
 * Text whose changed characters roll over, as a counter does. Read out as one piece, and never
 * mirrored, as it is for numbers.
 */
@Composable
fun RollingText(text: String, style: TextStyle, modifier: Modifier = Modifier) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Layout(
            modifier = modifier.clearAndSetSemantics { contentDescription = text },
            content = {
                // Never drawn. It says where the line's baseline is, which must not ride along with
                // a rolling digit.
                Text(text, style = style)
                Row {
                    text.forEachIndexed { index, character ->
                        // Counted from the end, so that a number growing longer keeps its last places.
                        key(text.length - index) { RollingCharacter(character, style) }
                    }
                }
            },
        ) { (line, digits), constraints ->
            val still = line.measure(constraints)
            val rolling = digits.measure(constraints)
            layout(rolling.width, rolling.height, mapOf(FirstBaseline to still[FirstBaseline])) {
                rolling.place(0, 0)
            }
        }
    }
}

@Composable
private fun RollingCharacter(character: Char, style: TextStyle) {
    AnimatedContent(
        targetState = character,
        transitionSpec = {
            (slideInVertically(tween(MOTION)) { it / 2 } + fadeIn(tween(MOTION)))
                .togetherWith(slideOutVertically(tween(MOTION)) { -it / 2 } + fadeOut(tween(MOTION / 2)))
                .using(SizeTransform(clip = false))
        },
        label = "digit",
    ) { shown -> Text(shown.toString(), style = style) }
}

/** One month gives way to the next from the side it comes from; mirrored with the page. */
fun <S> AnimatedContentTransitionScope<S>.turnPage(forward: Boolean): ContentTransform {
    val direction = if (forward) SlideDirection.Start else SlideDirection.End
    return (slideIntoContainer(direction, tween(MOTION + 40)) { it / 3 } + fadeIn(tween(MOTION + 40)))
        .togetherWith(slideOutOfContainer(direction, tween(MOTION + 40)) { it / 3 } + fadeOut(tween(MOTION / 2)))
}

/** A line of text that fades over to the next one. */
@Composable
fun FadingText(
    text: String,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.Center,
    content: @Composable (String) -> Unit,
) {
    AnimatedContent(
        targetState = text,
        modifier = modifier,
        contentAlignment = alignment,
        transitionSpec = { fadeIn(tween(MOTION)) togetherWith fadeOut(tween(MOTION / 2)) },
        label = "text",
    ) { content(it) }
}

/** The sky flows from one hour's colours to the next. */
@Composable
fun flowing(art: SkyArt): SkyArt {
    val slow = tween<Color>(900)
    val sky = art.sky.mapIndexed { index, (stop, color) ->
        key(index) {
            val shown by animateColorAsState(color, slow, label = "sky")
            stop to shown
        }
    }
    val sun by animateColorAsState(art.sun, slow, label = "sun")
    val back by animateColorAsState(art.duneBack, slow, label = "back")
    val front by animateColorAsState(art.duneFront, slow, label = "front")
    // The same object while nothing changes, so that the sky is not drawn anew each second.
    return remember(sky, sun, back, front, art.moon) {
        art.copy(sky = sky, sun = sun, duneBack = back, duneFront = front)
    }
}
