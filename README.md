# DropPin

## What we’re building

DropPin is an Android 13+ prototype that aims to let you **tap a small floating button to attach your latest screenshot to the chat you’re already in.**

Imagine you’re asking ChatGPT about an error. You copy the error message, take a screenshot, and return to the conversation. With Gboard still open, you tap DropPin once. The screenshot should appear in your draft, ready for review. You can still paste the error message and decide when to send.

We started with drag and drop between apps. The goal evolved into a shortcut that finds the latest saved screenshot automatically, so you can skip the gallery, Share menu, and keyboard switch. It should work in ChatGPT and other compatible chat apps while leaving normal text copy and paste alone.

## What version 3.1 does today

**One-tap attachment with Gboard still open remains unfinished.** The floating button requests Android’s keyboard chooser. You select DropPin, check the screenshot preview, and tap **Insert image**. DropPin asks the chat app to accept the image without writing to the clipboard. It then tries to switch back to your previous keyboard.

The receiving app decides whether to accept the image. We haven’t verified the 3.1 chooser fix or successful attachment in ChatGPT on a device.

## Try it

1. Build the app below or download the [3.1 test APK](builds/DropPin-3.1.apk). Only install builds you trust.
2. Open DropPin, allow full photo access, and enable the DropPin keyboard alongside your usual keyboard.
3. Take a screenshot and wait for it to save. Focus the message field and select DropPin from Android’s keyboard switcher.
4. Check the preview. Tap it to refresh or choose **Insert image**. Verify the attachment appears before sending. DropPin attempts to return to the previous keyboard.

The floating shortcut is optional. Enable DropPin in Android Accessibility settings to show it. Tap to choose a keyboard, drag to reposition, or hold until the drag shadow appears to drag the latest matching file without a preview. Disable the service to remove the shortcut.

## If the chat stays empty

- **Gboard stays open.** Try the system keyboard icon in the navigation bar. If DropPin is missing, enable it in keyboard settings.
- **Preview is wrong or empty.** Wait for the image to finish saving, check full photo access and refresh. Filename and folder conventions vary by device.
- **Insert is disabled or the attachment never appears.** The editor may omit image support or accept a request without displaying an attachment. Use the chat’s attachment menu and choose Photos.

See the [device test plan](docs/DEVICE-TESTS.md) for checks with a copied text phrase, denied permissions and multiple screenshots.

## Build and test

Use JDK 17, Android SDK platform 35, the Android build tools and Python 3. Set `ANDROID_HOME` or configure the SDK in Android Studio. The project includes the Gradle 8.9 wrapper.

```sh
./gradlew :app:assembleDebug
python3 tests/lookup.py
(cd builds && sha256sum -c SHA256SUMS)
```

On Windows use `gradlew.bat`. The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Locally generated keys may differ from the test builds. Android requires matching keys for upgrades. Uninstalling an earlier build clears its settings.

The SQLite test checks screenshot selection against local fixtures. It does not exercise Android permissions, device keyboards, or receiving apps.

## Code map

| File | Responsibility |
| --- | --- |
| [Main.java](app/src/main/java/app/droppin/Main.java) | Setup and permission status |
| [Latest.java](app/src/main/java/app/droppin/Latest.java) | MediaStore lookup by folder, filename and date added |
| [ShotKeyboard.java](app/src/main/java/app/droppin/ShotKeyboard.java) | Preview, MIME checks, temporary read grant and commitContent |
| [Tab.java](app/src/main/java/app/droppin/Tab.java) | Optional floating shortcut and cross-app drag |
| [Picker.java](app/src/main/java/app/droppin/Picker.java) | Focused keyboard chooser dialog |

## Privacy

Full photo access permits reading the entire library. The app looks for screenshot-like names and folders. Check the preview to avoid sharing the wrong image. Keyboards can access sensitive input. The current keyboard checks editor metadata without requesting surrounding text. The optional accessibility service does not request the window hierarchy. Version 3.1 has no internet permission, clipboard access code or automatic Send action. The receiving app controls what happens to an inserted image.

## Version archive

Git tags preserve the four original source snapshots. The [build archive](builds/) contains their signed test APKs and [SHA-256 checksums](builds/SHA256SUMS). The private signing key is excluded.

| Tag | Experiment | Result |
| --- | --- | --- |
| v1.0 | Share a selected photo to a movable overlay | Required manual selection and support for drops |
| v2.0 | Copy the latest screenshot and request Paste | Replaced copied text and failed to attach in the observed chat |
| v3.0 | Keyboard insertion and optional floating chooser | Android could ignore the unfocused chooser request |
| v3.1 | Open the chooser from a focused dialog | Built and signed, awaiting device confirmation |
