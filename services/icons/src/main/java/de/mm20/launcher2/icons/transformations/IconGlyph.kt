package de.mm20.launcher2.icons.transformations

import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Turns an icon that has no monochrome layer into something the theme colour can tint
 * without becoming a solid block.
 *
 * Tinting paints every opaque pixel in one colour. A logo drawn on its own plate (a white
 * square, a coloured circle) then fills in completely and the logo disappears. This finds
 * the plate (the colour around the edge of the shape) and keeps only what differs from it.
 * When that doesn't give a clean mark (photos, gradients), it falls back to a duotone
 * (dark parts drop out, light parts take the colour), and when even that has nothing to
 * show, to the app's own colours.
 *
 * Works on plain unpremultiplied ARGB pixels so it runs, and is tested, without Android.
 */
internal object IconGlyph {

    sealed interface Result

    /** The shape itself is the mark (a logo on transparency): tint it as it is. */
    data object Silhouette : Result

    /** Nothing usable to tint: keep the app's own colours. */
    data object OwnColours : Result

    /**
     * An alpha mask (0..255 per pixel, same size as the input) to tint, and the box
     * (inclusive) that holds what's visible in it.
     */
    class Mask(
        val alpha: IntArray,
        val kind: Kind,
        val left: Int,
        val top: Int,
        val right: Int,
        val bottom: Int,
    ) : Result

    enum class Kind {
        /** The mark taken off its plate. */
        Glyph,

        /** Light to the theme colour, dark to nothing. */
        Duotone,
    }

    /** A pixel counts as part of the shape from this alpha up. */
    private const val Solid = 128

    /** Colour distance (0..441) under which a pixel is the plate, and over which it is mark. */
    private const val PlateNear = 40f
    private const val MarkFar = 100f

    /** Share of the shape's edge that must be one colour for it to be a plate. */
    private const val UniformEdge = 0.7f

    /** Shapes that fill this much of their box are blocks, not marks. */
    private const val Blocky = 0.7f

    /**
     * A plate is the base the logo sits on, so it fills most of what the tile shows: its
     * box is at least this share of the visible side. Smaller one-colour shapes (a camera
     * body with a lens on it) are the mark itself.
     */
    private const val PlateSide = 0.75f

    /**
     * Reads the icon and says what to tint.
     *
     * [visible] is the share of the picture's side the tile shows: an adaptive foreground
     * is drawn 1.5 times the tile, so only its middle two thirds show; an old-style icon
     * shows whole.
     */
    fun analyse(pixels: IntArray, width: Int, height: Int, visible: Float = 1f): Result {
        require(pixels.size == width * height)
        val n = width * height

        var solid = 0
        var minX = width
        var minY = height
        var maxX = -1
        var maxY = -1
        for (y in 0 until height) {
            for (x in 0 until width) {
                if (alpha(pixels[y * width + x]) >= Solid) {
                    solid++
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        if (solid == 0) return Silhouette

        // The shape's edge: solid pixels next to a see-through pixel or the image border.
        val edge = BooleanArray(n)
        var edgeCount = 0
        for (y in 0 until height) {
            for (x in 0 until width) {
                val i = y * width + x
                if (alpha(pixels[i]) < Solid) continue
                val onEdge = x == 0 || y == 0 || x == width - 1 || y == height - 1 ||
                        alpha(pixels[i - 1]) < Solid || alpha(pixels[i + 1]) < Solid ||
                        alpha(pixels[i - width]) < Solid || alpha(pixels[i + width]) < Solid
                if (onEdge) {
                    edge[i] = true
                    edgeCount++
                }
            }
        }

        val plate = medianColour(pixels, edge, edgeCount)
        var nearPlate = 0
        var plateLeft = width
        var plateTop = height
        var plateRight = -1
        var plateBottom = -1
        for (y in 0 until height) {
            for (x in 0 until width) {
                val i = y * width + x
                if (alpha(pixels[i]) < Solid || distance(pixels[i], plate) > PlateNear) continue
                if (edge[i]) nearPlate++
                if (x < plateLeft) plateLeft = x
                if (x > plateRight) plateRight = x
                if (y < plateTop) plateTop = y
                if (y > plateBottom) plateBottom = y
            }
        }
        val plateSide = minOf(plateRight - plateLeft + 1, plateBottom - plateTop + 1)
        val uniformEdge = nearPlate >= edgeCount * UniformEdge
        val hasPlate = uniformEdge &&
                plateSide >= PlateSide * visible.coerceIn(0f, 1f) * minOf(width, height)

        if (hasPlate) {
            // Keep a two pixel margin inside the edge out of the mark, so the plate's
            // anti-aliased rim doesn't show up as a thin outline.
            val rim = grow(edge, width, height)
            val mask = IntArray(n)
            var mark = 0
            for (i in 0 until n) {
                val a = alpha(pixels[i])
                if (a == 0 || rim[i]) continue
                val t = smoothstep(PlateNear, MarkFar, distance(pixels[i], plate))
                val m = (a * t).toInt()
                mask[i] = m
                if (m >= Solid) mark++
            }
            val share = mark.toFloat() / solid
            if (share < 0.01f) return Silhouette
            if (share <= 0.8f) return withBox(peel(pixels, mask, width, height), width, height, Kind.Glyph)
            // The "plate" is only a thin border round a picture: treat it as a picture.
        } else {
            // A shape in one colour all through is the mark itself.
            if (uniformEdge) {
                var differs = 0
                for (p in pixels) {
                    if (alpha(p) >= Solid && distance(p, plate) > MarkFar) differs++
                }
                if (differs < solid * 0.01f) return Silhouette
            }
            val boxArea = (maxX - minX + 1) * (maxY - minY + 1)
            if (solid.toFloat() / boxArea < Blocky) return Silhouette
        }
        return duotone(pixels, width, height, solid)
    }

    /** What a tile ends up showing. */
    enum class Look {
        /** The icon's own shape, tinted. */
        Silhouette,

        /** The mark taken off its plate, tinted. */
        Glyph,

        /** Light parts tinted, dark parts left out. */
        Duotone,

        /** The icon as the app draws it, in its frame. */
        OwnColours,

        /** The app's first letter: nothing else could be shown. */
        Letter,
    }

    /** Why a look was passed over for the next one. */
    enum class Reason {
        /** The tinted shape fills almost the whole tile: a block. */
        TooFull,

        /** Almost nothing of it would show. */
        TooEmpty,

        /** The mark fills almost its whole box: a smaller block. */
        MarkTooFull,

        /** Its colours are too close to what's behind them. */
        LowContrast,

        /** It has no light and dark parts to split. */
        NoSplit,
    }

    class Choice(
        val look: Look,
        /** The mask to tint, for [Look.Glyph] and [Look.Duotone]. */
        val mask: Mask?,
        /** The looks tried before this one, and why each was dropped. */
        val dropped: List<Pair<Look, Reason>>,
    )

    /** How bright a Zerkalo tile is behind an icon (both themes use dark panels). */
    const val TileLuminance = 0.03f

    /** A tinted shape covering more of the visible tile than this is a block. */
    private const val FullCoverage = 0.72f

    /** Less than this and it's as good as empty. */
    private const val EmptyCoverage = 0.012f

    /** A mark filling more of its own square than this is a smaller block. */
    private const val FullMark = 0.7f

    /** A duotone keeps its shades, so it may cover more before it reads as a block. */
    private const val FullDuotone = 0.86f

    /** Contrast ratio (WCAG) a pixel needs against what's behind it to count as seen. */
    private const val SeenContrast = 1.6f

    /** Share of an icon's pixels that must be seen for its own colours to work. */
    private const val SeenShare = 0.25f

    /**
     * Picks what the tile shows and checks it: if the first choice would come out as a
     * block, as nothing, or too faint, the next one is tried: own colours, then a duotone,
     * then the first letter, which always works.
     *
     * [backdrop] is the luminance of what's behind the icon's own colours: its background
     * layer, or the tile when it has none.
     */
    fun choose(
        pixels: IntArray,
        width: Int,
        height: Int,
        visible: Float = 1f,
        backdrop: Float = TileLuminance,
    ): Choice {
        val first = analyse(pixels, width, height, visible)
        val order = when {
            first is Silhouette -> listOf(Look.Silhouette, Look.OwnColours, Look.Duotone)
            first is Mask && first.kind == Kind.Glyph -> listOf(Look.Glyph, Look.OwnColours, Look.Duotone)
            first is Mask -> listOf(Look.Duotone, Look.OwnColours)
            else -> listOf(Look.OwnColours)
        }
        val box = visibleBox(width, height, visible)
        val dropped = mutableListOf<Pair<Look, Reason>>()
        for (look in order) {
            val mask: Mask? = when (look) {
                Look.Glyph -> first as Mask
                Look.Duotone -> if (first is Mask && first.kind == Kind.Duotone) first
                else duotone(pixels, width, height, countSolid(pixels)) as? Mask
                else -> null
            }
            val reason = when (look) {
                Look.Silhouette -> coverageProblem(alphas(pixels), width, box, FullCoverage)
                Look.Glyph -> markProblem(mask!!, width)
                Look.Duotone -> if (mask == null) Reason.NoSplit
                else coverageProblem(mask.alpha, width, box, FullDuotone)
                Look.OwnColours -> contrastProblem(pixels, width, box, backdrop)
                Look.Letter -> null
            }
            if (reason == null) return Choice(look, mask, dropped)
            dropped += look to reason
        }
        return Choice(Look.Letter, null, dropped)
    }

    /** The part of the picture the tile shows, as (left, top, right, bottom) inclusive. */
    private fun visibleBox(width: Int, height: Int, visible: Float): IntArray {
        val v = visible.coerceIn(0.1f, 1f)
        val w = (width * v).toInt().coerceAtLeast(1)
        val h = (height * v).toInt().coerceAtLeast(1)
        val left = (width - w) / 2
        val top = (height - h) / 2
        return intArrayOf(left, top, left + w - 1, top + h - 1)
    }

    private fun coverageProblem(mask: IntArray, width: Int, box: IntArray, full: Float): Reason? {
        var sum = 0L
        for (y in box[1]..box[3]) for (x in box[0]..box[2]) sum += mask[y * width + x]
        val area = (box[2] - box[0] + 1).toLong() * (box[3] - box[1] + 1)
        val coverage = sum / (255f * area)
        return when {
            coverage > full -> Reason.TooFull
            coverage < EmptyCoverage -> Reason.TooEmpty
            else -> null
        }
    }

    /** A mark is drawn on its own, squared up: check how much of that square it fills. */
    private fun markProblem(mask: Mask, width: Int): Reason? {
        val w = mask.right - mask.left + 1
        val h = mask.bottom - mask.top + 1
        val side = maxOf(w, h).toLong()
        var sum = 0L
        for (y in mask.top..mask.bottom) for (x in mask.left..mask.right) sum += mask.alpha[y * width + x]
        val fill = sum / (255f * side * side)
        return when {
            fill > FullMark -> Reason.MarkTooFull
            fill < EmptyCoverage -> Reason.TooEmpty
            else -> null
        }
    }

    /**
     * Own colours fail when too little of the icon stands out from what's behind it (white
     * on white, dark on dark). An icon that covers the whole tile brings its own
     * background, so it always passes.
     */
    private fun contrastProblem(pixels: IntArray, width: Int, box: IntArray, backdrop: Float): Reason? {
        var shown = 0
        var seen = 0
        var opaque = 0
        val area = (box[2] - box[0] + 1) * (box[3] - box[1] + 1)
        for (y in box[1]..box[3]) {
            for (x in box[0]..box[2]) {
                val p = pixels[y * width + x]
                if (alpha(p) >= 250) opaque++
                if (alpha(p) < Solid) continue
                shown++
                if (contrast(relativeLuminance(p), backdrop) >= SeenContrast) seen++
            }
        }
        if (opaque >= area * 0.95f) return null
        if (shown == 0) return Reason.TooEmpty
        return if (seen >= shown * SeenShare) null else Reason.LowContrast
    }

    private fun contrast(a: Float, b: Float): Float {
        val hi = maxOf(a, b)
        val lo = minOf(a, b)
        return (hi + 0.05f) / (lo + 0.05f)
    }

    private fun alphas(pixels: IntArray) = IntArray(pixels.size) { alpha(pixels[it]) }

    private fun countSolid(pixels: IntArray): Int {
        var solid = 0
        for (p in pixels) if (alpha(p) >= Solid) solid++
        return solid
    }

    /** Relative luminance (0..1, as WCAG counts it) of an sRGB colour, alpha ignored. */
    fun relativeLuminance(colour: Int): Float {
        fun channel(c: Int): Float {
            val v = c / 255f
            return if (v <= 0.04045f) v / 12.92f else ((v + 0.055f) / 1.055f).pow(2.4f)
        }
        return 0.2126f * channel((colour shr 16) and 0xFF) +
                0.7152f * channel((colour shr 8) and 0xFF) +
                0.0722f * channel(colour and 0xFF)
    }

    private fun duotone(pixels: IntArray, width: Int, height: Int, solid: Int): Result {
        if (solid == 0) return OwnColours
        val lums = FloatArray(solid)
        var k = 0
        for (p in pixels) {
            if (alpha(p) >= Solid) lums[k++] = luminance(p)
        }
        lums.sort()
        val low = lums[(solid * 0.05f).toInt().coerceIn(0, solid - 1)]
        val high = lums[(solid * 0.95f).toInt().coerceIn(0, solid - 1)]
        if (high - low < 0.12f) return OwnColours
        val mask = IntArray(pixels.size)
        for (i in pixels.indices) {
            val a = alpha(pixels[i])
            if (a == 0) continue
            val t = ((luminance(pixels[i]) - low) / (high - low)).coerceIn(0f, 1f)
            mask[i] = (a * t).toInt()
        }
        return withBox(mask, width, height, Kind.Duotone)
    }

    private fun withBox(mask: IntArray, width: Int, height: Int, kind: Kind): Result {
        var minX = width
        var minY = height
        var maxX = -1
        var maxY = -1
        for (y in 0 until height) {
            for (x in 0 until width) {
                if (mask[y * width + x] >= 24) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        if (maxX < 0) return OwnColours
        return Mask(mask, kind, minX, minY, maxX, maxY)
    }

    /**
     * A mark can sit on a second plate (a badge inside a ring): when the mark's own edge
     * is one colour that spans most of it, keep only what differs from that colour too.
     */
    private fun peel(pixels: IntArray, mask: IntArray, width: Int, height: Int): IntArray {
        val n = width * height
        val shape = BooleanArray(n) { mask[it] >= Solid }
        var count = 0
        var minX = width
        var minY = height
        var maxX = -1
        var maxY = -1
        for (y in 0 until height) for (x in 0 until width) {
            if (!shape[y * width + x]) continue
            count++
            if (x < minX) minX = x
            if (x > maxX) maxX = x
            if (y < minY) minY = y
            if (y > maxY) maxY = y
        }
        if (count < 16) return mask

        val edge = BooleanArray(n)
        var edgeCount = 0
        for (y in 0 until height) for (x in 0 until width) {
            val i = y * width + x
            if (!shape[i]) continue
            val onEdge = x == 0 || y == 0 || x == width - 1 || y == height - 1 ||
                    !shape[i - 1] || !shape[i + 1] || !shape[i - width] || !shape[i + width]
            if (onEdge) {
                edge[i] = true
                edgeCount++
            }
        }
        val plate = medianColour(pixels, edge, edgeCount)
        var near = 0
        var plateLeft = width
        var plateTop = height
        var plateRight = -1
        var plateBottom = -1
        for (y in 0 until height) for (x in 0 until width) {
            val i = y * width + x
            if (!shape[i] || distance(pixels[i], plate) > PlateNear) continue
            if (edge[i]) near++
            if (x < plateLeft) plateLeft = x
            if (x > plateRight) plateRight = x
            if (y < plateTop) plateTop = y
            if (y > plateBottom) plateBottom = y
        }
        if (near < edgeCount * UniformEdge || plateRight < 0) return mask
        val markSide = minOf(maxX - minX + 1, maxY - minY + 1)
        val plateSide = minOf(plateRight - plateLeft + 1, plateBottom - plateTop + 1)
        if (plateSide < PlateSide * markSide) return mask

        val rim = grow(edge, width, height)
        val inner = IntArray(n)
        var kept = 0
        for (i in 0 until n) {
            if (!shape[i] || rim[i]) continue
            val t = smoothstep(PlateNear, MarkFar, distance(pixels[i], plate))
            inner[i] = (mask[i] * t).toInt()
            if (inner[i] >= Solid) kept++
        }
        val share = kept.toFloat() / count
        return if (share in 0.01f..0.8f) inner else mask
    }

    /** The edge plus its neighbours, a two pixel band. */
    private fun grow(edge: BooleanArray, width: Int, height: Int): BooleanArray {
        val out = edge.copyOf()
        for (y in 0 until height) {
            for (x in 0 until width) {
                if (!edge[y * width + x]) continue
                for (dy in -1..1) for (dx in -1..1) {
                    val nx = x + dx
                    val ny = y + dy
                    if (nx in 0 until width && ny in 0 until height) out[ny * width + nx] = true
                }
            }
        }
        return out
    }

    private fun medianColour(pixels: IntArray, pick: BooleanArray, count: Int): Int {
        val r = IntArray(count)
        val g = IntArray(count)
        val b = IntArray(count)
        var k = 0
        for (i in pixels.indices) {
            if (!pick[i]) continue
            r[k] = (pixels[i] shr 16) and 0xFF
            g[k] = (pixels[i] shr 8) and 0xFF
            b[k] = pixels[i] and 0xFF
            k++
        }
        r.sort(); g.sort(); b.sort()
        val mid = count / 2
        return (0xFF shl 24) or (r[mid] shl 16) or (g[mid] shl 8) or b[mid]
    }

    private fun alpha(p: Int) = p ushr 24

    private fun distance(p: Int, q: Int): Float {
        val dr = ((p shr 16) and 0xFF) - ((q shr 16) and 0xFF)
        val dg = ((p shr 8) and 0xFF) - ((q shr 8) and 0xFF)
        val db = (p and 0xFF) - (q and 0xFF)
        return sqrt((dr * dr + dg * dg + db * db).toFloat())
    }

    private fun luminance(p: Int): Float {
        val r = ((p shr 16) and 0xFF) / 255f
        val g = ((p shr 8) and 0xFF) / 255f
        val b = (p and 0xFF) / 255f
        return 0.2126f * r + 0.7152f * g + 0.0722f * b
    }

    private fun smoothstep(from: Float, to: Float, x: Float): Float {
        val t = ((x - from) / (to - from)).coerceIn(0f, 1f)
        return t * t * (3 - 2 * t)
    }
}
