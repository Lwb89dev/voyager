package app.roadstr.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp

/** Roadstr's screen gradient and two ambient accent glows, shared by full-screen host pages. */
@Composable
fun VoyagerPageBackground(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.red < 0.5f
    Canvas(modifier.fillMaxSize()) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        drawRect(Brush.linearGradient(
            0f to lerp(colors.background, colors.primary, if (dark) 0.13f else 0.07f),
            0.46f to colors.background,
            1f to lerp(colors.background, colors.primary, if (dark) 0.06f else 0.025f),
            end = Offset(size.width, size.height),
        ))
        val radius = size.minDimension * 0.52f
        val opacity = if (dark) 0.12f else 0.065f
        val top = Offset(size.width * 0.92f, size.height * 0.03f)
        val bottom = Offset(size.width * 0.08f, size.height * 0.92f)
        drawCircle(Brush.radialGradient(
            listOf(colors.primary.copy(alpha = opacity), colors.primary.copy(alpha = 0f)),
            center = top, radius = radius,
        ), radius = radius, center = top)
        drawCircle(Brush.radialGradient(
            listOf(colors.primary.copy(alpha = opacity * 0.55f), colors.primary.copy(alpha = 0f)),
            center = bottom, radius = radius * 0.8f,
        ), radius = radius * 0.8f, center = bottom)
    }
}
