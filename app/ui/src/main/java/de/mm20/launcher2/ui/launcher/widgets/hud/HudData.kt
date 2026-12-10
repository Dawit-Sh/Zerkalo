package de.mm20.launcher2.ui.launcher.widgets.hud

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import de.mm20.launcher2.weather.Forecast
import de.mm20.launcher2.weather.WeatherRepository
import kotlinx.coroutines.flow.map
import org.koin.compose.koinInject

/**
 * True while the phone has a working internet connection.
 */
@Composable
fun rememberOnline(): Boolean {
    val context = LocalContext.current
    val cm = remember { context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager }
    val online = remember { mutableStateOf(cm.isOnlineNow()) }
    DisposableEffect(cm) {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                online.value = true
            }

            override fun onLost(network: Network) {
                online.value = cm.isOnlineNow()
            }

            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                online.value = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            }
        }
        try {
            cm.registerDefaultNetworkCallback(callback)
        } catch (_: Exception) {
        }
        onDispose {
            try {
                cm.unregisterNetworkCallback(callback)
            } catch (_: Exception) {
            }
        }
    }
    return online.value
}

private fun ConnectivityManager.isOnlineNow(): Boolean {
    val caps = getNetworkCapabilities(activeNetwork) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

/**
 * The forecast for the current hour, or null when there is no weather yet.
 */
@Composable
fun rememberCurrentForecast(): Forecast? {
    val repository: WeatherRepository = koinInject()
    val forecast by remember(repository) {
        repository.getForecasts(limit = 48).map { list ->
            val now = System.currentTimeMillis()
            list.lastOrNull { it.timestamp <= now } ?: list.firstOrNull()
        }
    }.collectAsState(null)
    return forecast
}

/**
 * A one-word condition for the HUD, e.g. "RAIN", from the forecast's icon.
 */
fun Forecast.shortCondition(): String = when (icon) {
    Forecast.CLEAR -> if (night) "CLEAR" else "SUN"
    Forecast.PARTLY_CLOUDY -> "CLOUDS"
    Forecast.OVERCAST -> "OVERCAST"
    Forecast.LIGHT_RAIN -> "DRIZZLE"
    Forecast.RAIN, Forecast.HEAVY_RAIN -> "RAIN"
    Forecast.THUNDER, Forecast.THUNDERSTORM -> "STORM"
    Forecast.SNOW, Forecast.SLEET, Forecast.HAIL -> "SNOW"
    Forecast.FOG, Forecast.HAZE -> "FOG"
    Forecast.WIND -> "WIND"
    Forecast.EXTREME_HEAT -> "HEAT"
    Forecast.EXTREME_COLD -> "COLD"
    else -> condition.uppercase().take(10)
}
