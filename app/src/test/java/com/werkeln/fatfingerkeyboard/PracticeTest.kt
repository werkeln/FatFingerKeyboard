package com.werkeln.fatfingerkeyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PracticeTest {
    @Test fun allLayoutsHaveEveryLetterOnce() {
        for (layout in Layout.entries) {
            val keys = layout.rows.joinToString("")
            assertEquals(('A'..'Z').toList(), keys.filter(Char::isLetter).toList().sorted())
            assertTrue(keys.containsAllOf("',.?"))
        }
        assertTrue(symbols.joinToString("").containsAllOf("0123456789@£!"))
    }

    @Test fun turningOffAlternationUsesTheDarkerBlueAcrossTheLowerHalfOnlyOnStacked() {
        for (dark in listOf(false, true)) {
            val top = if (dark) 0xFF3A495C else 0xFFFFFFFF
            val board = Board()
            val bottom = board.rowColor(3, dark, alternateRows = true)
            assertEquals(if (dark) 0xFF183A61 else 0xFFA9CDFF, bottom)
            val halves = board.rows.indices.map { board.rowColor(it, dark, alternateRows = false) }
            assertEquals(listOf(top, top, top, bottom, bottom, bottom), halves)
            for (other in listOf(Board(layout = Layout.Paired), Board(page = Page.Numbers), Board(page = Page.More))) {
                for (row in other.rows.indices) {
                    assertEquals(other.rowColor(row, dark, true), other.rowColor(row, dark, false))
                }
            }
        }
    }

    @Test fun stackedIsTheSystemAndPracticeDefault() {
        assertEquals(listOf(Layout.Stacked, Layout.Paired), Layout.entries.toList())
        assertEquals(Layout.Stacked, Board(switcher = true).layout)
        assertEquals(Layout.Stacked, Practice().board.layout)
        assertEquals(listOf("QWERT", "ASDFG", "ZXCV'", "YUIOP", "HJKL?", "BNM,."), Layout.Stacked.rows)
    }

    @Test fun savedLayoutRestoresEitherChoiceAndFallsBackToStacked() {
        for (layout in Layout.entries) {
            val saved = Layout.fromSetting(layout.name)
            assertEquals(layout, saved)
            assertEquals(Practice(layout = saved).board.rows, Board(layout = saved, switcher = true).rows)
        }
        assertEquals(Layout.Stacked, Layout.fromSetting(null))
        assertEquals(Layout.Stacked, Layout.fromSetting("unknown"))
    }

    @Test fun stackedAlternatesShadesAndKeepsTheHalvesDistinct() {
        for (dark in listOf(false, true)) {
            val board = Board()
            val colors = board.rows.indices.map { board.rowColor(it, dark) }
            assertEquals(4, colors.distinct().size)
            assertEquals(colors[0], colors[2])
            assertEquals(colors[3], colors[5])
            val paired = board.copy(layout = Layout.Paired)
            val pair = listOf(paired.rowColor(0, dark), paired.rowColor(1, dark))
            assertEquals(2, pair.distinct().size)
            assertEquals(pair + pair + pair, paired.rows.indices.map { paired.rowColor(it, dark) })
            val numbers = board.copy(page = Page.Numbers)
            assertEquals(1, numbers.rows.indices.map { numbers.rowColor(it, dark) }.distinct().size)
        }
    }

    @Test fun pairedWrapsEachQwertyRowIntoTwoFiveKeyRows() {
        val rows = Layout.Paired.rows
        assertEquals(listOf("QWERT", "YUIOP", "ASDFG", "HJKL'", "ZXCVB", "NM,.?"), rows)
        val paired = Practice(layout = Layout.Paired).press("F").press("J").press("?")
        assertEquals("Fj?", paired.draft.text)
        assertEquals(symbols, paired.press("123").board.rows)
        assertEquals(paired, paired.press("123").press("ABC"))
    }

    private fun String.containsAllOf(chars: String) = chars.all { it in this }

    @Test fun fixesEarlierTypoWithoutLosingSuffix() {
        var state = Practice(draft = Draft("See you at fivw pm"))
        repeat(3) { state = state.press("←") }
        state = state.press("Delete").press("E")
        assertEquals(Draft("See you at five pm", 15), state.draft)
        assertFalse(state.board.enabled("Undo"))
    }

    @Test fun undoRestoresOneCharacterPerTap() {
        val example = Practice(draft = Draft("See you at fivw"))
        val deleted = example.press("Delete")
        assertEquals(example.draft, deleted.press("Undo").draft)
        assertEquals(deleted.draft, deleted.press("Delete").press("Undo").draft)
        assertEquals(example.draft, deleted.press("Delete").press("Undo").press("Undo").draft)
        assertFalse(deleted.press("←").board.enabled("Undo"))
        assertFalse(deleted.press("Undo").board.enabled("Undo"))
    }

    @Test fun undoPreservesSuffixAndClearsOnTypingOrMoving() {
        val original = Practice(draft = Draft("Tea time", 3))
        val empty = original.press("Delete").press("Delete").press("Delete").press("Delete")
        assertEquals(Draft(" time", 0), empty.draft)
        val first = empty.press("Undo")
        assertEquals(Draft("T time", 1), first.draft)
        assertEquals(original, first.press("Undo").press("Undo"))
        assertFalse(first.press("→").board.enabled("Undo"))
        assertFalse(first.press("Space").board.enabled("Undo"))
        assertEquals(original, first.press("Delete").press("Undo").press("Undo").press("Undo"))
    }

    @Test fun historyKeepsOnlyTheMostRecentDeletions() {
        val text = "x".repeat(UNDO_LIMIT) + "last"
        var state = Practice(draft = Draft(text))
        repeat(text.length) { state = state.press("Delete") }
        repeat(UNDO_LIMIT + 1) { state = state.press("Undo") }
        assertEquals(text.take(UNDO_LIMIT), state.draft.text)
        assertFalse(state.board.canUndo)
    }

    @Test fun editorUndoRechecksContextAndRestoresWholeCharacters() {
        val prefix = "w".repeat(BEFORE_LIMIT)
        fun at(tail: String) = Snapshot(prefix.length + tail.length, (prefix + tail).takeLast(BEFORE_LIMIT), " end")
        val emoji = "👋🏽"
        val one = Deletions.record(null, at(emoji + "a"), "a", at(emoji))
        val two = checkNotNull(Deletions.record(one, at(emoji), emoji, at("")))
        val restored = mutableListOf<String>()
        val last = checkNotNull(two.restore(at(""), restored::add))
        assertEquals(at(emoji), last.expected)
        assertEquals(null, last.restore(at(emoji), restored::add))
        assertEquals(listOf(emoji, "a"), restored)
        assertEquals(null, two.restore(at("")) { false })
        assertEquals(null, two.restore(null) { error("Missing context") })
        assertEquals(null, two.restore(at("").copy(after = "changed")) { error("Stale suffix") })
        assertEquals(null, two.restore(at("").copy(position = 2)) { error("Stale cursor") })
    }

    @Test fun unrelatedDeletionStartsFreshHistory() {
        val one = Deletions.record(null, Snapshot(2, "ab", ""), "b", Snapshot(1, "a", ""))
        val now = Snapshot(0, "", "")
        val next = checkNotNull(Deletions.record(one, Snapshot(1, "c", ""), "c", now))
        val restored = mutableListOf<String>()
        assertEquals(null, next.restore(now, restored::add))
        assertEquals(listOf("c"), restored)
        assertEquals(null, Deletions.record(one, Snapshot(1, "c", ""), "c", now.copy(after = "x")))
    }

    @Test fun cooldownRejectsRepeatsAndOtherKeysWithoutExtendingTheWait() {
        val cooldown = PressCooldown()
        var state = Practice()
        fun tap(key: String, time: Long) {
            if (cooldown.accept(time, key)) state = state.press(key)
        }
        tap("A", 0)
        tap("A", 40)
        tap("B", 100)
        tap("Space", 199)
        assertEquals("A", state.draft.text)
        tap("B", 200)
        assertEquals("Ab", state.draft.text)
        assertFalse(cooldown.ready(399))
        assertTrue(cooldown.ready(400))
    }

    @Test fun cooldownSurvivesPageChangesAndCaps() {
        val cooldown = PressCooldown()
        var state = Practice()
        fun tap(key: String, time: Long) {
            if (cooldown.accept(time, key)) state = state.press(key)
        }
        tap("123", 500)
        tap("1", 540)
        tap("ABC", 700)
        tap("Space", 820)
        tap("Caps", 900)
        tap("A", 1050)
        tap("B", 1100)
        assertEquals("b", state.draft.text)
    }

    @Test fun deleteWorksDuringCooldownAndDoesNotStartOrExtendOne() {
        val cooldown = PressCooldown()
        assertTrue(cooldown.accept(100, "Caps"))
        assertTrue(cooldown.ready(101, "Delete"))
        assertTrue(cooldown.accept(102, "Delete"))
        assertFalse(cooldown.secondCaps(105))
        assertTrue(cooldown.accept(130, "Delete"))
        assertFalse(cooldown.accept(299, "A"))
        assertTrue(cooldown.accept(300, "A"))
        assertTrue(cooldown.accept(580, "Delete"))
        assertTrue(cooldown.accept(581, "B"))
    }

    @Test fun secondCapsTapCanBypassTheCooldown() {
        val cooldown = PressCooldown()
        assertTrue(cooldown.accept(100, "Caps"))
        assertFalse(cooldown.accept(150))
        assertTrue(cooldown.secondCaps(190))
        assertTrue(cooldown.accept(190, "Caps"))
        assertFalse(cooldown.secondCaps(200))
        assertFalse(cooldown.accept(210))
        assertTrue(cooldown.accept(500, "Caps"))
        assertTrue(cooldown.secondCaps(900))
        assertFalse(cooldown.secondCaps(901))
        assertTrue(cooldown.accept(1000, "Caps"))
        assertTrue(cooldown.accept(1200))
        assertFalse(cooldown.secondCaps(1250))
    }

    @Test fun lockedCapsSurvivesLettersSpacesSymbolsAndEditsUntilTappedAgain() {
        for (layout in Layout.entries) {
            var state = Practice(layout).press("Caps").press("CapsLock")
            for (key in listOf("A", "B", "Space", "123", "4", "ABC", "C", "Delete", "Undo")) {
                state = state.press(key)
                assertTrue(state.board.capsLocked)
            }
            assertEquals("AB 4C", state.draft.text)
            assertEquals("CAPS", state.board.label("Caps"))
            state = state.press("Caps").press("D")
            assertFalse(state.board.capsLocked)
            assertEquals("AB 4Cd", state.draft.text)
        }
    }

    @Test fun staysInsideDraftAndUsesOneShotCaps() {
        var state = Practice()
        for (key in listOf("←", "→", "Delete", "Undo")) assertEquals(state, state.press(key))
        for (key in listOf("Caps", "A", "Caps", "B", "C", ".", "Space", "D", "↵", "E")) {
            state = state.press(key)
        }
        assertEquals("aBc. D\nE", state.draft.text)
        assertEquals(state, state.press("→"))
    }

    @Test fun switchesKeepDraftAndCursor() {
        val start = Practice().press("A").press("B").press("←")
        val numbers = start.copy(layout = Layout.Paired).press("123")
        assertEquals(start.draft, numbers.draft)
        assertFalse(numbers.board.enabled("Caps"))
        assertEquals(Draft("A4b", 2), numbers.press("4").press("ABC").draft)
    }

    @Test fun labelsMatchEveryLetterBeforeAndAfterCaps() {
        for (layout in Layout.entries) {
            var state = Practice(layout)
            for (key in listOf("A", "B", "Caps", "C", "D", ".", "Space", "E")) {
                if (key.length == 1) {
                    assertEquals(state.board.label(key), state.press(key).draft.text.takeLast(1))
                }
                state = state.press(key)
            }
            assertEquals("AbCd. E", state.draft.text)
            assertEquals("f", state.board.label("F"))
            assertEquals("Caps", state.board.label("Caps"))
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
