package de.mm20.launcher2.ui.launcher.drawer

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.provider.MediaStore
import androidx.core.net.toUri
import java.util.concurrent.ConcurrentHashMap

/**
 * The drawer's tabs. ALL is the plain A to Z list, the others are the inventory.
 */
enum class DrawerTab(val label: String, val command: String) {
    All("ALL", "ls ~/apps --sort=name"),
    Comms("COMMS", "ls ~/apps/comms"),
    Media("MEDIA", "ls ~/apps/media"),
    Tools("TOOLS", "ls ~/apps/tools"),
    Play("PLAY", "ls ~/apps/play"),
}

/**
 * Sorts apps into the drawer tabs on its own: first by what the app can do (dial, text,
 * mail, camera, gallery, music...), then by the category the app declares, then by a few
 * words in its package name. Anything left over is a tool.
 */
object AppSorter {

    private val cache = ConcurrentHashMap<String, DrawerTab>()

    @Volatile
    private var roles: Map<String, DrawerTab>? = null

    fun tabOf(context: Context, packageName: String): DrawerTab {
        return cache.getOrPut(packageName) { sort(context, packageName) }
    }

    /**
     * Forget everything, e.g. after apps were installed or removed.
     */
    fun reset() {
        cache.clear()
        roles = null
    }

    private fun sort(context: Context, packageName: String): DrawerTab {
        roles(context)[packageName]?.let { return it }

        val info = try {
            context.packageManager.getApplicationInfo(packageName, 0)
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
        info?.category?.let { tabByCategory(it) }?.let { return it }
        return tabByName(packageName)
    }

    /**
     * The tab for the category an app declares, or null if it doesn't say.
     */
    internal fun tabByCategory(category: Int): DrawerTab? = when (category) {
        ApplicationInfo.CATEGORY_GAME -> DrawerTab.Play
        ApplicationInfo.CATEGORY_AUDIO,
        ApplicationInfo.CATEGORY_VIDEO,
        ApplicationInfo.CATEGORY_IMAGE,
        ApplicationInfo.CATEGORY_NEWS -> DrawerTab.Media

        ApplicationInfo.CATEGORY_SOCIAL -> DrawerTab.Comms
        ApplicationInfo.CATEGORY_MAPS,
        ApplicationInfo.CATEGORY_PRODUCTIVITY,
        ApplicationInfo.CATEGORY_ACCESSIBILITY -> DrawerTab.Tools

        else -> null
    }

    /**
     * The last guess: a few words in the package name. Anything else is a tool.
     */
    internal fun tabByName(packageName: String): DrawerTab {
        val name = packageName.lowercase()
        return when {
            PlayWords.any { name.contains(it) } -> DrawerTab.Play
            CommsWords.any { name.contains(it) } -> DrawerTab.Comms
            MediaWords.any { name.contains(it) } -> DrawerTab.Media
            else -> DrawerTab.Tools
        }
    }

    // The launcher holds QUERY_ALL_PACKAGES (declared in the app module's manifest, which
    // lint can't see from this module).
    @SuppressLint("QueryPermissionsNeeded")
    private fun roles(context: Context): Map<String, DrawerTab> {
        roles?.let { return it }
        val pm = context.packageManager
        val map = HashMap<String, DrawerTab>()

        fun add(intent: Intent, tab: DrawerTab) {
            val found = try {
                pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            } catch (_: Exception) {
                emptyList()
            }
            for (info in found) {
                map.putIfAbsent(info.activityInfo.packageName, tab)
            }
        }

        fun main(category: String) = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, category)

        // Strongest first: the first match wins
        add(Intent(Intent.ACTION_DIAL), DrawerTab.Comms)
        add(Intent(Intent.ACTION_SENDTO, "smsto:".toUri()), DrawerTab.Comms)
        add(Intent(Intent.ACTION_SENDTO, "mailto:".toUri()), DrawerTab.Comms)
        add(main(Intent.CATEGORY_APP_MESSAGING), DrawerTab.Comms)
        add(main(Intent.CATEGORY_APP_EMAIL), DrawerTab.Comms)
        add(main(Intent.CATEGORY_APP_CONTACTS), DrawerTab.Comms)
        add(main(Intent.CATEGORY_APP_MARKET), DrawerTab.Play)
        add(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA), DrawerTab.Media)
        add(main(Intent.CATEGORY_APP_GALLERY), DrawerTab.Media)
        add(main(Intent.CATEGORY_APP_MUSIC), DrawerTab.Media)
        add(main(Intent.CATEGORY_APP_BROWSER), DrawerTab.Tools)
        add(main(Intent.CATEGORY_APP_CALCULATOR), DrawerTab.Tools)
        add(main(Intent.CATEGORY_APP_CALENDAR), DrawerTab.Tools)
        add(main(Intent.CATEGORY_APP_MAPS), DrawerTab.Tools)
        add(main(Intent.CATEGORY_APP_FILES), DrawerTab.Tools)

        roles = map
        return map
    }

    private val PlayWords = listOf("game", "games", "chess", "puzzle", "play.games", "arcade")
    private val CommsWords = listOf(
        "dialer", "messag", "mail", "telegram", "whatsapp", "signal", "sms", "contacts",
        "chat", "discord", "slack", "messenger", "teams", "zoom", "skype", "phone",
    )
    private val MediaWords = listOf(
        "music", "video", "photo", "camera", "gallery", "youtube", "spotify", "podcast",
        "player", "tv", "radio", "netflix", "jellyfin", "reader", "book", "news",
        "unifiedreader",
    )
}
