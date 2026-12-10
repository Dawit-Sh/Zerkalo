package de.mm20.launcher2.ui.launcher.widgets.hud

import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.mm20.launcher2.ui.launcher.widgets.weather.WeatherWidgetVM
import de.mm20.launcher2.ui.locals.LocalMeasurementSystem
import de.mm20.launcher2.ui.theme.zerkalo.Z
import de.mm20.launcher2.ui.theme.zerkalo.ZButton
import de.mm20.launcher2.ui.theme.zerkalo.ZHeading
import de.mm20.launcher2.ui.theme.zerkalo.ZText
import de.mm20.launcher2.ui.utils.formatTemperature
import de.mm20.launcher2.ui.utils.formatWindSpeed
import de.mm20.launcher2.widgets.WeatherWidget
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * `~$ atmos`: the weather now and for the next few hours, from the free weather provider
 * picked in Settings (MET Norway by default, no key needed).
 */
@Composable
fun AtmosWidget(widget: WeatherWidget) {
    val p = Z.palette
    val context = LocalContext.current
    val viewModel: WeatherWidgetVM = viewModel(key = "weather-widget-${widget.id}")
    val forecast by viewModel.currentForecast
    val dayForecasts by viewModel.currentDayForecasts
    val days by viewModel.dailyForecasts
    val hasLocationPermission by viewModel.hasLocationPermission.collectAsStateWithLifecycle(null)
    val autoLocation by viewModel.autoLocation.collectAsStateWithLifecycle(null)
    val providerAvailable by remember { viewModel.isProviderAvailable }.collectAsState(true)
    val measurementSystem = LocalMeasurementSystem.current
    val hourFormat = remember { SimpleDateFormat("h a", Locale.US) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ZHeading(
            command = "atmos",
            status = forecast?.location?.uppercase()?.take(18),
            onClick = { viewModel.openSettings(context) },
        )
        if (hasLocationPermission == false && autoLocation == true) {
            Text("> needs your location for the weather", style = ZText.body(p), color = p.muted)
            ZButton(
                onClick = { viewModel.requestLocationPermission(context as AppCompatActivity) },
                primary = true,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("[ GRANT LOCATION ]") }
            return@Column
        }
        val f = forecast
        if (!providerAvailable || f == null) {
            Text(
                "> no weather yet. tap to set it up",
                style = ZText.body(p),
                color = p.muted,
                modifier = Modifier.clickable(role = Role.Button) { viewModel.openSettings(context) },
            )
            return@Column
        }
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.clickable(role = Role.Button) { viewModel.openSettings(context) },
        ) {
            Text(
                formatTemperature(context, f.temperature.toFloat(), measurementSystem),
                style = TextStyle(
                    fontFamily = p.display,
                    fontSize = 56.sp,
                    lineHeight = 50.sp,
                    color = p.accent,
                    shadow = Shadow(p.glow, blurRadius = 12f),
                ),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(f.shortCondition(), style = ZText.body(p), color = p.info)
                f.windSpeed?.let {
                    Text(
                        "WIND " + formatWindSpeed(context, it.toFloat(), measurementSystem).uppercase(),
                        style = ZText.body(p),
                        color = p.muted,
                    )
                }
                f.precipProbability?.let {
                    Text("RAIN $it%", style = ZText.body(p), color = p.muted)
                }
            }
        }
        // the next hours, from today and, late in the day, tomorrow
        val now = System.currentTimeMillis()
        val upcoming = (dayForecasts + days.drop(1).firstOrNull()?.hourlyForecasts.orEmpty())
            .filter { it.timestamp > now }
            .distinctBy { it.timestamp }
            .sortedBy { it.timestamp }
            .let { list -> if (list.size > 5) list.filterIndexed { i, _ -> i % 2 == 0 } else list }
            .take(5)
        if (upcoming.isNotEmpty()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (h in upcoming) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            hourFormat.format(h.timestamp),
                            style = ZText.small(p),
                            color = p.muted,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            formatTemperature(context, h.temperature.toFloat(), measurementSystem),
                            style = ZText.body(p),
                            color = p.text,
                        )
                    }
                }
            }
        }
    }
}
