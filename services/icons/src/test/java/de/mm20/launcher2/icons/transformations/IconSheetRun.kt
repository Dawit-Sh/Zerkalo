package de.mm20.launcher2.icons.transformations

import org.junit.Assume.assumeTrue
import org.junit.Test
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.RenderingHints
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.max

/**
 * Runs the icon check over a folder of real icons and draws a contact sheet: each icon as
 * it is, as v1 drew it (the whole shape tinted) and as it is drawn now, with the look the
 * check picked. Third-party icons never go in the repo, so this only runs when pointed at a
 * local folder:
 *
 *     ZERKALO_ICON_DIR=<folder of PNGs> ZERKALO_ICON_OUT=<folder> gradlew :services:icons:testDebugUnitTest
 *
 * Old-style icons are read the way Zerkalo reads them: shown whole (visible share 1) on a
 * background of their dominant colour.
 */
class IconSheetRun {

    private val size = 192
    private val tile = 96
    private val tileColour = Color(0x3A, 0x37, 0x0E)
    private val tint = Color(0xFF, 0xE6, 0x00)

    @Test
    fun drawSheet() {
        val dir = System.getenv("ZERKALO_ICON_DIR")?.let(::File)
        assumeTrue(dir != null && dir.isDirectory)
        val out = File(System.getenv("ZERKALO_ICON_OUT") ?: dir!!.path).apply { mkdirs() }

        val files = dir!!.listFiles { f -> f.extension.equals("png", true) }!!.sortedBy { it.name }
        val rows = mutableListOf<Row>()
        for (file in files) {
            val image = runCatching { ImageIO.read(file) }.getOrNull() ?: continue
            rows += check(file.nameWithoutExtension, image)
        }

        val perRow = 6
        val cellW = 3 * tile + 40
        val cellH = tile + 44
        val sheet = BufferedImage(perRow * cellW, ((rows.size + perRow - 1) / perRow) * cellH, BufferedImage.TYPE_INT_RGB)
        val g = sheet.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
        g.color = Color(0x10, 0x10, 0x12)
        g.fillRect(0, 0, sheet.width, sheet.height)
        g.font = Font(Font.MONOSPACED, Font.PLAIN, 11)
        for ((i, row) in rows.withIndex()) {
            val x = (i % perRow) * cellW + 8
            val y = (i / perRow) * cellH + 6
            g.drawImage(checker(row.original), x, y, tile, tile, null)
            g.drawImage(row.v1, x + tile + 8, y, null)
            g.drawImage(row.v11, x + 2 * tile + 16, y, null)
            g.color = if (row.dropped.isEmpty()) Color(0xB0, 0xB0, 0xB0) else Color(0xFF, 0x9E, 0x40)
            g.drawString(row.name.takeLast(38), x, y + tile + 14)
            g.drawString(
                "${row.look}" + if (row.dropped.isNotEmpty()) " <- " + row.dropped.joinToString(",") { "${it.first}:${it.second}" } else "",
                x, y + tile + 28,
            )
            if (row.v1Problem != null) {
                g.color = Color(0xE5, 0x39, 0x35)
                g.stroke = BasicStroke(2f)
                g.drawRect(x + tile + 8, y, tile - 1, tile - 1)
            }
        }
        g.dispose()
        ImageIO.write(sheet, "png", File(out, "icon-sheet.png"))

        val summary = buildString {
            appendLine("icons: ${rows.size}")
            appendLine("v1 blocks or blanks (whole shape tinted): ${rows.count { it.v1Problem != null }}")
            IconGlyph.Look.entries.forEach { look -> appendLine("look $look: ${rows.count { it.look == look }}") }
            appendLine("needed a fallback: ${rows.count { it.dropped.isNotEmpty() }}")
            appendLine("ended as the letter: ${rows.count { it.look == IconGlyph.Look.Letter }}")
            appendLine("v1.1 tinted tiles that are still a block or blank: ${rows.count { it.v11Problem != null }}")
            appendLine()
            appendLine("name\tlook\tdropped\tv1\tv1.1")
            rows.forEach {
                appendLine("${it.name}\t${it.look}\t${it.dropped.joinToString(",") { d -> "${d.first}:${d.second}" }}\t${it.v1Problem ?: "ok"}\t${it.v11Problem ?: "ok"}")
            }
        }
        File(out, "icon-sheet.tsv").writeText(summary)
        println(summary.substringBefore("\n\n"))
    }

    private class Row(
        val name: String,
        val original: BufferedImage,
        val look: IconGlyph.Look,
        val dropped: List<Pair<IconGlyph.Look, IconGlyph.Reason>>,
        val v1: BufferedImage,
        val v11: BufferedImage,
        val v1Problem: String?,
        val v11Problem: String?,
    )

    private fun check(name: String, image: BufferedImage): Row {
        val scaled = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
        scaled.createGraphics().apply {
            setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
            drawImage(image, 0, 0, size, size, null)
            dispose()
        }
        val pixels = scaled.getRGB(0, 0, size, size, null, 0, size)
        val background = dominant(pixels)
        val backdrop = if (background == 0) IconGlyph.TileLuminance else IconGlyph.relativeLuminance(background)
        val choice = IconGlyph.choose(pixels, size, size, 1f, backdrop)

        val alphaMask = IntArray(pixels.size) { pixels[it] ushr 24 }
        val v1 = tileWith { g -> drawMask(g, alphaMask, 0, 0, size - 1, size - 1, 0.7f / 1.2f) }
        // v1 tinted the whole shape: a block once it covers as much as the check allows.
        val v1Problem = tintProblem(alphaMask, 0, 0, size - 1, size - 1, full = 0.72f)

        var v11Problem: String? = null
        val v11 = tileWith { g ->
            when (choice.look) {
                IconGlyph.Look.Silhouette -> {
                    drawMask(g, alphaMask, 0, 0, size - 1, size - 1, 0.7f / 1.2f)
                    v11Problem = tintProblem(alphaMask, 0, 0, size - 1, size - 1)
                }

                IconGlyph.Look.Glyph -> {
                    val m = choice.mask!!
                    val side = max(m.right - m.left + 1, m.bottom - m.top + 1)
                    val cx = (m.left + m.right) / 2
                    val cy = (m.top + m.bottom) / 2
                    drawMask(g, m.alpha, cx - side / 2, cy - side / 2, cx - side / 2 + side - 1, cy - side / 2 + side - 1, 0.5f)
                    v11Problem = tintProblem(m.alpha, m.left, m.top, m.right, m.bottom)
                }

                IconGlyph.Look.Duotone -> {
                    drawMask(g, choice.mask!!.alpha, 0, 0, size - 1, size - 1, 0.7f / 1.2f)
                    v11Problem = tintProblem(choice.mask!!.alpha, 0, 0, size - 1, size - 1, full = 0.9f)
                }

                IconGlyph.Look.OwnColours -> {
                    g.color = if (background == 0) tileColour else Color(background, true)
                    g.fill(RoundRectangle2D.Float(0f, 0f, tile.toFloat(), tile.toFloat(), 24f, 24f))
                    val s = (tile * 0.7f).toInt()
                    g.drawImage(scaled, (tile - s) / 2, (tile - s) / 2, s, s, null)
                }

                IconGlyph.Look.Letter -> {
                    g.color = tint
                    g.font = Font(Font.MONOSPACED, Font.BOLD, 40)
                    val letter = name.substringAfterLast('.').take(1).uppercase()
                    val fm = g.fontMetrics
                    g.drawString(letter, (tile - fm.stringWidth(letter)) / 2, (tile + fm.ascent - fm.descent) / 2)
                }
            }
        }
        return Row(name, scaled, choice.look, choice.dropped, v1, v11, v1Problem, v11Problem)
    }

    /** A tinted mask that fills nearly its whole drawn square, or nearly none of it. */
    private fun tintProblem(mask: IntArray, l: Int, t: Int, r: Int, b: Int, full: Float = 0.85f): String? {
        val side = max(r - l + 1, b - t + 1)
        var sum = 0L
        for (y in t..b) for (x in l..r) sum += mask[y * size + x]
        val coverage = sum / (255f * side * side)
        return when {
            coverage > full -> "block"
            coverage < 0.01f -> "blank"
            else -> null
        }
    }

    private fun tileWith(draw: (java.awt.Graphics2D) -> Unit): BufferedImage {
        val img = BufferedImage(tile, tile, BufferedImage.TYPE_INT_ARGB)
        val g = img.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
        g.color = tileColour
        g.fill(RoundRectangle2D.Float(0f, 0f, tile.toFloat(), tile.toFloat(), 24f, 24f))
        g.clip = RoundRectangle2D.Float(0f, 0f, tile.toFloat(), tile.toFloat(), 24f, 24f)
        draw(g)
        g.dispose()
        return img
    }

    /** Draws a mask in the theme colour, the box (l, t, r, b) scaled to [scale] of the tile. */
    private fun drawMask(g: java.awt.Graphics2D, mask: IntArray, l: Int, t: Int, r: Int, b: Int, scale: Float) {
        val w = r - l + 1
        val h = b - t + 1
        val img = BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB)
        for (y in 0 until h) for (x in 0 until w) {
            val sx = l + x
            val sy = t + y
            val a = if (sx in 0 until size && sy in 0 until size) mask[sy * size + sx] else 0
            img.setRGB(x, y, (a shl 24) or (tint.rgb and 0xFFFFFF))
        }
        val s = (tile * scale).toInt()
        g.drawImage(img, (tile - s) / 2, (tile - s) / 2, s, s, null)
    }

    private fun checker(image: BufferedImage): BufferedImage {
        val img = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
        val g = img.createGraphics()
        for (y in 0 until size step 16) for (x in 0 until size step 16) {
            g.color = if ((x + y) / 16 % 2 == 0) Color(0x60, 0x60, 0x60) else Color(0x90, 0x90, 0x90)
            g.fillRect(x, y, 16, 16)
        }
        g.drawImage(image, 0, 0, null)
        g.dispose()
        return img
    }

    /**
     * Roughly what Android's Palette calls the dominant colour: the most common colour,
     * leaving out see-through pixels and near black and near white. 0 when there is none.
     */
    private fun dominant(pixels: IntArray): Int {
        val counts = HashMap<Int, Int>()
        for (p in pixels) {
            if (p ushr 24 < 250) continue
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            val l = (max(r, max(g, b)) + minOf(r, g, b)) / 510f
            if (l < 0.05f || l > 0.95f) continue
            val key = ((r shr 3) shl 10) or ((g shr 3) shl 5) or (b shr 3)
            counts[key] = (counts[key] ?: 0) + 1
        }
        val key = counts.maxByOrNull { it.value }?.key ?: return 0
        return (0xFF shl 24) or (((key shr 10) and 31) shl 19) or (((key shr 5) and 31) shl 11) or ((key and 31) shl 3)
    }
}
