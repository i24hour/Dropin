# DropPin 4.1 device tests

## Setup

Uninstall version 3.1 or earlier. Install DropPin 4.1 and, if you want a known-good target, the test chat from `tests/chat`. Allow all photos and turn on DropPin in Accessibility. Keep Gboard as your keyboard.

## One tap

1. Copy a text phrase.
2. Take a screenshot and wait for it to save.
3. Tap a message box so Gboard opens, then tap the floating button once.

Check that the latest screenshot appears in the draft, nothing is sent, Gboard returns in the same language, and Paste still inserts the phrase. System or keyboard screenshot-copy settings may separately change your clipboard.

| Situation | Expected |
| --- | --- |
| Box accepts images | Screenshot attached, usual keyboard returns |
| Second, newer screenshot | The newer one is attached |
| Text-only box | Message explains the box doesn't accept images, keyboard does not change |
| Compose box that accepts images | Screenshot attached, usual keyboard returns |
| Compose box that refuses images | Message says the app refused the image |
| Password box | Message says nothing was inserted |
| No box selected | Message asks you to tap the message box |
| Photo access denied | DropPin opens so you can allow it |
| DropPin already the active keyboard | Screenshot attached, DropPin stays active |
| DropPin keyboard, Insert image | Screenshot attached, previous keyboard returns |

## Results

Android 14 emulator, AOSP keyboard and the test chat: every row passed, and so did holding the button to drag. The emulator ran without hardware acceleration. An earlier 5 second limit expired in some runs because the emulator was overloaded, so DropPin now waits 10 seconds when a message box is active. With that limit, one tap attached the screenshot in 11 of 12 runs. The other run timed out while the screen was being recorded, showed the message and restored the usual keyboard. In some recorded runs the image arrived after Android's two second reply limit, so DropPin reported it as unconfirmed. The emulator's timing says nothing about a real phone.

The Compose rows were added for 4.1. The insertion code took the image into the accepting box in 6 of 6 runs. The refusal message appeared as expected. In some Compose runs the usual keyboard was selected again but stayed hidden until the box was tapped. It returned by itself on the real phone below.

On a real phone, version 4.0 reported an unconfirmed image in one chat app. Its message did not separate a refusal from a slow answer.

Still to test on a phone: ChatGPT, Claude, browser chats, Gboard, and manufacturer variants such as One UI.
