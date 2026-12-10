package de.mm20.launcher2.ui.launcher.drawer

import android.content.pm.ApplicationInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppSorterTest {

    @Test
    fun categoriesGoToTheirTabs() {
        assertEquals(DrawerTab.Play, AppSorter.tabByCategory(ApplicationInfo.CATEGORY_GAME))
        assertEquals(DrawerTab.Media, AppSorter.tabByCategory(ApplicationInfo.CATEGORY_AUDIO))
        assertEquals(DrawerTab.Media, AppSorter.tabByCategory(ApplicationInfo.CATEGORY_VIDEO))
        assertEquals(DrawerTab.Comms, AppSorter.tabByCategory(ApplicationInfo.CATEGORY_SOCIAL))
        assertEquals(DrawerTab.Tools, AppSorter.tabByCategory(ApplicationInfo.CATEGORY_MAPS))
        assertNull(AppSorter.tabByCategory(ApplicationInfo.CATEGORY_UNDEFINED))
    }

    @Test
    fun packageNamesAreSortedByTheirWords() {
        assertEquals(DrawerTab.Comms, AppSorter.tabByName("org.telegram.messenger"))
        assertEquals(DrawerTab.Comms, AppSorter.tabByName("com.google.android.apps.messaging"))
        assertEquals(DrawerTab.Media, AppSorter.tabByName("com.spotify.music"))
        assertEquals(DrawerTab.Media, AppSorter.tabByName("com.example.unifiedreader"))
        assertEquals(DrawerTab.Play, AppSorter.tabByName("com.chess.android"))
        assertEquals(DrawerTab.Tools, AppSorter.tabByName("com.android.settings"))
    }
}
