package de.mm20.launcher2.ui.launcher.scaffold

import androidx.compose.runtime.compositionLocalOf

enum class ScaffoldPage {
    Home,
    Secondary,
}

val LocalScaffoldPage = compositionLocalOf<ScaffoldPage?> { null }
/**
 * Opens the app drawer from the home page (e.g. the dock's APPS key). Null outside the launcher.
 */
val LocalDrawerOpener = compositionLocalOf<(() -> Unit)?> { null }
