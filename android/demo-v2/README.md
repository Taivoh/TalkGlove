# TalkGlove Android app (demo-v2)

The TalkGlove companion app. It replaces the earlier simulator-only demo (`android/demo-v1`, removed in Dec 2026; still in git history). A prebuilt debug APK is at [`app-debug.apk`](app-debug.apk).

Kotlin, Jetpack Compose, Coroutines, `minSdk = 26`. Open this folder (`android/demo-v2`) in Android Studio.

## Modules

| Module | Kind | What it holds |
|---|---|---|
| `:tg1` | Pure Kotlin/JVM | TG1 wire format (`Tg1Protocol`), frame model, strict parser, flex envelope, link diagnostics (rate, lost/bad/out-of-order frames, 10-minute drop test), and the built-in TG1 simulator. No Android code, so it is fully unit-tested on the JVM. |
| `:app` | Android | `data/`: the `GloveSource` interface (raw TG1 lines as a `Flow`), `SimulatorSource`, `GloveRepository` (parses every line, owns the diagnostics, shares good frames) and `CalibrationStore`. `tts/`: text-to-speech. `ui/`: Compose screens and ViewModels. |
| `:classifier` | Pure Kotlin/JVM | Per-finger flat/fist calibration, nearest-shape matching with the `tools/recognize.py` reject path, IMU motion rules for YES / HELLO / CLEAR, and a stability filter. Depends on `:tg1` only. |

The simulator and the HC-05 link both produce raw text lines, so every frame goes through the same parser and diagnostics.

## The TG1 contract

`TG1,sequence,uptime_ms,thumb_adc,index_adc,middle_adc,ring_adc,little_adc,ax_mg,ay_mg,az_mg,gx_mdps,gy_mdps,gz_mdps`

- 14 fields, CR+LF, one line every 50 ms (20 Hz), 38,400 baud 8N1 over HC-05 SPP. Worst-case line is about 100 bytes, under the 192-byte budget.
- Flex counts on the 5 V ratiometric rail: counts = V / 5 x 1023. Flat is about 293. The valid envelope is 72-384. **Bending lowers the count.**
- Accel in milli-g (MPU6050 at +-4 g), gyro in milli-deg/s (+-500 deg/s).

`tg1/src/main/kotlin/com/talkglove/tg1/Tg1Protocol.kt` is the single source of truth, and `Tg1ParserTest` pins it. Any change to the firmware format must change both.

## Screens

The app has a bottom bar with **Translate**, **Talk**, **Monitor**, **Review** and **Calibrate**, each with an icon; the active tab sits in a teal pill. The top bar shows the screen's title, who is wearing the glove (profile pill) and the source (Simulator / HC-05 / recording) with a status dot: green for a live glove, amber for the simulator or a recording.

**Look (v0.9.0):** Dark Slate + Signal Teal. Background `#0B0F14`, cards `#141B23`, raised `#1C2632`, borders `#263240`, text `#F1F5F9`, muted `#9BA8B7`, accent `#2DD4BF` (on-accent `#06231F`), warning `#F59E0B`, error `#F87171`. Plus Jakarta Sans for text, JetBrains Mono for live numbers (both SIL OFL, see `app/FONT_LICENSES.txt`). Tokens live in `ui/theme/Theme.kt` (`Tg`), shared pieces in `ui/common/Kit.kt`, line icons in `ui/common/TgIcons.kt`.

- **Monitor** (Milestone 1): live flex bars with the 72-384 band and the 293 flat line, IMU values, and link stats (rate, lost, bad, out-of-order, resets, out-of-envelope frames, longest gap). It also has the 10-minute drop test (12,000 frames at 20 Hz) and, under **Simulation only**, fault injection for the simulator (2 % drops, 1 % corrupt lines).
- **Translate** (Milestones 2 and 5): the accepted sign in large type with a thin hold bar filling under it, and the live 3D hand. Signs build a sentence (letters run together into a word); Speak is the main button, Done and Undo sit beside it, Clear is a small ✕ in the sentence card. Finished sentences stay in an Earlier list. The expand button puts the sentence full screen for the listener. **Show why** opens under the hand: the reason for a rejection, the match distance and margin, every finger against the closest shape, and the IMU against the nod and wave thresholds. The gear in the top bar opens the settings sheet: speech after each sign, the whole sentence or off; finishing after a pause of 2 to 5 s; and gesture shortcuts. The CLEAR gesture throws the sentence away.
- **Talk** (Milestone 5): a two-way conversation. Signed sentences (right, teal) and the hearing person's speech (left, slate; Android speech recognition with live partial text) appear in one thread in large type. The mic button sits in the bottom thumb zone, and Listen can start by itself after each signed sentence.
- **Review** (Milestone 5): a timeline of the last 10 minutes of any source, or a labelled CSV, with flex and gyro graphs, the committed signs, play and scrub, and for CSVs, takes the recognizer missed in red with jumps between them.
- **Welcome, log in and sign-up**: on first launch, Welcome offers **Get started** (sign up) or **Log in** (pick an existing profile on this phone). Sign-up, also reached from "New person…", is four steps with a progress bar and Back: a name (a profile on this phone, no account; names are capitalised), connect the glove or simulator, calibrate (a ghost guide hand beside your own, which lights up teal while recording), then three practice signs (5, A, L). The main button sits at the bottom of every step.
- **Profiles** (Milestone 5): each person keeps their own calibration; switch, add, rename or remove from the top-bar chip.
- **Calibrate** (Milestones 2 and 5): a **guided session** asks for every sign twice in a random order, records it and shows per-sign accuracy for this person on the phone. Calibration is flat hand, then fist, 2 s each after a countdown. Per-finger counts are checked (each finger must drop at least 40 counts) and saved. Labelled 2 s recordings export as CSV in the `tools/collect.py` layout, including the calibration runs as `CAL_FLAT` and `CAL_FIST`.
- With the simulator, Translate and Calibrate have a pose picker to hold any of the 15 signs. Calibration poses the simulated hand by itself.

## Connecting the glove (HC-05)

1. Pair the HC-05 in Android **Settings → Bluetooth**. The PIN is usually 1234. The firmware spec renames it to `TalkGlove`.
2. In the app, tap the source chip in the top bar and choose **HC-05 glove…**, or use **Connect glove**. The dialog takes you through each step in turn: the Nearby devices permission (Android 12+), turning Bluetooth on, then picking the paired device. Names containing HC-05 or TalkGlove are listed first.
3. The app opens an RFCOMM socket with the SPP UUID `00001101-0000-1000-8000-00805F9B34FB`. It tries a secure socket first, then an insecure one, which some HC-05 firmware needs. The 38,400 baud rate is set on the module (`AT+UART=38400,0,0`). The phone side of SPP has no baud rate.
4. If the link drops, the app retries after 1, 2, 4 and 8 s, and then every 8 s, until you disconnect. The Monitor shows the status and the last error.

The app never scans, so it asks for neither `BLUETOOTH_SCAN` nor location. Bluetooth is not a required feature, so the app still installs on emulators and runs the simulator.

## Recognition

1. Bend per finger is measured in sensor resistance, not raw counts: each count is turned back into the flex sensor's ohms through the 10 k divider, then scaled so flat is 0 and fist is 1, clamped, averaged over 5 frames. The divider is not linear (a half-bent finger reads about three quarters of the way down in counts), and on firmware streams from the virtual glove this lifts accuracy from about 82 % to 97 %.
2. Nearest S/H/B shape by L1 distance, as in `tools/recognize.py`: reject above 1.0 or with a margin under 0.3. A plain fist (BBBBB) is added as a shape.
3. Motion over the last 1 s of IMU data. Gyro values are measured as spread around their mean, so an un-zeroed gyro offset is ignored. A dominant gyro axis means NOD (x) or WAVE (z). Other gyro activity, or accelerometer movement on any axis with the steady part (gravity) taken out, means MOVING. A trigger on the magnitude |a| was tried and dropped: a push at right angles to gravity hardly changes |a|, and the virtual glove missed every HELLO with it. The axes are settings in `MotionConfig`, because the IMU mounting is not fixed yet.
4. Open hand (index to little straight, whatever the thumb): WAVE gives CLEAR, other motion gives HELLO, and still gives B or 5 by thumb. Fist: NOD gives YES, still gives A.
5. A sign must hold 300 ms to count, or 700 ms for still B, 5, A and for HELLO, so that motion signs and the slower CLEAR wave have time to show. Motion signs commit in a median of 0.6 to 1.0 s, inside the 1.4 s budget. Each sign is committed once, and repeating it needs a break in between.

## Milestones

1. **Skeleton, simulator, Raw Sensor Monitor.** Done.
2. **Calibration with CSV export, `:classifier`, Live Translate with TTS.** Done, on the simulator.
3. **HC-05 over Bluetooth Classic RFCOMM.** Done in the app: `BLUETOOTH_CONNECT`, a picker for paired devices, and automatic reconnect. Still to verify on real hardware.
4. **Tuning.** Hardware-free part done: a simulated-wearer accuracy report, a CSV evaluator for real recordings, CSV replay in the app, and review fixes (gyro offset, orientation-proof movement trigger, glitch-proof drop counter), and a virtual glove that runs the real firmware. Tuning on the real glove waits for hardware.
5. **Demo features.** Sentence builder, why view, per-person profiles, guided session with an on-phone accuracy report, Talk mode and the Review timeline. Done on the simulator.
6. **Hardware-later features, built early.** A live 3D hand on Translate (finger bends, tilt from the accelerometer assuming the IMU pod lies flat on the back of the hand), custom signs (record a still shape on Calibrate and give it a word; read only when clearly nearer than any built-in shape), and gesture shortcuts (hold a sign 2 s to finish, speak, undo or clear; holding A finishes by default). All three need re-checking on the real glove.

## Accuracy report

```
./gradlew :classifier:evaluate                                   # 30 simulated wearers x 5 reps of all 15 signs
./gradlew :classifier:evaluate --args="../../data/session1.csv"   # real recordings (collect.py or the app's CSV export)
```

It prints a confusion matrix, per-sign accuracy, median time to commit, and the at-risk pairs (B / 5 / HELLO / CLEAR, A / YES, L / D). Simulated wearers vary in sensor flat/fist counts across the whole envelope, finger sloppiness, gyro offset, motion strength, axis crosstalk, and how quickly they start a motion. Current result: **94.8 %** overall. The weak spot is L vs D (they differ only by a half-bent thumb), which the reject path turns into UNKNOWN instead of a wrong word. `EvaluationTest` keeps this from regressing.

For real recordings, each user needs `CAL_FLAT` and `CAL_FIST` rows. The Calibrate screen adds them automatically.

## Virtual glove

`simulation/host` runs the real firmware on a simulated Nano, flex dividers and MPU6050 (see its README). `FirmwareSamplesTest` checks its recorded streams through this app's parser and recognizer, so firmware and app can't drift apart. `tools/virtual_glove.py` plays a stream into a Windows incoming Bluetooth COM port, so the phone connects to the PC as if it were the HC-05.

## Replay

**Replay a recording (CSV)…** in the source chip plays an exported CSV back as if the glove were live, looping at 20 Hz. It's useful for demos and for checking a recording session on the phone.

## Build and test

```
./gradlew :tg1:test :classifier:test   # protocol, parser, diagnostics, simulator, recognition tests
./gradlew :app:assembleDebug   # debug APK in app/build/outputs/apk/debug/
```

Toolchain: AGP 9.5 (built-in Kotlin), Kotlin 2.5.0, Gradle 9.6.0, JDK 17+, compileSdk 37.
