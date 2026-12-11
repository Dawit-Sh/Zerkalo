package de.mm20.launcher2.ui.settings.appearance

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import de.mm20.launcher2.preferences.ZerkaloTheme
import de.mm20.launcher2.preferences.ui.ZerkaloLook
import de.mm20.launcher2.ui.R
import de.mm20.launcher2.ui.component.preferences.ListPreference
import de.mm20.launcher2.ui.component.preferences.Preference
import de.mm20.launcher2.ui.locals.LocalBackStack
import de.mm20.launcher2.ui.settings.iconcheck.IconCheckRoute
import de.mm20.launcher2.ui.component.preferences.PreferenceCategory
import de.mm20.launcher2.ui.component.preferences.PreferenceScreen
import de.mm20.launcher2.ui.component.preferences.SwitchPreference
import kotlinx.serialization.Serializable

@Serializable
data object AppearanceSettingsRoute: NavKey

/**
 * Zerkalo's look: which HUD theme, and the screen effects. Kvaesitso's colour, type, shape
 * and transparency themes are not used by the HUD, so they are not offered here.
 */
@Composable
fun AppearanceSettingsScreen() {
    val viewModel: AppearanceSettingsScreenVM = viewModel()
    val look by viewModel.look.collectAsStateWithLifecycle(ZerkaloLook())
    val backStack = LocalBackStack.current

    PreferenceScreen(title = stringResource(id = R.string.preference_screen_appearance)) {
        item {
            PreferenceCategory(stringResource(R.string.zerkalo_category_theme)) {
                ListPreference(
                    title = stringResource(R.string.zerkalo_theme),
                    icon = R.drawable.palette_24px,
                    items = listOf(
                        stringResource(R.string.zerkalo_theme_signal) to ZerkaloTheme.Signal,
                        stringResource(R.string.zerkalo_theme_terminal) to ZerkaloTheme.Terminal,
                    ),
                    value = look.theme,
                    onValueChanged = { viewModel.setTheme(it) }
                )
                SwitchPreference(
                    title = stringResource(R.string.zerkalo_tint_icons),
                    summary = stringResource(
                        if (look.tintIcons) R.string.zerkalo_tint_icons_on
                        else R.string.zerkalo_tint_icons_off
                    ),
                    icon = R.drawable.apps_24px,
                    value = look.tintIcons,
                    onValueChanged = { viewModel.setTintIcons(it) },
                )
                Preference(
                    title = stringResource(R.string.zerkalo_icon_check),
                    summary = stringResource(R.string.zerkalo_icon_check_summary),
                    icon = R.drawable.check_circle_24px,
                    enabled = look.tintIcons,
                    onClick = { backStack.add(IconCheckRoute) },
                )
            }
        }
        item {
            PreferenceCategory(stringResource(R.string.zerkalo_category_effects)) {
                SwitchPreference(
                    title = stringResource(R.string.zerkalo_scanlines),
                    summary = stringResource(R.string.zerkalo_scanlines_summary),
                    icon = R.drawable.filter_alt_24px,
                    value = look.scanlines,
                    onValueChanged = { viewModel.setScanlines(it) },
                )
                SwitchPreference(
                    title = stringResource(R.string.zerkalo_flicker),
                    summary = stringResource(R.string.zerkalo_flicker_summary),
                    icon = R.drawable.bolt_24px,
                    value = look.flicker,
                    enabled = look.scanlines,
                    onValueChanged = { viewModel.setFlicker(it) },
                )
                SwitchPreference(
                    title = stringResource(R.string.zerkalo_glitch),
                    summary = stringResource(R.string.zerkalo_glitch_summary),
                    icon = R.drawable.auto_awesome_24dp,
                    value = look.glitch,
                    onValueChanged = { viewModel.setGlitch(it) },
                )
                SwitchPreference(
                    title = stringResource(R.string.zerkalo_effects_auto_off),
                    summary = stringResource(R.string.zerkalo_effects_auto_off_summary),
                    icon = R.drawable.battery_2_bar_24px,
                    value = look.effectsAutoOff,
                    onValueChanged = { viewModel.setEffectsAutoOff(it) },
                )
            }
        }
    }
}
