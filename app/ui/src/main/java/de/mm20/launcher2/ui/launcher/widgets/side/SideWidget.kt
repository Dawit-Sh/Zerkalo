package de.mm20.launcher2.ui.launcher.widgets.side

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.unit.dp
import de.mm20.launcher2.ui.launcher.widgets.calendar.CalendarWidget
import de.mm20.launcher2.ui.launcher.widgets.favorites.AppsWidget
import de.mm20.launcher2.ui.launcher.widgets.hud.HudQuickOps
import de.mm20.launcher2.ui.launcher.widgets.hud.HudReading
import de.mm20.launcher2.ui.launcher.widgets.hud.HudVitals
import de.mm20.launcher2.ui.launcher.widgets.notes.NotesWidget
import de.mm20.launcher2.ui.launcher.widgets.weather.WeatherWidget
import de.mm20.launcher2.ui.theme.zerkalo.ZPanel
import de.mm20.launcher2.widgets.AppWidget
import de.mm20.launcher2.widgets.AppsWidget
import de.mm20.launcher2.widgets.CalendarWidget
import de.mm20.launcher2.widgets.ClockWeatherWidget
import de.mm20.launcher2.widgets.MusicWidget
import de.mm20.launcher2.widgets.NotesWidget
import de.mm20.launcher2.widgets.QuickOpsWidget
import de.mm20.launcher2.widgets.ReadingWidget
import de.mm20.launcher2.widgets.VitalsWidget
import de.mm20.launcher2.widgets.WeatherWidget
import de.mm20.launcher2.widgets.Widget

/**
 * One of Zerkalo's own widgets on a side page: a Material You card with Android's widget
 * corners, like any app's widget beside it. The clock and the music player are drawn for
 * these pages; weather, calendar, notes and favourites are Kvaesitso's own Material widgets;
 * the HUD-only ones take the room's colours.
 */
@Composable
fun SideWidget(widget: Widget, modifier: Modifier = Modifier) {
    val radius = dimensionResource(android.R.dimen.system_app_widget_background_radius)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(radius),
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        when (widget) {
            is ClockWeatherWidget -> ClockWeather(widget)
            is MusicWidget -> SideMusic(widget)
            is WeatherWidget -> WeatherWidget(widget)
            is CalendarWidget -> CalendarWidget(widget)
            is NotesWidget -> NotesWidget(widget, onWidgetAdd = { _, _ -> })
            is AppsWidget -> AppsWidget(widget)
            is VitalsWidget -> Hud { HudVitals() }
            is QuickOpsWidget -> Hud { HudQuickOps() }
            is ReadingWidget -> Hud { HudReading(widget) }
            is AppWidget -> Box {}
        }
    }
}

@Composable
private fun Hud(content: @Composable () -> Unit) {
    ZPanel(boxed = false, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
        content()
    }
}
