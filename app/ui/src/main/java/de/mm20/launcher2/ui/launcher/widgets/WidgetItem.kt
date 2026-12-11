package de.mm20.launcher2.ui.launcher.widgets

import android.appwidget.AppWidgetManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.gestures.DraggableState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.dimensionResource
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import de.mm20.launcher2.ui.R
import de.mm20.launcher2.ui.launcher.sheets.ConfigureWidgetSheet
import de.mm20.launcher2.ui.launcher.widgets.favorites.AppsWidget
import de.mm20.launcher2.ui.launcher.widgets.notes.NotesWidget
import de.mm20.launcher2.widgets.AppWidget
import de.mm20.launcher2.widgets.CalendarWidget
import de.mm20.launcher2.widgets.AppsWidget
import de.mm20.launcher2.widgets.MusicWidget
import de.mm20.launcher2.widgets.NotesWidget
import de.mm20.launcher2.widgets.WeatherWidget
import de.mm20.launcher2.widgets.Widget
import de.mm20.launcher2.widgets.VitalsWidget
import de.mm20.launcher2.widgets.QuickOpsWidget
import de.mm20.launcher2.widgets.ReadingWidget
import de.mm20.launcher2.ui.launcher.widgets.hud.AtmosWidget
import de.mm20.launcher2.ui.launcher.widgets.side.ClockWeather
import de.mm20.launcher2.widgets.ClockWeatherWidget
import de.mm20.launcher2.ui.launcher.widgets.hud.HudQuickOps
import de.mm20.launcher2.ui.launcher.widgets.hud.HudReading
import de.mm20.launcher2.ui.launcher.widgets.hud.HudVitals
import de.mm20.launcher2.ui.launcher.widgets.hud.JobsWidget
import de.mm20.launcher2.ui.launcher.widgets.hud.NowPlayingWidget
import de.mm20.launcher2.ui.theme.zerkalo.Z
import de.mm20.launcher2.ui.theme.zerkalo.ZHeading
import de.mm20.launcher2.ui.theme.zerkalo.ZPanel
import de.mm20.launcher2.ui.theme.zerkalo.ZText
import de.mm20.launcher2.ui.theme.zerkalo.panelShape
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.draw.shadow

@Composable
fun WidgetItem(
    widget: Widget,
    modifier: Modifier = Modifier,
    editMode: Boolean = false,
    onWidgetAdd: (widget: Widget, offset: Int) -> Unit = { _, _ -> },
    onWidgetUpdate: (widget: Widget) -> Unit = {},
    onWidgetRemove: () -> Unit = {},
    movePages: List<WidgetPage> = emptyList(),
    onMoveToPage: (WidgetPage) -> Unit = {},
    draggableState: DraggableState = rememberDraggableState {},
    onDragStopped: () -> Unit = {}
) {
    val context = LocalContext.current

    var configure by rememberSaveable { mutableStateOf(false) }

    var isDragged by remember { mutableStateOf(false) }
    val elevation by animateDpAsState(if (isDragged) 8.dp else 0.dp)

    // Any app's widget is drawn as Android draws it, with nothing of the HUD round it.
    val boxed = editMode || widget !is AppWidget
    // Kvaesitso's own widgets bring their own padding, the HUD widgets use the panel's.
    val ownPadding = widget is AppWidget || widget is AppsWidget || widget is NotesWidget

    ZPanel(
        modifier = modifier
            .zIndex(if (isDragged) 1f else 0f)
            .shadow(elevation, Z.palette.panelShape()),
        boxed = boxed,
        contentPadding = if (ownPadding || editMode) PaddingValues(0.dp) else PaddingValues(horizontal = 14.dp, vertical = 11.dp),
    ) {
        Column {
            AnimatedVisibility(editMode) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painterResource(R.drawable.drag_indicator_24px),
                        contentDescription = null,
                        modifier = Modifier.draggable(
                            state = draggableState,
                            orientation = Orientation.Vertical,
                            startDragImmediately = true,
                            onDragStarted = {
                                isDragged = true
                            },
                            onDragStopped = {
                                isDragged = false
                                onDragStopped()
                            }
                        )
                    )
                    Text(
                        text = widget.getLabel(LocalContext.current).uppercase(),
                        style = ZText.body(Z.palette),
                        color = Z.palette.text,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp),
                        overflow = TextOverflow.Ellipsis,
                        maxLines = 1
                    )
                    IconButton(onClick = {
                        configure = true
                    }) {
                        Icon(
                            painterResource(R.drawable.tune_24px),
                            contentDescription = stringResource(R.string.settings)
                        )
                    }
                    if (movePages.isNotEmpty()) {
                        var moveMenu by remember { mutableStateOf(false) }
                        Box {
                            IconButton(onClick = { moveMenu = true }) {
                                Icon(
                                    painterResource(R.drawable.swap_horiz_24px),
                                    contentDescription = stringResource(R.string.zerkalo_move_widget),
                                )
                            }
                            DropdownMenu(
                                expanded = moveMenu,
                                onDismissRequest = { moveMenu = false },
                            ) {
                                for (page in movePages) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                stringResource(
                                                    R.string.zerkalo_move_to,
                                                    stringResource(page.title),
                                                ).uppercase(),
                                                style = ZText.body(Z.palette),
                                            )
                                        },
                                        onClick = {
                                            moveMenu = false
                                            onMoveToPage(page)
                                        },
                                    )
                                }
                            }
                        }
                    }
                    IconButton(onClick = { onWidgetRemove() }) {
                        Icon(
                            painterResource(R.drawable.delete_24px),
                            contentDescription = stringResource(R.string.widget_action_remove)
                        )
                    }
                }
            }
            AnimatedVisibility(!editMode) {
                val headingPadding = Modifier.padding(start = 14.dp, end = 14.dp, top = 11.dp)
                when (widget) {
                    is WeatherWidget -> AtmosWidget(widget)

                    is MusicWidget -> NowPlayingWidget(widget)

                    is ClockWeatherWidget -> ClockWeather(widget)

                    is CalendarWidget -> JobsWidget(widget)

                    is VitalsWidget -> HudVitals()

                    is QuickOpsWidget -> HudQuickOps()

                    is ReadingWidget -> HudReading(widget)

                    is AppsWidget -> Column {
                        ZHeading("ls ~/favorites", modifier = headingPadding)
                        AppsWidget(widget)
                    }

                    is NotesWidget -> Column {
                        ZHeading("cat notes.md", modifier = headingPadding)
                        NotesWidget(
                            widget,
                            onWidgetAdd = onWidgetAdd,
                        )
                    }

                    is AppWidget -> Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        val width = widget.config.width
                        BareAppWidget(
                            widget = widget,
                            modifier = Modifier
                                .then(if (width == null) Modifier.fillMaxWidth() else Modifier.width(width.dp))
                                .height(widget.config.height.dp)
                                .clip(RoundedCornerShape(dimensionResource(android.R.dimen.system_app_widget_background_radius))),
                            onWidgetUpdate = onWidgetUpdate,
                            onWidgetRemove = onWidgetRemove,
                        )
                    }
                }
            }
        }
    }
    ConfigureWidgetSheet(
        expanded = configure,
        widget = widget,
        onWidgetUpdated = onWidgetUpdate,
        onDismiss = { configure = false },
    )
}
