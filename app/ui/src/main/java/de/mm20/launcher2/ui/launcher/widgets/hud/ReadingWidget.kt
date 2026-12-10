package de.mm20.launcher2.ui.launcher.widgets.hud

import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import de.mm20.launcher2.ui.theme.zerkalo.Z
import de.mm20.launcher2.ui.theme.zerkalo.ZButton
import de.mm20.launcher2.ui.theme.zerkalo.ZHeading
import de.mm20.launcher2.ui.theme.zerkalo.ZIcon
import de.mm20.launcher2.ui.theme.zerkalo.ZIcons
import de.mm20.launcher2.ui.theme.zerkalo.ZText
import de.mm20.launcher2.widgets.ReadingWidget

/**
 * `~$ reading`: carry on reading in Katana.
 *
 * Katana doesn't share the open book with other apps yet, so this opens Katana where you left
 * off (Katana restores the last book itself). Once Katana shares the book (title, author, page,
 * progress, words to review), this widget can show it.
 */
@Composable
fun HudReading(widget: ReadingWidget) {
    val p = Z.palette
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var refresh by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) { refresh++ }
    }
    val pkg = widget.config.packageName
    val launchIntent = remember(pkg, refresh) {
        context.packageManager.getLaunchIntentForPackage(pkg)
    }
    val label = remember(pkg, refresh) {
        try {
            val info = context.packageManager.getApplicationInfo(pkg, 0)
            context.packageManager.getApplicationLabel(info).toString()
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }
    val installed = launchIntent != null

    fun openReader() {
        val intent = launchIntent ?: return
        context.startActivity(Intent(intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ZHeading(
            command = "reading --katana",
            status = if (installed) "[ READY ]" else "[ NOT FOUND ]",
            statusColor = if (installed) p.ok else p.alert,
        )
        Row(
            modifier = Modifier
                .clickable(enabled = installed, role = Role.Button) { openReader() },
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // a closed book: a dark cover with an accent spine
            Box(
                modifier = Modifier
                    .size(width = 46.dp, height = 66.dp)
                    .background(Brush.linearGradient(listOf(p.panelHigh, p.panel)))
            ) {
                Box(
                    Modifier
                        .width(3.dp)
                        .fillMaxHeight()
                        .background(p.accent)
                )
                ZIcon(
                    ZIcons.Book,
                    p.muted,
                    size = 20.dp,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = label ?: "Katana",
                    style = TextStyle(
                        fontFamily = p.headline,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (p.isTerminal) 24.sp else 19.sp,
                        color = p.text,
                    ),
                    maxLines = 1,
                )
                Text(
                    text = if (installed) "> carry on where you left off" else "> install Katana to read here",
                    style = ZText.body(p).copy(fontSize = 12.sp),
                    color = p.muted,
                    maxLines = 2,
                )
                Box(
                    Modifier
                        .padding(top = 2.dp)
                        .height(4.dp)
                        .fillMaxWidth()
                        .background(p.track)
                )
            }
        }
        if (installed) {
            ZButton(onClick = { openReader() }, primary = true, modifier = Modifier.fillMaxWidth()) {
                Text("[ OPEN KATANA ]")
            }
        }
    }
}
