package com.thomaswcode.fatfingerkeyboard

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
        assertFalse(state.enabled("Undo"))
    }

    @Test fun undoRestoresOnlyLastDeletion() {
        val example = Practice(draft = Draft("See you at fivw"))
        val deleted = example.press("Delete")
        assertEquals(example.draft, deleted.press("Undo").draft)
        assertEquals(deleted.draft, deleted.press("Delete").press("Undo").draft)
        assertFalse(deleted.press("←").enabled("Undo"))
        assertFalse(deleted.press("Undo").enabled("Undo"))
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
        assertFalse(numbers.enabled("Shift"))
        assertEquals(Draft("A4b", 2), numbers.press("4").press("ABC").draft)
    }
}
