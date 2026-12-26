package com.werkeln.fatfingerkeyboard

internal enum class Layout(val label: String, val rows: List<String>) {
    Stacked("Stacked", listOf("QWERT", "ASDFG", "ZXCV'", "YUIOP", "HJKL?", "BNM,.")),
    Paired("Paired", listOf("QWERT", "YUIOP", "ASDFG", "HJKL'", "ZXCVB", "NM,.?"));

    companion object {
        fun fromSetting(name: String?) = entries.firstOrNull { it.name == name } ?: Stacked
    }
}

internal val symbols = listOf("12345", "67890", "+-=/%", "@#£&!", "():;_", "\"*,.?")
internal val moreSymbols = listOf("12345", "67890", "[]{}<", ">|~^\u0060", "$€¥\\•", "©®°…'")

internal enum class Page { Letters, Numbers, More }

internal data class Board(
    val layout: Layout = Layout.Stacked,
    val page: Page = Page.Letters,
    val capital: Boolean = false,
    val canUndo: Boolean = false,
    val canGoLeft: Boolean = true,
    val canGoRight: Boolean = true,
    val enter: String = "↵",
    val switcher: Boolean = false,
    val capsLocked: Boolean = false,
) {
    val uppercase get() = capsLocked || capital

    val rows get() = when (page) {
        Page.Letters -> layout.rows
        Page.Numbers -> symbols
        Page.More -> moreSymbols
    }

    fun label(key: String): String = when {
        key == "Caps" && capsLocked -> "CAPS"
        key == "↵" -> enter
        key.length == 1 && key[0] in 'A'..'Z' && !uppercase -> key.lowercase()
        else -> key
    }

    fun enabled(key: String) = when (key) {
        "←", "Delete" -> canGoLeft
        "→" -> canGoRight
        "Undo" -> canUndo
        "Caps" -> page == Page.Letters
        else -> true
    }
}

internal data class Draft(val text: String = "", val cursor: Int = text.length) {
    val sentenceStart: Boolean
        get() {
            var i = cursor - 1
            while (i >= 0 && text[i].isWhitespace()) {
                if (text[i] == '\n') return true
                i--
            }
            return i < 0 || (i < cursor - 1 && text[i] in ".!?")
        }

    fun replace(start: Int, value: String) =
        Draft(text.replaceRange(start, cursor, value), start + value.length)
}

internal data class Practice(
    val layout: Layout = Layout.Stacked,
    val draft: Draft = Draft(),
    val undo: List<String> = emptyList(),
    val page: Page = Page.Letters,
    val shift: Boolean? = null,
    val capsLocked: Boolean = false,
) {
    val board = Board(layout, page, shift ?: draft.sentenceStart, undo.isNotEmpty(),
        draft.cursor > 0, draft.cursor < draft.text.length, capsLocked = capsLocked)

    fun press(key: String): Practice {
        if (!board.enabled(key)) return this
        val pos = draft.cursor
        return when (key) {
            "←", "→" -> copy(
                draft = draft.copy(cursor = if (key == "←") pos - 1 else pos + 1),
                undo = emptyList(),
                shift = null,
            )
            "Undo" -> copy(draft = draft.replace(pos, undo.first()), undo = undo.drop(1), shift = null)
            "Delete" -> copy(
                draft = draft.replace(pos - 1, ""),
                undo = undo.withDeletion(draft.text[pos - 1].toString()),
                shift = null,
            )
            "Caps" -> copy(shift = !board.uppercase, capsLocked = false)
            "CapsLock" -> copy(shift = null, capsLocked = true)
            "123" -> copy(page = Page.Numbers, shift = null)
            "More" -> copy(page = Page.More)
            "ABC" -> copy(page = Page.Letters, shift = null)
            else -> {
                val value = when (key) {
                    "Space" -> " "
                    "↵" -> "\n"
                    else -> board.label(key)
                }
                copy(draft = draft.replace(pos, value), undo = emptyList(), shift = null)
            }
        }
    }
}
