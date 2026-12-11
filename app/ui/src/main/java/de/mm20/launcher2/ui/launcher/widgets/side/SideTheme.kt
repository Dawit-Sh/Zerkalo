package de.mm20.launcher2.ui.launcher.widgets.side

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import de.mm20.launcher2.ui.theme.zerkalo.LocalZPalette
import de.mm20.launcher2.ui.theme.zerkalo.ZPalette

/**
 * Whether this side page is on screen with the launcher in front. The side pages stay
 * composed while you're on home (just moved out of view), so anything on them that moves
 * reads this and holds still while it's false: an off-screen page must draw nothing.
 */
val LocalSidePageShown = staticCompositionLocalOf<State<Boolean>> { mutableStateOf(true) }

/**
 * The wallpaper's Material You colours, as a dark scheme: the side pages are a dark room lit
 * by them. Worked out again only when the configuration changes, which is how Android tells
 * the launcher about a new wallpaper or theme.
 */
@Composable
fun rememberRoomScheme(): ColorScheme {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    return remember(configuration) { dynamicDarkColorScheme(context) }
}

/**
 * The side pages' world: Material You from the wallpaper and Android's own shapes and type,
 * none of the HUD's. Zerkalo's own HUD widgets placed here get the same colours.
 */
@Composable
fun SideTheme(content: @Composable () -> Unit) {
    val scheme = rememberRoomScheme()
    val base = LocalZPalette.current
    val palette = remember(scheme, base) { sidePalette(scheme, base) }
    MaterialTheme(colorScheme = scheme, shapes = Shapes(), typography = Typography()) {
        CompositionLocalProvider(
            LocalZPalette provides palette,
            LocalContentColor provides scheme.onSurface,
            content = content,
        )
    }
}

/** The HUD palette redone in the room's colours: no glow, grid, scanlines or mono type. */
internal fun sidePalette(s: ColorScheme, base: ZPalette): ZPalette = base.copy(
    bg = s.surface,
    panel = s.surfaceContainer,
    panelHigh = s.surfaceContainerHigh,
    accent = s.primary,
    onAccent = s.onPrimary,
    text = s.onSurface,
    muted = s.onSurfaceVariant,
    alert = s.error,
    info = s.tertiary,
    track = s.surfaceContainerHighest,
    border = s.outlineVariant,
    faint = s.primary.copy(alpha = 0.12f),
    glow = Color.Transparent,
    grid = Color.Transparent,
    cutCorners = false,
    body = FontFamily.Default,
    display = FontFamily.Default,
    headline = FontFamily.Default,
    scanlineAlpha = 0f,
    vignetteAlpha = 0f,
)
