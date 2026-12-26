# One-tap keyboard for the Doro 8200

Stacked is the initial layout. The tick in Big Keys shows the layout saved for both the practice pad and typing in other apps. The deciding test is whether the person typing can find letters and fix errors independently.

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
| Paired QWERTY | 5 | 67.6 × 52 dp | 438 dp |

These are design calculations using the full width. Tappable cells meet at their edges. The visible key faces sit inside them. Android [recommends at least 48 × 48 dp](https://support.google.com/accessibility/android/answer/7101858?hl=en) per target. Both layouts meet those dimensions here.

Stacked leaves about 228 dp above the keys before app controls and any extra insets. Paired leaves about 221 dp. Check the actual space in each app. Keep the current line and the app's send button visible.

## Stacked QWERTY

Stacked places the left half of QWERTY above the right half. By default, green shades identify the top three rows and blue shades identify the bottom three. The rows alternate between lighter and darker shades across both halves.

Turn off **Alternate row colours** on the Stacked tab to use one colour for each half. The bottom three rows use the darker blue. This preference also applies to the keyboard in other apps. Paired keeps its own colours.

```text
   Q      W      E      R      T
   A      S      D      F      G
   Z      X      C      V      '

   Y      U      I      O      P
   H      J      K      L      ?
   B      N      M      ,      .
```

## Paired QWERTY

Each pair of lines follows one laptop row. Read the top line first, then the blue line below it.

```text
   ←      →      Undo     Delete

   Q      W      E      R      T
   Y      U      I      O      P

   A      S      D      F      G
   H      J      K      L      '

   Z      X      C      V      B
   N      M      ,      .      ?

  123    Caps       Space      ↵
```

- Gaps separate the pairs. Punctuation has a purple tint.
- Start with bold 25 sp letters, about 29 dp at the current font scale. Check actual rendering on the phone. Use clear boundaries and strong contrast in both themes.
- Show each letter in the case it will type. Highlight Caps when uppercase is active. A double tap within 400 ms locks uppercase. Underline CAPS until the next Caps tap unlocks it.
- Highlight the pressed key immediately. Commit once on release. Allow a slide to the intended key before release. Cancel if the finger leaves the board. Holding a key does not repeat it.
- Ignore new taps for 200 ms after an accepted press, except Delete and the second Caps tap that locks uppercase. Delete starts no cooldown.
- Keep 123, ABC, Space and the editing controls in consistent places. Include digits, common symbols, @ and £. Give numeric fields a number pad.
- Leave sending to the app in chat fields. Keep Delete well away from any action that submits text.

## Fixing a mistake

- **Last letter** — For “See you at fivw”, tap Delete, then E. The result is “See you at five”.
- **Earlier letter** — For “fivw pm”, tap ← three times to sit just after W. Tap Delete and E. The suffix stays intact.
- **Deleted too much** — Each tap on Undo restores one character, up to 32 consecutive deletions. Typing new text, moving the cursor or changing fields clears the history. The keyboard checks the cursor and nearby text before each restore.
- **Reading the cursor** — Show a large practice message with a thick cursor. If the app's own text is too small, trial a magnified line around the cursor above the keys. Check the lost screen space before keeping it.

## Trial before replacing Gboard

1. Use the practice pad. Remember the ticked layout so you can restore it afterwards. Use invented messages and send nothing.
2. Start with Gboard. Give each proposed layout a short warm-up. Explain the grouping once. Let the user type unaided after that.
3. Try “See you at five”, “I'm on my way.” and “Tea at 4?” on each layout. Reverse the order of the layouts on a second pass.
4. Type the two mistakes above. Ask the user to fix each and recover three accidental deletions. Avoid pointing to the controls.
5. Count wrong letters on the first tap, searches that need help and corrections completed unaided. Ask which layout feels easiest. Record counts only.

Compare how easily the user finds letters on Stacked and Paired. Check whether the user makes fewer mistakes and can correct both examples unaided. Keep Gboard available throughout.

## Android keyboard checks

1. Select each layout and check that the same layout appears in the practice pad and in another app. Test touch boundaries, cancellation, long presses, Caps, symbols, cursor movement and Undo.
2. Check the Android [InputMethodService](https://developer.android.com/develop/ui/views/touch-and-input/creating-input-method) with editors that expose different [InputConnection](https://developer.android.com/reference/android/view/inputmethod/InputConnection) features. Check selections and field actions. Test emoji and accented characters as single visible units.
3. Keep typing offline. Omit internet permission, analytics, saved keystrokes, learning and automatic word replacement. Hold at most 32 deletions in memory. Disable previews and Undo in password and PIN fields. Never read those fields for corrections.
4. Check the preferred messaging app, a browser search, a multi-line note, number fields and a dummy password. Check keyboard switching, screen fit, font scaling and the settings shortcut back to Gboard.
5. Let the user enable the keyboard and practise switching back. Keep Gboard installed. Choose a default only after the phone trial.
