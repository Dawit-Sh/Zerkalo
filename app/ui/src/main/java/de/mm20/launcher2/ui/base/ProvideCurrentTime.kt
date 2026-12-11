package de.mm20.launcher2.ui.base

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LongState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import java.time.Instant
import java.time.ZoneId
import kotlin.math.max


/**
 * Provide the current time (in millis) to the LocalTime composition local, to the minute,
 * so its readers recompose once a minute. The second-by-second time is in [LocalSecondsTime],
 * a state only the few things that show seconds read (only they redraw each second).
 * Both stop while the launcher isn't in front.
 */
@Composable
fun ProvideCurrentTime(content: @Composable () -> Unit) {

    val lifecycleOwner = LocalLifecycleOwner.current

    val seconds = remember { mutableLongStateOf(System.currentTimeMillis()) }
    val time by remember { derivedStateOf { seconds.longValue / 60_000L * 60_000L } }

    LaunchedEffect(null) {
        val handler = Handler(Looper.getMainLooper())
        val runnable = object : Runnable {
            override fun run() {
                val dateTime = Instant.now().atZone(ZoneId.systemDefault())

                seconds.longValue = dateTime.toEpochSecond() * 1000

                val millis = dateTime.nano / 1000000L
                var next = 1000L - millis
                if (next <= 200L) next += 1000L

                handler.postDelayed(this, 1000 - millis)
            }

        }
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            handler.post(runnable)
            try {
                awaitCancellation()
            } catch (e: CancellationException) {
                handler.removeCallbacks(runnable)
            }
        }
    }

    CompositionLocalProvider(
        LocalTime provides time,
        LocalSecondsTime provides seconds,
        content = content
    )
}

val LocalTime = compositionLocalOf { System.currentTimeMillis() }

/** The current time, updated every second: read it only where seconds are shown. */
val LocalSecondsTime = staticCompositionLocalOf<LongState> { mutableLongStateOf(System.currentTimeMillis()) }