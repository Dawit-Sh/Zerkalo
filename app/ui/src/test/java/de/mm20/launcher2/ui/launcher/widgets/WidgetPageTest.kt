package de.mm20.launcher2.ui.launcher.widgets

import de.mm20.launcher2.preferences.WidgetScreenTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class WidgetPageTest {

    @Test
    fun homeKeepsTheWidgetsItAlwaysHad() {
        // Home's widgets were saved under the default screen before there were pages.
        assertEquals(WidgetScreenTarget.Default, WidgetPage.Home.target)
        assertEquals(WidgetPage.Home, WidgetPage.of(WidgetScreenTarget.Default.id.toString()))
    }

    @Test
    fun eachPageHasItsOwnStore() {
        val ids = WidgetPage.entries.map { it.parentId }
        assertEquals(ids.size, ids.toSet().size)
        assertEquals(WidgetScreenTarget.Widgets2, WidgetPage.Left.target)
        assertEquals(WidgetScreenTarget.Widgets3, WidgetPage.Right.target)
    }

    @Test
    fun pagesAreFoundByTheirStoreId() {
        for (page in WidgetPage.entries) {
            assertEquals(page, WidgetPage.of(page.parentId))
            assertEquals(page, WidgetPage.of(page.target))
        }
        assertNull(WidgetPage.of(WidgetScreenTarget.Widgets4.id.toString()))
        assertNull(WidgetPage.of("not-a-page"))
    }

    @Test
    fun aWidgetCanMoveToEveryOtherPageInScreenOrder() {
        assertEquals(listOf(WidgetPage.Home, WidgetPage.Right), WidgetPage.Left.others)
        assertEquals(listOf(WidgetPage.Left, WidgetPage.Right), WidgetPage.Home.others)
        assertEquals(listOf(WidgetPage.Left, WidgetPage.Home), WidgetPage.Right.others)
        for (page in WidgetPage.entries) assertFalse(page in page.others)
    }
}
