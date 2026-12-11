package de.mm20.launcher2.ui.launcher.widgets.side

import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.mm20.launcher2.music.PlaybackState
import de.mm20.launcher2.music.SupportedActions
import de.mm20.launcher2.ui.R
import de.mm20.launcher2.ui.component.MissingPermissionBanner
import de.mm20.launcher2.ui.launcher.widgets.music.MusicWidgetVM
import de.mm20.launcher2.widgets.MusicWidget

/**
 * What's playing, in one row: the cover, the title, the controls, and under them the seek
 * line as Android's expressive wave.
 *
 * The wave moves only while music plays and this page is on screen. Paused, or with you on
 * home, it lies flat and still, and the position isn't even followed: nothing here draws.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SideMusic(widget: MusicWidget, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val viewModel: MusicWidgetVM = viewModel(key = "side-music-${widget.id}")
    val shown by LocalSidePageShown.current

    val albumArt by viewModel.albumArt.collectAsStateWithLifecycle(null)
    val title by viewModel.title.collectAsStateWithLifecycle(null)
    val artist by viewModel.artist.collectAsStateWithLifecycle(null)
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle(PlaybackState.Stopped)
    val duration by viewModel.duration.collectAsStateWithLifecycle(null)
    val supportedActions by viewModel.supportedActions.collectAsStateWithLifecycle(SupportedActions())
    val hasPermission by viewModel.hasPermission.collectAsStateWithLifecycle(true)

    // The position ticks every second while playing; follow it only while the page shows.
    var position by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(shown) {
        if (shown) viewModel.position.collect { position = it }
    }

    val playing = playbackState == PlaybackState.Playing
    val moving = playing && shown

    Column(modifier = modifier.fillMaxWidth()) {
        if (!hasPermission) {
            MissingPermissionBanner(
                modifier = Modifier.padding(12.dp),
                text = stringResource(R.string.missing_permission_music_widget),
                onClick = { viewModel.requestPermission(context as AppCompatActivity) },
            )
            return@Column
        }
        if (title == null && artist == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { viewModel.openPlayerSelector(context) }
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(painterResource(R.drawable.music_note_24px), null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    stringResource(R.string.music_widget_no_data),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@Column
        }
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .combinedClickable(
                        onClick = { viewModel.openPlayer(context) },
                        onLongClick = { viewModel.openPlayerSelector(context) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                val art = albumArt
                if (art != null) {
                    Image(
                        bitmap = remember(art) { art.asImageBitmap() },
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                } else {
                    Icon(painterResource(R.drawable.music_note_24px), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.size(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            title ?: "",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            artist ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (supportedActions.skipToPrevious) {
                        IconButton(onClick = { viewModel.skipPrevious() }, modifier = Modifier.size(36.dp)) {
                            Icon(painterResource(R.drawable.skip_previous_24px), stringResource(R.string.music_widget_previous_track))
                        }
                    }
                    PlayPauseKey(playing, onClick = { viewModel.togglePause() })
                    if (supportedActions.skipToNext) {
                        IconButton(onClick = { viewModel.skipNext() }, modifier = Modifier.size(36.dp)) {
                            Icon(painterResource(R.drawable.skip_next_24px), stringResource(R.string.music_widget_next_track))
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                val dur = duration
                val pos = position
                val progress = if (pos != null && dur != null && dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f
                LinearWavyProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp),
                    amplitude = { if (moving) 1f else 0f },
                    waveSpeed = if (moving) 24.dp else 0.dp,
                )
            }
        }
    }
}

/** Play and pause on one key whose shape tells them apart: a circle to play, a soft square while playing. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlayPauseKey(playing: Boolean, onClick: () -> Unit) {
    val morph = remember { Morph(MaterialShapes.Circle, MaterialShapes.Cookie4Sided) }
    val t by animateFloatAsState(if (playing) 1f else 0f, tween(300), label = "play key shape")
    Box(
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .size(44.dp)
            .background(MaterialTheme.colorScheme.primary, MorphShape(morph, t))
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(if (playing) R.drawable.pause_24px_filled else R.drawable.play_arrow_24px),
            contentDescription = stringResource(if (playing) R.string.music_widget_pause else R.string.music_widget_play),
            tint = MaterialTheme.colorScheme.onPrimary,
        )
    }
}
