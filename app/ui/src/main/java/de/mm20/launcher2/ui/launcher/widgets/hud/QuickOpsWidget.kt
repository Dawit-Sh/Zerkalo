package de.mm20.launcher2.ui.launcher.widgets.hud

import android.app.NotificationManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import de.mm20.launcher2.ui.theme.zerkalo.Z
import de.mm20.launcher2.ui.theme.zerkalo.ZHeading
import de.mm20.launcher2.ui.theme.zerkalo.ZIcon
import de.mm20.launcher2.ui.theme.zerkalo.ZIcons
import de.mm20.launcher2.ui.theme.zerkalo.ZText
import de.mm20.launcher2.ui.theme.zerkalo.smallShape

private data class QuickOp(
    val key: String,
    val label: String,
    val icon: String,
    val on: Boolean?,
    val onClick: () -> Unit,
)

/**
 * `~$ quick_ops`: torch flips at once; Wi-Fi, Bluetooth and mobile data open Android's own
 * panels (apps can't flip those any more); quiet mode and rotation flip once Zerkalo has the
 * permission, and ask for it the first time.
 */
@Composable
fun HudQuickOps() {
    val p = Z.palette
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var refresh by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            refresh++
        }
    }

    val camera = remember { context.getSystemService(Context.CAMERA_SERVICE) as CameraManager }
    val torchId = remember {
        try {
            camera.cameraIdList.firstOrNull {
                camera.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (_: Exception) {
            null
        }
    }
    var torchOn by remember { mutableStateOf(false) }
    DisposableEffect(torchId) {
        if (torchId == null) return@DisposableEffect onDispose { }
        val callback = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                if (cameraId == torchId) torchOn = enabled
            }
        }
        camera.registerTorchCallback(callback, Handler(Looper.getMainLooper()))
        onDispose { camera.unregisterTorchCallback(callback) }
    }

    val wifi = remember(refresh) {
        (context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager)?.isWifiEnabled
    }
    val bluetooth = remember(refresh) {
        try {
            (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter?.isEnabled
        } catch (_: SecurityException) {
            null
        }
    }
    val nm = remember { context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager }
    var quiet by remember(refresh) {
        mutableStateOf(nm.currentInterruptionFilter > NotificationManager.INTERRUPTION_FILTER_ALL)
    }
    var rotate by remember(refresh) {
        mutableStateOf(
            Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
        )
    }
    val data = remember(refresh) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        cm.getNetworkCapabilities(cm.activeNetwork)?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
    }

    fun open(intent: Intent) {
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
        }
    }

    val ops = listOf(
        QuickOp("torch", "TORCH", ZIcons.Torch, if (torchId == null) null else torchOn) {
            if (torchId != null) {
                try {
                    camera.setTorchMode(torchId, !torchOn)
                } catch (_: Exception) {
                }
            }
        },
        QuickOp("wifi", "WI-FI", ZIcons.Wifi, wifi) { open(Intent(Settings.Panel.ACTION_WIFI)) },
        QuickOp("bt", "BLUETOOTH", ZIcons.Bluetooth, bluetooth) {
            open(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
        },
        QuickOp("quiet", "QUIET", ZIcons.Quiet, quiet) {
            if (nm.isNotificationPolicyAccessGranted) {
                val next = if (quiet) NotificationManager.INTERRUPTION_FILTER_ALL
                else NotificationManager.INTERRUPTION_FILTER_PRIORITY
                nm.setInterruptionFilter(next)
                quiet = !quiet
            } else {
                open(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
            }
        },
        QuickOp("rotate", "ROTATE", ZIcons.Rotate, rotate) {
            if (Settings.System.canWrite(context)) {
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.ACCELEROMETER_ROTATION,
                    if (rotate) 0 else 1
                )
                rotate = !rotate
            } else {
                open(
                    Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS)
                        .setData("package:${context.packageName}".toUri())
                )
            }
        },
        QuickOp("data", "DATA", ZIcons.Data, data) {
            open(Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY))
        },
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ZHeading(
            command = "quick_ops",
            status = "${ops.count { it.on == true }} ON",
        )
        ops.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { op ->
                    val on = op.on == true
                    val shape = p.smallShape()
                    val bg = when {
                        on -> p.accent
                        p.isTerminal -> p.bg
                        else -> p.panelHigh
                    }
                    val fg = if (on) p.onAccent else if (op.on == null) p.muted else p.text
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .background(bg, shape)
                            .then(if (p.isTerminal) Modifier.border(1.dp, p.border, shape) else Modifier)
                            .clickable(role = Role.Switch, onClick = op.onClick)
                            .semantics {
                                contentDescription = op.label
                                stateDescription = if (on) "on" else "off"
                            }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                    ) {
                        ZIcon(op.icon, fg, size = 20.dp)
                        Text(
                            op.label,
                            style = ZText.small(p).copy(fontSize = 10.sp),
                            color = fg,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
