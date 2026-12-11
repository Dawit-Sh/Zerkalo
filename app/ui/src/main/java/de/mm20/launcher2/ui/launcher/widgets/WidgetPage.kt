package de.mm20.launcher2.ui.launcher.widgets

import androidx.annotation.StringRes
import de.mm20.launcher2.ui.R

import de.mm20.launcher2.preferences.WidgetScreenTarget

/**
 * Zerkalo's widget pages: home in the middle and one page either side, reached by swiping
 * right (the left page) or left (the right page). Each is one of Kvaesitso's widget screens,
 * so its widgets are stored, backed up and restored with theirs.
 */
enum class WidgetPage(
    val target: WidgetScreenTarget,
    val command: String,
    @StringRes val title: Int,
) {
    Left(WidgetScreenTarget.Widgets2, "panel --left", R.string.zerkalo_page_left),
    Home(WidgetScreenTarget.Default, "home", R.string.zerkalo_page_home),
    Right(WidgetScreenTarget.Widgets3, "panel --right", R.string.zerkalo_page_right);

    val parentId: String get() = target.id.toString()

    /** The pages a widget on this one can move to, in the order they sit on screen. */
    val others: List<WidgetPage> get() = entries.filter { it != this }

    companion object {
        fun of(parentId: String): WidgetPage? = entries.firstOrNull { it.parentId == parentId }
        fun of(target: WidgetScreenTarget): WidgetPage? = entries.firstOrNull { it.target == target }
    }
}
