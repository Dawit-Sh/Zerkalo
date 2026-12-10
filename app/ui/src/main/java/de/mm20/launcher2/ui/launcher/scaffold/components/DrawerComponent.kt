package de.mm20.launcher2.ui.launcher.scaffold.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.mm20.launcher2.search.Application
import de.mm20.launcher2.search.SearchService
import de.mm20.launcher2.searchable.SavableSearchableRepository
import de.mm20.launcher2.searchable.VisibilityLevel
import de.mm20.launcher2.ui.launcher.drawer.AppSorter
import de.mm20.launcher2.ui.launcher.drawer.DrawerTab
import de.mm20.launcher2.ui.launcher.scaffold.LauncherScaffoldState
import de.mm20.launcher2.ui.launcher.search.common.grid.GridItem
import de.mm20.launcher2.ui.locals.LocalGridSettings
import de.mm20.launcher2.ui.theme.zerkalo.Z
import de.mm20.launcher2.ui.theme.zerkalo.ZHeading
import de.mm20.launcher2.ui.theme.zerkalo.ZText
import de.mm20.launcher2.ui.theme.zerkalo.smallShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * The app drawer: an inventory with tabs (COMMS, MEDIA, TOOLS, PLAY) that the apps are sorted
 * into on their own, plus ALL, every app from A to Z.
 */
internal object DrawerComponent : ScaffoldComponent(), KoinComponent {

    private val searchService: SearchService by inject()
    private val searchableRepository: SavableSearchableRepository by inject()

    private val gridState = LazyGridState()

    private var tab by mutableStateOf(DrawerTab.All)

    override val isAtTop: State<Boolean?> = derivedStateOf {
        !gridState.canScrollBackward
    }

    override val isAtBottom: State<Boolean?> = derivedStateOf {
        !gridState.canScrollForward
    }

    @Composable
    override fun Component(
        modifier: Modifier,
        insets: PaddingValues,
        state: LauncherScaffoldState,
    ) {
        val context = LocalContext.current
        val p = Z.palette

        val apps by remember {
            combine(
                searchService.getAllApps(),
                searchableRepository.getKeys(
                    maxVisibility = VisibilityLevel.SearchOnly,
                    includeTypes = listOf("app"),
                ),
            ) { all, hiddenKeys ->
                val hidden = hiddenKeys.toSet()
                (all.standardProfileApps + all.workProfileApps)
                    .filter { it.key !in hidden }
                    .sortedBy { (it.labelOverride ?: it.label).lowercase() }
            }
        }.collectAsState(emptyList())

        val tabs by produceState(emptyMap<String, DrawerTab>(), apps) {
            value = withContext(Dispatchers.Default) {
                apps.associate { it.key to AppSorter.tabOf(context, it.componentName.packageName) }
            }
        }

        val shown = remember(apps, tabs, tab) {
            if (tab == DrawerTab.All) apps else apps.filter { tabs[it.key] == tab }
        }

        val scrollConnection = remember(state) {
            object : NestedScrollConnection {
                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    state.onComponentScroll(-consumed.y)
                    return super.onPostScroll(consumed, available, source)
                }
            }
        }

        Box(
            modifier = modifier.padding(insets),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 900.dp)
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
            ) {
                ZHeading(
                    command = "inv --apps",
                    status = "${shown.size} ITEMS",
                    modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (t in DrawerTab.entries) {
                        val selected = t == tab
                        val count = if (t == DrawerTab.All) apps.size else tabs.count { it.value == t }
                        Text(
                            text = "${t.label} $count",
                            style = ZText.body(p),
                            color = if (selected) p.onAccent else p.accent,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .weight(1f)
                                .semantics {
                                    role = Role.Tab
                                    this.selected = selected
                                }
                                .then(
                                    if (selected) Modifier.background(p.accent, p.smallShape())
                                    else Modifier.border(1.dp, p.border, p.smallShape())
                                )
                                .clickable {
                                    tab = t
                                    gridState.requestScrollToItem(0)
                                }
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                        )
                    }
                }
                ZLine(text = tab.command)

                val columns = LocalGridSettings.current.columnCount
                // A to Z: the letter sits on the first tile of each letter, so the grid stays
                // one continuous block instead of a row per letter.
                val firstOfLetter = remember(shown) {
                    val seen = HashSet<String>()
                    shown.mapNotNull { app ->
                        val l = initialOf(app)
                        if (seen.add(l)) app.key to l else null
                    }.toMap()
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    state = gridState,
                    userScrollEnabled = !state.isDragged,
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .nestedScroll(scrollConnection),
                ) {
                    if (shown.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "empty") {
                            Text(
                                text = "> nothing in ${tab.label.lowercase()}/",
                                style = ZText.body(p),
                                color = p.muted,
                                modifier = Modifier.padding(vertical = 24.dp),
                            )
                        }
                    }
                    if (tab == DrawerTab.All) {
                        items(shown, key = { it.key }, contentType = { "app" }) { app ->
                            Box {
                                GridItem(item = app, showLabels = true)
                                val letter = firstOfLetter[app.key]
                                if (letter != null) {
                                    Text(
                                        text = letter,
                                        style = ZText.small(p),
                                        color = p.onAccent,
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(start = 2.dp, top = 2.dp)
                                            .background(p.accent, p.smallShape())
                                            .padding(horizontal = 5.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        }
                    } else {
                        items(shown, key = { it.key }, contentType = { "app" }) {
                            GridItem(item = it, showLabels = true)
                        }
                    }
                }
            }
        }
    }

    private fun initialOf(app: Application): String {
        val c = (app.labelOverride ?: app.label).trim().firstOrNull()?.uppercaseChar() ?: '#'
        return if (c in 'A'..'Z') c.toString() else "#"
    }

    override suspend fun onDismiss(state: LauncherScaffoldState) {
        super.onDismiss(state)
        gridState.scrollToItem(0)
    }
}

@Composable
private fun ZLine(text: String) {
    val p = Z.palette
    Text(
        text = "${p.prompt} $text",
        style = ZText.small(p),
        color = p.muted,
        maxLines = 1,
        modifier = Modifier.padding(bottom = 6.dp, start = 2.dp),
    )
}
