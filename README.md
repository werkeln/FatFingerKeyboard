# Big Keys

Compare two one-tap QWERTY layouts on an Android phone. The app is a practice pad. It leaves the system keyboard alone. There is no network permission, message sending or saved typing history.

## Try it

- Open **Big Keys**. Tap **Stacked** for two blocks of five keys across. Tap **Standard** for familiar rows. Switching keeps the draft and cursor.
- Type a short message. Slide to another key before lifting your finger to change the letter. Slide off the keyboard to cancel.
- Use **123** for numbers and symbols. **ABC** returns to letters. Shift changes the next letter. The keys always show capitals.
- Use the arrows to move the cursor. **Delete** removes one character. **Undo** restores the last deletion until you move the cursor or edit again.

The [trial plan](PLAN.md) includes suggested messages and a way to compare the two layouts. The system keyboard is a future step.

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
adb -s SERIAL shell am start -n com.thomaswcode.fatfingerkeyboard/.MainActivity
```
