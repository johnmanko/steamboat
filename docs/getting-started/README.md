# Getting started

[Back to the guide](../README.md)

Steamboat needs to be the app that receives texts, and it needs permission to see contacts and post notifications. Until that is done, the inbox shows a setup banner instead of waiting quietly.

## Finish setting up texts

The banner title is **Finish setting up texts**. The explanation under it is that Steamboat needs messages, contacts, and notifications so threads stay linked to people and you can reply from the notification shade.

**Allow access** opens the system permission prompts. Steamboat asks for contacts and, on Android 13 and later, notifications. SMS itself is not granted by that button. SMS is granted by making Steamboat the default SMS app.

**Use Steamboat for SMS** opens the system role prompt. Accept it. New texts, and replies typed on a notification, are delivered only to the default SMS app. The banner also says that directly: notification quick reply and new incoming texts go to the default SMS app.

If you installed the APK from a file, Android can hold the SMS permission back until restricted settings are allowed. Those steps are in the [project README](../../README.md#sideloading). The permission names and what each one is for are in [Permissions](../../README.md#permissions).

## What the phone already has

Pull the inbox down to refresh. Steamboat reads the SMS history already on the phone and the contacts that have phone numbers. A conversation appears for each thread it finds. Names and photos come from Contacts. A number with no contact uses 👤 and the formatted number as the title.

Location is separate. The 📍 button asks for location the first time you share where you are, and you can turn that button off in Settings. Steamboat does not ask for location during the first setup banner.

## Exact alarms

Send later needs an exact alarm so the message leaves at the minute you chose. On Android 12 and later that is its own permission, separate from SMS. Steamboat declares `SCHEDULE_EXACT_ALARM` and does not ask for it on the setup banner. The first time you confirm a schedule, if exact alarms are not allowed, Steamboat opens the system screen for this app. On Android 11 and earlier the permission is already granted. Without it, the system may defer the alarm.

## After setup

The banner leaves once the permissions are granted and Steamboat is the SMS app. The inbox is the home screen. ➕ starts a new message. ⚙️ opens Settings. 🔍 is search.

A brand-new install with no history shows **No conversations yet**, and a line that tells you a text will show up here once you send or receive one, and that Steamboat has to be the SMS app to get new messages and reply from notifications.

The pictures in the rest of this guide were taken after that setup, on a phone that already had conversations.
