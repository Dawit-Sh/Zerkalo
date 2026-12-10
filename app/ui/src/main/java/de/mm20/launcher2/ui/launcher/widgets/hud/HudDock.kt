package de.mm20.launcher2.ui.launcher.widgets.hud

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.MediaStore
import android.provider.Telephony
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import de.mm20.launcher2.ui.launcher.scaffold.LocalDrawerOpener
import de.mm20.launcher2.ui.theme.zerkalo.Z
import de.mm20.launcher2.ui.theme.zerkalo.ZButton
import de.mm20.launcher2.ui.theme.zerkalo.ZIcon
import de.mm20.launcher2.ui.theme.zerkalo.ZIcons
import de.mm20.launcher2.ui.theme.zerkalo.ZText

/**
 * The dock under the clock: phone, messages, camera, browser and the app drawer, each a key
 * with our own icon and a three letter tag. Each key opens the phone's default app for it.
 */
@Composable
fun HudDock(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val openDrawer = LocalDrawerOpener.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DockKey("PHN", "Phone", ZIcons.Phone, Modifier.weight(1f)) {
            context.startSafely(Intent(Intent.ACTION_DIAL))
        }
        DockKey("MSG", "Messages", ZIcons.Message, Modifier.weight(1f)) {
            context.openMessages()
        }
        DockKey("CAM", "Camera", ZIcons.Camera, Modifier.weight(1f)) {
            context.startSafely(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
        }
        DockKey("WEB", "Browser", ZIcons.Web, Modifier.weight(1f)) {
            context.startSafely(
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER)
            )
        }
        DockKey("APP", "All apps", ZIcons.Apps, Modifier.weight(1f), primary = true) {
            openDrawer?.invoke()
        }
    }
}

@Composable
private fun DockKey(
    tag: String,
    description: String,
    icon: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    onClick: () -> Unit,
) {
    val p = Z.palette
    ZButton(
        onClick = onClick,
        modifier = modifier,
        primary = primary,
        contentDescription = description,
        minHeight = 58.dp,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ZIcon(icon, color = if (primary) p.onAccent else p.accent, size = 22.dp)
            Text(
                text = tag,
                style = ZText.small(p).copy(fontSize = 10.sp),
                color = if (primary) p.onAccent else p.muted,
                maxLines = 1,
                modifier = Modifier.padding(top = 3.dp),
            )
        }
    }
}

private fun Context.startSafely(intent: Intent) {
    try {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
    } catch (_: SecurityException) {
    }
}

private fun Context.openMessages() {
    val sms = Telephony.Sms.getDefaultSmsPackage(this)
    val launch = sms?.let { packageManager.getLaunchIntentForPackage(it) }
    if (launch != null) {
        startSafely(launch)
    } else {
        startSafely(Intent(Intent.ACTION_SENDTO, "smsto:".toUri()))
    }
}
