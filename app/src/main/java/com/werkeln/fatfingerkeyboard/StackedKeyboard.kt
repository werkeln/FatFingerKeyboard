package com.werkeln.fatfingerkeyboard

import android.icu.text.BreakIterator
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.text.InputType.*
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager

class StackedKeyboard : InputMethodService() {
    private var keyboard: KeyboardView? = null
    private var board = Board(switcher = true)
    private var capsMode = 0
    private var action = EditorInfo.IME_ACTION_NONE
    private var sensitive = true
    private var raw = false
    private var cursor = -1
    private var undo: Deletion? = null

    override fun onEvaluateFullscreenMode() = false

    override fun onCreateInputView(): View = KeyboardView(this, ::press).also {
        keyboard = it
        it.show(board)
    }

    override fun onStartInput(info: EditorInfo, restarting: Boolean) {
        super.onStartInput(info, restarting)
        undo = null
        val type = info.inputType
        val kind = type and TYPE_MASK_CLASS
        val variation = type and TYPE_MASK_VARIATION
        val numeric = kind == TYPE_CLASS_NUMBER || kind == TYPE_CLASS_PHONE || kind == TYPE_CLASS_DATETIME
        raw = kind == TYPE_NULL
        sensitive = kind != TYPE_CLASS_TEXT || variation in listOf(
            TYPE_TEXT_VARIATION_PASSWORD, TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            TYPE_TEXT_VARIATION_WEB_PASSWORD,
        ) || info.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING != 0
        capsMode = when {
            sensitive -> 0
            variation in listOf(TYPE_TEXT_VARIATION_URI, TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS, TYPE_TEXT_VARIATION_FILTER) -> 0
            type and TYPE_TEXT_FLAG_CAP_CHARACTERS != 0 -> TYPE_TEXT_FLAG_CAP_CHARACTERS
            type and TYPE_TEXT_FLAG_CAP_WORDS != 0 -> TYPE_TEXT_FLAG_CAP_WORDS
            else -> TYPE_TEXT_FLAG_CAP_SENTENCES
        }
        action = if (info.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION != 0) {
            EditorInfo.IME_ACTION_NONE
        } else info.imeOptions and EditorInfo.IME_MASK_ACTION
        val enter = when (action) {
            EditorInfo.IME_ACTION_SEARCH -> "Search"
            EditorInfo.IME_ACTION_NEXT -> "Next"
            EditorInfo.IME_ACTION_PREVIOUS -> "Prev"
            EditorInfo.IME_ACTION_GO -> "Go"
            EditorInfo.IME_ACTION_DONE, EditorInfo.IME_ACTION_SEND -> "Done"
            else -> "↵"
        }
        cursor = minOf(info.initialSelStart, info.initialSelEnd)
        board = Board(
            page = if (numeric) Page.Numbers else Page.Letters,
            capital = capsMode != 0 && (cursor == 0 || info.initialCapsMode and capsMode != 0),
            enter = enter, switcher = true,
        )
        keyboard?.show(board)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        undo = null
        board = board.copy(canUndo = false)
        keyboard?.show(board)
        super.onFinishInputView(finishingInput)
    }

    override fun onFinishInput() {
        undo = null
        super.onFinishInput()
    }

    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int, newSelStart: Int, newSelEnd: Int,
        candidatesStart: Int, candidatesEnd: Int,
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        if (newSelStart == cursor && newSelEnd == cursor) return
        cursor = minOf(newSelStart, newSelEnd)
        undo = null
        board = board.copy(capital = autoCapital(), canUndo = false)
        keyboard?.show(board)
    }

    private fun autoCapital(): Boolean = capsMode != 0 &&
        (cursor == 0 || currentInputConnection?.getCursorCapsMode(capsMode) == capsMode)

    private fun press(key: String): Board {
        val input = currentInputConnection ?: return board
        when (key) {
            "Shift" -> board = board.copy(capital = !board.capital)
            "123" -> board = board.copy(page = Page.Numbers)
            "More" -> board = board.copy(page = Page.More)
            "ABC" -> board = board.copy(page = Page.Letters)
            "Switch" -> getSystemService(InputMethodManager::class.java).showInputMethodPicker()
            "←", "→" -> {
                undo = null
                cursor = -1
                sendDownUpKeyEvents(if (key == "←") KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT)
            }
            "Delete" -> {
                undo = delete(input)
                cursor = undo?.position ?: -1
                board = board.copy(capital = autoCapital())
            }
            "Undo" -> {
                val deleted = undo
                undo = null
                if (deleted != null && snapshot(input) == deleted.expected) insert(input, deleted.text)
            }
            "↵" -> {
                undo = null
                when (action) {
                    // Leave sending to the messaging app.
                    EditorInfo.IME_ACTION_SEND -> requestHideSelf(0)
                    EditorInfo.IME_ACTION_NONE, EditorInfo.IME_ACTION_UNSPECIFIED -> {
                        if (raw) sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER) else insert(input, "\n")
                    }
                    else -> input.performEditorAction(action)
                }
            }
            else -> insert(input, if (key == "Space") " " else board.label(key))
        }
        board = board.copy(canUndo = undo != null)
        return board
    }

    private fun insert(input: InputConnection, value: String) {
        undo = null
        if (raw) {
            for (c in value) sendKeyChar(c)
        } else if (!input.commitText(value, 1)) return
        if (cursor >= 0) cursor += value.length
        // Avoid a synchronous trip to the editor for every ordinary letter.
        val capital = when {
            capsMode == 0 -> false
            capsMode == TYPE_TEXT_FLAG_CAP_CHARACTERS -> true
            value.last().isWhitespace() -> autoCapital()
            else -> false
        }
        board = board.copy(capital = capital)
    }

    // Retain one deletion and a short context only while the same field stays active.
    private data class Snapshot(val position: Int, val before: String, val after: String)
    private data class Deletion(val text: String, val expected: Snapshot) {
        val position get() = expected.position
    }

    private fun snapshot(input: InputConnection): Snapshot? {
        if (sensitive || Build.VERSION.SDK_INT < 31) return null
        val context = input.getSurroundingText(64, 12, 0) ?: return null
        val at = context.selectionStart
        if (at != context.selectionEnd || context.offset < 0 || at !in 0..context.text.length) return null
        val text = context.text.toString()
        return Snapshot(context.offset + at, text.take(at), text.drop(at))
    }

    private fun delete(input: InputConnection): Deletion? {
        val old = snapshot(input)
        if (old == null || old.before.isEmpty()) {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
            return null
        }
        val boundaries = BreakIterator.getCharacterInstance()
        boundaries.setText(old.before)
        val start = boundaries.preceding(old.before.length)
        if (start < 0 || (start == 0 && old.position > old.before.length)) {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
            return null
        }
        val removed = old.before.substring(start)
        if (!input.deleteSurroundingText(removed.length, 0)) return null
        val now = snapshot(input) ?: return null
        if (now.position != old.position - removed.length || now.after != old.after ||
            !now.before.endsWith(old.before.take(start))) return null
        return Deletion(removed, now)
    }
}
