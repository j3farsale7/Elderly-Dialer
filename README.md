# Elderly Dialer

**See a face. Tap. Talk.**

Work on Elderly Dialer began in June 2026.

Elderly Dialer (Arabic: هاتف المسنين) is an Android phone app for elderly people, including those who cannot read. Contacts appear as large photo cards: tap a face to call, and adding a new person takes a photo, a name, a number and one Save button.

It was built for a grandmother who does not read. Its design choices (big faces instead of names, few words, fixed colours, settings tucked away) are deliberate.

## Features

- **Photo contact grid.** Large photo cards in 3 columns (2 in large mode). Tap to call, hold for 2 seconds to edit, with a vibration to confirm.
- **Smart sections.** Missed calls, Recent, Most called, then All contacts, each marked with an icon.
- **Missed calls without reading.** Round photos with a red ring and a badge showing how many times that person called (last 48 hours).
- **Big dial pad.** Keys sized to the screen so they never overflow, matching contacts shown as faces, dual-SIM picker by colour and number.
- **Simple call screen.** The caller's photo fills the screen, giant green Answer and red Decline buttons, four equal in-call buttons (Mute, Hold, Speaker, Keypad), and a fixed red End Call button. The screen turns off at the ear.
- **Easy contact creation.** Camera or gallery photo (rotated, cropped and resized automatically), duplicate-number warning, and confirmation before discarding or deleting.
- **Caregiver settings.** Theme, large grid, keypad sound and vibration, contact order, and modes: *Standard*, *Elderly* (2 columns, stronger vibration, a more deliberate press before calling) or custom modes.
- **English and Arabic,** with a mirrored right-to-left layout and Arabic-Indic digit input.
- **Private by design.** No internet use, no account, no analytics. Contacts are standard Android contacts and stay on the phone.

## Documentation

- [How the app works (marketing brief)](docs/MARKETING.md)

## Requirements

- Android 10 (API 29) or newer.
- The app must be set as the phone's **default phone app**, because it handles incoming and outgoing calls.
- Permissions: contacts, call log, phone calls, notifications and microphone (for calls).

## Building

Requirements: Android Studio (recent), JDK 17 or newer.

```bash
# Debug build
./gradlew :app:assembleDebug

# Release build (R8 shrinking enabled; sign it before installing)
./gradlew :app:assembleRelease
```

Or use **Build → Generate Signed App Bundle / APK** in Android Studio.

Debug builds scroll noticeably slower than release builds. Judge performance on a release build.

## Tech stack

Kotlin, Jetpack Compose (Material 3), Navigation Compose, Hilt, Room, DataStore, Coil, kotlinx.serialization, libphonenumber. Calls are handled through Android's `InCallService` / Telecom APIs.

## Project layout

```
app/src/main/java/com/example/elderlydialer/
├── config/        App defaults and settings modes
├── data/          Contacts, call log and settings repositories
├── di/            Hilt dependency injection modules
├── domain/        Models (Contact, MissedCall, ...)
├── telecom/       Call handling (InCallService, CallManager)
├── ui/
│   ├── components/   Design system: buttons, avatars, auto-sizing text, cards
│   ├── navigation/   Screens and transitions
│   ├── screens/      Contacts, dial pad, call, add/edit, settings
│   └── theme/        Colours, typography, shapes
└── util/          Photo processing, notifications, helpers
```

## License

Licensed under [Creative Commons Attribution-NonCommercial-ShareAlike 4.0 International](https://creativecommons.org/licenses/by-nc-sa/4.0/) (CC BY-NC-SA 4.0). See [LICENSE](LICENSE).

You may share and adapt this app for **non-commercial** purposes, as long as you give credit and release your changes under the same licence.
