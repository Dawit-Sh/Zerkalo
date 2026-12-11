package de.mm20.launcher2.icons.transformations

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toBitmap
import de.mm20.launcher2.icons.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.BreakIterator
import kotlin.coroutines.coroutineContext
import kotlin.math.max

/**
 * Tints icons that have no monochrome layer. With [checked] (the default for every app),
 * the result is checked and may fall back to own colours, a duotone or the first letter.
 * Without it (someone picked "tinted" for one app), it is tinted whatever the check says.
 */
internal class ForceThemedIconTransformation(
    private val checked: Boolean = true,
) : LauncherIconTransformation {
    override suspend fun transform(icon: StaticLauncherIcon): StaticLauncherIcon {
        val foreground = icon.foregroundLayer
        if (foreground is StaticIconLayer) {
            // No monochrome layer: work out what can be tinted, and check it (IconGlyph).
            // The icon service caches the result, so this runs once per icon.
            return fromPicture(icon, foreground)
        }
        return StaticLauncherIcon(
            foregroundLayer = asThemed(foreground),
            backgroundLayer = ColorLayer(0),
        )
    }

    private suspend fun fromPicture(icon: StaticLauncherIcon, layer: StaticIconLayer): StaticLauncherIcon {
        val request = coroutineContext[IconCheck.Request]
        // An adaptive foreground is drawn 1.5 times the tile, so only its middle shows.
        val visible = (1f / layer.scale).coerceAtMost(1f)
        val choice = withContext(Dispatchers.Default) {
            runCatching {
                val bitmap = layer.icon.toBitmap(Size, Size, Bitmap.Config.ARGB_8888)
                val pixels = IntArray(Size * Size)
                bitmap.getPixels(pixels, 0, Size, 0, 0, Size, Size)
                if (checked) {
                    IconGlyph.choose(pixels, Size, Size, visible, backdrop(icon.backgroundLayer))
                } else {
                    unchecked(IconGlyph.analyse(pixels, Size, Size, visible))
                }
            }.getOrNull()
        } ?: return themed(TintedIconLayer(color = 0, icon = layer.icon, scale = layer.scale / 1.2f))

        if (checked && request != null) IconCheck.record(request.appKey, choice)

        return when (choice.look) {
            IconGlyph.Look.Silhouette -> themed(
                TintedIconLayer(color = 0, icon = layer.icon, scale = layer.scale / 1.2f)
            )
            // The mark alone, centred and sized like a themed icon's.
            IconGlyph.Look.Glyph -> themed(
                TintedIconLayer(color = 0, icon = croppedMask(choice.mask!!), scale = 0.5f)
            )

            IconGlyph.Look.Duotone -> themed(
                TintedIconLayer(color = 0, icon = fullMask(choice.mask!!), scale = layer.scale / 1.2f)
            )

            IconGlyph.Look.OwnColours -> icon
            IconGlyph.Look.Letter -> themed(TextLayer(text = firstLetter(request?.label), color = 0))
        }
    }

    /** The first reading, tinted as it is: what someone gets when they pick "tinted". */
    private fun unchecked(result: IconGlyph.Result): IconGlyph.Choice = when {
        result is IconGlyph.Mask && result.kind == IconGlyph.Kind.Glyph ->
            IconGlyph.Choice(IconGlyph.Look.Glyph, result, emptyList())

        result is IconGlyph.Mask -> IconGlyph.Choice(IconGlyph.Look.Duotone, result, emptyList())
        else -> IconGlyph.Choice(IconGlyph.Look.Silhouette, null, emptyList())
    }

    private fun themed(foreground: LauncherIconLayer) = StaticLauncherIcon(
        foregroundLayer = foreground,
        backgroundLayer = ColorLayer(0),
    )

    /** How bright what's behind the icon's own colours is: its background, or the tile. */
    private suspend fun backdrop(background: LauncherIconLayer): Float {
        return when (background) {
            is ColorLayer -> {
                if (background.color == 0 || Color.alpha(background.color) < 128) IconGlyph.TileLuminance
                else IconGlyph.relativeLuminance(background.color)
            }

            is StaticIconLayer -> withContext(Dispatchers.Default) {
                runCatching {
                    val bitmap = background.icon.toBitmap(24, 24, Bitmap.Config.ARGB_8888)
                    val pixels = IntArray(24 * 24)
                    bitmap.getPixels(pixels, 0, 24, 0, 0, 24, 24)
                    val opaque = pixels.filter { Color.alpha(it) >= 128 }
                    if (opaque.size < pixels.size / 2) IconGlyph.TileLuminance
                    else opaque.map { IconGlyph.relativeLuminance(it) }.average().toFloat()
                }.getOrDefault(IconGlyph.TileLuminance)
            }

            else -> IconGlyph.TileLuminance
        }
    }

    private fun firstLetter(label: String?): String {
        val text = label?.trim().orEmpty()
        if (text.isEmpty()) return "?"
        val end = BreakIterator.getCharacterInstance().run {
            setText(text)
            next().takeIf { it != BreakIterator.DONE } ?: text.length
        }
        return text.substring(0, end).uppercase()
    }

    private fun fullMask(mask: IconGlyph.Mask): Drawable {
        val bitmap = createBitmap(Size, Size)
        bitmap.setPixels(toArgb(mask.alpha), 0, Size, 0, 0, Size, Size)
        return BitmapDrawable(null, bitmap)
    }

    private fun croppedMask(mask: IconGlyph.Mask): Drawable {
        val w = mask.right - mask.left + 1
        val h = mask.bottom - mask.top + 1
        val side = max(w, h)
        val bitmap = createBitmap(side, side)
        val ox = (side - w) / 2
        val oy = (side - h) / 2
        val row = IntArray(w)
        for (y in 0 until h) {
            for (x in 0 until w) {
                row[x] = mask.alpha[(mask.top + y) * Size + mask.left + x] shl 24 or 0xFFFFFF
            }
            bitmap.setPixels(row, 0, w, ox, oy + y, w, 1)
        }
        return BitmapDrawable(null, bitmap)
    }

    private fun toArgb(alpha: IntArray) = IntArray(alpha.size) { alpha[it] shl 24 or 0xFFFFFF }

    private fun asThemed(layer: LauncherIconLayer): LauncherIconLayer {
        return when(layer) {
            is ClockLayer -> TintedClockLayer(
                scale = layer.scale,
                defaultHour = layer.defaultHour,
                defaultMinute = layer.defaultMinute,
                defaultSecond = layer.defaultSecond,
                sublayers = layer.sublayers,
            )
            is ColorLayer -> layer.copy(color = 0)
            is TextLayer -> layer.copy(
                color = 0
            )
            else -> layer
        }
    }

    private companion object {
        const val Size = 192
    }
}
