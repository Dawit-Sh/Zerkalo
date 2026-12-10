package de.mm20.launcher2.widgets

import android.content.Context
import de.mm20.launcher2.database.entities.PartialWidgetEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.UUID

/**
 * Battery, memory, storage and battery temperature.
 */
data class VitalsWidget(
    override val id: UUID,
) : Widget() {
    override fun toDatabaseEntity(): PartialWidgetEntity {
        return PartialWidgetEntity(id = id, type = Type, config = null)
    }

    override fun getLabel(context: Context): String = "Vitals"

    companion object {
        const val Type = "vitals"
    }
}

/**
 * Torch, Wi-Fi, Bluetooth, mobile data and other one-tap switches.
 */
data class QuickOpsWidget(
    override val id: UUID,
) : Widget() {
    override fun toDatabaseEntity(): PartialWidgetEntity {
        return PartialWidgetEntity(id = id, type = Type, config = null)
    }

    override fun getLabel(context: Context): String = "Quick ops"

    companion object {
        const val Type = "quickops"
    }
}

@Serializable
data class ReadingWidgetConfig(
    /**
     * The package of the reader app to open. Katana by default.
     */
    val packageName: String = ReadingWidget.KatanaPackage,
)

/**
 * The book being read in Katana.
 */
data class ReadingWidget(
    override val id: UUID,
    val config: ReadingWidgetConfig = ReadingWidgetConfig(),
) : Widget() {
    override fun toDatabaseEntity(): PartialWidgetEntity {
        return PartialWidgetEntity(id = id, type = Type, config = Json.encodeToString(config))
    }

    override fun getLabel(context: Context): String = "Reading"

    companion object {
        const val Type = "reading"
        const val KatanaPackage = "com.example.unifiedreader"
    }
}
