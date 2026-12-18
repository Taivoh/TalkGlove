# TalkGlove Android app (demo-v2)

The new TalkGlove companion app, built from scratch. `android/demo-v1` is kept unchanged as a reference archive.

Kotlin, Jetpack Compose, Coroutines, `minSdk = 26`. Open this folder (`android/demo-v2`) in Android Studio.

## Modules

| Module | Kind | What it holds |
|---|---|---|
| `:tg1` | Pure Kotlin/JVM | TG1 wire format (`Tg1Protocol`), frame model, strict parser, flex envelope, link diagnostics (rate, lost/bad/out-of-order frames, 10-minute drop test), and the built-in TG1 simulator. No Android code, so it is fully unit-tested on the JVM. |
| `:app` | Android | `data/`: the `GloveSource` interface (raw TG1 lines as a `Flow`), `SimulatorSource`, and `GloveRepository`, which parses every line and owns the diagnostics. `ui/`: Compose screens and ViewModels. |
| `:classifier` | Pure Kotlin/JVM | Milestone 2. Per-finger flat/fist calibration, sign recognition with a reject path. |

The simulator and the HC-05 link both produce raw text lines, so every frame goes through the same parser and diagnostics.

## The TG1 contract

`TG1,sequence,uptime_ms,thumb_adc,index_adc,middle_adc,ring_adc,little_adc,ax_mg,ay_mg,az_mg,gx_mdps,gy_mdps,gz_mdps`

- 14 fields, CR+LF, one line every 50 ms (20 Hz), 38,400 baud 8N1 over HC-05 SPP. Worst-case line is about 100 bytes, under the 192-byte budget.
- Flex counts on the 5 V ratiometric rail: counts = V / 5 x 1023. Flat is about 293. The valid envelope is 72-384. **Bending lowers the count.**
- Accel in milli-g (MPU6050 at +-4 g), gyro in milli-deg/s (+-500 deg/s).

`tg1/src/main/kotlin/com/talkglove/tg1/Tg1Protocol.kt` is the single source of truth, and `Tg1ParserTest` pins it. Any change to the firmware format must change both.

## Screens

The app has a bottom bar with **Translate**, **Monitor** and **Calibrate**. The source chip in the top bar (Simulator / HC-05) is always visible.

- **Monitor** (Milestone 1): live flex bars with the 72-384 band and the 293 flat line, IMU values, and link stats (rate, lost, bad, out-of-order, resets, out-of-envelope frames, longest gap). It also has the 10-minute drop test (12,000 frames at 20 Hz) and simulator fault injection (2 % drops, 1 % corrupt lines).
- **Translate** and **Calibrate**: placeholders until Milestone 2.

## Milestones

1. **Skeleton, simulator, Raw Sensor Monitor.** (This one.)
2. Calibration with CSV export, `:classifier`, Live Translate with TTS. All on the simulator.
3. HC-05 over Bluetooth Classic RFCOMM: `BLUETOOTH_CONNECT`, a picker for paired devices, reconnect. Needs the firmware switched to SoftwareSerial at 38,400.
4. Tuning on the real glove (B / 5 / HELLO, A / YES) and demo polish.

## Build and test

```
./gradlew :tg1:test            # protocol, parser, diagnostics, simulator tests
./gradlew :app:assembleDebug   # debug APK in app/build/outputs/apk/debug/
```

Toolchain: AGP 9.5 (built-in Kotlin), Kotlin 2.5.0, Gradle 9.6.0, JDK 17+, compileSdk 37.
