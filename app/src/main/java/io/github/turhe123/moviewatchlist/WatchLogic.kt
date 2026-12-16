package io.github.turhe123.moviewatchlist

data class Item(
    val id: Long,
    val title: String,
    val isShow: Boolean,
    val note: String = "",
    val watched: Boolean = false,
    val rating: Int = 0,
    val watchedAt: Long = 0L,
)

enum class AddError { EmptyTitle, Duplicate }

data class AddOutcome(val items: List<Item>, val error: AddError? = null)

/** Pure list logic: no Android imports so it can be unit tested on the JVM. */
object WatchLogic {
    const val MAX_TITLE = 120
    const val MAX_NOTE = 300

    fun add(items: List<Item>, title: String, isShow: Boolean, note: String, now: Long = 0L): AddOutcome {
        val t = title.trim().take(MAX_TITLE).trim()
        if (t.isEmpty()) return AddOutcome(items, AddError.EmptyTitle)
        if (items.any { it.title.equals(t, ignoreCase = true) }) return AddOutcome(items, AddError.Duplicate)
        val id = (items.maxOfOrNull { it.id } ?: 0L) + 1L
        return AddOutcome(items + Item(id, t, isShow, note.trim().take(MAX_NOTE)))
    }

    private fun update(items: List<Item>, id: Long, f: (Item) -> Item) =
        items.map { if (it.id == id) f(it) else it }

    fun markWatched(items: List<Item>, id: Long, rating: Int, now: Long): List<Item> =
        update(items, id) { it.copy(watched = true, rating = rating.coerceIn(0, 5), watchedAt = now) }

    fun unwatch(items: List<Item>, id: Long): List<Item> =
        update(items, id) { it.copy(watched = false, rating = 0, watchedAt = 0L) }

    fun delete(items: List<Item>, id: Long): List<Item> = items.filter { it.id != id }

    fun visible(items: List<Item>, watched: Boolean, query: String): List<Item> {
        val q = query.trim()
        return items.filter { it.watched == watched && it.title.contains(q, ignoreCase = true) }
    }

    fun pick(items: List<Item>, seed: Int, avoidId: Long? = null): Item? {
        val choices = if (items.size > 1) items.filter { it.id != avoidId } else items
        if (choices.isEmpty()) return null
        return choices[Math.floorMod(seed, choices.size)]
    }

    private fun esc(s: String) = buildString {
        for (c in s) when (c) {
            '\\' -> append("\\\\")
            '\t' -> append("\\t")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            else -> append(c)
        }
    }

    private fun unesc(s: String) = buildString {
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '\\' && i + 1 < s.length) {
                i++
                append(when (s[i]) { 't' -> '\t'; 'n' -> '\n'; 'r' -> '\r'; else -> s[i] })
            } else append(c)
            i++
        }
    }

    fun encode(items: List<Item>): String = items.joinToString("\n") {
        listOf(it.id, esc(it.title), if (it.isShow) 1 else 0, esc(it.note),
            if (it.watched) 1 else 0, it.rating, it.watchedAt).joinToString("\t")
    }

    fun decode(text: String): List<Item> = text.lines().mapNotNull { line ->
        val p = line.split("\t")
        if (p.size != 7) return@mapNotNull null
        val id = p[0].toLongOrNull() ?: return@mapNotNull null
        val rating = p[5].toIntOrNull() ?: return@mapNotNull null
        val at = p[6].toLongOrNull() ?: return@mapNotNull null
        val title = unesc(p[1])
        if (title.isBlank()) return@mapNotNull null
        Item(id, title, p[2] == "1", unesc(p[3]), p[4] == "1", rating.coerceIn(0, 5), at)
    }
}
