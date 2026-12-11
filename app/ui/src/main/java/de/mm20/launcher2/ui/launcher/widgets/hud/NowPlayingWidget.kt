package de.mm20.launcher2.ui.launcher.widgets.hud

import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.mm20.launcher2.music.PlaybackState
import de.mm20.launcher2.music.SupportedActions
import de.mm20.launcher2.ui.launcher.widgets.music.MusicWidgetVM
import de.mm20.launcher2.ui.theme.zerkalo.Z
import de.mm20.launcher2.ui.theme.zerkalo.ZButton
import de.mm20.launcher2.ui.theme.zerkalo.ZHeading
import de.mm20.launcher2.ui.theme.zerkalo.ZText
import de.mm20.launcher2.widgets.MusicWidget
import kotlinx.coroutines.delay
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle

private val Levels = intArrayOf(6, 12, 18, 22, 14, 8, 16, 22, 20, 10, 6, 14, 18, 22, 12, 8, 20, 16, 10, 22, 14, 6, 18, 12, 20, 8)

/**
 * `~$ now_playing`: what any music app is playing, with a level meter that dances while it
 * plays (it doesn't listen to the sound, so it needs no microphone).
 */
@Composable
fun NowPlayingWidget(widget: MusicWidget) {
    val p = Z.palette
    val context = LocalContext.current
    val viewModel: MusicWidgetVM = viewModel(key = "music-widget-${widget.id}")

    val title by viewModel.title.collectAsStateWithLifecycle(null)
    val artist by viewModel.artist.collectAsStateWithLifecycle(null)
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle(PlaybackState.Stopped)
    val position by viewModel.position.collectAsStateWithLifecycle(null)
    val duration by viewModel.duration.collectAsStateWithLifecycle(null)
    val supportedActions by viewModel.supportedActions.collectAsStateWithLifecycle(SupportedActions())
    val hasPermission by viewModel.hasPermission.collectAsStateWithLifecycle(true)

    val playing = playbackState == PlaybackState.Playing
    val hasData = title != null || artist != null

    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        ZHeading(
            command = "now_playing",
            status = if (hasData) "${formatTime(position)} / ${formatTime(duration)}" else "[ IDLE ]",
        )
        if (!hasPermission) {
            Text("> needs notification access to see the player", style = ZText.body(p), color = p.muted)
            ZButton(
                onClick = { viewModel.requestPermission(context as AppCompatActivity) },
                primary = true,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("[ GRANT ACCESS ]") }
            return@Column
        }
        if (!hasData) {
            Text(
                "> no signal. tap to pick a player",
                style = ZText.body(p),
                color = p.muted,
                modifier = Modifier.clickable(role = Role.Button) { viewModel.openPlayerSelector(context) },
            )
            return@Column
        }
        Text(
            text = buildAnnotatedString {
                append("> ")
                append(title ?: "")
                if (artist != null) {
                    withStyle(SpanStyle(color = p.muted)) { append(" / $artist") }
                }
            },
            style = ZText.body(p),
            color = p.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { viewModel.openPlayer(context) },
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LevelMeter(playing = playing, modifier = Modifier.weight(1f).height(24.dp))
            if (supportedActions.skipToPrevious) {
                ZButton(onClick = { viewModel.skipPrevious() }, contentDescription = "Previous track") {
                    Text("|<")
                }
            }
            ZButton(
                onClick = { viewModel.togglePause() },
                primary = true,
                minWidth = 44.dp,
                contentDescription = if (playing) "Pause" else "Play",
            ) {
                Text(if (playing) "||" else ">")
            }
            if (supportedActions.skipToNext) {
                ZButton(onClick = { viewModel.skipNext() }, contentDescription = "Next track") {
                    Text(">|")
                }
            }
        }
    }
}

/**
 * The bars step four times a second while playing and stop when paused, so the screen only
 * redraws this small strip, and only while music plays and the launcher is in front.
 */
@Composable
private fun LevelMeter(playing: Boolean, modifier: Modifier = Modifier) {
    val p = Z.palette
    val lifecycleOwner = LocalLifecycleOwner.current
    var phase by remember { mutableIntStateOf(0) }
    if (playing) {
        LaunchedEffect(lifecycleOwner) {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    delay(250)
                    phase++
                }
            }
        }
    }
    Box(
        modifier.drawBehind {
            val n = Levels.size
            val gap = 2.dp.toPx()
            val w = (size.width - gap * (n - 1)) / n
            for (i in 0 until n) {
                // each bar moves between 30% and 100% of its level, in four steps
                val step = (phase + i * 3) % 4
                val scale = if (playing) 0.3f + 0.7f * (if (step < 2) step / 2f else (4 - step) / 2f) else 0.3f
                val h = (Levels[i] / 24f) * size.height * scale
                drawRect(
                    color = if (i % 7 == 3) p.info else p.accent,
                    topLeft = Offset(i * (w + gap), size.height - h),
                    size = Size(w, h),
                )
            }
        }
    )
}

private fun formatTime(ms: Long?): String {
    if (ms == null || ms < 0) return "--:--"
    val total = ms / 1000
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}
