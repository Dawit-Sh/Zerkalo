package de.mm20.launcher2.ui.launcher.widgets.hud

import de.mm20.launcher2.ui.launcher.widgets.side.LocalSidePageShown
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import de.mm20.launcher2.ui.theme.zerkalo.Z
import de.mm20.launcher2.ui.theme.zerkalo.ZBar
import de.mm20.launcher2.ui.theme.zerkalo.ZHeading
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

data class Vitals(
    val battery: Float,
    val charging: Boolean,
    val ram: Float,
    val storage: Float,
    val tempC: Float,
)

internal fun readVitals(context: Context): Vitals {
    val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    val status = battery?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val temp = battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0

    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val mem = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
    val ram = if (mem.totalMem > 0) 1f - mem.availMem.toFloat() / mem.totalMem else 0f

    val stat = StatFs(Environment.getDataDirectory().path)
    val storage = if (stat.totalBytes > 0) 1f - stat.availableBytes.toFloat() / stat.totalBytes else 0f

    return Vitals(
        battery = if (level >= 0 && scale > 0) level.toFloat() / scale else 0f,
        charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL,
        ram = ram,
        storage = storage,
        tempC = temp / 10f,
    )
}

/**
 * `~$ vitals`: battery, memory, storage and battery temperature, refreshed every few seconds
 * while the home screen is on.
 */
@Composable
fun HudVitals() {
    val p = Z.palette
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var vitals by remember { mutableStateOf<Vitals?>(null) }

    // On a side page it stays composed while you're on home; it reads nothing until it's shown.
    val shown by LocalSidePageShown.current
    LaunchedEffect(shown) {
        if (!shown) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                vitals = withContext(Dispatchers.IO) { readVitals(context) }
                delay(10_000)
            }
        }
    }

    val v = vitals
    val hot = v != null && v.tempC >= 42f
    val low = v != null && v.battery <= 0.15f && !v.charging
    Column(
        modifier = Modifier.clickable {
            try {
                context.startActivity(Intent(Intent.ACTION_POWER_USAGE_SUMMARY).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Exception) {
            }
        },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ZHeading(
            command = "vitals",
            status = when {
                v == null -> "[ ... ]"
                hot -> "[ HOT ]"
                low -> "[ LOW ]"
                v.charging -> "[ CHARGING ]"
                else -> "[ OK ]"
            },
            statusColor = if (hot || low) p.alert else p.ok,
        )
        if (v != null) {
            ZBar(v.battery, label = "BATT", value = "${(v.battery * 100).roundToInt()}%", hot = low)
            ZBar(v.ram, label = "RAM", value = "${(v.ram * 100).roundToInt()}%", hot = v.ram > 0.9f)
            ZBar(v.storage, label = "STOR", value = "${(v.storage * 100).roundToInt()}%", hot = v.storage > 0.92f)
            ZBar(
                ((v.tempC - 15f) / 35f).coerceIn(0f, 1f),
                label = "TEMP",
                value = "${v.tempC.roundToInt()}C",
                hot = hot,
            )
        }
    }
}
