package de.mm20.launcher2.ui.launcher.widgets

import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import de.mm20.launcher2.ui.R
import de.mm20.launcher2.ui.base.LocalAppWidgetHost
import de.mm20.launcher2.ui.ktx.animateTo
import de.mm20.launcher2.ui.launcher.sheets.WidgetPickerSheet
import de.mm20.launcher2.ui.locals.LocalSnackbarHostState
import de.mm20.launcher2.widgets.AppWidget
import kotlinx.coroutines.launch
import java.util.UUID
import de.mm20.launcher2.ui.theme.zerkalo.Z
import de.mm20.launcher2.ui.theme.zerkalo.ZButton
import de.mm20.launcher2.ui.theme.zerkalo.ZText

@Composable
fun WidgetColumn(
    modifier: Modifier = Modifier,
    editMode: Boolean = false,
    onEditModeChange: (Boolean) -> Unit,
    parentId: String,
    // Hoisted by the widget pages, so a long press on the page can open the picker too.
    pickerOpen: Boolean? = null,
    onPickerOpenChange: (Boolean) -> Unit = {},
) {

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val viewModel: WidgetsVM = viewModel(
        key = "widgets-column-$parentId",
        factory = WidgetsVM.Factory(parentId),
    )
    val snackbarHostState = LocalSnackbarHostState.current

    var ownPicker by rememberSaveable { mutableStateOf(false) }
    val addNewWidget = pickerOpen ?: ownPicker
    val setPicker: (Boolean) -> Unit = {
        if (pickerOpen != null) onPickerOpenChange(it) else ownPicker = it
    }
    val page = remember(parentId) { WidgetPage.of(parentId) }
    val sidePage = page == WidgetPage.Left || page == WidgetPage.Right


    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        val scope = rememberCoroutineScope()
        val widgets by viewModel.widgets.collectAsState()
        if (sidePage && widgets.isEmpty() && !editMode) {
            Text(
                text = "> nothing on this page yet. long press, or add one below.",
                style = ZText.body(Z.palette),
                color = Z.palette.muted,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 16.dp),
            )
        }
        Column {
            val swapThresholds = remember(widgets) {
                Array(widgets.size) { floatArrayOf(0f, 0f) }
            }
            val widgetsWithIndex = remember(widgets) { widgets.withIndex() }
            for ((i, widget) in widgetsWithIndex) {
                key(widget.id) {
                    var dragOffsetAfterSwap = remember<Float?> { null }
                    val offsetY =
                        remember(widgets) { mutableFloatStateOf(dragOffsetAfterSwap ?: 0f) }

                    LaunchedEffect(widgets) {
                        dragOffsetAfterSwap = null
                    }

                    val widgetHost = LocalAppWidgetHost.current

                    WidgetItem(
                        widget = widget,
                        editMode = editMode,
                        onWidgetAdd = { widget, offset ->
                            viewModel.addWidget(widget, i + offset)
                        },
                        onWidgetRemove = {
                            lifecycleOwner.lifecycleScope.launch {
                                viewModel.removeWidget(widget)
                                val result = snackbarHostState.showSnackbar(
                                    message = context.getString(R.string.widget_removed),
                                    actionLabel = context.getString(R.string.action_undo),
                                    duration = SnackbarDuration.Short,
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    viewModel.addWidget(widget, i)
                                } else {
                                    if (widget is AppWidget) {
                                        widgetHost.deleteAppWidgetId(widget.config.widgetId)
                                    }
                                }
                            }
                        },
                        onWidgetUpdate = {
                            viewModel.updateWidget(it)
                        },
                        movePages = page?.others ?: emptyList(),
                        onMoveToPage = {
                            viewModel.moveToPage(widget, it)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .onPlaced {
                                swapThresholds[i][0] = it.positionInParent().y
                                swapThresholds[i][1] = it.positionInParent().y + it.size.height
                            }
                            .padding(top = if (i > 0) 8.dp else 0.dp)
                            .offset {
                                IntOffset(0, offsetY.value.toInt())
                            },
                        draggableState = rememberDraggableState {
                            scope.launch {
                                val newOffset = offsetY.value + it
                                offsetY.value = newOffset
                                if (i > 0 && newOffset < (swapThresholds[i - 1][0] - swapThresholds[i - 1][1])) {
                                    if (dragOffsetAfterSwap == null) {
                                        dragOffsetAfterSwap =
                                            swapThresholds[i - 1][1] - swapThresholds[i - 1][0] + newOffset
                                        viewModel.moveUp(i)
                                    }
                                }
                                if (i < widgets.lastIndex && newOffset > (swapThresholds[i + 1][1] - swapThresholds[i + 1][0])) {
                                    if (dragOffsetAfterSwap == null) {
                                        dragOffsetAfterSwap =
                                            swapThresholds[i + 1][0] - swapThresholds[i + 1][1] + newOffset
                                        viewModel.moveDown(i)
                                    }
                                }
                            }
                        },
                        onDragStopped = {
                            scope.launch {
                                offsetY.animateTo(0f)
                            }
                        },
                    )
                }
            }
        }

        val editButton by viewModel.editButton.collectAsState()
        if (sidePage) {
            // Side pages always offer the add key, so a widget is two taps away.
            Row(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ZKey(
                    title = stringResource(R.string.widget_add_widget),
                    icon = R.drawable.add_20px,
                    primary = true,
                    onClick = { setPicker(true) },
                )
                if (!editMode && widgets.isNotEmpty()) {
                    ZKey(
                        title = stringResource(R.string.menu_edit_widgets),
                        icon = R.drawable.edit_20px,
                        primary = false,
                        onClick = { onEditModeChange(true) },
                    )
                }
            }
        } else if (editMode || editButton == true) {
            ZKey(
                modifier = Modifier.align(Alignment.CenterHorizontally),
                title = stringResource(
                    if (editMode) R.string.widget_add_widget
                    else R.string.menu_edit_widgets,
                ),
                icon = if (editMode) R.drawable.add_20px else R.drawable.edit_20px,
                primary = editMode,
                onClick = {
                    if (!editMode) {
                        onEditModeChange(true)
                    } else {
                        setPicker(true)
                    }
                },
            )
        }
    }

    WidgetPickerSheet(
        expanded = addNewWidget,
        onDismiss = { setPicker(false) },
        onWidgetSelected = {
            viewModel.addWidget(it)
            setPicker(false)
        },
    )
}

@Composable
private fun ZKey(
    title: String,
    icon: Int,
    primary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ZButton(
        modifier = modifier.padding(vertical = 8.dp),
        primary = primary,
        minHeight = 44.dp,
        onClick = onClick,
    ) {
        Icon(
            modifier = Modifier
                .padding(start = 4.dp, end = 8.dp)
                .size(18.dp),
            painter = painterResource(icon),
            contentDescription = null,
        )
        Text(
            text = title.uppercase(),
            style = ZText.body(Z.palette),
            modifier = Modifier.padding(end = 4.dp),
        )
    }
}
