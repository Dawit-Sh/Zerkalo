package de.mm20.launcher2.ui.launcher.widgets

import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * The cell grid of the widget pages, the way Android's own home screen lays out widgets:
 * a fixed number of columns, each widget spanning whole cells. Kept free of Compose so it
 * can be tested on its own.
 */
internal object WidgetGridMath {

    /** Columns on a page, as on the Pixel's home screen. */
    const val Columns = 4

    /** A cell is a little taller than it is wide. */
    const val CellAspect = 1.15f

    /** Space between widgets, in dp. */
    const val Gap = 12f

    data class Span(val x: Int, val y: Int)

    data class Cell(val col: Int, val row: Int)

    /**
     * How many cells a widget of [widthDp] x [heightDp] covers. A size saved from these
     * cells comes back as the same span; a widget's minimum size is rounded up so it
     * isn't squeezed.
     */
    fun spanOf(widthDp: Float?, heightDp: Float, cellWidth: Float, cellHeight: Float): Span {
        val x = if (widthDp == null) Columns else cells(widthDp, cellWidth)
        val y = cells(heightDp, cellHeight)
        return Span(x.coerceIn(1, Columns), y.coerceAtLeast(1))
    }

    private fun cells(sizeDp: Float, cell: Float): Int {
        // Allow a little slack, so a size that is a hair over a whole number of cells
        // doesn't take one more.
        return ceil((sizeDp + Gap) / cell - 0.15f).toInt()
    }

    /** The size in dp a widget spanning [span] is drawn at. */
    fun sizeOf(span: Span, cellWidth: Float, cellHeight: Float): Pair<Float, Float> =
        (span.x * cellWidth - Gap) to (span.y * cellHeight - Gap)

    /**
     * A new span after dragging a resize handle by [dxDp], [dyDp] from [start], snapped to
     * whole cells and kept within [min] and [max].
     */
    fun resized(
        start: Span,
        dxDp: Float,
        dyDp: Float,
        cellWidth: Float,
        cellHeight: Float,
        min: Span = Span(1, 1),
        max: Span = Span(Columns, Int.MAX_VALUE),
    ): Span {
        val x = (start.x + (dxDp / cellWidth)).roundToInt()
        val y = (start.y + (dyDp / cellHeight)).roundToInt()
        return Span(
            x.coerceIn(min.x.coerceIn(1, Columns), max.x.coerceIn(1, Columns).coerceAtLeast(min.x)),
            y.coerceIn(min.y.coerceAtLeast(1), max.y.coerceAtLeast(min.y)),
        )
    }

    /**
     * Places widgets of [spans] on a grid of [columns], in order: each goes in the first
     * place it fits after the one before it, so the order on screen is the saved order.
     * Spans wider than the grid are narrowed to it.
     */
    fun pack(spans: List<Span>, columns: Int = Columns): List<Cell> {
        val taken = mutableListOf<BooleanArray>()
        fun free(col: Int, row: Int, span: Span): Boolean {
            for (r in row until row + span.y) {
                if (r >= taken.size) continue
                for (c in col until col + span.x) if (taken[r][c]) return false
            }
            return true
        }

        val cells = ArrayList<Cell>(spans.size)
        var cursorRow = 0
        var cursorCol = 0
        for (raw in spans) {
            val span = Span(raw.x.coerceIn(1, columns), raw.y.coerceAtLeast(1))
            var row = cursorRow
            var col = cursorCol
            while (true) {
                if (col + span.x > columns) {
                    row++
                    col = 0
                    continue
                }
                if (free(col, row, span)) break
                col++
            }
            while (taken.size < row + span.y) taken += BooleanArray(columns)
            for (r in row until row + span.y) for (c in col until col + span.x) taken[r][c] = true
            cells += Cell(col, row)
            cursorRow = row
            cursorCol = col + span.x
        }
        return cells
    }

    /** Rows the packed widgets take up. */
    fun rows(spans: List<Span>, cells: List<Cell>): Int =
        cells.indices.maxOfOrNull { cells[it].row + spans[it].y } ?: 0
}
