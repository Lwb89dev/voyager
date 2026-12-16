package com.voyager.voyager.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Wraps an opaque full-screen overlay so touches on empty areas never leak to the map behind it,
 * while keeping child scrollables (`LazyColumn`, `verticalScroll`, `Slider`) completely unobstructed.
 */
@Composable
fun VoyagerInputBarrier(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize().pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent(PointerEventPass.Main).changes.forEach { it.consume() }
                }
            },
        )
        content()
    }
}
