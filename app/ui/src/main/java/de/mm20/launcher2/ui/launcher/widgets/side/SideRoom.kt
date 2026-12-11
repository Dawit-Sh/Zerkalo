package de.mm20.launcher2.ui.launcher.widgets.side

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import kotlin.math.max

/**
 * "Room in your colours": a calm gradient made from the wallpaper's Material You colours, the
 * primary glowing from the top corner and the tertiary from the bottom one.
 *
 * The brushes are made once for a size and a scheme and kept, so the page costs one plain
 * draw when it changes and nothing at all while it sits still. The only motion is [wash]:
 * 0 to 1 over 200 ms as the page is swiped in, the colour coming in from the edge you swiped
 * from ([fromStart] = the left edge).
 */
fun Modifier.sideRoom(
    scheme: ColorScheme,
    fromStart: Boolean,
    wash: () -> Float,
): Modifier = this.drawWithCache {
    val w = size.width
    val h = size.height
    val reach = max(w, h)
    val top = scheme.primaryContainer.copy(alpha = 0.28f).compositeOver(scheme.surfaceContainerLowest)
    val bottom = scheme.primaryContainer.copy(alpha = 0.1f).compositeOver(scheme.surfaceContainerLowest)
    val base = Brush.verticalGradient(listOf(top, bottom))
    val glowA = scheme.primaryContainer.copy(alpha = 0.95f)
    val glowB = scheme.tertiaryContainer.copy(alpha = 0.9f)

    fun blobs(shift: Float) = listOf(
        Brush.radialGradient(
            listOf(glowA, Color.Transparent),
            center = Offset(w * 0.85f + shift, 0f),
            radius = reach * 0.62f,
        ),
        Brush.radialGradient(
            listOf(glowB, Color.Transparent),
            center = Offset(shift, h),
            radius = reach * 0.5f,
        ),
    )

    val settled = blobs(0f)
    onDrawBehind {
        drawRect(base)
        val a = wash().coerceIn(0f, 1f)
        if (a >= 1f) {
            for (b in settled) drawRect(b)
        } else if (a > 0f) {
            // Only for the 200 ms of the wash: the light slides in from the swiped edge.
            val shift = (1f - a) * w * 0.6f * (if (fromStart) -1f else 1f)
            for (b in blobs(shift)) drawRect(b, alpha = a)
        }
    }
}
