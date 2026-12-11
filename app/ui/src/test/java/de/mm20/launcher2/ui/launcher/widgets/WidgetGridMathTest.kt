package de.mm20.launcher2.ui.launcher.widgets

import de.mm20.launcher2.ui.launcher.widgets.WidgetGridMath.Cell
import de.mm20.launcher2.ui.launcher.widgets.WidgetGridMath.Span
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetGridMathTest {

    private val cellW = 100f
    private val cellH = 115f

    @Test
    fun aSavedSizeComesBackAsTheSameSpan() {
        for (x in 1..4) for (y in 1..5) {
            val span = Span(x, y)
            val (w, h) = WidgetGridMath.sizeOf(span, cellW, cellH)
            assertEquals(span, WidgetGridMath.spanOf(w.toInt().toFloat(), h.toInt().toFloat(), cellW, cellH))
        }
    }

    @Test
    fun aMinimumSizeIsRoundedUpToWholeCells() {
        // 110 dp wide does not fit one 100 dp cell, so it takes two.
        assertEquals(Span(2, 1), WidgetGridMath.spanOf(110f, 40f, cellW, cellH))
        // No width saved: the full row, as on home.
        assertEquals(Span(4, 2), WidgetGridMath.spanOf(null, 200f, cellW, cellH))
    }

    @Test
    fun widgetsFillRowsInTheirOrder() {
        val spans = listOf(Span(2, 2), Span(2, 1), Span(2, 1), Span(4, 1))
        val cells = WidgetGridMath.pack(spans)
        assertEquals(listOf(Cell(0, 0), Cell(2, 0), Cell(2, 1), Cell(0, 2)), cells)
        assertEquals(3, WidgetGridMath.rows(spans, cells))
    }

    @Test
    fun aWidgetThatDoesNotFitStartsTheNextRowAndNothingJumpsAhead() {
        // The 3-wide one can't fit beside the 2-wide one; the 1-wide one after it stays after it.
        val spans = listOf(Span(2, 1), Span(3, 1), Span(1, 1))
        assertEquals(listOf(Cell(0, 0), Cell(0, 1), Cell(3, 1)), WidgetGridMath.pack(spans))
    }

    @Test
    fun tooWideIsNarrowedToTheGrid() {
        assertEquals(listOf(Cell(0, 0), Cell(0, 1)), WidgetGridMath.pack(listOf(Span(9, 1), Span(1, 1))))
    }

    @Test
    fun resizingSnapsToCellsWithinLimits() {
        val start = Span(2, 2)
        assertEquals(Span(3, 2), WidgetGridMath.resized(start, 60f, 20f, cellW, cellH))
        assertEquals(Span(2, 3), WidgetGridMath.resized(start, -40f, 70f, cellW, cellH))
        assertEquals(Span(4, 2), WidgetGridMath.resized(start, 900f, 0f, cellW, cellH))
        assertEquals(Span(1, 1), WidgetGridMath.resized(start, -900f, -900f, cellW, cellH))
        assertEquals(
            Span(2, 2),
            WidgetGridMath.resized(start, -900f, -900f, cellW, cellH, min = Span(2, 2), max = Span(3, 3)),
        )
    }
}
