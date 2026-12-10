package de.mm20.launcher2.ui.theme.zerkalo

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Zerkalo's own line icons (24 x 24, drawn as strokes), made for the design canvas.
 */
object ZIcons {
    const val Phone = "M5 4h4l2 5-2.5 1.5a11 11 0 0 0 5 5L15 13l5 2v4a2 2 0 0 1-2 2A16 16 0 0 1 3 6a2 2 0 0 1 2-2z"
    const val Message = "M4 5h16v11H8l-4 4z"
    const val Mail = "M3 6h18v12H3z M3 6l9 7 9-7"
    const val User = "M12 4a4 4 0 1 0 0 8a4 4 0 1 0 0-8z M4 20a8 8 0 0 1 16 0"
    const val Camera = "M4 8h3l2-3h6l2 3h3v11H4z M12 11a3 3 0 1 0 0 6a3 3 0 1 0 0-6z"
    const val Photo = "M4 5h16v14H4z M4 15l5-5 4 4 3-3 4 4"
    const val Music = "M9 18V6l11-2v12 M9 18a3 3 0 1 1-6 0a3 3 0 1 1 6 0z M20 16a3 3 0 1 1-6 0a3 3 0 1 1 6 0z"
    const val Video = "M4 6h16v12H4z M10 9l5 3-5 3z"
    const val Web = "M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18z M3 12h18 M12 3c3 3 3 15 0 18 M12 3c-3 3-3 15 0 18"
    const val Map = "M3 6l6-2 6 2 6-2v14l-6 2-6-2-6 2z M9 4v14 M15 6v14"
    const val Calendar = "M4 6h16v14H4z M4 10h16 M8 3v5 M16 3v5"
    const val Clock = "M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18z M12 7v5l3 2"
    const val Calculator = "M6 3h12v18H6z M9 7h6 M9 12h1 M14 12h1 M9 16h1 M14 16h1"
    const val File = "M6 3h9l4 4v14H6z M14 3v5h5"
    const val Note = "M6 3h9l4 4v14H6z M14 3v5h5 M9 13h7 M9 17h5"
    const val Gear = "M12 9a3 3 0 1 0 0 6a3 3 0 1 0 0-6z M12 2v3 M12 19v3 M2 12h3 M19 12h3 M4.9 4.9l2.1 2.1 M17 17l2.1 2.1 M4.9 19.1L7 17 M17 7l2.1-2.1"
    const val Book = "M4 5a2 2 0 0 1 2-2h13v16H6a2 2 0 0 0-2 2z M4 19V5"
    const val Game = "M6 9h12a3 3 0 0 1 3 3v2a3 3 0 0 1-5 2l-1-1H9l-1 1a3 3 0 0 1-5-2v-2a3 3 0 0 1 3-3z M8 11v3 M6.5 12.5h3"
    const val Shop = "M5 8h14l-1 12H6z M9 8a3 3 0 0 1 6 0"
    const val Torch = "M8 3h8v4l-2 3v11h-4V10L8 7z"
    const val Wifi = "M2 9a15 15 0 0 1 20 0 M5 12.5a10 10 0 0 1 14 0 M8.5 16a5 5 0 0 1 7 0 M12 19.5h.01"
    const val Bluetooth = "M7 7l10 10-5 4V3l5 4L7 17"
    const val Quiet = "M20 14A8 8 0 1 1 10 4a6 6 0 0 0 10 10z"
    const val Rotate = "M4 12a8 8 0 0 1 14-5l2 2 M20 4v5h-5 M20 12a8 8 0 0 1-14 5l-2-2 M4 20v-5h5"
    const val Data = "M7 20V8 M3 12l4-4 4 4 M17 4v12 M13 12l4 4 4-4"
    const val Search = "M10 4a6 6 0 1 0 0 12a6 6 0 1 0 0-12z M15 15l5 5"
    const val Sigma = "M18 5H6l6 7-6 7h12"
    const val Swap = "M4 8h14l-3-3 M20 16H6l3 3"
    const val Pin = "M12 21s-7-6.5-7-12a7 7 0 0 1 14 0c0 5.5-7 12-7 12z M12 6a3 3 0 1 0 0 6a3 3 0 1 0 0-6z"
    const val Apps = "M4 4h6v6H4z M14 4h6v6h-6z M4 14h6v6H4z M14 14h6v6h-6z"
    const val Link = "M10 14a4 4 0 0 0 6 0l3-3a4 4 0 0 0-6-6l-1 1 M14 10a4 4 0 0 0-6 0l-3 3a4 4 0 0 0 6 6l1-1"
    const val Bolt = "M13 2L4 14h7l-1 8 9-12h-7z"
    const val Wiki = "M4 5h16 M4 19h16 M6 9l3 8 3-6 3 6 3-8"
}

private val iconCache = HashMap<String, ImageVector>()

private fun vectorOf(path: String, strokeWidth: Float): ImageVector {
    val key = "$strokeWidth|$path"
    return iconCache.getOrPut(key) {
        ImageVector.Builder(
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).addPath(
            pathData = PathParser().parsePathString(path).toNodes(),
            fill = null,
            stroke = SolidColor(Color.White),
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ).build()
    }
}

/**
 * Draws one of [ZIcons] in [color].
 */
@Composable
fun ZIcon(
    path: String,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    strokeWidth: Float = 1.7f,
    contentDescription: String? = null,
) {
    val vector = remember(path, strokeWidth) { vectorOf(path, strokeWidth) }
    Image(
        imageVector = vector,
        contentDescription = contentDescription,
        colorFilter = ColorFilter.tint(color),
        modifier = modifier.size(size),
    )
}
