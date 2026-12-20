package com.voyager.voyager.core.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp

object VoyagerColors {
    val Ground = Color(0xFF02040F)
    val Surface = Color(0xFF0D1024)
    val SurfaceRaised = Color(0xFF161A33)
    val Accent = Color(0xFF812DF8)
    val AccentLight = Color(0xFFBCBBFC)
    val AccentMid = Color(0xFF8B5CF6)
    val TextPrimary = Color(0xFFEDEBFB)
    val TextSecondary = Color(0xFF9A9AB8)
    val Border = Color(0xFF242847)
    val Success = Color(0xFF3DD68C)
    val Warning = Color(0xFFFFB020)
    val Error = Color(0xFFF2555A)
}

data class VoyagerPalette(
    val background: Color = VoyagerColors.Ground,
    val surface: Color = VoyagerColors.Surface,
    val surfaceRaised: Color = VoyagerColors.SurfaceRaised,
    val accent: Color = VoyagerColors.Accent,
    val accentLight: Color = VoyagerColors.AccentLight,
    val textPrimary: Color = VoyagerColors.TextPrimary,
    val textSecondary: Color = VoyagerColors.TextSecondary,
    val border: Color = VoyagerColors.Border,
)

val LocalVoyagerImperialUnits = staticCompositionLocalOf { false }

val LocalVoyagerPalette = staticCompositionLocalOf { VoyagerPalette() }

private val LightPalette = VoyagerPalette(
    background = Color(0xFFF5F5FA), surface = Color.White, surfaceRaised = Color(0xFFEDEBF7),
    accent = Color(0xFF6D28D9), accentLight = Color(0xFF6D5FD3), textPrimary = Color(0xFF1A1B2E),
    textSecondary = Color(0xFF5C5C74), border = Color(0xFFDCDCE8),
)

private val AutomotiveColorScheme = darkColorScheme(
    primary = VoyagerColors.Accent,
    onPrimary = Color.White,
    background = VoyagerColors.Ground,
    onBackground = VoyagerColors.TextPrimary,
    surface = VoyagerColors.SurfaceRaised,
    onSurface = VoyagerColors.TextPrimary,
    surfaceVariant = VoyagerColors.SurfaceRaised,
    onSurfaceVariant = VoyagerColors.TextSecondary,
    outline = Color.White,
    outlineVariant = Color.White,
    error = VoyagerColors.Error,
)

@Composable
fun VoyagerTheme(light: Boolean = false, imperial: Boolean = false, content: @Composable () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val view = androidx.compose.ui.platform.LocalView.current
    // Rotation can reset the window's edge-to-edge appearance without changing the theme.
    androidx.compose.runtime.key(androidx.compose.ui.platform.LocalConfiguration.current) {
        androidx.compose.runtime.SideEffect {
            var owner = context
            while (owner is android.content.ContextWrapper && owner !is android.app.Activity) owner = owner.baseContext
            (owner as? android.app.Activity)?.let { activity ->
                val controller = androidx.core.view.WindowCompat.getInsetsController(activity.window, view)
                controller.isAppearanceLightStatusBars = light
                controller.isAppearanceLightNavigationBars = false
                activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
                activity.window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION)
                if (android.os.Build.VERSION.SDK_INT >= 29) activity.window.isNavigationBarContrastEnforced = false
                @Suppress("DEPRECATION")
                activity.window.navigationBarColor = android.graphics.Color.BLACK
            }
        }
    }
    val palette = if (light) LightPalette else VoyagerPalette()
    MaterialTheme(
        colorScheme = if (light) lightColorScheme(primary = palette.accent, onPrimary = Color.White,
            background = palette.background, onBackground = palette.textPrimary, surface = palette.surface,
            onSurface = palette.textPrimary, onSurfaceVariant = palette.textSecondary,
            outline = Color.Black, outlineVariant = Color.Black) else AutomotiveColorScheme,
        typography = MaterialTheme.typography.copy(
            bodyLarge = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 24.sp),
            bodyMedium = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp),
            headlineMedium = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp),
        ),
    ) {
        CompositionLocalProvider(androidx.compose.material3.LocalTextStyle provides MaterialTheme.typography.bodyMedium, LocalContentColor provides palette.textPrimary, LocalVoyagerPalette provides palette, LocalVoyagerImperialUnits provides imperial) {
            content()
        }
    }
}
