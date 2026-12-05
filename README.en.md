# Canon Bluetooth Remote (CanonRemote)

[简体中文](README.md) | English

> This software is entirely AI-generated.

An Android app that emulates the Canon **BR-E1** remote over Bluetooth Low Energy (BLE) to remotely control focus, shutter, self-timer and interval shooting (time-lapse) on Canon cameras.

The protocol is based on the following reverse-engineering efforts:

- [pklaus/canoremote](https://github.com/pklaus/canoremote) (Python, based on bleak, tested on an EOS 200D)
- [ids1024/cannon-bluetooth-remote](https://github.com/ids1024/cannon-bluetooth-remote) and
  [Ian Douglas Scott's protocol reverse-engineering article](https://iandouglasscott.com/2018/07/04/canon-dslr-bluetooth-remote-protocol/)
- [iebyt/cbremote](https://github.com/iebyt/cbremote) (Android implementation reference)

## Supported cameras

All Canon models that support BR-E1 Bluetooth remote control, for example:
EOS R / RP / R5 / R6 / Ra, 6D Mark II, 77D, 800D, 850D, 200D, M50, M200,
PowerShot G7 X Mark III, G5 X Mark II, etc. (the original author verified on an EOS 200D).

## Bluetooth protocol at a glance

| Item | Value |
| --- | --- |
| Remote service | `00050000-0000-1000-0000-d8492fffa821` |
| Pairing characteristic | `00050002-0000-1000-0000-d8492fffa821`, write `[0x03] + remote name (ASCII)` |
| Event characteristic | `00050003-0000-1000-0000-d8492fffa821`, write a 1-byte command (Write Without Response) |
| Command byte | mode bits (bit2-3) \| key bits (bit4-7) |
| Press shutter | `0x8C` (immediate mode + shutter key) |
| Release shutter | `0x0C` (immediate mode, i.e. release all keys) |
| Press focus | `0x4C`, release `0x0C` |
| Video start/stop | press `0x88`, release `0x08` |

See `app/src/main/java/com/cannonremote/app/ble/CanonProtocol.kt` for details.

## Features

- **Connect camera**: tap the camera icon at the top left of the main screen to enter the connect
  screen; scanned cameras broadcasting the Canon service UUID are tagged "Canon". The paired device
  is remembered automatically and reconnected on the next launch; "Disconnect" and "Forget device"
  are supported.
- **Focus / shutter buttons**: holding sends the "press" command, releasing sends the "release"
  command (same as the real remote).
- **Self-timer**: automatically takes one shot after N seconds, with a countdown display.
- **Interval shooting**: takes the first shot immediately, then one shot every N seconds, up to
  M shots; shows progress and a countdown to the next shot.
- **Background / lock-screen operation**: self-timer and interval shooting run in a foreground
  service with an ongoing progress notification (shot x/M, next-shot countdown, progress bar) and a
  "stop shooting" quick action; a WakeLock keeps shooting alive while the screen is locked.
- How a **single shot** works: send the "press shutter" command → wait a configurable interval
  (default 150 ms, see Settings) → send the "release shutter" command.

## Camera setup before use

1. Camera menu: choose **Connect to wireless remote** → **Add a device to connect to** to enter pairing mode
2. Tap **Scan devices** on the app's connect screen, then pick your Canon camera from the list to pair and connect
3. When the camera's screen turns off, BLE goes to sleep: if connection fails or drops, wake the camera (half-press the shutter or light up the screen) and retry

## Build & install

Requirements: Android Studio (or JDK 17 + Android SDK 35), Gradle wrapper (already generated).

```bash
./gradlew :app:assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk
```

Just open the project in Android Studio. Minimum supported version is Android 8.0 (API 26).

## Project structure

```
app/src/main/java/com/cannonremote/app/
├── CanonRemoteApp.kt            # Application: holds the BLE manager, prefs, shooting scheduler
├── MainActivity.kt              # Main screen: connection state, AF/shutter, self-timer, interval
├── DeviceActivity.kt            # Connect screen: scan, pair, remember/forget devices
├── SettingsActivity.kt          # Settings: theme, language, shutter press→release interval, volume key mapping
├── ble/
│   ├── CanonProtocol.kt         # BR-E1 protocol constants and command bytes
│   └── CanonBleManager.kt       # Scan / connect / pair / serial write queue / auto-reconnect
├── data/AppPrefs.kt             # SharedPreferences: remembered device and shooting params
├── shooting/
│   ├── ShootingController.kt    # Self-timer and interval shooting scheduling
│   └── IntervalShootingService.kt # Shooting foreground service: background keep-alive + progress notification
└── ui/                          # Permission utilities, theme, localization base class
```

## Background operation notes

Starting a self-timer/interval session automatically launches a foreground service
(`connectedDevice` type) with an ongoing notification; shooting continues while the screen is
locked or the app is in the background. Notes:

- On Android 13+, the notification permission is requested the first time shooting starts; denying
  it only affects the notification display, not the shooting itself.
- Some Chinese ROMs (MIUI/EMUI/ColorOS, etc.) require allowing "background run / auto start" or
  excluding the app from lock-screen cleanup in system settings, otherwise the foreground service
  may still be killed early.
- Swiping the app away manually (the "clean" action on some ROMs) cancels shooting along with it —
  that is system behavior.

## License

This project is released under the [Apache License 2.0](LICENSE). Third-party projects referenced
for the protocol: [ids1024/cannon-bluetooth-remote](https://github.com/ids1024/cannon-bluetooth-remote)
(MIT), [iebyt/cbremote](https://github.com/iebyt/cbremote) (Apache-2.0).
