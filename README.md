# Leaflauncher and CarInfo

This Android Studio project contains a car-oriented launcher and the separate CarInfo app. CarInfo reads telemetry from the LeafTimer device through BLE advertisements.

## Apps and modules

### `mobile` – Leaflauncher

A launcher for an Android device in a car. It shows the date and time, shortcuts for map and audio apps, and eight configurable app slots. Tap an empty slot or open the app picker to choose from installed apps. Selections are saved locally on the device.

The activity is registered both as a regular launcher app and as a possible home screen (`HOME`). It is designed for landscape orientation.

### `carinfo` – CarInfo

A standalone Android app with its own app icon featuring a 2012 Nissan Leaf in Red Pearl. The app scans for BLE advertisements from LeafTimer without connecting to the device. Scanning starts when the app opens and can be stopped or started with the button at the bottom of the screen.

When a valid packet is received, the app displays:

- Battery SoC, SoH, and battery type (ZE0, AZE0, or ZE1)
- Battery power in kW, calculated as battery voltage × battery current / 1000
- The timer's SoC target

The app shows its scan status and reports when the advertisement is no longer detected. Bluetooth permissions must be granted. Android 12 and later use the Bluetooth Scan and Connect permissions; older Android versions use location permission for BLE scanning.

#### LeafTimer BLE format

CarInfo reads Service Data with the private 16-bit UUID `0xFFF0`. The packet must be 13 bytes long and have version `1` in byte 0. Integers are little-endian, and current is signed using two's complement.

| Byte(s) | Contents | Used by CarInfo |
| --- | --- | --- |
| 0 | Packet version | Validates version 1 |
| 1 | Status flags | Ignored in the current display |
| 2 | Battery SoC, percent | Displayed |
| 3 | Battery SoH, percent | Displayed |
| 4–5 | HV voltage, volts | Used to calculate battery power |
| 6–7 | HV current, signed tenths of an amp | Used to calculate battery power |
| 8 | Battery type: 0 ZE0, 1 AZE0, 2 ZE1 | Displayed |
| 9–10 | Temperatures | Ignored |
| 11 | Timer SoC target, percent | Displayed |
| 12 | Climate set temperature | Ignored |

### `shared` – Android for Cars scaffold

Contains a basic Android for Cars service and screen included with the launcher app. It currently displays a simple placeholder screen.

## Build the APKs

Run these commands from the project directory with the Android SDK installed:

```bash
./gradlew :mobile:assembleDebug
./gradlew :carinfo:assembleDebug
```

The APK files are created at:

- `mobile/build/outputs/apk/debug/mobile-debug.apk`
- `carinfo/build/outputs/apk/debug/carinfo-debug.apk`

CarInfo requires Android 10 (API 29) or later and a device with BLE support. To see live data, LeafTimer must be running and broadcasting within BLE range.
