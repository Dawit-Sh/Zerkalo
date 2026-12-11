package de.mm20.launcher2.ui.launcher.scaffold.components

import java.util.UUID
import de.mm20.launcher2.ui.launcher.widgets.WidgetGrid
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.geometry.Rect
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import de.mm20.launcher2.preferences.WidgetScreenTarget
import de.mm20.launcher2.ui.R
import de.mm20.launcher2.ui.launcher.scaffold.LauncherScaffoldState
import de.mm20.launcher2.ui.launcher.widgets.WidgetColumn
import de.mm20.launcher2.ui.launcher.widgets.WidgetPage
import de.mm20.launcher2.ui.theme.zerkalo.Z
import de.mm20.launcher2.ui.theme.zerkalo.ZButton
import de.mm20.launcher2.ui.theme.zerkalo.ZHeading
import de.mm20.launcher2.ui.theme.zerkalo.ZText
import kotlinx.coroutines.launch
import androidx.compose.runtime.DisposableEffect
import de.mm20.launcher2.ui.theme.zerkalo.ZScreen

internal class WidgetsComponent(
    private val target: WidgetScreenTarget
) : ScaffoldComponent() {

    companion object {
        /**
         * Cache for widget component instances.
         * Components are created lazily only when needed.
         */
        private val componentCache = mutableMapOf<WidgetScreenTarget, WidgetsComponent>()

        /**
         * Get or create a WidgetsComponent for the given target.
         * This ensures we reuse the same instance for each target.
         */
        fun forTarget(target: WidgetScreenTarget): WidgetsComponent {
            return componentCache.getOrPut(target) {
                WidgetsComponent(target)
            }
        }
    }

    private val scrollState = ScrollState(0)

    override val isAtTop: State<Boolean?> = derivedStateOf {
        !scrollState.canScrollBackward
    }

    override val isAtBottom: State<Boolean?> = derivedStateOf {
        !scrollState.canScrollForward
    }

    // In note widget
    override val hasIme: Boolean = true

    @Composable
    override fun Component(
        modifier: Modifier,
        insets: PaddingValues,
        state: LauncherScaffoldState
    ) {
        var editMode by rememberSaveable { mutableStateOf(false) }
        var picker by rememberSaveable { mutableStateOf(false) }
        val page = remember { WidgetPage.of(target) }
        // Where the widgets sit on screen, so a long press outside them (empty space) can
        // open the picker. Kept out of Compose state: it changes on every scroll frame.
        val bounds = remember { FloatArray(4) }
        val sidePage = page == WidgetPage.Left || page == WidgetPage.Right
        // The side pages' widgets, by where they are on screen.
        val widgetBounds = remember { HashMap<UUID, Rect>() }
        if (sidePage) {
            // Nothing of the HUD's screen effects over app widgets while this page shows.
            val shownState = remember(state) {
                derivedStateOf { state.currentComponent === this && state.currentProgress >= 0.5f }
            }
            // The value this effect started with: by the time it's disposed the state has moved on.
            val shown = shownState.value
            DisposableEffect(shown) {
                if (shown) ZScreen.bare = true
                onDispose { if (shown) ZScreen.bare = false }
            }
        }

        val scope = rememberCoroutineScope()
        val topPadding by animateDpAsState(if (editMode) 64.dp else 0.dp)

        val scrollConnection = remember(state) {
            object: NestedScrollConnection {
                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource
                ): Offset {
                    val delta = consumed.y
                    if (!editMode) {
                        state.onComponentScroll(-delta)
                    }
                    return super.onPostScroll(consumed, available, source)
                }
            }
        }

        Column(
            modifier = modifier
                .onGloballyPositioned {
                    bounds[0] = it.positionInWindow().y
                    bounds[3] = it.positionInWindow().x
                }
                .pointerInput(sidePage) {
                    detectTapGestures(
                        onLongPress = {
                            val y = bounds[0] + it.y
                            val empty = if (sidePage) {
                                val point = Offset(bounds[3] + it.x, y)
                                widgetBounds.values.none { r -> r.contains(point) }
                            } else {
                                y < bounds[1] || y > bounds[2]
                            }
                            if (empty) picker = true
                        }
                    )
                }
                .nestedScroll(scrollConnection)
                .verticalScroll(scrollState)
                .padding(horizontal = 8.dp)
                .padding(top = topPadding)
                .padding(insets),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (sidePage) {
                // A plain page until its look is picked: widgets as Android draws them.
                WidgetGrid(
                    page = page,
                    editMode = editMode,
                    onEditModeChange = {
                        scope.launch { state.lock(hideSearchBar = true) }
                        editMode = it
                    },
                    pickerOpen = picker,
                    onPickerOpenChange = { picker = it },
                    widgetBounds = widgetBounds,
                    modifier = Modifier
                        .widthIn(max = 900.dp)
                        .padding(top = 8.dp),
                )
            } else WidgetColumn(
                modifier = Modifier
                    .widthIn(max = 900.dp)
                    .fillMaxHeight()
                    .onGloballyPositioned {
                        val b = it.boundsInWindow()
                        bounds[1] = b.top
                        bounds[2] = b.bottom
                    },
                editMode = editMode,
                onEditModeChange = {
                    scope.launch { state.lock(hideSearchBar = true) }
                    editMode = it
                },
                parentId = target.id.toString(),
                pickerOpen = picker,
                onPickerOpenChange = { picker = it },
            )
        }
        if (editMode) {
            BackHandler {
                editMode = false
                scope.launch { state.unlock() }
            }
        }
        AnimatedVisibility(
            editMode,
            modifier = Modifier.zIndex(10f),
            enter = fadeIn() + expandVertically(expandFrom = Alignment.Top),
            exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(),
        ) {
            val p = Z.palette
            if (sidePage) {
                // The side pages' plain edit bar.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(top = insets.calculateTopPadding())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.menu_edit_widgets),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = {
                        editMode = false
                        scope.launch { state.unlock() }
                    }) {
                        Text(stringResource(R.string.action_done))
                    }
                }
            } else {
                // The HUD's own edit bar in place of Material's top app bar.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(p.bg)
                        .padding(top = insets.calculateTopPadding())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ZHeading(
                        "edit " + (page?.command ?: "widgets"),
                        modifier = Modifier.weight(1f),
                    )
                    ZButton(
                        primary = true,
                        minHeight = 40.dp,
                        onClick = {
                            editMode = false
                            scope.launch { state.unlock() }
                        },
                    ) {
                        Text(
                            stringResource(R.string.action_done).uppercase(),
                            style = ZText.body(p),
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                    }
                }
            }
        }
    }

    override suspend fun onDismiss(state: LauncherScaffoldState) {
        super.onDismiss(state)
        scrollState.scrollTo(0)
    }
}
