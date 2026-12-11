package de.mm20.launcher2.icons

import de.mm20.launcher2.icons.transformations.IconGlyph
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext

/**
 * What the automatic icon check decided for each app icon that has no monochrome layer,
 * kept for the icon check in Settings. Filled as icons are drawn; an icon is checked once
 * and the result is cached with the icon (see [IconService]).
 */
object IconCheck {

    enum class Look { Silhouette, Glyph, Duotone, OwnColours, Letter }

    enum class Reason { TooFull, TooEmpty, MarkTooFull, LowContrast, NoSplit }

    data class Entry(
        /** The searchable's key. */
        val key: String,
        val look: Look,
        /** Looks tried first and why each was dropped, in order. */
        val dropped: List<Pair<Look, Reason>>,
    ) {
        /** Whether the first choice failed its check and a fallback is shown. */
        val fellBack: Boolean get() = dropped.isNotEmpty()
    }

    private val _entries = MutableStateFlow<Map<String, Entry>>(emptyMap())
    val entries: StateFlow<Map<String, Entry>> = _entries.asStateFlow()

    internal fun record(key: String, choice: IconGlyph.Choice) {
        val entry = Entry(
            key = key,
            look = Look.valueOf(choice.look.name),
            dropped = choice.dropped.map { (look, reason) ->
                Look.valueOf(look.name) to Reason.valueOf(reason.name)
            },
        )
        _entries.update { it + (key to entry) }
    }

    internal fun forget(packageName: String) {
        _entries.update { map -> map.filterKeys { !it.contains(packageName) } }
    }

    /** Passes which app an icon belongs to down to the transformations. */
    internal class Request(
        val appKey: String,
        val label: String,
    ) : AbstractCoroutineContextElement(Request) {
        companion object Key : CoroutineContext.Key<Request>
    }
}
