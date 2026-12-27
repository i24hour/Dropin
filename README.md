# DropPin 2 · Android 13 and newer

Install as an update to DropPin 1. Open DropPin and grant full photo access. In Android Accessibility settings choose DropPin under Downloaded apps or Installed apps. Android may restrict this for sideloaded APKs. Review the system warning before enabling. The old display-over-apps permission is no longer used.

Take a screenshot and let it finish saving. Focus a message field, then tap the small green floating image button. Drag to move, hold to disable. Verify the attachment before sending. If the field ignores Paste, try the keyboard clipboard or the chat’s image picker. DropPin cannot confirm a paste succeeded. It never sends messages.

## Access and limitations

The accessibility service creates a non-focusable overlay and uses the Android 13 accessibility input method alongside your regular keyboard. Input access is powerful and can expose typed information. DropPin checks editor metadata, requests Paste, and does not request the window hierarchy, read chat text or log keystrokes. It has no internet permission. Disable it from Accessibility settings at any time.

Full image permission exposes the whole photo library. On tap the app queries Android MediaStore for the most recently added saved image matching common screenshot folder or filename prefixes. Unrecognized names, imports and unfinished saves may produce an older or incorrect result. The image URI replaces clipboard contents and can be accessed by apps with clipboard access. No separate copy is stored. Version 2 replaces the previous drag and share workflow.

## Verification

Run python3 tests/lookup.py for SQLite selection tests. Build with JDK 17 and SDK 35 using ./gradlew assembleDebug. The provided APK uses SDK 35 command-line build tools with the original test signing key. A local build with a different key requires removing the existing installation.

On a device, check permission denial, moving and disabling the tab, pasting two successive distinct screenshots, opening the keyboard with no field focused, and pasting into an editor without image support. Confirm the draft remains unsent.
