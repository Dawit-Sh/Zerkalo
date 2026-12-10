package de.mm20.launcher2.ui.launcher.widgets.hud

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import de.mm20.launcher2.calendar.CalendarRepository
import de.mm20.launcher2.permissions.PermissionGroup
import de.mm20.launcher2.permissions.PermissionsManager
import de.mm20.launcher2.search.CalendarEvent
import de.mm20.launcher2.ui.base.LocalTime
import de.mm20.launcher2.ui.theme.zerkalo.Z
import de.mm20.launcher2.ui.theme.zerkalo.ZButton
import de.mm20.launcher2.ui.theme.zerkalo.ZHeading
import de.mm20.launcher2.ui.theme.zerkalo.ZText
import de.mm20.launcher2.widgets.CalendarWidget
import kotlinx.coroutines.flow.flowOf
import org.koin.compose.koinInject
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

/**
 * Jobs ticked by hand, kept for the day they were ticked.
 */
private class TickedJobs(context: Context) {
    private val prefs = context.getSharedPreferences("zerkalo_jobs", Context.MODE_PRIVATE)
    private fun today() = LocalDate.now().toString()

    fun get(): Set<String> {
        if (prefs.getString("day", null) != today()) return emptySet()
        return prefs.getStringSet("ticked", emptySet()) ?: emptySet()
    }

    fun toggle(key: String): Set<String> {
        val next = get().toMutableSet().apply { if (!add(key)) remove(key) }
        prefs.edit {
            putString("day", today())
            putStringSet("ticked", next)
        }
        return next
    }
}

/**
 * `~$ jobs --today`: today's calendar as a to-do list. Past events and ticked jobs get `[x]`,
 * the next one gets a countdown. Tap the box to tick a job, tap the title to open it.
 */
@Composable
fun JobsWidget(widget: CalendarWidget) {
    val p = Z.palette
    val context = LocalContext.current
    val now = LocalTime.current
    val repository: CalendarRepository = koinInject()
    val permissionsManager: PermissionsManager = koinInject()
    val hasPermission by remember {
        permissionsManager.hasPermission(PermissionGroup.Calendar)
    }.collectAsState(null)

    val day = remember(now / 60_000) { LocalDate.now() }
    val zone = ZoneId.systemDefault()
    val dayStart = day.atStartOfDay(zone).toInstant().toEpochMilli()
    val dayEnd = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

    val config = widget.config
    val events by remember(day, hasPermission, config) {
        if (hasPermission != true) flowOf(emptyList<CalendarEvent>())
        else repository.findMany(
            from = dayStart,
            to = dayEnd,
            excludeAllDayEvents = !config.allDayEvents,
            excludeCalendars = config.excludedCalendarIds ?: emptyList(),
        )
    }.collectAsState(emptyList())

    val ticker = remember { TickedJobs(context) }
    var ticked by remember { mutableStateOf(ticker.get()) }

    val todays = events
        .filter { (it.startTime ?: it.endTime) < dayEnd && it.endTime >= dayStart }
        .sortedBy { it.startTime ?: it.endTime }

    fun isDone(e: CalendarEvent) =
        e.isCompleted == true || ticked.contains(e.key) || (!e.isTask && e.endTime < now && !e.allDay)

    val left = todays.count { !isDone(it) }
    val next = todays.firstOrNull { !isDone(it) && (it.startTime ?: it.endTime) > now }
    val timeFormat = remember { SimpleDateFormat("hh:mm a", Locale.US) }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ZHeading(
            command = "jobs --today",
            status = if (hasPermission == true) "$left LEFT" else null,
            onClick = { openCalendar(context, now) },
        )
        if (hasPermission == false) {
            Text("> needs calendar access", style = ZText.body(p), color = p.muted)
            ZButton(
                onClick = {
                    permissionsManager.requestPermission(context as AppCompatActivity, PermissionGroup.Calendar)
                },
                primary = true,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("[ GRANT ACCESS ]") }
            return@Column
        }
        if (todays.isEmpty()) {
            Text("> nothing scheduled. free day.", style = ZText.body(p), color = p.muted)
        }
        for (e in todays) {
            val done = isDone(e)
            val start = e.startTime
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 32.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    if (done) "[x]" else "[ ]",
                    style = ZText.body(p),
                    color = if (done) p.ok else p.accent,
                    modifier = Modifier
                        .clickable(role = Role.Checkbox) { ticked = ticker.toggle(e.key) }
                        .semantics { stateDescription = if (done) "done" else "to do" },
                )
                Text(
                    when {
                        e.allDay -> "ALL DAY"
                        start != null -> timeFormat.format(start)
                        else -> timeFormat.format(e.endTime)
                    },
                    style = ZText.body(p),
                    color = if (p.isTerminal) (if (done) p.muted else p.text) else p.info,
                    modifier = Modifier.width(72.dp),
                    maxLines = 1,
                )
                Text(
                    e.labelOverride ?: e.label,
                    style = ZText.body(p).copy(
                        textDecoration = if (done && !p.isTerminal) TextDecoration.LineThrough else null
                    ),
                    color = if (done) p.muted else p.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(role = Role.Button) { e.launch(context, null) },
                )
                if (e == next && start != null) {
                    Text(
                        countdown(start - now),
                        style = ZText.small(p).copy(fontSize = 11.sp),
                        color = p.alert,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun countdown(ms: Long): String {
    val minutes = (ms / 60_000).coerceAtLeast(0)
    val h = minutes / 60
    val m = minutes % 60
    return if (h > 0) "IN ${h}H ${m}M" else "IN ${m}M"
}

private fun openCalendar(context: Context, time: Long) {
    val uri = CalendarContract.CONTENT_URI.buildUpon().appendPath("time").also {
        ContentUris.appendId(it, time)
    }.build()
    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW).setData(uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (_: Exception) {
    }
}
