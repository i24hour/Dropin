# DropPin

## What we’re building

DropPin is an Android 13+ prototype that aims to let you **tap a small floating button to attach your latest screenshot to the chat you’re already in.**

Imagine you’re asking ChatGPT about an error. You copy the error message, take a screenshot, and return to the conversation. With Gboard still open, you tap DropPin once. The screenshot should appear in your draft, ready for review. You can still paste the error message and decide when to send.

We started with drag and drop between apps. The goal evolved into a shortcut that finds the latest saved screenshot automatically, so you can skip the gallery, Share menu, and keyboard switch. It should work in ChatGPT and other compatible chat apps while leaving normal text copy and paste alone.

## What version 4.0 does today

**One tap attaches the screenshot while your usual keyboard stays open.** Android only lets the active keyboard insert images. When you tap the floating button, DropPin's accessibility service makes the DropPin keyboard active for a moment, inserts the latest screenshot, and switches back. You never see the keyboard chooser, and your clipboard is untouched.

The receiving app decides whether to accept the image. We tested the full flow on an Android 14 emulator with the included [test chat app](tests/chat). **ChatGPT, Claude and Gboard on a real phone are still unverified.**

## Try it

1. Build the app below or download the [4.0 test APK](builds/DropPin-4.0.apk). Only install builds you trust. If you have version 3.1 or earlier, uninstall it first because 4.0 uses a different signing key.
2. Open DropPin and allow full photo access.
3. Tap **Turn on floating button** and enable DropPin in Accessibility. If Android says “Restricted setting”, open **App info** from DropPin, tap ⋮, choose **Allow restricted settings**, then try again.
4. Take a screenshot and wait for it to save. Tap the message box in your chat, then tap the floating button.
5. Verify the attachment before sending.

Drag the button to move it. Hold it until the drag shadow appears to drag the latest screenshot into an app that accepts drops. Turn off DropPin in Accessibility to remove it. The button is part of the screen, so it also appears in your screenshots.

You can still select the DropPin keyboard yourself to see a preview before you tap **Insert image**.

## If the chat stays empty

- **“This box doesn’t accept images from keyboards.”** The app doesn't support this kind of insertion. Use its attachment menu and choose Photos.
- **“Couldn’t reach the message box.”** Tap the message box so the cursor is in it, then tap DropPin again.
- **“The chat didn’t confirm the image.”** A slow chat may still add it, so wait a moment and check the draft before trying again.
- **The wrong screenshot was added.** Wait for the image to finish saving and check full photo access. Filename and folder conventions vary by device.

See the [device test plan](docs/DEVICE-TESTS.md) for checks with a copied text phrase, denied permissions and multiple screenshots.

## Build and test

Use JDK 17, Android SDK platform 35, the Android build tools and Python 3. Set `ANDROID_HOME` or configure the SDK in Android Studio. The project includes the Gradle 8.9 wrapper.

```sh
./gradlew assembleDebug
python3 tests/lookup.py
(cd builds && sha256sum -c SHA256SUMS)
```

On Windows use `gradlew.bat`. The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Locally generated keys may differ from the test builds. Android requires matching keys for upgrades. Uninstalling an earlier build clears its settings.

Install `tests/chat/build/outputs/apk/debug/testchat-debug.apk` to try DropPin against boxes that accept images, refuse them, or hold passwords. If DropPin works there but not in your chat, that chat probably refuses keyboard images.

The SQLite test checks screenshot selection against local fixtures. It does not exercise Android permissions, device keyboards, or receiving apps.

## Code map

| File | Responsibility |
| --- | --- |
| [Main.java](app/src/main/java/app/droppin/Main.java) | Setup and permission status |
| [Latest.java](app/src/main/java/app/droppin/Latest.java) | MediaStore lookup by folder, filename and date added |
| [ShotKeyboard.java](app/src/main/java/app/droppin/ShotKeyboard.java) | One-tap insertion, manual preview, MIME checks and temporary read grant |
| [Tab.java](app/src/main/java/app/droppin/Tab.java) | Floating button, keyboard handoff, messages and cross-app drag |
| [Chat.java](tests/chat/src/main/java/app/droppin/testchat/Chat.java) | Stand-in chat for testing |

## Privacy

Full photo access permits reading the entire library. The app looks for screenshot-like names and folders. Check the draft before sending to avoid sharing the wrong image. Keyboards can access sensitive input. The keyboard and accessibility service check the active box's type, app name and image support without requesting your text. The service can switch keyboards but does not request the window hierarchy. Version 4.0 has no internet permission, clipboard access code or automatic Send action. The receiving app controls what happens to an inserted image.

## Version archive

Git tags preserve the four original source snapshots. The [build archive](builds/) contains the test APKs and [SHA-256 checksums](builds/SHA256SUMS). The private signing key for versions 1.0 to 3.1 is excluded. Version 4.0 is signed with a debug key.

| Tag | Experiment | Result |
| --- | --- | --- |
| v1.0 | Share a selected photo to a movable overlay | Required manual selection and support for drops |
| v2.0 | Copy the latest screenshot and request Paste | Replaced copied text and failed to attach in the observed chat |
| v3.0 | Keyboard insertion and optional floating chooser | Android could ignore the unfocused chooser request |
| v3.1 | Open the chooser from a focused dialog | Built and signed, awaiting device confirmation |
| 4.0 (untagged) | One tap, with an automatic keyboard switch and return | Works in the emulator test chat, awaiting real chat apps |
