package de.mm20.launcher2.ui.launcher.search.common

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import de.mm20.launcher2.ui.theme.zerkalo.Z
import de.mm20.launcher2.ui.theme.zerkalo.ZIcon
import de.mm20.launcher2.ui.theme.zerkalo.ZIcons
import de.mm20.launcher2.ui.theme.zerkalo.ZText

/**
 * The HUD heading over a group of search results, like `apps/` or `people/`, with the
 * group's icon and how many results it has.
 */
private fun headingFor(key: String): Pair<String, String>? = when (key) {
    "apps" -> "apps/" to ZIcons.Apps
    "shortcut" -> "shortcuts/" to ZIcons.Link
    "contact" -> "people/" to ZIcons.User
    "calendar" -> "events/" to ZIcons.Calendar
    "file" -> "files/" to ZIcons.File
    "website" -> "net/" to ZIcons.Web
    "article" -> "net/wiki" to ZIcons.Wiki
    "location" -> "places/" to ZIcons.Pin
    "calculator" -> "calc" to ZIcons.Sigma
    "converter" -> "convert" to ZIcons.Swap
    else -> null
}

fun LazyListScope.zGroupHeading(key: String, count: Int? = null) {
    val (label, icon) = headingFor(key) ?: return
    item(key = "$key-zheading", contentType = "zheading") {
        val p = Z.palette
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 6.dp)
                .semantics { heading() },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ZIcon(icon, color = p.accent, size = 14.dp)
            Text(
                text = label,
                style = ZText.small(p),
                color = p.accent,
                modifier = Modifier.padding(start = 8.dp),
            )
            Spacer(Modifier.weight(1f))
            if (count != null) {
                Text(text = count.toString(), style = ZText.small(p), color = p.muted)
            }
        }
    }
}
