package com.werkeln.fatfingerkeyboard

internal const val UNDO_LIMIT = 32
internal const val BEFORE_LIMIT = 64

// The newest deletion comes first. Never keep a copy of the draft per keystroke.
internal fun List<String>.withDeletion(text: String) = listOf(text) + take(UNDO_LIMIT - 1)

internal data class Snapshot(val position: Int, val before: String, val after: String)

internal class Deletions(val expected: Snapshot, private val removed: List<String>) {
    fun restore(current: Snapshot?, commit: (String) -> Boolean): Deletions? {
        if (current != expected) return null
        val text = removed.first()
        if (!commit(text) || removed.size == 1) return null
        val next = expected.copy(
            position = expected.position + text.length,
            before = (expected.before + text).takeLast(BEFORE_LIMIT),
        )
        return Deletions(next, removed.drop(1))
    }

    companion object {
        fun record(previous: Deletions?, old: Snapshot, text: String, now: Snapshot): Deletions? {
            if (now.position != old.position - text.length || now.after != old.after ||
                !old.before.endsWith(text) || !now.before.endsWith(old.before.dropLast(text.length))) return null
            val history = if (previous?.expected == old) previous.removed else emptyList()
            return Deletions(now, history.withDeletion(text))
        }
    }
}
