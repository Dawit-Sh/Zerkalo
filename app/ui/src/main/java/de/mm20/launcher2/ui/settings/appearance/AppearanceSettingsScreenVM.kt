package de.mm20.launcher2.ui.settings.appearance

import androidx.lifecycle.ViewModel
import de.mm20.launcher2.preferences.ZerkaloTheme
import de.mm20.launcher2.preferences.ui.ZerkaloSettings
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class AppearanceSettingsScreenVM : ViewModel(), KoinComponent {
    private val zerkaloSettings: ZerkaloSettings by inject()

    val look = zerkaloSettings.look

    fun setTheme(theme: ZerkaloTheme) = zerkaloSettings.setTheme(theme)
    fun setScanlines(enabled: Boolean) = zerkaloSettings.setScanlines(enabled)
    fun setFlicker(enabled: Boolean) = zerkaloSettings.setFlicker(enabled)
    fun setGlitch(enabled: Boolean) = zerkaloSettings.setGlitch(enabled)
    fun setEffectsAutoOff(enabled: Boolean) = zerkaloSettings.setEffectsAutoOff(enabled)
    fun setTintIcons(enabled: Boolean) = zerkaloSettings.setTintIcons(enabled)
}
