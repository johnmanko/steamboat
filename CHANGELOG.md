# Changelog

## [1.1.0-rc1](https://github.com/johnmanko/steamboat/compare/v1.0.0-rc1...v1.1.0-rc1) (2026-12-12)


### Features

* add Winter Wonderland and Holly Jolly themes ([#81](https://github.com/johnmanko/steamboat/issues/81)) ([bc78fd3](https://github.com/johnmanko/steamboat/commit/bc78fd30f2e6ef09464e6003650111c6b6a4a22d))
* attach SMS reactions to the original message ([#72](https://github.com/johnmanko/steamboat/issues/72)) ([fc3a1df](https://github.com/johnmanko/steamboat/commit/fc3a1df4d9e8f8f8a8c70224d1f73d67e8336d17))
* choose gallery or camera for message photos ([#91](https://github.com/johnmanko/steamboat/issues/91)) ([746d952](https://github.com/johnmanko/steamboat/commit/746d9522649451f38bcbc81d8c04590afceae4d0))
* draw a theme watermark behind the app ([#80](https://github.com/johnmanko/steamboat/issues/80)) ([1cefe13](https://github.com/johnmanko/steamboat/commit/1cefe13c8831903a381cd075222a0f8b80db3872))
* match watermark pictures to the phone screen ([#82](https://github.com/johnmanko/steamboat/issues/82)) ([2c5f468](https://github.com/johnmanko/steamboat/commit/2c5f4682f63afa07ddda7f9078b811713a3fc6d9))
* settings menu enhancements ([#92](https://github.com/johnmanko/steamboat/issues/92)) ([7dd94ef](https://github.com/johnmanko/steamboat/commit/7dd94ef9fb5c98b0ded9c998dab578cfa9c5dd8c))
* size the reaction menu and react to captionless media ([#77](https://github.com/johnmanko/steamboat/issues/77)) ([710db87](https://github.com/johnmanko/steamboat/commit/710db879fdc7941e564dca0ac9b601da56b1cb43))
* stop recounting every thread on an incoming message ([#78](https://github.com/johnmanko/steamboat/issues/78)) ([2140772](https://github.com/johnmanko/steamboat/commit/21407722031b12737fc06c08135ea99944f56634))

## 1.0.0-rc1

First release candidate. Android 10 (API 29) and newer.

### Messaging

- Default SMS app, with the existing message history imported into the inbox.
- One-to-one and group threads, contact photos, and unread counts.
- Search across message text. Each match is its own row, newest first, with the term highlighted, and opens on that message.
- Photo and video attachments, inline previews, and a full-screen viewer. A photo, video, or group message is sent as MMS.
- Links in a message open in the browser.
- Location sharing. The map button inserts an OpenStreetMap or Google Maps link at the cursor.
- Quick replies on a new-message notification and in the composer. Saved phrases are 15 characters or less.
- Steamboat reads whether RCS is registered. A text is sent as SMS.

### Notifications

- App-wide choice of silent, sound, vibration, both, or the system default, with the system notification sound.
- Sound and vibration can be limited to part of the day, including a window that runs overnight.
- A conversation can override the app-wide choice. The icon after Messages shows the app-wide setting, and a custom thread shows its own icon in the inbox and under the name.
- Reply and mark-as-read actions on a notification.

### Themes

- Bundled palettes installed into a theme library, each drawn as a three-stop gradient.
- Text is taken from the palette so it stays readable. System follows the device theme.
- A theme whose framework version does not match the app stays hidden until it is updated.
- Steamboat is the theme on a new install. An upgrade keeps the saved theme unless that theme has been removed.

### Settings

- Quick replies, location, notifications, themes, and about.
- About links to the creator, the source repository, and the GPLv3 license.
