package de.mm20.launcher2.icons.transformations

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

/**
 * Synthetic icons only: the three real cases (an old PNG on a white plate, a logo on a
 * white rounded square, an adaptive foreground with its own plate) drawn from shapes.
 */
class IconGlyphTest {

    private val size = 96
    private val clear = 0x00000000
    private val white = 0xFFFFFFFF.toInt()
    private val red = 0xFFE53935.toInt()
    private val blue = 0xFF1565C0.toInt()
    private val green = 0xFF2E7D32.toInt()
    private val yellow = 0xFFFDD835.toInt()
    private val darkGrey = 0xFF101010.toInt()

    /** An adaptive foreground shows only its middle two thirds. */
    private val Adaptive = 1f / 1.5f

    private fun icon(paint: (x: Int, y: Int) -> Int) = IntArray(size * size) { paint(it % size, it / size) }

    private fun dist(x: Int, y: Int) = hypot(x - size / 2.0 + 0.5, y - size / 2.0 + 0.5)

    private fun inRoundedSquare(x: Int, y: Int, inset: Int, radius: Int): Boolean {
        val l = inset
        val r = size - 1 - inset
        if (x < l || x > r || y < l || y > r) return false
        val cx = x.coerceIn(l + radius, r - radius)
        val cy = y.coerceIn(l + radius, r - radius)
        return hypot((x - cx).toDouble(), (y - cy).toDouble()) <= radius
    }

    private fun maskAt(result: IconGlyph.Result, x: Int, y: Int): Int {
        assertTrue("expected a mask, got $result", result is IconGlyph.Mask)
        return (result as IconGlyph.Mask).alpha[y * size + x]
    }

    @Test
    fun ringOnAWhiteSquareKeepsTheRing() {
        // Like an old PNG icon: fully opaque, a coloured ring on a white plate.
        val pixels = icon { x, y -> if (dist(x, y) in 20.0..30.0) red else white }
        val result = IconGlyph.analyse(pixels, size, size)
        assertTrue(result is IconGlyph.Mask)
        result as IconGlyph.Mask
        assertEquals(IconGlyph.Kind.Glyph, result.kind)
        assertEquals(255, maskAt(result, size / 2 + 25, size / 2))
        assertEquals(0, maskAt(result, 5, 5))
        assertEquals(0, maskAt(result, size / 2, size / 2))
        // The box hugs the ring, not the plate.
        assertTrue(result.left in 16..20 && result.right in 75..79)
    }

    @Test
    fun logoOnAWhiteRoundedSquareKeepsTheLogo() {
        val pixels = icon { x, y ->
            when {
                !inRoundedSquare(x, y, 4, 16) -> clear
                x in 36..60 && y in 30..66 -> blue
                else -> white
            }
        }
        val result = IconGlyph.analyse(pixels, size, size)
        assertTrue(result is IconGlyph.Mask)
        result as IconGlyph.Mask
        assertEquals(IconGlyph.Kind.Glyph, result.kind)
        assertEquals(255, maskAt(result, 48, 48))
        assertEquals(0, maskAt(result, 20, 48))
        assertEquals(0, maskAt(result, 0, 0))
        assertEquals(36, result.left)
        assertEquals(60, result.right)
    }

    @Test
    fun adaptiveForegroundWithItsOwnPlateKeepsTheMark() {
        // Transparent canvas, a red disc in the safe zone with a white play mark on it.
        val pixels = icon { x, y ->
            val inTriangle = x in 40..60 && y >= 34 + (x - 40) / 2 && y <= 62 - (x - 40) / 2
            when {
                dist(x, y) > 30 -> clear
                inTriangle -> white
                else -> red
            }
        }
        val result = IconGlyph.analyse(pixels, size, size, Adaptive)
        assertTrue(result is IconGlyph.Mask)
        result as IconGlyph.Mask
        assertEquals(IconGlyph.Kind.Glyph, result.kind)
        assertEquals(255, maskAt(result, 45, 48))
        assertEquals(0, maskAt(result, 30, 48))
        assertTrue(result.left >= 38 && result.right <= 62)
    }

    @Test
    fun logoOnTransparencyIsTintedAsItIs() {
        // Four coloured bars in an L: no plate, not a block.
        val pixels = icon { x, y ->
            when {
                x in 20..30 && y in 20..50 -> red
                x in 20..30 && y in 51..76 -> blue
                x in 31..55 && y in 66..76 -> green
                x in 56..76 && y in 66..76 -> yellow
                else -> clear
            }
        }
        assertEquals(IconGlyph.Silhouette, IconGlyph.analyse(pixels, size, size))
    }

    @Test
    fun oneColourShapeIsTintedAsItIs() {
        val pixels = icon { x, y -> if (dist(x, y) <= 30) blue else clear }
        assertEquals(IconGlyph.Silhouette, IconGlyph.analyse(pixels, size, size))
    }

    @Test
    fun pictureFillingTheSquareBecomesADuotone() {
        // A gradient with no one colour round its edge (a photo, a gradient plate).
        val pixels = icon { x, y ->
            val v = ((x + y) * 255 / (2 * (size - 1)))
            (0xFF shl 24) or (v shl 16) or ((255 - v) shl 8) or (v / 2)
        }
        val result = IconGlyph.analyse(pixels, size, size)
        assertTrue(result is IconGlyph.Mask)
        result as IconGlyph.Mask
        assertEquals(IconGlyph.Kind.Duotone, result.kind)
        // Detail is kept: light and dark parts end up different.
        assertTrue(maskAt(result, size - 1, 0) != maskAt(result, 0, size - 1) || maskAt(result, 0, 0) != maskAt(result, size - 1, size - 1))
    }

    @Test
    fun pictureInAThinFrameBecomesADuotone() {
        val pixels = icon { x, y ->
            if (x < 3 || y < 3 || x > size - 4 || y > size - 4) white
            else {
                val v = x * 255 / size
                (0xFF shl 24) or (v shl 16) or (v shl 8) or (255 - v)
            }
        }
        val result = IconGlyph.analyse(pixels, size, size)
        assertTrue(result is IconGlyph.Mask)
        assertEquals(IconGlyph.Kind.Duotone, (result as IconGlyph.Mask).kind)
    }

    @Test
    fun blockWithNothingToSeparateKeepsItsOwnColours() {
        // A checkerboard of two colours with the same brightness: no plate, no light and dark.
        val dark1 = 0xFFB00000.toInt()
        val dark2 = 0xFF004A00.toInt()
        val pixels = icon { x, y -> if ((x / 8 + y / 8) % 2 == 0) dark1 else dark2 }
        assertEquals(IconGlyph.OwnColours, IconGlyph.analyse(pixels, size, size))
    }

    @Test
    fun emptyIconIsLeftAlone() {
        assertEquals(IconGlyph.Silhouette, IconGlyph.analyse(IntArray(size * size), size, size))
    }

    @Test
    fun neverReturnsAnEmptyMask() {
        val cases = listOf(
            icon { x, y -> if (dist(x, y) in 20.0..30.0) red else white },
            icon { x, y -> if (inRoundedSquare(x, y, 4, 16)) (if (x in 40..56 && y in 40..56) blue else white) else clear },
            icon { x, y -> ((0xFF shl 24) or ((x * 2) shl 16) or ((y * 2) shl 8)) },
        )
        for (pixels in cases) {
            val result = IconGlyph.analyse(pixels, size, size)
            if (result is IconGlyph.Mask) {
                assertTrue(result.alpha.any { it >= 128 })
                assertTrue(result.right >= result.left && result.bottom >= result.top)
            }
        }
    }

    @Test
    fun aSmallOneColourShapeIsTheMarkNotAPlate() {
        // Like a camera app: a white body with a dark lens, well inside the visible part.
        val pixels = icon { x, y ->
            val lens = hypot(x - 47.5, y - 49.5) <= 7
            when {
                x !in 31..64 || y !in 36..62 -> clear
                lens -> darkGrey
                else -> white
            }
        }
        val choice = IconGlyph.choose(pixels, size, size, Adaptive)
        assertTrue(choice.look != IconGlyph.Look.Glyph)
        if (choice.mask != null) {
            // Body and lens both read, the body brighter.
            assertTrue(choice.mask!!.alpha[40 * size + 34] > choice.mask!!.alpha[49 * size + 47])
        }
    }

    @Test
    fun aTintedBlockFallsBackToOwnColours() {
        // A full-bleed one-colour square: tinted, it would be a solid block.
        val pixels = IntArray(size * size) { yellow }
        val choice = IconGlyph.choose(pixels, size, size)
        assertEquals(IconGlyph.Look.OwnColours, choice.look)
        assertEquals(listOf(IconGlyph.Look.Silhouette to IconGlyph.Reason.TooFull), choice.dropped)
    }

    @Test
    fun aMarkThatFillsItsBoxFallsBackToOwnColours() {
        val pixels = icon { x, y ->
            when {
                !inRoundedSquare(x, y, 4, 16) -> clear
                x in 30..65 && y in 30..65 -> blue
                else -> white
            }
        }
        val choice = IconGlyph.choose(pixels, size, size)
        assertEquals(IconGlyph.Look.OwnColours, choice.look)
        assertEquals(listOf(IconGlyph.Look.Glyph to IconGlyph.Reason.MarkTooFull), choice.dropped)
    }

    @Test
    fun darkSpeckOnTheDarkTileEndsAsTheLetter() {
        // Almost nothing to tint, too dark in its own colours, one colour so no duotone.
        val pixels = icon { x, y -> if (x in 45..50 && y in 45..50) darkGrey else clear }
        val choice = IconGlyph.choose(pixels, size, size)
        assertEquals(IconGlyph.Look.Letter, choice.look)
        assertEquals(
            listOf(
                IconGlyph.Look.Silhouette to IconGlyph.Reason.TooEmpty,
                IconGlyph.Look.OwnColours to IconGlyph.Reason.LowContrast,
                IconGlyph.Look.Duotone to IconGlyph.Reason.NoSplit,
            ),
            choice.dropped,
        )
    }

    @Test
    fun whiteOnWhiteEndsAsTheLetter() {
        // A big white disc on a white background: a block tinted, invisible in its colours.
        val pixels = icon { x, y -> if (dist(x, y) <= 47) white else clear }
        val choice = IconGlyph.choose(pixels, size, size, backdrop = 1f)
        assertEquals(IconGlyph.Look.Letter, choice.look)
        assertEquals(IconGlyph.Look.Silhouette to IconGlyph.Reason.TooFull, choice.dropped.first())
    }

    @Test
    fun aThinLineMarkIsKept() {
        val pixels = icon { x, y -> if (dist(x, y) in 29.0..31.0) blue else clear }
        val choice = IconGlyph.choose(pixels, size, size)
        assertEquals(IconGlyph.Look.Silhouette, choice.look)
        assertTrue(choice.dropped.isEmpty())
    }

    @Test
    fun theFixedCasesPassTheirCheck() {
        val ring = icon { x, y -> if (dist(x, y) in 20.0..28.0) blue else white }
        assertEquals(IconGlyph.Look.Glyph, IconGlyph.choose(ring, size, size).look)
        val plate = icon { x, y ->
            val inTriangle = x in 40..60 && y >= 34 + (x - 40) / 2 && y <= 62 - (x - 40) / 2
            when {
                dist(x, y) > 30 -> clear
                inTriangle -> white
                else -> red
            }
        }
        val choice = IconGlyph.choose(plate, size, size, Adaptive)
        assertEquals(IconGlyph.Look.Glyph, choice.look)
        assertTrue(choice.dropped.isEmpty())
    }

    @Test
    fun aBadgeInsideARingKeepsOnlyItsMark() {
        // A light ring round a dark disc with white bars on it: ring and disc both drop.
        val light = 0xFF9CCC65.toInt()
        val dark = 0xFF1B5E20.toInt()
        val pixels = icon { x, y ->
            val d = dist(x, y)
            val bar = (x in 36..39 || x in 44..47 || x in 52..55) && y in 34..61
            when {
                d > 46 -> clear
                d > 34 -> light
                bar -> white
                else -> dark
            }
        }
        val result = IconGlyph.analyse(pixels, size, size)
        assertTrue(result is IconGlyph.Mask)
        result as IconGlyph.Mask
        assertEquals(IconGlyph.Kind.Glyph, result.kind)
        assertEquals(255, maskAt(result, 45, 48))
        assertEquals(0, maskAt(result, 41, 48))
        assertEquals(0, maskAt(result, 48, 30))
    }
}
