# FlipClock

A landscape Material You / MIUIX glass flip-clock dock for Android, with battery, wireless-charging auto-open, media metadata/controls, Bluetooth HID media keys, and a lightweight Windows helper for PC media info.

![Landscape](flipclock-android/screenshots/app-main-release.png)

## Repository layout

| Directory | Contents |
|---|---|
| `flipclock-android/` | Android app (Kotlin + Jetpack Compose, minSdk 28, targetSdk 36) |
| `flipclock-helper/` | Windows tray helper (C# / .NET 8, SMTC + WebSocket) |
| `flipclock-survey/` | Feasibility research, design docs, interactive prototype, screenshots |
| `flipclock-review/` | Multi-agent code/UI/helper review reports and fix closure |

## Android app

- Landscape dock: two flip-clock cards + media card; portrait: stacked clocks + horizontal media card.
- Material You dark palettes, frosted glass, aurora background.
- Battery pill, wireless-charging auto-open foreground service.
- Real phone media metadata/art via notification-listener access; local fallback.
- Bluetooth HID Consumer Control media keys for PC.
- Optional Windows-helper WebSocket connection for PC title/artist/progress and commands.

Installable test build: [`flipclock-android/FlipClock-0.1.0-release.apk`](flipclock-android/FlipClock-0.1.0-release.apk) (debug keystore, not Play-ready).

Build:

```powershell
cd flipclock-android
.\gradlew.bat assembleDebug
```

See [`flipclock-android/README.md`](flipclock-android/README.md) for permissions, notification access, HID pairing and helper connection.

## Windows helper

`flipclock-helper/FlipClockHelper.exe` is a tray-only .NET 8 app. It reads the current Windows media session through SMTC and serves JSON over a local WebSocket; it requires the .NET 8 Desktop Runtime x64.

See [`flipclock-helper/README.md`](flipclock-helper/README.md) for the protocol, pairing code, firewall notes and security boundaries.

## Status

MVP. The APK is debug-signed; Google Play policy for notification access / overlay / cleartext WebSocket is not finalized. HID behavior varies by OEM (MIUI/HyperOS may restrict third-party HID).
