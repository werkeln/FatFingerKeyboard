# Big Keys

Big Keys provides two QWERTY layouts for Android and a practice pad for comparing them. The keyboard has no internet permission, advertising or saved typing history.

## Use it in other apps

1. Open Android's on-screen keyboard settings. Enable **Big Keys** alongside your usual keyboard.
2. Tap a text field and choose **Big Keys** in the keyboard picker.
3. Open **Big Keys** and tap **Stacked** or **Paired**. The tick shows the saved layout. It applies to the practice pad and the next time Big Keys opens in another app.
4. To change back to another keyboard, tap **123**, **More**, then **Switch**. Choose your usual keyboard. Android's keyboard picker also works.

Letters show the case that will be typed. Tap **Caps** once to change case for the next letter. Tap it twice within 400 ms to lock uppercase. The key shows underlined **CAPS** until you tap it once to unlock.

The keyboard uses the field type to choose initial capitals and a starting page. Numeric fields open with digits. In chat fields marked Send, **Done** hides the keyboard and leaves sending to the app.

Keys share a 200 ms cooldown. **Delete** works immediately and starts no cooldown. Each tap deletes once. A second Caps tap to lock uppercase can also bypass the wait. Ignored taps do not extend it. The layout tabs and colour switch share the practice keyboard's cooldown.

Tap **Undo** once per character to restore up to 32 consecutive deletions. For example, deleting **t**, **a**, then **c** from “cat” leaves an empty field. Three taps on **Undo** restore “c”, “ca”, then “cat”. Typing new text or moving the cursor clears the history.

The system keyboard keeps deleted characters and a short piece of nearby text in memory. It clears them when the keyboard closes or the field changes. Undo requires Android 12 or newer and an editor that supplies verifiable cursor context. It is unavailable in password, PIN and private fields. The practice pad handles its own undo.

## Change Stacked colours

Open **Big Keys** and select **Stacked**. **Alternate row colours** is on by default. Turn it off for one shade per half. All three lower rows use the darker blue from the alternating palette.

The app saves the Stacked colour setting separately. Paired keeps its own colours.

## Try it

- Open **Big Keys**. **Stacked** is the initial default. The upper rows hold the left half of QWERTY. The lower rows hold the right half.
- Tap **Paired** to read each QWERTY row across two lines. The second line has a blue tint and punctuation has a purple tint.
- Switching layouts keeps the draft and cursor.
- Type a short message. Slide to another key before lifting your finger to change the letter. Slide off the keyboard to cancel.
- Use **123** for numbers and symbols. **More** shows extra symbols. **ABC** returns to letters.
- Use the arrows to move the cursor. **Delete** removes one character. Each tap on **Undo** restores one character.

The [trial plan](PLAN.md) includes suggested messages and a way to compare the two layouts.

## Build and test

Install JDK 17 and Android Studio. In the SDK Manager, install Android SDK Platform 36, Build Tools 36.0.0 and Platform Tools. Set `JAVA_HOME` to the JDK and `ANDROID_HOME` to the SDK. Add the SDK's `platform-tools` folder to PATH. The wrapper downloads Gradle 9.3.1 and resolves the Kotlin, Compose and JUnit dependencies.

From PowerShell in this directory, run the following commands.

```powershell
./gradlew compileDebugUnitTestKotlin
./gradlew testDebugUnitTest --tests "*PracticeTest*"
./gradlew assembleDebug lintDebug
./gradlew --stop
```

For a first installation, enable USB debugging and authorise the computer on the intended phone. Run `adb devices -l` and substitute the correct serial for `SERIAL` below. Back up any existing installation before updating.

```powershell
adb -s SERIAL install -r app/build/outputs/apk/debug/app-debug.apk
adb -s SERIAL shell am start -n com.werkeln.fatfingerkeyboard/.MainActivity
```
