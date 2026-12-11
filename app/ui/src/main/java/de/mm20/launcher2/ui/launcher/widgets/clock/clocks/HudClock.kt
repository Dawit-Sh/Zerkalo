package de.mm20.launcher2.ui.launcher.widgets.clock.clocks

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.LongState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import de.mm20.launcher2.preferences.MeasurementSystem
import de.mm20.launcher2.ui.launcher.widgets.hud.rememberCurrentForecast
import de.mm20.launcher2.ui.launcher.widgets.hud.rememberOnline
import de.mm20.launcher2.ui.launcher.widgets.hud.shortCondition
import de.mm20.launcher2.ui.locals.LocalMeasurementSystem
import de.mm20.launcher2.ui.theme.zerkalo.LocalZLook
import de.mm20.launcher2.ui.theme.zerkalo.Z
import de.mm20.launcher2.ui.theme.zerkalo.ZTag
import de.mm20.launcher2.ui.theme.zerkalo.ZText
import de.mm20.launcher2.ui.theme.zerkalo.zGlitch
import de.mm20.launcher2.ui.utils.formatTemperature
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * The HUD clock: `~$ date`, the big time with its glitch, seconds and AM/PM, then the date and
 * the weather in one line.
 */
@Composable
fun HudClock(
    time: Long,
    seconds: LongState,
    twentyFourHours: Boolean,
    modifier: Modifier = Modifier,
) {
    val p = Z.palette
    val look = LocalZLook.current
    val context = LocalContext.current
    val online = rememberOnline()
    val forecast = rememberCurrentForecast()
    val measurementSystem = LocalMeasurementSystem.current

    val hourMinute = remember(twentyFourHours) {
        SimpleDateFormat(if (twentyFourHours) "H:mm" else "h:mm", Locale.getDefault())
    }
    val amPm = remember { SimpleDateFormat("a", Locale.US) }
    val date = remember { SimpleDateFormat("EEE d MMM yyyy", Locale.getDefault()) }

    val timeText = hourMinute.format(time)
    val weatherText = forecast?.let {
        formatTemperature(context, it.temperature.toFloat(), measurementSystem).removeSuffix("°") +
                (if (measurementSystem == MeasurementSystem.UnitedStates) "F" else "C") +
                " " + it.shortCondition()
    }

    val bigStyle = TextStyle(
        fontFamily = p.display,
        fontSize = if (p.isTerminal) 104.sp else 110.sp,
        lineHeight = if (p.isTerminal) 88.sp else 86.sp,
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Bottom,
            trim = LineHeightStyle.Trim.Both,
        ),
        color = p.accent,
        shadow = Shadow(color = p.glow, blurRadius = if (p.isTerminal) 14f else 20f),
    )
    val body = ZText.body(p)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (p.isTerminal) 6.dp else 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${p.prompt} date",
                style = body.copy(fontSize = 12.sp),
                color = if (p.isTerminal) p.muted else p.accent.copy(alpha = 0.7f),
                modifier = Modifier.weight(1f),
            )
            if (online) ZTag("ONLINE", color = p.ok) else ZTag("OFFLINE", color = p.alert)
        }
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier.zGlitch(p, enabled = look.glitch, every = 12_000L, mode = 0)
            ) {
                Text(timeText, style = bigStyle, maxLines = 1, softWrap = false)
            }
            if (p.isTerminal) {
                if (!twentyFourHours) {
                    Text(
                        amPm.format(time),
                        style = TextStyle(fontFamily = p.display, fontSize = 30.sp, color = p.accent),
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
            } else {
                Column(
                    modifier = Modifier.padding(bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (!twentyFourHours) {
                        Text(
                            amPm.format(time),
                            style = TextStyle(
                                fontFamily = p.display,
                                fontSize = 20.sp,
                                lineHeight = 20.sp,
                                color = p.onAccent,
                            ),
                            modifier = Modifier
                                .background(p.accent)
                                .padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                    }
                    HudSeconds(seconds, body, p.muted)
                }
            }
        }
        val dateText = date.format(time).uppercase().replace(".", "")
        if (p.isTerminal) {
            Text(
                listOfNotNull(dateText, weatherText).joinToString(" · "),
                style = body,
                color = p.text,
            )
        } else {
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(dateText, style = body.copy(letterSpacing = 0.06.em), color = p.muted)
                Spacer(Modifier.weight(1f))
                if (weatherText != null) {
                    Text(weatherText, style = body.copy(letterSpacing = 0.06.em), color = p.info)
                }
            }
        }
    }
}

/**
 * The seconds, in their own small scope and layer: the only part of home that changes every
 * second, so a tick redraws just this.
 */
@Composable
private fun HudSeconds(seconds: LongState, style: TextStyle, color: Color) {
    val format = remember { SimpleDateFormat("ss", Locale.getDefault()) }
    Text(
        ":" + format.format(seconds.longValue),
        style = style,
        color = color,
        modifier = Modifier.graphicsLayer(),
    )
}
