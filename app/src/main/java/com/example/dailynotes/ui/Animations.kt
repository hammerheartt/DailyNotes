package com.example.dailynotes.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/** One speed for the whole app. */
const val ANIMATION_MILLIS = 150

fun <T> fastAnimation(): TweenSpec<T> = tween(ANIMATION_MILLIS)

/** A quick fade and a tiny zoom every time key changes, but not when it is shown the first time. */
@Composable
fun Modifier.popIn(key: Any): Modifier {
    var wasShown by remember { mutableStateOf(false) }
    // A new key starts at 0 right away, so the new content is never visible before the animation.
    val progress = remember(key) { Animatable(if (wasShown) 0f else 1f) }

    LaunchedEffect(key) {
        wasShown = true
        progress.animateTo(1f, fastAnimation())
    }

    return graphicsLayer {
        alpha = progress.value
        scaleX = 0.96f + 0.04f * progress.value
        scaleY = scaleX
    }
}
