package de.mm20.launcher2.preferences.migrations

import androidx.datastore.core.DataMigration
import de.mm20.launcher2.preferences.GestureAction
import de.mm20.launcher2.preferences.LauncherSettingsData
import de.mm20.launcher2.preferences.WidgetScreenTarget

/**
 * Zerkalo 1.1: swiping left or right on home opens the widget pages. Settings saved before
 * that (Zerkalo 1.0, Kvaesitso) have both swipes set to nothing; those now open the pages.
 * A swipe someone set to something else keeps what they chose.
 */
class Migration7 : DataMigration<LauncherSettingsData> {
    override suspend fun cleanUp() {
    }

    override suspend fun shouldMigrate(currentData: LauncherSettingsData): Boolean {
        return currentData.schemaVersion < 7
    }

    override suspend fun migrate(currentData: LauncherSettingsData): LauncherSettingsData {
        return toWidgetPages(currentData)
    }

    companion object {
        fun toWidgetPages(data: LauncherSettingsData): LauncherSettingsData {
            return data.copy(
                schemaVersion = 7,
                gesturesSwipeLeft = if (data.gesturesSwipeLeft == GestureAction.NoAction) {
                    GestureAction.Widgets(WidgetScreenTarget.Widgets3)
                } else data.gesturesSwipeLeft,
                gesturesSwipeRight = if (data.gesturesSwipeRight == GestureAction.NoAction) {
                    GestureAction.Widgets(WidgetScreenTarget.Widgets2)
                } else data.gesturesSwipeRight,
            )
        }
    }
}
