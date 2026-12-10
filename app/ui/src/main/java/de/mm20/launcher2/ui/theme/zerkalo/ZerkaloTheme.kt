package de.mm20.launcher2.ui.theme.zerkalo

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import de.mm20.launcher2.preferences.ZerkaloTheme
import de.mm20.launcher2.preferences.ui.ZerkaloLook
import de.mm20.launcher2.ui.R

/**
 * The fonts of the HUD. All of them are free fonts from Google Fonts (SIL OFL 1.1),
 * see app/ui/fonts.
 */
object ZFonts {
    val Vt323 = FontFamily(Font(R.font.vt323_regular))
    val ShareTechMono = FontFamily(Font(R.font.share_tech_mono_regular))
    val PlexMono = FontFamily(
        Font(R.font.ibm_plex_mono_regular, FontWeight.Normal),
        Font(R.font.ibm_plex_mono_medium, FontWeight.Medium),
    )
    val Rajdhani = FontFamily(
        Font(R.font.rajdhani_semibold, FontWeight.SemiBold),
        Font(R.font.rajdhani_bold, FontWeight.Bold),
    )
}

/**
 * Everything a theme decides. Widgets and screens only read from here (through [Z]), so a new
 * theme means a new palette, not new widgets.
 */
@Immutable
data class ZPalette(
    val theme: ZerkaloTheme,
    /** Screen background */
    val bg: Color,
    /** Panel fill */
    val panel: Color,
    /** Buttons and raised things on a panel */
    val panelHigh: Color,
    /** The one bright colour: headings, the clock, active things */
    val accent: Color,
    /** Text on a solid accent fill */
    val onAccent: Color,
    /** Normal text */
    val text: Color,
    /** Secondary text, labels */
    val muted: Color,
    /** Green: only ever means OK / done */
    val ok: Color,
    /** Warnings, hot values, countdowns */
    val alert: Color,
    /** Second highlight (times, weather) */
    val info: Color,
    /** Empty cells of a bar */
    val track: Color,
    /** Panel border */
    val border: Color,
    /** Faint accent fill (dock keys, selected rows) */
    val faint: Color,
    /** Glow around the clock and big text */
    val glow: Color,
    /** The background grid lines (transparent = no grid) */
    val grid: Color,
    /** Glitch split colours */
    val glitchA: Color,
    val glitchB: Color,
    /** Cut panels (Signal) or plain terminal boxes (Terminal) */
    val cutCorners: Boolean,
    /** The prompt in front of commands */
    val prompt: String,
    /** Body text font */
    val body: FontFamily,
    /** Big display font (clock, titles) */
    val display: FontFamily,
    /** Headline font for screens like Settings */
    val headline: FontFamily,
    /** Scanline darkness, 0..1 */
    val scanlineAlpha: Float,
    /** Vignette darkness at the corners, 0..1 */
    val vignetteAlpha: Float,
) {
    val isTerminal: Boolean get() = theme == ZerkaloTheme.Terminal
}

private fun Color.a(alpha: Float) = copy(alpha = alpha)

val SignalPalette = ZPalette(
    theme = ZerkaloTheme.Signal,
    bg = Color(0xFF0A0A0C),
    panel = Color(0xFF111115),
    panelHigh = Color(0xFF1A1A20),
    accent = Color(0xFFF3E600),
    onAccent = Color(0xFF0A0A0C),
    text = Color(0xFFE9E9EC),
    muted = Color(0xFF8E939C),
    ok = Color(0xFF39FF7A),
    alert = Color(0xFFFF3355),
    info = Color(0xFF00E1FF),
    track = Color(0xFF24242A),
    border = Color(0xFFF3E600).a(0.45f),
    faint = Color(0xFFF3E600).a(0.10f),
    glow = Color(0xFFF3E600).a(0.40f),
    grid = Color.White.a(0.025f),
    glitchA = Color(0xFF00E1FF),
    glitchB = Color(0xFFFF3355),
    cutCorners = true,
    prompt = "node07:~$",
    body = ZFonts.ShareTechMono,
    display = ZFonts.Vt323,
    headline = ZFonts.Rajdhani,
    scanlineAlpha = 0.28f,
    vignetteAlpha = 0.68f,
)

private val Phosphor = Color(0xFF39FF7A)

val TerminalPalette = ZPalette(
    theme = ZerkaloTheme.Terminal,
    bg = Color(0xFF040705),
    panel = Color(0xFF07100A),
    panelHigh = Color(0xFF0C1A10),
    accent = Phosphor,
    onAccent = Color(0xFF040705),
    text = Phosphor,
    muted = Phosphor.a(0.62f).compositeOver(Color(0xFF040705)),
    ok = Phosphor,
    alert = Color(0xFFFFB000),
    info = Color(0xFFB6FFCF),
    track = Phosphor.a(0.14f).compositeOver(Color(0xFF040705)),
    border = Phosphor.a(0.55f),
    faint = Phosphor.a(0.08f),
    glow = Phosphor.a(0.55f),
    grid = Color.Transparent,
    glitchA = Color(0xFFB6FFCF),
    glitchB = Color(0xFF0E7A36),
    cutCorners = false,
    prompt = "ghost@pixel:~$",
    body = ZFonts.PlexMono,
    display = ZFonts.Vt323,
    headline = ZFonts.Vt323,
    scanlineAlpha = 0.35f,
    vignetteAlpha = 0.75f,
)

fun paletteOf(theme: ZerkaloTheme): ZPalette = when (theme) {
    ZerkaloTheme.Signal -> SignalPalette
    ZerkaloTheme.Terminal -> TerminalPalette
}

/**
 * The current palette and look switches.
 */
val LocalZPalette = staticCompositionLocalOf { SignalPalette }
val LocalZLook = staticCompositionLocalOf { ZerkaloLook() }

/**
 * The cut-corner shape of the Signal panels: top-right and bottom-left corners cut.
 * Square for the Terminal theme.
 */
fun ZPalette.panelShape(cut: Dp = 14.dp): CornerBasedShape =
    if (cutCorners) CutCornerShape(topStart = 0.dp, topEnd = cut, bottomEnd = 0.dp, bottomStart = cut)
    else RoundedCornerShape(0.dp)

fun ZPalette.smallShape(): CornerBasedShape = panelShape(8.dp)

fun ZPalette.materialShapes(): Shapes = Shapes(
    extraSmall = panelShape(4.dp),
    small = panelShape(8.dp),
    medium = panelShape(14.dp),
    large = panelShape(16.dp),
    largeIncreased = panelShape(18.dp),
    extraLarge = panelShape(20.dp),
    extraLargeIncreased = panelShape(22.dp),
    extraExtraLarge = panelShape(24.dp),
)

fun ZPalette.colorScheme(): ColorScheme {
    val container = accent.a(0.22f).compositeOver(panel)
    val secondaryContainer = (if (isTerminal) accent.a(0.14f) else info.a(0.18f)).compositeOver(panel)
    return ColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = container,
        onPrimaryContainer = accent,
        inversePrimary = onAccent,
        secondary = if (isTerminal) accent else info,
        onSecondary = onAccent,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = if (isTerminal) accent else info,
        tertiary = alert,
        onTertiary = onAccent,
        tertiaryContainer = alert.a(0.22f).compositeOver(panel),
        onTertiaryContainer = alert,
        background = bg,
        onBackground = text,
        surface = panel,
        onSurface = text,
        surfaceVariant = panelHigh,
        onSurfaceVariant = muted,
        surfaceTint = panel,
        inverseSurface = text,
        inverseOnSurface = bg,
        error = alert,
        onError = onAccent,
        errorContainer = alert.a(0.22f).compositeOver(panel),
        onErrorContainer = alert,
        outline = border.compositeOver(panel),
        outlineVariant = track,
        scrim = Color.Black,
        surfaceBright = panelHigh,
        surfaceDim = bg,
        surfaceContainer = panel,
        surfaceContainerHigh = panelHigh,
        surfaceContainerHighest = accent.a(0.08f).compositeOver(panelHigh),
        surfaceContainerLow = accent.a(0.03f).compositeOver(bg),
        surfaceContainerLowest = bg,
        primaryFixed = accent,
        primaryFixedDim = accent.a(0.8f).compositeOver(bg),
        onPrimaryFixed = onAccent,
        onPrimaryFixedVariant = onAccent,
        secondaryFixed = info,
        secondaryFixedDim = info.a(0.8f).compositeOver(bg),
        onSecondaryFixed = onAccent,
        onSecondaryFixedVariant = onAccent,
        tertiaryFixed = alert,
        tertiaryFixedDim = alert.a(0.8f).compositeOver(bg),
        onTertiaryFixed = onAccent,
        onTertiaryFixedVariant = onAccent,
    )
}

fun ZPalette.typography(): Typography {
    val base = Typography()
    // VT323 has a small x-height, so it is set larger than other fonts.
    val displayScale = if (headline == ZFonts.Vt323) 1.25f else 1.05f
    fun TextStyle.head(weight: FontWeight = FontWeight.Bold) = copy(
        fontFamily = headline,
        fontWeight = if (headline == ZFonts.Vt323) FontWeight.Normal else weight,
        fontSize = fontSize * displayScale,
        lineHeight = lineHeight * displayScale,
        letterSpacing = 0.02.em,
    )

    fun TextStyle.mono(weight: FontWeight = FontWeight.Normal) = copy(
        fontFamily = body,
        fontWeight = if (body == ZFonts.ShareTechMono) FontWeight.Normal else weight,
        letterSpacing = 0.02.em,
    )
    return base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = display),
        displayMedium = base.displayMedium.copy(fontFamily = display),
        displaySmall = base.displaySmall.copy(fontFamily = display),
        displayLargeEmphasized = base.displayLargeEmphasized.copy(fontFamily = display),
        displayMediumEmphasized = base.displayMediumEmphasized.copy(fontFamily = display),
        displaySmallEmphasized = base.displaySmallEmphasized.copy(fontFamily = display),
        headlineLarge = base.headlineLarge.head(),
        headlineMedium = base.headlineMedium.head(),
        headlineSmall = base.headlineSmall.head(),
        headlineLargeEmphasized = base.headlineLargeEmphasized.head(),
        headlineMediumEmphasized = base.headlineMediumEmphasized.head(),
        headlineSmallEmphasized = base.headlineSmallEmphasized.head(),
        titleLarge = base.titleLarge.head(FontWeight.SemiBold),
        titleLargeEmphasized = base.titleLargeEmphasized.head(),
        titleMedium = base.titleMedium.mono(FontWeight.Medium),
        titleMediumEmphasized = base.titleMediumEmphasized.mono(FontWeight.Medium),
        titleSmall = base.titleSmall.mono(FontWeight.Medium),
        titleSmallEmphasized = base.titleSmallEmphasized.mono(FontWeight.Medium),
        bodyLarge = base.bodyLarge.mono(),
        bodyLargeEmphasized = base.bodyLargeEmphasized.mono(FontWeight.Medium),
        bodyMedium = base.bodyMedium.mono(),
        bodyMediumEmphasized = base.bodyMediumEmphasized.mono(FontWeight.Medium),
        bodySmall = base.bodySmall.mono(),
        bodySmallEmphasized = base.bodySmallEmphasized.mono(FontWeight.Medium),
        labelLarge = base.labelLarge.mono(FontWeight.Medium),
        labelLargeEmphasized = base.labelLargeEmphasized.mono(FontWeight.Medium),
        labelMedium = base.labelMedium.mono(FontWeight.Medium),
        labelMediumEmphasized = base.labelMediumEmphasized.mono(FontWeight.Medium),
        labelSmall = base.labelSmall.mono(FontWeight.Medium),
        labelSmallEmphasized = base.labelSmallEmphasized.mono(FontWeight.Medium),
    )
}

/**
 * Text styles of the HUD pieces.
 */
object ZText {
    fun body(p: ZPalette) = TextStyle(fontFamily = p.body, fontSize = 13.sp, letterSpacing = 0.02.em)
    fun small(p: ZPalette) = TextStyle(fontFamily = p.body, fontSize = 11.sp, letterSpacing = 0.08.em)
    fun key(p: ZPalette) = TextStyle(fontFamily = p.display, fontSize = 22.sp, lineHeight = 22.sp)
}
