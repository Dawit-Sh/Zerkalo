package de.mm20.launcher2.ui.launcher.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import de.mm20.launcher2.ui.R
import de.mm20.launcher2.ui.base.LocalAppWidgetHost
import de.mm20.launcher2.ui.launcher.sheets.ConfigureWidgetSheet
import de.mm20.launcher2.ui.launcher.sheets.WidgetPickerSheet
import de.mm20.launcher2.ui.launcher.widgets.WidgetGridMath.Span
import de.mm20.launcher2.ui.launcher.widgets.external.AppWidget
import de.mm20.launcher2.ui.launcher.widgets.external.AppWidgetHost
import de.mm20.launcher2.ui.locals.LocalPreferDarkContentOverWallpaper
import de.mm20.launcher2.ui.locals.LocalSnackbarHostState
import de.mm20.launcher2.widgets.AppWidget
import de.mm20.launcher2.widgets.Widget
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.ceil

/**
 * A widget page beside home: widgets on a cell grid the way Android's own home screen
 * lays them out. Any app's widget is drawn as Android draws it (its own colours and
 * Material You, Android's corner radius, nothing of Zerkalo's look round it); Zerkalo's
 * own widgets take a full row.
 *
 * In edit mode: long press a widget and drag it to reorder, drag the corner handle to
 * resize it in whole cells, and use its buttons to configure it, move it to another page
 * or remove it. A long press on an empty spot opens the picker (see WidgetsComponent).
 */
@Composable
fun WidgetGrid(
    page: WidgetPage,
    editMode: Boolean,
    onEditModeChange: (Boolean) -> Unit,
    pickerOpen: Boolean,
    onPickerOpenChange: (Boolean) -> Unit,
    /** Where each widget is on screen, so a long press can tell empty space from a widget. */
    widgetBounds: MutableMap<UUID, Rect>,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = LocalSnackbarHostState.current
    val widgetHost = LocalAppWidgetHost.current
    val density = LocalDensity.current
    val viewModel: WidgetsVM = viewModel(
        key = "widgets-column-${page.parentId}",
        factory = WidgetsVM.Factory(page.parentId),
    )
    val widgets by viewModel.widgets.collectAsState()
    val onWallpaper = if (LocalPreferDarkContentOverWallpaper.current) Color.Black else Color.White

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val cellWidth = maxWidth.value / WidgetGridMath.Columns
        val cellHeight = cellWidth * WidgetGridMath.CellAspect

        var dragged by remember { mutableStateOf<UUID?>(null) }
        var dragOffset by remember { mutableStateOf(Offset.Zero) }
        var resizing by remember { mutableStateOf<Pair<UUID, Span>?>(null) }

        fun remove(widget: Widget, index: Int) {
            lifecycleOwner.lifecycleScope.launch {
                viewModel.removeWidget(widget)
                val result = snackbarHostState.showSnackbar(
                    message = resources.getString(R.string.widget_removed),
                    actionLabel = resources.getString(R.string.action_undo),
                    duration = SnackbarDuration.Short,
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.addWidget(widget, index)
                } else if (widget is AppWidget) {
                    widgetHost.deleteAppWidgetId(widget.config.widgetId)
                }
            }
        }

        fun drop(widget: Widget, from: Int) {
            val start = widgetBounds[widget.id] ?: return
            val point = start.center + dragOffset
            val to = widgets.indexOfFirst { it.id != widget.id && widgetBounds[it.id]?.contains(point) == true }
            if (to >= 0) viewModel.move(from, to)
        }

        @Composable
        fun Card(widget: Widget, index: Int, span: Span?, cardModifier: Modifier) {
            GridCard(
                widget = widget,
                page = page,
                editMode = editMode,
                span = span,
                cellWidth = cellWidth,
                cellHeight = cellHeight,
                isDragged = dragged == widget.id,
                dragOffset = dragOffset,
                onDragStart = {
                    dragged = widget.id
                    dragOffset = Offset.Zero
                },
                onDrag = { dragOffset += it },
                onDragEnd = { done ->
                    if (done) drop(widget, index)
                    dragged = null
                    dragOffset = Offset.Zero
                },
                onResize = { resizing = widget.id to it },
                onResizeEnd = { newSpan ->
                    resizing = null
                    if (widget is AppWidget) {
                        val (w, h) = WidgetGridMath.sizeOf(newSpan, cellWidth, cellHeight)
                        viewModel.updateWidget(
                            widget.copy(config = widget.config.copy(width = w.toInt(), height = h.toInt()))
                        )
                    }
                },
                onUpdate = { viewModel.updateWidget(it) },
                onRemove = { remove(widget, index) },
                onMoveToPage = { viewModel.moveToPage(widget, it) },
                widgetBounds = widgetBounds,
                modifier = cardModifier,
            )
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            if (widgets.isEmpty()) {
                Text(
                    text = stringResource(R.string.zerkalo_page_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = onWallpaper,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 48.dp),
                )
            }
            for (block in blocksOf(widgets)) {
                when (block) {
                    is Block.Full -> Card(
                        block.widget,
                        block.index,
                        null,
                        Modifier
                            .fillMaxWidth()
                            .padding(WidgetGridMath.Gap.dp / 2),
                    )

                    is Block.Cells -> {
                        val spans = block.items.map { (_, w) ->
                            resizing?.takeIf { it.first == w.id }?.second ?: spanOf(w, cellWidth, cellHeight)
                        }
                        val cells = WidgetGridMath.pack(spans)
                        val rows = WidgetGridMath.rows(spans, cells)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height((rows * cellHeight).dp),
                        ) {
                            block.items.forEachIndexed { k, (index, widget) ->
                                key(widget.id) {
                                    val (w, h) = WidgetGridMath.sizeOf(spans[k], cellWidth, cellHeight)
                                    val target = with(density) {
                                        IntOffset(
                                            ((cells[k].col * cellWidth + WidgetGridMath.Gap / 2).dp).roundToPx(),
                                            ((cells[k].row * cellHeight + WidgetGridMath.Gap / 2).dp).roundToPx(),
                                        )
                                    }
                                    val place by animateIntOffsetAsState(target, label = "widget place")
                                    Card(
                                        widget,
                                        index,
                                        spans[k],
                                        Modifier
                                            .offset { place }
                                            .size(w.dp, h.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalButton(onClick = { onPickerOpenChange(true) }) {
                    Icon(
                        painterResource(R.drawable.add_20px),
                        contentDescription = null,
                        modifier = Modifier.padding(end = 8.dp),
                    )
                    Text(stringResource(R.string.widget_add_widget))
                }
                if (!editMode && widgets.isNotEmpty()) {
                    TextButton(onClick = { onEditModeChange(true) }) {
                        Text(stringResource(R.string.menu_edit_widgets), color = onWallpaper)
                    }
                }
            }
        }

        WidgetPickerSheet(
            expanded = pickerOpen,
            onDismiss = { onPickerOpenChange(false) },
            onWidgetSelected = {
                viewModel.addWidget(placed(it, context, cellWidth, cellHeight))
                onPickerOpenChange(false)
            },
        )
    }
}

private sealed interface Block {
    class Full(val index: Int, val widget: Widget) : Block
    class Cells(val items: List<IndexedValue<Widget>>) : Block
}

/** App widgets go on the cell grid; Zerkalo's own widgets each take a full row. */
private fun blocksOf(widgets: List<Widget>): List<Block> {
    val blocks = mutableListOf<Block>()
    var run = mutableListOf<IndexedValue<Widget>>()
    for (item in widgets.withIndex()) {
        if (item.value is AppWidget) {
            run += item
        } else {
            if (run.isNotEmpty()) blocks += Block.Cells(run).also { run = mutableListOf() }
            blocks += Block.Full(item.index, item.value)
        }
    }
    if (run.isNotEmpty()) blocks += Block.Cells(run)
    return blocks
}

private fun spanOf(widget: Widget, cellWidth: Float, cellHeight: Float): Span {
    if (widget !is AppWidget) return Span(WidgetGridMath.Columns, 1)
    return WidgetGridMath.spanOf(
        widget.config.width?.toFloat(),
        widget.config.height.toFloat(),
        cellWidth,
        cellHeight,
    )
}

/**
 * A newly picked app widget gets the size its app asks for in cells (or its minimum size
 * rounded up to cells) and is drawn as Android draws it.
 */
private fun placed(widget: Widget, context: android.content.Context, cellWidth: Float, cellHeight: Float): Widget {
    if (widget !is AppWidget) return widget
    val info = AppWidgetManager.getInstance(context).getAppWidgetInfo(widget.config.widgetId)
    val density = context.resources.displayMetrics.density
    val span = when {
        info != null && info.targetCellWidth > 0 && info.targetCellHeight > 0 ->
            Span(info.targetCellWidth.coerceIn(1, WidgetGridMath.Columns), info.targetCellHeight)

        else -> WidgetGridMath.spanOf(
            widget.config.width?.toFloat() ?: (info?.minWidth?.div(density)),
            widget.config.height.toFloat(),
            cellWidth,
            cellHeight,
        )
    }
    val (w, h) = WidgetGridMath.sizeOf(span, cellWidth, cellHeight)
    return widget.copy(
        config = widget.config.copy(
            width = w.toInt(),
            height = h.toInt(),
            borderless = true,
            background = false,
            themeColors = false,
        )
    )
}

/** The smallest and largest span the widget's app allows, from its provider info. */
private fun limitsOf(info: AppWidgetProviderInfo?, density: Float, cellWidth: Float, cellHeight: Float): Pair<Span, Span> {
    if (info == null) return Span(1, 1) to Span(WidgetGridMath.Columns, 12)
    fun cells(px: Int, cell: Float) = ceil((px / density + WidgetGridMath.Gap) / cell - 0.15f).toInt().coerceAtLeast(1)
    val minW = cells(if (info.minResizeWidth > 0) info.minResizeWidth else info.minWidth, cellWidth)
    val minH = cells(if (info.minResizeHeight > 0) info.minResizeHeight else info.minHeight, cellHeight)
    val maxW = if (info.maxResizeWidth > 0) cells(info.maxResizeWidth, cellWidth) else WidgetGridMath.Columns
    val maxH = if (info.maxResizeHeight > 0) cells(info.maxResizeHeight, cellHeight) else 12
    val horizontal = info.resizeMode and AppWidgetProviderInfo.RESIZE_HORIZONTAL != 0
    val vertical = info.resizeMode and AppWidgetProviderInfo.RESIZE_VERTICAL != 0
    return Span(if (horizontal) minW else 0, if (vertical) minH else 0) to
            Span(if (horizontal) maxW else 0, if (vertical) maxH else 0)
}

@Composable
private fun GridCard(
    widget: Widget,
    page: WidgetPage,
    editMode: Boolean,
    span: Span?,
    cellWidth: Float,
    cellHeight: Float,
    isDragged: Boolean,
    dragOffset: Offset,
    onDragStart: () -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: (done: Boolean) -> Unit,
    onResize: (Span) -> Unit,
    onResizeEnd: (Span) -> Unit,
    onUpdate: (Widget) -> Unit,
    onRemove: () -> Unit,
    onMoveToPage: (WidgetPage) -> Unit,
    widgetBounds: MutableMap<UUID, Rect>,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    var configure by rememberSaveable { mutableStateOf(false) }
    // The drag gesture outlives recompositions; it must call the latest callbacks, which know
    // where the widget sits now.
    val dragStart by rememberUpdatedState(onDragStart)
    val dragBy by rememberUpdatedState(onDrag)
    val dragEnd by rememberUpdatedState(onDragEnd)
    val radius = dimensionResource(android.R.dimen.system_app_widget_background_radius)
    val shape = RoundedCornerShape(radius)

    Box(
        modifier = modifier
            .onGloballyPositioned { widgetBounds[widget.id] = it.boundsInWindow() }
            .zIndex(if (isDragged) 2f else 0f)
            .offset { if (isDragged) dragOffset.round() else IntOffset.Zero }
            .graphicsLayer {
                if (isDragged) {
                    scaleX = 1.04f
                    scaleY = 1.04f
                    alpha = 0.9f
                }
            },
    ) {
        if (widget is AppWidget) {
            BareAppWidget(
                widget = widget,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape),
                onWidgetUpdate = onUpdate,
                onWidgetRemove = onRemove,
            )
        } else {
            WidgetItem(
                widget = widget,
                onWidgetUpdate = onUpdate,
                onWidgetRemove = onRemove,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (editMode) {
            // Over the widget, so its own touches don't get in the way of moving it.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(2.dp, Color.White.copy(alpha = 0.85f), shape)
                    .background(Color.Black.copy(alpha = 0.12f), shape)
                    .pointerInputDrag(widget.id, { dragStart() }, { dragBy(it) }, { dragEnd(it) }),
            )
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp),
            ) {
                Row {
                    IconButton(onClick = { configure = true }, modifier = Modifier.size(36.dp)) {
                        Icon(
                            painterResource(R.drawable.tune_24px),
                            contentDescription = stringResource(R.string.settings),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    var moveMenu by remember { mutableStateOf(false) }
                    Box {
                        IconButton(onClick = { moveMenu = true }, modifier = Modifier.size(36.dp)) {
                            Icon(
                                painterResource(R.drawable.swap_horiz_24px),
                                contentDescription = stringResource(R.string.zerkalo_move_widget),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        DropdownMenu(expanded = moveMenu, onDismissRequest = { moveMenu = false }) {
                            for (other in page.others) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.zerkalo_move_to, stringResource(other.title))) },
                                    onClick = {
                                        moveMenu = false
                                        onMoveToPage(other)
                                    },
                                )
                            }
                        }
                    }
                    IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
                        Icon(
                            painterResource(R.drawable.delete_24px),
                            contentDescription = stringResource(R.string.widget_action_remove),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            if (widget is AppWidget && span != null) {
                val info = remember(widget.config.widgetId) {
                    AppWidgetManager.getInstance(context).getAppWidgetInfo(widget.config.widgetId)
                }
                val (min, max) = remember(info, cellWidth) {
                    limitsOf(info, density.density, cellWidth, cellHeight)
                }
                if (max.x > 0 || max.y > 0) {
                    ResizeHandle(
                        span = span,
                        min = Span(if (max.x > 0) min.x else span.x, if (max.y > 0) min.y else span.y),
                        max = Span(if (max.x > 0) max.x else span.x, if (max.y > 0) max.y else span.y),
                        cellWidth = cellWidth,
                        cellHeight = cellHeight,
                        onResize = onResize,
                        onResizeEnd = onResizeEnd,
                        modifier = Modifier.align(Alignment.BottomEnd),
                    )
                }
            }
        }
    }
    ConfigureWidgetSheet(
        expanded = configure,
        widget = widget,
        onWidgetUpdated = onUpdate,
        onDismiss = { configure = false },
    )
}

private fun Modifier.pointerInputDrag(
    id: UUID,
    onDragStart: () -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: (done: Boolean) -> Unit,
): Modifier = this.then(
    Modifier.pointerInput(id) {
        detectDragGesturesAfterLongPress(
            onDragStart = { onDragStart() },
            onDrag = { change, amount ->
                change.consume()
                onDrag(amount)
            },
            onDragEnd = { onDragEnd(true) },
            onDragCancel = { onDragEnd(false) },
        )
    }
)

@Composable
private fun ResizeHandle(
    span: Span,
    min: Span,
    max: Span,
    cellWidth: Float,
    cellHeight: Float,
    onResize: (Span) -> Unit,
    onResizeEnd: (Span) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    // The shown span follows the finger, so it can't key the gesture: a new key would restart
    // it mid-drag and the end (where the size is saved) would never come.
    val shownSpan by rememberUpdatedState(span)
    val resize by rememberUpdatedState(onResize)
    val resizeEnd by rememberUpdatedState(onResizeEnd)
    Box(
        modifier = modifier
            .offset(6.dp, 6.dp)
            .size(28.dp)
            .background(Color.White, CircleShape)
            .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
            .pointerInput(min, max, cellWidth, cellHeight) {
                var total = Offset.Zero
                var start = shownSpan
                var current = start
                detectDragGestures(
                    onDragStart = {
                        total = Offset.Zero
                        start = shownSpan
                        current = start
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        total += amount
                        val next = WidgetGridMath.resized(
                            start,
                            total.x / density.density,
                            total.y / density.density,
                            cellWidth,
                            cellHeight,
                            min,
                            max,
                        )
                        if (next != current) {
                            current = next
                            resize(next)
                        }
                    },
                    onDragEnd = { resizeEnd(current) },
                    onDragCancel = { resizeEnd(start) },
                )
            },
    )
}

/**
 * Any app's widget as Android draws it: no padding or frame of ours, the system's Material
 * You colours, clipped to Android's widget corner radius by the caller.
 */
@Composable
internal fun BareAppWidget(
    widget: AppWidget,
    modifier: Modifier = Modifier,
    onWidgetUpdate: (Widget) -> Unit,
    onWidgetRemove: () -> Unit,
) {
    val context = LocalContext.current
    val info = remember(widget.config.widgetId) {
        AppWidgetManager.getInstance(context).getAppWidgetInfo(widget.config.widgetId)
    }
    if (info == null) {
        // Kvaesitso's banner: the widget's app is gone or it failed to load.
        AppWidget(widget, onWidgetUpdate = onWidgetUpdate, onWidgetRemove = onWidgetRemove)
        return
    }
    AppWidgetHost(
        widgetInfo = info,
        widgetId = widget.config.widgetId,
        modifier = modifier,
        borderless = true,
        useThemeColors = false,
        onLightBackground = LocalPreferDarkContentOverWallpaper.current,
    )
}
