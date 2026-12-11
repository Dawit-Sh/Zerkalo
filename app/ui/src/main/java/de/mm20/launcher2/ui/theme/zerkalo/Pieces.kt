package de.mm20.launcher2.ui.theme.zerkalo

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * The shared pieces every widget and screen is built from: panel, heading, bar, button.
 * A theme only changes how these draw (through the palette), never the widgets themselves.
 */
object Z {
    val palette: ZPalette
        @Composable get() = LocalZPalette.current
}

/**
 * A panel: Signal draws a cut-corner box with an accent edge, Terminal draws plain output
 * (no box), so widgets read like a terminal session.
 */
@Composable
fun ZPanel(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
    boxed: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = Z.palette
    val shape = p.panelShape()
    val frame = if (!boxed) Modifier
    else if (p.cutCorners) Modifier
        .background(p.panel, shape)
        .border(1.dp, p.border, shape)
    else Modifier
    CompositionLocalProvider(
        LocalContentColor provides p.text,
        LocalTextStyle provides ZText.body(p),
    ) {
        Column(
            modifier = modifier
                .then(frame)
                .padding(if (p.cutCorners || !boxed) contentPadding else PaddingValues(horizontal = 2.dp, vertical = 6.dp)),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            content = content,
        )
    }
}

/**
 * A command heading, `~$ vitals` on the left and a status on the right.
 * Terminal shows the whole prompt (`ghost@pixel:~$ vitals`), dimmed, like a past command.
 */
@Composable
fun ZHeading(
    command: String,
    modifier: Modifier = Modifier,
    status: String? = null,
    statusColor: Color? = null,
    onClick: (() -> Unit)? = null,
) {
    val p = Z.palette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (p.isTerminal) "${p.prompt} $command" else "~$ $command",
            style = ZText.body(p),
            color = if (p.isTerminal) p.muted else p.accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (status != null) {
            Text(
                text = status,
                style = ZText.body(p),
                color = statusColor ?: p.muted,
                maxLines = 1,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}

/**
 * A segmented `[ ▮▮▮▮▯▯ ]` bar.
 */
@Composable
fun ZBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    label: String? = null,
    value: String? = null,
    hot: Boolean = false,
    cells: Int = 16,
    cellHeight: Dp = 11.dp,
) {
    val p = Z.palette
    val filled = (fraction.coerceIn(0f, 1f) * cells).let { kotlin.math.round(it).toInt() }
    val fill = if (hot) p.alert else p.accent
    val style = ZText.body(p)
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        if (label != null) {
            Text(label, style = style, color = if (p.isTerminal) p.text else p.muted, modifier = Modifier.width(40.dp), maxLines = 1)
        }
        Text("[", style = style, color = if (p.isTerminal) p.text else p.muted)
        Box(
            modifier = Modifier
                .weight(1f)
                .height(cellHeight)
                .drawBehind {
                    val gap = 2.dp.toPx()
                    val w = (size.width - gap * (cells - 1)) / cells
                    for (i in 0 until cells) {
                        drawRect(
                            color = if (i < filled) fill else p.track,
                            topLeft = androidx.compose.ui.geometry.Offset(i * (w + gap), 0f),
                            size = androidx.compose.ui.geometry.Size(w, size.height),
                        )
                    }
                }
        )
        Text("]", style = style, color = if (p.isTerminal) p.text else p.muted)
        if (value != null) {
            Text(
                value,
                style = style,
                color = p.text,
                textAlign = TextAlign.End,
                modifier = Modifier.width(44.dp),
                maxLines = 1,
            )
        }
    }
}

/**
 * A key: a small cut-corner button. [primary] fills it with the accent colour.
 */
@Composable
fun ZButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    contentDescription: String? = null,
    minWidth: Dp = 40.dp,
    minHeight: Dp = 40.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val p = Z.palette
    val shape = p.smallShape()
    val bg = when {
        primary -> p.accent
        p.isTerminal -> Color.Transparent
        else -> p.panelHigh
    }
    val fg = if (primary) p.onAccent else p.text
    Row(
        modifier = modifier
            .defaultMinSize(minWidth, minHeight)
            .background(bg, shape)
            .then(if (p.isTerminal) Modifier.border(1.dp, if (primary) p.accent else p.border, shape) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .then(if (contentDescription != null) Modifier.semanticsLabel(contentDescription) else Modifier)
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides fg,
            LocalTextStyle provides ZText.key(p).copy(color = fg),
        ) {
            content()
        }
    }
}

/**
 * A `[ OK ]` style tag.
 */
@Composable
fun ZTag(text: String, modifier: Modifier = Modifier, color: Color? = null) {
    val p = Z.palette
    Text("[ $text ]", style = ZText.body(p), color = color ?: p.ok, modifier = modifier, maxLines = 1)
}

/**
 * A solid block cursor. It blinks three times when it appears, then stays lit, so an idle
 * screen has nothing to redraw. Only redraws itself, never recomposes its parent.
 */
@Composable
fun ZCursor(modifier: Modifier = Modifier, color: Color? = null, width: Dp = 9.dp, height: Dp = 16.dp) {
    val p = Z.palette
    var on by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        repeat(6) {
            delay(500)
            on = !on
        }
        on = true
    }
    val c = color ?: p.accent
    Box(
        modifier
            .size(width, height)
            .drawBehind { if (on) drawRect(c) }
    )
}

/**
 * Label text in the HUD's small caps style.
 */
@Composable
fun ZLabel(text: String, modifier: Modifier = Modifier, color: Color? = null, style: TextStyle? = null) {
    val p = Z.palette
    Text(
        text = text,
        modifier = modifier,
        style = style ?: ZText.small(p),
        color = color ?: p.muted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

private fun Modifier.semanticsLabel(label: String): Modifier =
    this.semantics { contentDescription = label }
