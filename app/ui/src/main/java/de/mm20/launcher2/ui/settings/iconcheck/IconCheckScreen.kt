package de.mm20.launcher2.ui.settings.iconcheck

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import de.mm20.launcher2.icons.CustomIconWithPreview
import de.mm20.launcher2.icons.IconCheck
import de.mm20.launcher2.search.Application
import de.mm20.launcher2.ui.R
import de.mm20.launcher2.ui.component.ShapedLauncherIcon
import de.mm20.launcher2.ui.component.preferences.PreferenceCategory
import de.mm20.launcher2.ui.component.preferences.PreferenceScreen
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
data object IconCheckRoute : NavKey

private val TileSize = 48.dp

/**
 * The icon check: which apps' icons needed a fallback (the tinted shape would have been a
 * block, empty or too faint), each tile as it's drawn now, and a pick per app. Also saves a
 * sheet of every app's tile to Downloads, to look over a phone's icons in one picture.
 */
@Composable
fun IconCheckScreen() {
    val viewModel: IconCheckScreenVM = viewModel()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val checks by viewModel.checks.collectAsStateWithLifecycle()
    val sizePx = with(LocalDensity.current) { TileSize.roundToPx() }

    LaunchedEffect(sizePx) { viewModel.start(sizePx) }

    val all = apps.orEmpty()
    val fellBack = all.filter { checks[it.key]?.fellBack == true }
    val offPlate = all.filter { checks[it.key]?.let { e -> !e.fellBack && e.look == IconCheck.Look.Glyph } == true }

    PreferenceScreen(title = { Text(stringResource(R.string.zerkalo_icon_check)) }) {
        item {
            Text(
                text = stringResource(
                    R.string.zerkalo_icon_check_counts,
                    checks.count { (key, _) -> all.any { it.key == key } },
                    fellBack.size,
                ),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        if (fellBack.isNotEmpty()) {
            item {
                PreferenceCategory(stringResource(R.string.zerkalo_icon_check_fell_back)) {}
            }
            items(fellBack, key = { "f-" + it.key }) { app ->
                IconCheckRow(viewModel, app, checks[app.key], sizePx)
            }
        }
        if (offPlate.isNotEmpty()) {
            item {
                PreferenceCategory(stringResource(R.string.zerkalo_icon_check_off_plate)) {}
            }
            items(offPlate, key = { "p-" + it.key }) { app ->
                IconCheckRow(viewModel, app, checks[app.key], sizePx)
            }
        }
        if (all.isNotEmpty()) {
            item(key = "sheet") {
                SheetOfTiles(viewModel, all, checks, sizePx)
            }
        }
    }
}

@Composable
private fun IconCheckRow(
    viewModel: IconCheckScreenVM,
    app: Application,
    entry: IconCheck.Entry?,
    sizePx: Int,
) {
    val icon by remember(app.key) { viewModel.icon(app, sizePx) }.collectAsStateWithLifecycle(null)
    val pick by remember(app.key) { viewModel.pick(app) }.collectAsStateWithLifecycle(IconPick.Auto)
    var packOptions by remember(app.key) { mutableStateOf<List<CustomIconWithPreview>?>(null) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .background(MaterialTheme.colorScheme.surfaceBright, MaterialTheme.shapes.medium)
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ShapedLauncherIcon(size = TileSize, icon = { icon })
            Column(modifier = Modifier.padding(start = 12.dp)) {
                Text(
                    text = app.labelOverride ?: app.label,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (entry != null) {
                    // The check's result is what Auto shows; a pick of his own replaces it.
                    Text(
                        text = if (pick == IconPick.Auto) {
                            stringResource(R.string.zerkalo_icon_check_shown, lookName(entry.look))
                        } else {
                            stringResource(R.string.zerkalo_icon_check_picked, pickName(pick), lookName(entry.look))
                        },
                        style = MaterialTheme.typography.bodySmall,
                    )
                    for ((look, reason) in entry.dropped) {
                        Text(
                            text = stringResource(
                                R.string.zerkalo_icon_check_dropped,
                                lookName(look),
                                reasonText(reason),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(top = 8.dp),
        ) {
            for (option in IconPick.entries) {
                FilterChip(
                    selected = pick == option,
                    onClick = {
                        if (option == IconPick.IconPack) {
                            scope.launch { packOptions = viewModel.iconPackOptions(app, sizePx) }
                        } else {
                            packOptions = null
                            viewModel.setPick(app, option)
                        }
                    },
                    label = { Text(pickName(option)) },
                )
            }
        }
        val options = packOptions
        if (options != null) {
            if (options.isEmpty()) {
                Text(
                    text = stringResource(R.string.zerkalo_icon_check_no_pack),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 6.dp),
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 6.dp),
                ) {
                    for (option in options) {
                        ShapedLauncherIcon(
                            size = TileSize,
                            icon = { option.preview },
                            modifier = Modifier.clickable {
                                option.customIcon?.let { viewModel.setIconPackIcon(app, it) }
                                packOptions = null
                            },
                        )
                    }
                }
            }
        }
    }
}

/** Every app's tile as drawn, with the look under it, and a button to save it as one PNG. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SheetOfTiles(
    viewModel: IconCheckScreenVM,
    apps: List<Application>,
    checks: Map<String, IconCheck.Entry>,
    sizePx: Int,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val layer = rememberGraphicsLayer()
    var saving by remember { mutableStateOf(false) }

    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        PreferenceCategory(stringResource(R.string.zerkalo_icon_check_sheet)) {}
        OutlinedButton(
            enabled = !saving,
            onClick = {
                saving = true
                scope.launch {
                    val where = runCatching {
                        viewModel.saveSheet(context, layer.toImageBitmap().asAndroidBitmap())
                    }.getOrNull()
                    saving = false
                    Toast.makeText(
                        context,
                        if (where != null) resources.getString(R.string.zerkalo_icon_check_saved, where)
                        else resources.getString(R.string.zerkalo_icon_check_not_saved),
                        Toast.LENGTH_LONG,
                    ).show()
                }
            },
            modifier = Modifier.padding(vertical = 8.dp),
        ) {
            Text(stringResource(R.string.zerkalo_icon_check_save))
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .drawWithContent {
                    layer.record { this@drawWithContent.drawContent() }
                    drawLayer(layer)
                }
                .background(Color.Black)
                .padding(8.dp),
        ) {
            for (app in apps) {
                SheetTile(viewModel, app, checks[app.key], sizePx)
            }
        }
    }
}

@Composable
private fun SheetTile(viewModel: IconCheckScreenVM, app: Application, entry: IconCheck.Entry?, sizePx: Int) {
    val icon by remember(app.key) { viewModel.icon(app, sizePx) }.collectAsStateWithLifecycle(null)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(72.dp),
    ) {
        ShapedLauncherIcon(size = TileSize, icon = { icon }, modifier = Modifier.size(TileSize))
        Text(
            text = app.labelOverride ?: app.label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Text(
            text = entry?.let { lookName(it.look) } ?: stringResource(R.string.zerkalo_icon_look_mono),
            style = MaterialTheme.typography.labelSmall,
            color = if (entry?.fellBack == true) Color(0xFFFFA040) else Color(0xFFAAAAAA),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun lookName(look: IconCheck.Look): String = stringResource(
    when (look) {
        IconCheck.Look.Silhouette -> R.string.zerkalo_icon_look_silhouette
        IconCheck.Look.Glyph -> R.string.zerkalo_icon_look_glyph
        IconCheck.Look.Duotone -> R.string.zerkalo_icon_look_duotone
        IconCheck.Look.OwnColours -> R.string.zerkalo_icon_look_own
        IconCheck.Look.Letter -> R.string.zerkalo_icon_look_letter
    }
)

@Composable
private fun reasonText(reason: IconCheck.Reason): String = stringResource(
    when (reason) {
        IconCheck.Reason.TooFull -> R.string.zerkalo_icon_reason_too_full
        IconCheck.Reason.TooEmpty -> R.string.zerkalo_icon_reason_too_empty
        IconCheck.Reason.MarkTooFull -> R.string.zerkalo_icon_reason_mark_too_full
        IconCheck.Reason.LowContrast -> R.string.zerkalo_icon_reason_low_contrast
        IconCheck.Reason.NoSplit -> R.string.zerkalo_icon_reason_no_split
    }
)

@Composable
private fun pickName(pick: IconPick): String = stringResource(
    when (pick) {
        IconPick.Auto -> R.string.zerkalo_icon_pick_auto
        IconPick.Tinted -> R.string.zerkalo_icon_pick_tinted
        IconPick.OwnColours -> R.string.zerkalo_icon_pick_own
        IconPick.Letter -> R.string.zerkalo_icon_pick_letter
        IconPick.IconPack -> R.string.zerkalo_icon_pick_pack
    }
)
