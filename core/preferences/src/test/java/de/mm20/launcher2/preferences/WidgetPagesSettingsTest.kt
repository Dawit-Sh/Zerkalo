package de.mm20.launcher2.preferences

import de.mm20.launcher2.preferences.migrations.Migration7
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The widget pages either side of home are reached by the swipe gestures, saved in the
 * launcher settings. These check they're saved, read back, and set up for settings
 * written by Zerkalo 1.0, which had no pages.
 */
class WidgetPagesSettingsTest {

    // The same options the launcher's settings file is written and read with.
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    }

    private val leftPage = GestureAction.Widgets(WidgetScreenTarget.Widgets2)
    private val rightPage = GestureAction.Widgets(WidgetScreenTarget.Widgets3)

    /** Settings as Zerkalo 1.0 saved them: schema 6, both side swipes doing nothing, no 1.1 keys. */
    private fun v1Json(change: (LauncherSettingsData) -> LauncherSettingsData = { it }): String {
        val v1 = change(
            LauncherSettingsData(
                schemaVersion = 6,
                gesturesSwipeLeft = GestureAction.NoAction,
                gesturesSwipeRight = GestureAction.NoAction,
                zerkaloTheme = ZerkaloTheme.Terminal,
                zerkaloScanlines = false,
            )
        )
        val tree = json.parseToJsonElement(json.encodeToString(v1)).jsonObject
        return JsonObject(tree - "zerkaloEffectsAutoOff").toString()
    }

    @Test
    fun freshSettingsOpenThePages() {
        val fresh = LauncherSettingsData()
        assertEquals(7, fresh.schemaVersion)
        assertEquals(rightPage, fresh.gesturesSwipeLeft)
        assertEquals(leftPage, fresh.gesturesSwipeRight)
        assertEquals(GestureAction.Drawer, fresh.gesturesSwipeUp)
        assertEquals(GestureAction.Search, fresh.gesturesSwipeDown)
        assertTrue(fresh.zerkaloEffectsAutoOff)
    }

    @Test
    fun pagesAreSavedAndReadBack() {
        val saved = LauncherSettingsData(
            gesturesSwipeLeft = GestureAction.Widgets(WidgetScreenTarget.Widgets4),
            gesturesSwipeRight = leftPage,
            zerkaloEffectsAutoOff = false,
        )
        val loaded = json.decodeFromString<LauncherSettingsData>(json.encodeToString(saved))
        assertEquals(saved, loaded)
    }

    @Test
    fun v1SettingsLoadAndGainThePages() {
        val loaded = json.decodeFromString<LauncherSettingsData>(v1Json())
        assertEquals(6, loaded.schemaVersion)
        // A key 1.0 didn't have comes in with its default.
        assertTrue(loaded.zerkaloEffectsAutoOff)

        val migrated = Migration7.toWidgetPages(loaded)
        assertEquals(7, migrated.schemaVersion)
        assertEquals(rightPage, migrated.gesturesSwipeLeft)
        assertEquals(leftPage, migrated.gesturesSwipeRight)
        // Everything else he set stays.
        assertEquals(ZerkaloTheme.Terminal, migrated.zerkaloTheme)
        assertEquals(false, migrated.zerkaloScanlines)
        assertEquals(loaded.copy(schemaVersion = 7, gesturesSwipeLeft = rightPage, gesturesSwipeRight = leftPage), migrated)
    }

    @Test
    fun swipesSetByHandAreKept() {
        val loaded = json.decodeFromString<LauncherSettingsData>(
            v1Json { it.copy(gesturesSwipeLeft = GestureAction.Notifications) }
        )
        val migrated = Migration7.toWidgetPages(loaded)
        assertEquals(GestureAction.Notifications, migrated.gesturesSwipeLeft)
        assertEquals(leftPage, migrated.gesturesSwipeRight)
    }

    @Test
    fun migratingTwiceChangesNothing() {
        val once = Migration7.toWidgetPages(json.decodeFromString(v1Json()))
        assertEquals(once, Migration7.toWidgetPages(once))
    }
}
