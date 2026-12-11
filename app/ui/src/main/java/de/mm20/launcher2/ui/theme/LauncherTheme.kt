package de.mm20.launcher2.ui.theme

import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import de.mm20.launcher2.preferences.ui.ZerkaloSettings
import de.mm20.launcher2.ui.locals.LocalDarkTheme
import de.mm20.launcher2.ui.theme.transparency.LocalTransparencyScheme
import de.mm20.launcher2.ui.theme.transparency.TransparencyScheme
import de.mm20.launcher2.ui.theme.zerkalo.LocalZLook
import de.mm20.launcher2.ui.theme.zerkalo.LocalZPalette
import de.mm20.launcher2.ui.theme.zerkalo.colorScheme
import de.mm20.launcher2.ui.theme.zerkalo.materialShapes
import de.mm20.launcher2.ui.theme.zerkalo.paletteOf
import de.mm20.launcher2.ui.theme.zerkalo.rememberEffectsAllowed
import de.mm20.launcher2.ui.theme.zerkalo.typography
import org.koin.compose.koinInject

/**
 * Zerkalo draws everything from its own HUD palette (Signal or Terminal, picked in
 * Settings > Appearance), so Kvaesitso's colour, shape and font schemes are not used here.
 */
@Composable
fun LauncherTheme(
    content: @Composable () -> Unit
) {
    val zerkaloSettings: ZerkaloSettings = koinInject()
    val look by remember { zerkaloSettings.look }.collectAsState(null)

    val savedLook = look ?: return
    // Battery saver, or a low battery off the charger, turns the screen effects off.
    val effectsAllowed = rememberEffectsAllowed(savedLook.effectsAutoOff)
    val currentLook = remember(savedLook, effectsAllowed) {
        if (effectsAllowed) savedLook
        else savedLook.copy(scanlines = false, flicker = false, glitch = false)
    }
    val palette = paletteOf(currentLook.theme)

    val colorScheme = remember(palette) { palette.colorScheme() }
    val typography = remember(palette) { palette.typography() }
    val shapes = remember(palette) { palette.materialShapes() }

    CompositionLocalProvider(
        LocalDarkTheme provides true,
        LocalTransparencyScheme provides TransparencyScheme(
            background = 0.92f,
            surface = 1f,
            elevatedSurface = 1f,
        ),
        LocalZPalette provides palette,
        LocalZLook provides currentLook,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
