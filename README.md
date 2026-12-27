# DropPin for Android 8+

Open DropPin and allow display over other apps in Settings. On some devices, locate DropPin in the list first. Return and choose an image, or share a screenshot to DropPin from Android's screenshot preview or gallery. The system screenshot preview itself is controlled by Android.

## Device checks

1. Deny overlay permission and confirm that the app still explains setup. Grant permission and choose a photo.
2. Open a destination app. Slide the Move handle to uncover the composer. Hold the image until its drag shadow appears and drop it. Verify the attachment preview before sending. Some screens hide overlays and some apps ignore image drops.
3. Cancel a drag and try Share. Choose a destination that accepts images. The destination may open a new conversation.
4. Test a second image and verify it replaces the first. Check dismissal with × and after ten minutes.

## Privacy

One image at a time, up to 50 MiB. No network permission or automatic screenshot monitoring. A private cached copy remains available for recipients after dismissal. Files older than 24 hours are removed on the next import. Clear app cache in Settings to remove copies sooner. The app grants temporary read access for sharing and drag and drop.

## Build

Use Android Studio with SDK 35 and JDK 17, or set ANDROID_HOME and run ./gradlew assembleDebug. The supplied test APK was built directly with SDK 35 build tools and a local test key. A rebuild with a different signing key requires uninstalling the previous APK first.
