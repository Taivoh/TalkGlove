# TalkGlove 🧤🤟
**Smart Gloves ASL Translation System**  
*Ilia State University · School of Technology · CE490A Senior Design Project*

> **Project Status:** Design-Stage (Rev 2.4). No hardware has been assembled or tested yet, and no live HC-05 Bluetooth run has been made. The Nano sketch ([`firmware/talkglove_telemetry.ino`](firmware/talkglove_telemetry.ino)) streams TG1 at 20 Hz to the HC-05 on AltSoftSerial D8/D9 at 38,400 baud (USB 115,200 baud bench option); it compiles and runs on the virtual glove only. The Android app v0.9.0 ([`android/demo-v2`](android/demo-v2/)) has been tested only against simulated TG1 data and the virtual glove.
>
> **Firmware Compilation Status:** Compiles cleanly with 0 errors for Arduino Nano (ATmega328P) — 6,996 bytes Flash (22%), 615 bytes RAM (30%); not yet tested on hardware. (arduino-cli 1.3.1, arduino:avr 1.8.6, avr-gcc 7.3.0, AltSoftSerial 1.4; details in [FIRMWARE_SPEC.md](firmware/FIRMWARE_SPEC.md#6-compilation-status).)

<p align="center">
  <a href="https://appetize.io/app/b_r2vr4pmjpbyrz74zpvajdzp3py"><img src="https://img.shields.io/badge/%E2%96%B6%20Try%20the%20app%20online-Appetize-2DD4BF?style=for-the-badge&labelColor=0B0F14" alt="Try the app online on Appetize" height="44"></a>
</p>
<p align="center">
  <a href="https://appetize.io/app/b_r2vr4pmjpbyrz74zpvajdzp3py"><img src="docs/screenshots/app/03-translate.png" width="260" alt="TalkGlove app, tap to try it online"></a>
</p>
<p align="center">
  <b>Runs the real Android app in your browser, no install needed.</b> Tap the button or the phone to start.<br>
  <a href="android/demo-v2/app-debug.apk"><img src="https://img.shields.io/badge/Download%20APK-v0.9.0-1C2632?style=flat-square&labelColor=0B0F14" alt="Download APK"></a>
  <a href="https://htmlpreview.github.io/?https://github.com/Taivoh/TalkGlove/blob/main/simulation/web-preview/index.html"><img src="https://img.shields.io/badge/Quick%20browser%20preview-live-1C2632?style=flat-square&labelColor=0B0F14" alt="Quick browser preview"></a>
</p>

---


## Latest Deliverables (Available Now)

- **[Android App v0.9.0 (app-debug.apk)](android/demo-v2/app-debug.apk)** — Download & install on Android 8.0 or newer. New dark slate + teal design. Built-in glove simulator and HC-05 Bluetooth link, 15-sign recognizer with UNKNOWN reject, sentence builder, Text-to-Speech, two-way Talk mode with speech-to-text, per-person profiles with a guided sign-up and calibration, live 3D hand, custom signs, gesture shortcuts, session Review timeline and CSV recorder.
- **[▶ Try the app online (Appetize)](https://appetize.io/app/b_r2vr4pmjpbyrz74zpvajdzp3py)** — The real v0.9.0 APK running on a virtual Android phone in your browser. Nothing to install; sessions are time-limited.
- **[Android App Source Code (android/demo-v2/)](android/demo-v2/)** — Kotlin + Jetpack Compose project (`:tg1` protocol, `:classifier` recognizer, `:app` UI). Open `android/demo-v2` in Android Studio; see its [README](android/demo-v2/README.md).
- **[Browser Preview — open it live](https://htmlpreview.github.io/?https://github.com/Taivoh/TalkGlove/blob/main/simulation/web-preview/index.html)** — The same app screens in a browser, driven by a simulated glove. Runs straight from GitHub, nothing to download. Source: [simulation/web-preview/index.html](simulation/web-preview/index.html).
- **[3D Display Model: wrist box, open it live](https://htmlpreview.github.io/?https://github.com/Taivoh/TalkGlove/blob/main/hardware/3d-model/wrist-box-80x60/viewer.html)**: the 3D-printed 80 × 60 × 30 mm forearm box for the electronics (Nano, HC-05, divider board). Spin it, lift the lid and try filament colours in your browser, nothing to install. Also viewable in GitHub's own 3D viewer: [TalkGlove_Prototype.stl](hardware/3d-model/TalkGlove_Prototype.stl). Dimensions and print notes: [wrist box README](hardware/3d-model/wrist-box-80x60/README.md).

  <a href="https://htmlpreview.github.io/?https://github.com/Taivoh/TalkGlove/blob/main/hardware/3d-model/wrist-box-80x60/viewer.html"><img src="hardware/3d-model/wrist-box-80x60/renders/open.png" width="420" alt="TalkGlove wrist box with the lid lifted. Click to open the live 3D viewer"></a>

  **Download:** [Base (STL)](https://github.com/Taivoh/TalkGlove/raw/main/hardware/3d-model/wrist-box-80x60/box_base.stl) · [Lid (STL)](https://github.com/Taivoh/TalkGlove/raw/main/hardware/3d-model/wrist-box-80x60/box_lid.stl) · [Base + lid on one print bed (STL)](https://github.com/Taivoh/TalkGlove/raw/main/hardware/3d-model/wrist-box-80x60/box_all_in_one.stl) · [Assembled (STEP, opens in FreeCAD)](https://github.com/Taivoh/TalkGlove/raw/main/hardware/3d-model/wrist-box-80x60/box_assembled.step)
- **[Rev 2.4 Proposal, User Manual (Draft) and Presentation](docs/rev2.4/)** — The team's latest Word and PowerPoint files.

## 📱 App Screenshots

These come from the [browser preview](https://htmlpreview.github.io/?https://github.com/Taivoh/TalkGlove/blob/main/simulation/web-preview/index.html), which has the same screens, look and recognizer as the Android app, driven by the simulated glove.

| Welcome | Sign-up calibration | Translate | Talk |
|---|---|---|---|
| <img src="docs/screenshots/app/01-welcome.png" width="200" alt="Welcome screen"> | <img src="docs/screenshots/app/02-calibration.png" width="200" alt="Sign-up calibration screen"> | <img src="docs/screenshots/app/03-translate.png" width="200" alt="Translate screen"> | <img src="docs/screenshots/app/04-talk.png" width="200" alt="Talk screen"> |

| Monitor | Review | Calibrate |
|---|---|---|
| <img src="docs/screenshots/app/05-monitor.png" width="200" alt="Monitor screen"> | <img src="docs/screenshots/app/06-review.png" width="200" alt="Review screen"> | <img src="docs/screenshots/app/07-calibrate.png" width="200" alt="Calibrate screen"> |

## 👥 Team & Responsibilities
* **Sair Raza Mirza** – Project Coordination, Hardware & Sensor Lead, ML Evaluation
* **Ahmad Khamayseh** – Project Coordination, Hardware & Sensor Lead, ML Evaluation
* **Mohammed Noman** – Embedded Software & Arduino Nano Lead, ML Evaluation
* **Mahmoud Amin Mahmoud Quran** – Embedded Software & Arduino Nano Lead
* **Faculty Advisors:** Paata Gogishvili, Giorgi Modebadze

---

## 🔌 Hardware Pinout (Arduino Nano V3.0)
*Board: Arduino Nano V3.0 (CH340 clone, 5 V / ATmega328P). Also compatible with the classic Nano A000005, which has the same pinout. Not for Nano Every, Nano R4 or Nano 33.*

| Component / Function | Nano Pin | Notes |
| :--- | :--- | :--- |
| **Thumb Flex Sensor** | `A0` | Independent 10 kΩ ±1% metal-film divider + 0.1 µF cap (5 V rail, ratiometric) |
| **Index Flex Sensor** | `A1` | Independent 10 kΩ ±1% metal-film divider + 0.1 µF cap (5 V rail, ratiometric) |
| **Middle Flex Sensor** | `A2` | Independent 10 kΩ ±1% metal-film divider + 0.1 µF cap (5 V rail, ratiometric) |
| **Ring Flex Sensor** | `A3` | Independent 10 kΩ ±1% metal-film divider + 0.1 µF cap (5 V rail, ratiometric) |
| **Little Flex Sensor** | `A6` | Analog-only input; independent 10 kΩ ±1% metal-film divider + 0.1 µF cap |
| **MPU6050 SDA** | `A4` | Adafruit #3886 breakout, I²C `0x68` |
| **MPU6050 SCL** | `A5` | Adafruit #3886 breakout |
| **MPU6050 VIN / GND** | `5V` / `GND` | Breakout regulator and level shifting; AD0 not connected (address `0x68`), INT not connected (firmware polls) |
| **HC-05 TXD → Nano RX** | `D8` | AltSoftSerial RX (38,400 baud) |
| **Nano TX → HC-05 RXD** | `D9` | AltSoftSerial TX (**Must use 1 kΩ / 2 kΩ divider to ~3.3 V**) |
| *(not used)* | `D10` | PWM unavailable: AltSoftSerial uses Timer1 |
| **USB debug (optional)** | `D0` / `D1` (USB) | Hardware `Serial` at 115,200 baud, separate from the HC-05 link; carries TG1 only when `TG1_OUT_BT` is `0` |

**Components (Rev 2.4):** 5 × Spectra Symbol FS-L-055-253-ST flex sensors · 5 × 10 kΩ ±1% metal-film resistors + 5 × 0.1 µF ceramic caps · Adafruit MPU6050 #3886 · HC-05 Classic SPP module with a 1 kΩ / 2 kΩ RXD divider · J1 6-pin XH connector for the flex sensors (5 V, A0–A3, A6) and J2 4-pin XH for the MPU6050 cable on a ~50 × 40 mm wrist PCB · power from a forearm-worn Redmi 10,000 mAh USB power bank through a short USB-A to Mini-B cable.

---

## 📡 Telemetry Format (`TG1` @ 20 Hz / 38,400 baud)
`TG1,sequence,uptime_ms,thumb_adc,index_adc,middle_adc,ring_adc,little_adc,ax_mg,ay_mg,az_mg,gx_mdps,gy_mdps,gz_mdps`

---

## 📁 Repository Folders
* [`/hardware`](./hardware/WIRING_AND_BRINGUP.md) – Schematic specs, voltage divider math, & multimeter bring-up checklist
* [`/firmware`](./firmware/FIRMWARE_SPEC.md) – Arduino Nano V3.0 (ATmega328P) pinout, `TG1` packet spec, compile status, & the `.ino` sketch
* [`/android`](./android/APP_SPEC.md) – Kotlin Bluetooth Classic SPP app milestones & permissions
* [`/tools`](./tools/DATA_PIPELINE.md) – Python stream checker, data collection, & offline classifier scripts
* [`/docs`](./docs) – Full [Rev 2.4 design documentation](./docs/DESIGN_DOCUMENTATION.md), [`SIGN_VOCABULARY.md`](./docs/SIGN_VOCABULARY.md), and the [Rev 2.4 Proposal, User Manual (Draft) and Presentation](./docs/rev2.4/)
* [`/labnotes`](./labnotes/LOG_TEMPLATE.md) – Daily bring-up logs, meter readings, & test evidence
* [`/data`](./data) – Raw recorded gesture CSV datasets
