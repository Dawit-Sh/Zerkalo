package de.mm20.launcher2.ui.launcher.widgets.side

import android.content.Intent
import android.provider.AlarmClock
import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.mm20.launcher2.crashreporter.CrashReporter
import de.mm20.launcher2.preferences.TimeFormat
import de.mm20.launcher2.ui.base.LocalTime
import de.mm20.launcher2.ui.component.weather.WeatherIcon
import de.mm20.launcher2.ui.launcher.widgets.weather.WeatherWidgetVM
import de.mm20.launcher2.ui.launcher.widgets.weather.weatherIconById
import de.mm20.launcher2.ui.locals.LocalMeasurementSystem
import de.mm20.launcher2.ui.locals.LocalTimeFormat
import de.mm20.launcher2.ui.utils.formatTemperature
import de.mm20.launcher2.widgets.ClockWeatherWidget
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * The time, and beside it the sky and the temperature: one row. The day and date are on the
 * page's wall above, so they aren't said twice. Redrawn once a minute, like every clock here.
 */
@Composable
fun ClockWeather(widget: ClockWeatherWidget, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val viewModel: WeatherWidgetVM = viewModel(key = "clock-weather-${widget.id}")
    LaunchedEffect(null) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.selectNow()
        }
    }
    val forecast by viewModel.currentForecast
    val providerAvailable by remember { viewModel.isProviderAvailable }.collectAsState(true)
    val measurementSystem = LocalMeasurementSystem.current

    val time = LocalTime.current
    val timeFormat = LocalTimeFormat.current
    val twentyFour = when (timeFormat) {
        TimeFormat.TwentyFourHour -> true
        TimeFormat.TwelveHour -> false
        TimeFormat.System -> DateFormat.is24HourFormat(context)
    }
    val formatter = remember(twentyFour) { DateTimeFormatter.ofPattern(if (twentyFour) "H:mm" else "h:mm") }
    val clock = remember(time, formatter) {
        formatter.format(Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()))
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = clock,
            style = MaterialTheme.typography.displayLarge.copy(fontSize = 64.sp, lineHeight = 66.sp),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier
                .weight(1f)
                .clickable(role = Role.Button) {
                    try {
                        context.startActivity(
                            Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    } catch (e: Exception) {
                        CrashReporter.logException(e)
                    }
                },
        )
        val f = forecast
        if (f != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.clickable(role = Role.Button) {
                    if (f.providerUrl.isNotBlank()) {
                        try {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, f.providerUrl.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                            return@clickable
                        } catch (e: Exception) {
                            CrashReporter.logException(e)
                        }
                    }
                    viewModel.openSettings(context)
                },
            ) {
                SkyBadge(weatherIconById(f.icon), f.night, 48.dp)
                Column(modifier = Modifier.widthIn(max = 96.dp)) {
                    Text(
                        formatTemperature(context, f.temperature.toFloat(), measurementSystem),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Normal),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    Text(
                        f.condition.replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else if (!providerAvailable) {
            Text(
                "Set up weather",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clickable(role = Role.Button) { viewModel.openSettings(context) }
                    .padding(8.dp),
            )
        }
    }
}

/**
 * The sky as one of Android's expressive shapes: a clear day is the sun's own scalloped
 * shape in sun yellow; clouds, rain and the rest sit on a soft cloud shape; a storm on a burst.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SkyBadge(icon: WeatherIcon, night: Boolean, size: Dp, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val (polygon, color) = when (icon) {
        WeatherIcon.Clear -> if (night) MaterialShapes.Cookie9Sided to scheme.secondaryContainer
        else MaterialShapes.Sunny to SunYellow

        WeatherIcon.Thunder, WeatherIcon.Thunderstorm -> MaterialShapes.SoftBurst to scheme.tertiaryContainer
        WeatherIcon.ExtremeHeat -> MaterialShapes.Sunny to scheme.errorContainer
        else -> MaterialShapes.Puffy to scheme.secondaryContainer
    }
    val shape = polygon.toShape()
    Box(
        modifier = modifier
            .size(size)
            .background(color, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != WeatherIcon.Clear || night) {
            WeatherIcon(icon, night = night, modifier = Modifier.size(size * 0.55f))
        }
    }
}

private val SunYellow = Color(0xFFF6C344)
