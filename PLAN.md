# One-tap keyboard for the Doro 8200

Try stacked QWERTY in a practice screen first. Keep Gboard available throughout. The deciding test is whether the person typing can find letters and fix errors independently.

## What the keyboard needs to do

- Work upright with one tap per letter. Keep the familiar QWERTY letter groups. Avoid alphabetical order.
- Make letters easy to spot even when the user has to search for them.
- Reduce neighbouring-key mistakes. Make corrections possible without tapping between two tiny letters.
- Start with UK English. Confirm the apps and punctuation the user needs during the trial.

## Fit on the phone

The Doro runs Android 13 with Gboard. Android reports a 720 × 1560 pixel display, a density override of 340 dpi and a font scale of 1.15. The current portrait configuration reports 338 × 659 dp. A dp is Android's unit for sizing controls.

| Layout | Letter columns | Tap area per letter | Estimated keyboard height |
| --- | ---: | ---: | ---: |
| Stacked QWERTY | 5 | 67.6 × 52 dp | 431 dp |
| Familiar QWERTY | Up to 10 | 33.8 × 64 dp | 392 dp |

These are design calculations using the full width. Tappable cells meet at their edges. The visible key faces sit inside them. Android [recommends at least 48 × 48 dp](https://support.google.com/accessibility/android/answer/7101858?hl=en) per target. Only the stacked letter cells meet both dimensions here.

Stacking leaves about 228 dp above the keys before app controls and any extra insets. Check the actual space in each app. Keep the current line and the app's send button visible.

## First layout to try

Read the upper block as the left hand of a laptop keyboard. The right hand sits below it.

```text
   ←      →      Undo     Delete

   Q      W      E      R      T
   A      S      D      F      G
   Z      X      C      V      '

   Y      U      I      O      P
   H      J      K      L      ?
   B      N      M      ,      .

  123    Shift      Space      ↵
```

- Use a wider gap and a subtle tint to distinguish the two blocks. Keep every letter in a fixed position.
- Start with bold 25 sp letters, about 29 dp at the current font scale. Check actual rendering on the phone. Use clear boundaries and strong contrast in both themes.
- Keep capitals on the keys like a laptop. Type lowercase by default. Highlight Shift for one capital. Start sentences with a capital in ordinary prose.
- Highlight the pressed key immediately. Commit once on release. Allow a slide to the intended key before release. Cancel if the finger leaves the board. No timed gestures or repeat on hold.
- Keep 123, ABC, Space and the editing controls in consistent places. Include digits, common symbols, @ and £. Give numeric fields a number pad.
- Leave sending to the app in chat fields. Keep Delete well away from any action that submits text.

## Fixing a mistake

- **Last letter** — For “See you at fivw”, tap Delete, then E. The result is “See you at five”.
- **Earlier letter** — For “fivw pm”, tap ← three times to sit just after W. Tap Delete and E. The suffix stays intact.
- **Deleted too much** — Undo restores the most recent deletion immediately. Clear it after another edit, a cursor move or a field change. Disable it whenever the app's current text or selection cannot be verified.
- **Reading the cursor** — Show a large practice message with a thick cursor. If the app's own text is too small, trial a magnified line around the cursor above the keys. Check the lost screen space before keeping it.

## Trial before replacing Gboard

1. Use a local practice screen. Leave the default keyboard alone. Use invented messages and send nothing.
2. Start with Gboard. Give each proposed layout a short warm-up. Explain the two blocks once. Let the user type unaided after that.
3. Try “See you at five”, “I'm on my way.” and “Tea at 4?” on each layout. Swap the order of the two designs on a second pass.
4. Give the user the two seeded mistakes above. Ask them to fix each and recover one accidental deletion. Avoid pointing to the controls.
5. Count wrong letters on the first tap, searches that need help and corrections completed unaided. Ask which layout feels easiest. Record counts only.

Prefer stacked QWERTY if it reduces mis-hits, both corrections work unaided and finding letters feels acceptable. Keep conventional QWERTY if moving between blocks makes finding keys harder. If neither improves on Gboard, keep Gboard and revisit the layout before building a system keyboard.

## Android implementation after the trial

1. Build the practice screen and reusable key layout in Kotlin. Test touch boundaries, cancellation, long presses, Shift, symbols, cursor movement and Undo.
2. Connect the chosen layout to an Android [InputMethodService](https://developer.android.com/develop/ui/views/touch-and-input/creating-input-method). Use [InputConnection](https://developer.android.com/reference/android/view/inputmethod/InputConnection) to edit the current field. Respect selections and field actions. Test emoji and accented characters as single visible units.
3. Keep typing offline. Omit internet permission, analytics, saved keystrokes, learning and automatic word replacement. Hold at most one deletion in memory. Disable previews and Undo in password and PIN fields. Never read those fields for corrections.
4. Check the preferred messaging app, a browser search, a multi-line note, number fields and a dummy password. Check keyboard switching, screen fit, font scaling and the settings shortcut back to Gboard.
5. Let the user enable the keyboard and practise switching back. Keep Gboard installed. Choose a default only after the phone trial.
