package de.mm20.launcher2.widgets

import android.content.Context
import de.mm20.launcher2.database.entities.PartialWidgetEntity
import java.util.UUID

/**
 * The time with the sky and the temperature beside it, in one row: Zerkalo's own clock for
 * the side pages. Its weather comes from Kvaesitso's weather provider.
 */
data class ClockWeatherWidget(
    override val id: UUID,
) : Widget() {
    override fun toDatabaseEntity(): PartialWidgetEntity {
        return PartialWidgetEntity(id = id, type = Type, config = null)
    }

    override fun getLabel(context: Context): String = Label

    companion object {
        const val Type = "clockweather"
        const val Label = "Clock and weather"
    }
}
