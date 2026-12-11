package de.mm20.launcher2.ui.launcher.widgets.side

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import de.mm20.launcher2.ui.theme.zerkalo.SignalPalette
import de.mm20.launcher2.ui.theme.zerkalo.TerminalPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SidePaletteTest {

    private val room = darkColorScheme(
        primary = Color(0xFFD0BCFF),
        onPrimary = Color(0xFF381E72),
        surfaceContainer = Color(0xFF211F26),
        onSurface = Color(0xFFE6E0E9),
        onSurfaceVariant = Color(0xFFCAC4D0),
        tertiary = Color(0xFFEFB8C8),
    )

    @Test
    fun hudWidgetsTakeTheRoomsColours() {
        val p = sidePalette(room, SignalPalette)
        assertEquals(room.primary, p.accent)
        assertEquals(room.onPrimary, p.onAccent)
        assertEquals(room.surfaceContainer, p.panel)
        assertEquals(room.onSurface, p.text)
        assertEquals(room.onSurfaceVariant, p.muted)
        assertEquals(room.tertiary, p.info)
    }

    @Test
    fun nothingOfTheHudsScreenComesAlong() {
        for (base in listOf(SignalPalette, TerminalPalette)) {
            val p = sidePalette(room, base)
            assertFalse(p.cutCorners)
            assertEquals(0f, p.scanlineAlpha)
            assertEquals(0f, p.vignetteAlpha)
            assertEquals(Color.Transparent, p.glow)
            assertEquals(Color.Transparent, p.grid)
            assertEquals(FontFamily.Default, p.body)
            assertEquals(FontFamily.Default, p.display)
        }
    }

    @Test
    fun itStaysTheSameThemeUnderneath() {
        // The HUD widgets still know which theme they're in (their wording follows it).
        for (base in listOf(SignalPalette, TerminalPalette)) {
            val p = sidePalette(room, base)
            assertEquals(base.theme, p.theme)
            assertEquals(base.prompt, p.prompt)
        }
    }
}
