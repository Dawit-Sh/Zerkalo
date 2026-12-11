package de.mm20.launcher2.ui.settings.iconcheck

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.mm20.launcher2.applications.AppRepository
import de.mm20.launcher2.data.customattrs.CustomIcon
import de.mm20.launcher2.data.customattrs.CustomIconPackIcon
import de.mm20.launcher2.data.customattrs.CustomTextIcon
import de.mm20.launcher2.data.customattrs.ForceThemedIcon
import de.mm20.launcher2.data.customattrs.UnmodifiedSystemDefaultIcon
import de.mm20.launcher2.icons.CustomIconWithPreview
import de.mm20.launcher2.icons.IconCheck
import de.mm20.launcher2.icons.IconService
import de.mm20.launcher2.icons.LauncherIcon
import de.mm20.launcher2.search.Application
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.text.BreakIterator
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** What someone can pick for one app's icon on the icon check screen. */
enum class IconPick { Auto, Tinted, OwnColours, Letter, IconPack }

class IconCheckScreenVM : ViewModel(), KoinComponent {
    private val appRepository: AppRepository by inject()
    private val iconService: IconService by inject()

    val apps: StateFlow<List<Application>?> = appRepository.findMany()
        .map { list -> list.sortedBy { (it.labelOverride ?: it.label).lowercase() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val checks: StateFlow<Map<String, IconCheck.Entry>> = IconCheck.entries

    private var started = false

    /**
     * Runs the automatic check on every app (what each icon would be without a pick of its
     * own), so the list is complete even for apps not drawn yet.
     */
    fun start(size: Int) {
        if (started) return
        started = true
        viewModelScope.launch {
            val list = appRepository.findMany().first()
            for (app in list) {
                runCatching { iconService.resolveCustomIcon(app, size, null).first() }
            }
        }
    }

    fun icon(app: Application, size: Int): Flow<LauncherIcon?> = iconService.getIcon(app, size)

    fun pick(app: Application): Flow<IconPick> = iconService.getCustomIcon(app).map { it.toPick() }

    fun setPick(app: Application, pick: IconPick) {
        val icon: CustomIcon? = when (pick) {
            IconPick.Auto -> null
            IconPick.Tinted -> ForceThemedIcon
            IconPick.OwnColours -> UnmodifiedSystemDefaultIcon
            IconPick.Letter -> CustomTextIcon(text = firstLetter(app.labelOverride ?: app.label))
            IconPick.IconPack -> return
        }
        iconService.setCustomIcon(app, icon)
    }

    fun setIconPackIcon(app: Application, icon: CustomIcon) {
        iconService.setCustomIcon(app, icon)
    }

    /** Icons the installed icon packs have for this app, with previews. */
    suspend fun iconPackOptions(app: Application, size: Int): List<CustomIconWithPreview> {
        return iconService.getCustomIconSuggestions(app, size)
            .filter { it.customIcon is CustomIconPackIcon }
    }

    /** Saves the sheet as a PNG in Downloads/Zerkalo. Returns where, or null. */
    suspend fun saveSheet(context: Context, sheet: Bitmap): String? = withContext(Dispatchers.IO) {
        val name = "zerkalo-icons-" +
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmm")) + ".png"
        val folder = Environment.DIRECTORY_DOWNLOADS + "/Zerkalo"
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, name)
            put(MediaStore.Downloads.MIME_TYPE, "image/png")
            put(MediaStore.Downloads.RELATIVE_PATH, folder)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        var inserted: Uri? = null
        runCatching {
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: return@runCatching null
            inserted = uri
            resolver.openOutputStream(uri)!!.use { out ->
                val soft = if (sheet.config == Bitmap.Config.HARDWARE) {
                    sheet.copy(Bitmap.Config.ARGB_8888, false)
                } else sheet
                soft.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            "$folder/$name"
        }.getOrElse {
            inserted?.let { resolver.delete(it, null, null) }
            null
        }
    }

    private fun CustomIcon?.toPick(): IconPick = when (this) {
        null -> IconPick.Auto
        is ForceThemedIcon -> IconPick.Tinted
        is UnmodifiedSystemDefaultIcon -> IconPick.OwnColours
        is CustomTextIcon -> IconPick.Letter
        else -> IconPick.IconPack
    }

    private fun firstLetter(label: String): String {
        val text = label.trim()
        if (text.isEmpty()) return "?"
        val it = BreakIterator.getCharacterInstance()
        it.setText(text)
        val end = it.next().takeIf { e -> e != BreakIterator.DONE } ?: text.length
        return text.substring(0, end).uppercase()
    }
}
