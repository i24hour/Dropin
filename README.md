# DropPin 3.1 for Android 13+

Install over version 2 or 3.0. Open DropPin, grant all photos and enable the DropPin keyboard. Leave Gboard enabled. Open the desired chat field and use the keyboard selector in Android’s navigation bar or the optional floating button. Select DropPin. Confirm the screenshot and tap Insert image. DropPin requests a return to the previous keyboard after a positive commitContent result. Use Back to typing or the Android keyboard switcher to return manually.

The floating shortcut requires Accessibility. This version removes the accessibility input method flag and needs no Accessibility service for keyboard insertion. Disable the service in Settings if you only want the keyboard. Holding the floating button until the drag shadow appears lets you drag the latest matching screenshot without preview. Some devices restrict the picker shortcut or drag and drop.

## Privacy and compatibility

Keyboards have sensitive access to the active editor. This keyboard checks editor metadata and MIME support and does not request surrounding text. Full photo access permits reading the entire library. DropPin searches MediaStore for screenshot-like filenames and folders, which may miss or misidentify a file. Check the preview before insertion. The app uses an image URI with temporary read access. It has no network permission, clipboard access code or Send action. Receiving apps determine whether and how to process images. A positive response does not guarantee a visible attachment. If needed, use the chat’s + menu and Photos.

## Testing

Run python3 tests/lookup.py for SQLite fixture checks. Build with JDK 17, SDK 35 and ./gradlew assembleDebug. The test APK uses SDK 35 command line tools and the previous local signing key. Your local key may differ.

On device, take a screenshot, copy a test phrase, then use the DropPin keyboard in the intended chat. Verify the image appears, the draft is unsent, the previous keyboard returns and Paste still inserts the phrase. Try an unsupported field, denied photo permission, and a second screenshot using preview refresh. System or keyboard screenshot-copy settings may separately modify your clipboard.

### 3.1 shortcut check

With Gboard active, tap the tab. A separate focused dialog requests the keyboard list. If DropPin is disabled, the dialog offers keyboard settings. Dismissing the picker should return to the existing chat. Tap the composer again if needed. On devices where the list stays closed, use Return to chat and the system keyboard icon. This change addresses picker invocation only. Test editor compatibility separately by selecting DropPin via the system selector.
