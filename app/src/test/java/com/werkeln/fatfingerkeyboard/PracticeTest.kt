package com.werkeln.fatfingerkeyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PracticeTest {
    @Test fun bothLayoutsHaveEveryLetterOnce() {
        for (layout in Layout.entries) {
            val keys = layout.rows.joinToString("")
            assertEquals(('A'..'Z').toList(), keys.filter(Char::isLetter).toList().sorted())
            assertTrue(keys.containsAllOf("',.?"))
        }
        assertTrue(symbols.joinToString("").containsAllOf("0123456789@£!"))
    }

    private fun String.containsAllOf(chars: String) = chars.all { it in this }

    @Test fun fixesEarlierTypoWithoutLosingSuffix() {
        var state = Practice(draft = Draft("See you at fivw pm"))
        repeat(3) { state = state.press("←") }
        state = state.press("Delete").press("E")
        assertEquals(Draft("See you at five pm", 15), state.draft)
        assertFalse(state.board.enabled("Undo"))
    }

    @Test fun undoRestoresOnlyLastDeletion() {
        val example = Practice(draft = Draft("See you at fivw"))
        val deleted = example.press("Delete")
        assertEquals(example.draft, deleted.press("Undo").draft)
        assertEquals(deleted.draft, deleted.press("Delete").press("Undo").draft)
        assertFalse(deleted.press("←").board.enabled("Undo"))
        assertFalse(deleted.press("Undo").board.enabled("Undo"))
    }

    @Test fun staysInsideDraftAndUsesOneShotShift() {
        var state = Practice()
        for (key in listOf("←", "→", "Delete", "Undo")) assertEquals(state, state.press(key))
        for (key in listOf("Shift", "A", "Shift", "B", "C", ".", "Space", "D", "↵", "E")) {
            state = state.press(key)
        }
        assertEquals("aBc. D\nE", state.draft.text)
        assertEquals(state, state.press("→"))
    }

    @Test fun switchesKeepDraftAndCursor() {
        val start = Practice().press("A").press("B").press("←")
        val numbers = start.copy(layout = Layout.Standard).press("123")
        assertEquals(start.draft, numbers.draft)
        assertFalse(numbers.board.enabled("Shift"))
        assertEquals(Draft("A4b", 2), numbers.press("4").press("ABC").draft)
    }

    @Test fun labelsMatchEveryLetterBeforeAndAfterShift() {
        for (layout in Layout.entries) {
            var state = Practice(layout)
            for (key in listOf("A", "B", "Shift", "C", "D", ".", "Space", "E")) {
                if (key.length == 1) {
                    assertEquals(state.board.label(key), state.press(key).draft.text.takeLast(1))
                }
                state = state.press(key)
            }
            assertEquals("AbCd. E", state.draft.text)
            assertEquals("f", state.board.label("F"))
            assertEquals("Shift", state.board.label("Shift"))
        }
    }

    @Test fun symbolPagesCoverPrintableAsciiAndReturnToLetters() {
        val start = Practice().press("T")
        val digits = start.press("123")
        val more = digits.press("More")
        val symbols = (digits.board.rows + more.board.rows).joinToString("")
        assertTrue(('!'..'~').filterNot(Char::isLetter).all { it in symbols })
        assertEquals(start, more.press("ABC"))
    }
}
