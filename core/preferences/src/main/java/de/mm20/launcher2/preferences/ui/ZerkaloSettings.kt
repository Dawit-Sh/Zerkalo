package de.mm20.launcher2.preferences.ui

import de.mm20.launcher2.preferences.LauncherDataStore
import de.mm20.launcher2.preferences.ZerkaloTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * The look of the HUD: which theme, and the screen effects.
 */
data class ZerkaloLook(
    val theme: ZerkaloTheme = ZerkaloTheme.Signal,
    val scanlines: Boolean = true,
    val flicker: Boolean = true,
    val glitch: Boolean = true,
    val tintIcons: Boolean = true,
    /** Effects turn themselves off in battery saver and under 20% battery. */
    val effectsAutoOff: Boolean = true,
)

class ZerkaloSettings internal constructor(
    private val launcherDataStore: LauncherDataStore,
) {
    val look: Flow<ZerkaloLook>
        get() = launcherDataStore.data.map {
            ZerkaloLook(
                theme = it.zerkaloTheme,
                scanlines = it.zerkaloScanlines,
                flicker = it.zerkaloFlicker,
                glitch = it.zerkaloGlitch,
                tintIcons = it.zerkaloTintIcons,
                effectsAutoOff = it.zerkaloEffectsAutoOff,
            )
        }.distinctUntilChanged()

    val theme: Flow<ZerkaloTheme>
        get() = launcherDataStore.data.map { it.zerkaloTheme }.distinctUntilChanged()

    fun setTheme(theme: ZerkaloTheme) {
        launcherDataStore.update { it.copy(zerkaloTheme = theme) }
    }

    fun setScanlines(enabled: Boolean) {
        launcherDataStore.update { it.copy(zerkaloScanlines = enabled) }
    }

    fun setFlicker(enabled: Boolean) {
        launcherDataStore.update { it.copy(zerkaloFlicker = enabled) }
    }

    fun setGlitch(enabled: Boolean) {
        launcherDataStore.update { it.copy(zerkaloGlitch = enabled) }
    }

    fun setEffectsAutoOff(enabled: Boolean) {
        launcherDataStore.update { it.copy(zerkaloEffectsAutoOff = enabled) }
    }

    fun setTintIcons(enabled: Boolean) {
        // Tinted = every icon drawn in the theme's colours (themed icons, forced for all apps)
        launcherDataStore.update {
            it.copy(
                zerkaloTintIcons = enabled,
                iconsThemed = enabled,
                iconsForceThemed = enabled,
            )
        }
    }
}
