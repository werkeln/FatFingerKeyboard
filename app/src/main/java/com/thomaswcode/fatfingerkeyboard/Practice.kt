package com.thomaswcode.fatfingerkeyboard

internal enum class Layout(val label: String, val rows: List<String>) {
    Stacked("Stacked", listOf("QWERT", "ASDFG", "ZXCV'", "YUIOP", "HJKL?", "BNM,.")),
    Standard("Standard", listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM", "'?,.")),
}

internal val symbols = listOf("12345", "67890", "+-=/%", "@#£&!", "():;_", "\"*,.?")

internal data class Draft(val text: String = "", val cursor: Int = text.length) {
    val sentenceStart: Boolean
        get() {
            val previous = text.take(cursor)
            return previous.isBlank() || previous.endsWith('\n') ||
                (previous.last().isWhitespace() && previous.trimEnd().last() in ".!?")
        }

    fun replace(start: Int, value: String) =
        Draft(text.replaceRange(start, cursor, value), start + value.length)
}

internal data class Practice(
    val layout: Layout = Layout.Stacked,
    val draft: Draft = Draft(),
    val undo: Draft? = null,
    val numbers: Boolean = false,
    val shift: Boolean? = null,
) {
    val capital get() = shift ?: draft.sentenceStart

    fun enabled(key: String) = when (key) {
        "←", "Delete" -> draft.cursor > 0
        "→" -> draft.cursor < draft.text.length
        "Undo" -> undo != null
        "Shift" -> !numbers
        else -> true
    }

    fun press(key: String): Practice {
        if (!enabled(key)) return this
        val pos = draft.cursor
        return when (key) {
            "←", "→" -> copy(
                draft = draft.copy(cursor = if (key == "←") pos - 1 else pos + 1),
                undo = null,
                shift = null,
            )
            "Undo" -> copy(draft = checkNotNull(undo), undo = null, shift = null)
            "Delete" -> copy(draft = draft.replace(pos - 1, ""), undo = draft, shift = null)
            "Shift" -> copy(shift = !capital)
            "123", "ABC" -> copy(numbers = !numbers, shift = null)
            else -> {
                val value = when (key) {
                    "Space" -> " "
                    "↵" -> "\n"
                    else -> if (capital) key else key.lowercase()
                }
                copy(draft = draft.replace(pos, value), undo = null, shift = null)
            }
        }
    }
}
