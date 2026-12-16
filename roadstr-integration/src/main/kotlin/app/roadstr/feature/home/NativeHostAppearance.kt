package app.roadstr.feature.home

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

/** Space occupied by the embedding dashboard; the map keeps the full viewport. */
val LocalNativeHostBottomInset = staticCompositionLocalOf { 0.dp }

/** The embedding app owns system bar contrast. */
val LocalNativeHostOwnsSystemBars = staticCompositionLocalOf { false }

/** A separate host page is currently covering the map and owns status contrast. */
val LocalNativeHostPageCovered = staticCompositionLocalOf { false }

val LocalNativeHostVoyagerSkin = staticCompositionLocalOf { false }

@androidx.compose.runtime.Composable
fun NativeHostMapTheme(content: @androidx.compose.runtime.Composable () -> Unit) {
    if (!LocalNativeHostVoyagerSkin.current) { content(); return }
    val original = androidx.compose.material3.MaterialTheme.colorScheme
    androidx.compose.material3.MaterialTheme(colorScheme = original.copy(
        surface = androidx.compose.ui.graphics.Color(0xFF181620),
        onSurface = androidx.compose.ui.graphics.Color(0xFFF8F7FC),
        onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFFAAA6B8),
        onPrimary = androidx.compose.ui.graphics.Color.White,
        surfaceVariant = androidx.compose.ui.graphics.Color(0xFF22202C),
        primaryContainer = original.primary.copy(alpha = .18f),
        onPrimaryContainer = androidx.compose.ui.graphics.Color(0xFFF8F7FC),
        outline = androidx.compose.ui.graphics.Color.White.copy(alpha = .13f),
        outlineVariant = androidx.compose.ui.graphics.Color.White.copy(alpha = .13f),
    )) {
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides androidx.compose.ui.graphics.Color(0xFFF8F7FC)) {
            content()
        }
    }
}
