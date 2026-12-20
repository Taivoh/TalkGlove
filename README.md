# TalkGlove 🧤🤟
**Smart Gloves ASL Translation System**  
*Ilia State University · School of Technology · CE490A Senior Design Project*

> **Project Status:** Design-Stage (Rev 2.4). Hardware is not yet assembled or tested. A first Nano sketch exists ([`firmware/talkglove_telemetry.ino`](firmware/talkglove_telemetry.ino): TG1 at 20 Hz over USB serial at 115,200 baud; the HC-05 link at 38,400 baud is not wired in yet). The Android app [`android/demo-v2`](android/demo-v2/) has the HC-05 Bluetooth link, recognition and speech, but has only been tested against the simulator and the virtual glove, not real hardware.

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
- **[3D Display Model (TalkGlove_Prototype.stl)](hardware/3d-model/TalkGlove_Prototype.stl)** — Click to view & spin in 3D in your browser. Shows the recommended wearable layout: 5 flex sensors in sleeves on the back of the fingers, MPU6050 in a small pod on the back of the hand, wrist box (Nano, HC-05, divider board) on the forearm, power bank further up the forearm. A printable one-piece desk version is included; see [hardware/3d-model/README.md](hardware/3d-model/README.md) for renders.
- **[Printable Wrist Box (hardware/3d-model/wrist-box/)](hardware/3d-model/wrist-box/)** — Base and lid STLs for the forearm electronics box (Nano, HC-05, divider board), about 88 × 60 × 27 mm.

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

## 🔌 Hardware Pinout (Classic Arduino Nano A000005)
*Warning: Applies strictly to official classic Nano A000005 (5 V / ATmega328P).*

| Component / Function | Nano Pin | Notes |
| :--- | :--- | :--- |
| **Thumb Flex Sensor** | `A0` | Independent 10 kΩ divider + 0.1 µF cap (5 V rail, ratiometric) |
| **Index Flex Sensor** | `A1` | Independent 10 kΩ divider + 0.1 µF cap (5 V rail, ratiometric) |
| **Middle Flex Sensor** | `A2` | Independent 10 kΩ divider + 0.1 µF cap (5 V rail, ratiometric) |
| **Ring Flex Sensor** | `A3` | Independent 10 kΩ divider + 0.1 µF cap (5 V rail, ratiometric) |
| **Little Flex Sensor** | `A6` | Analog-only input; independent divider + cap |
| **MPU6050 SDA** | `A4` | Adafruit #3886 breakout (`VIN` to 5V, I²C `0x68`) |
| **MPU6050 SCL** | `A5` | Adafruit #3886 breakout |
| **HC-05 TXD → Nano RX** | `D2` | SoftwareSerial RX (38,400 baud) |
| **Nano TX → HC-05 RXD** | `D3` | SoftwareSerial TX (**Must use 1 kΩ / 2 kΩ divider to ~3.3 V**) |

---

## 📡 Telemetry Format (`TG1` @ 20 Hz / 38,400 baud)
`TG1,sequence,uptime_ms,thumb_adc,index_adc,middle_adc,ring_adc,little_adc,ax_mg,ay_mg,az_mg,gx_mdps,gy_mdps,gz_mdps`

---

## 📁 Repository Folders
* [`/hardware`](./hardware/WIRING_AND_BRINGUP.md) – Schematic specs, voltage divider math, & multimeter bring-up checklist
* [`/firmware`](./firmware/FIRMWARE_SPEC.md) – Arduino Nano A000005 pinout, `TG1` packet spec, & starter `.ino` code
* [`/android`](./android/APP_SPEC.md) – Kotlin Bluetooth Classic SPP app milestones & permissions
* [`/tools`](./tools/DATA_PIPELINE.md) – Python stream checker, data collection, & offline classifier scripts
* [`/docs`](./docs) – Full [Rev 2.4 design documentation](./docs/DESIGN_DOCUMENTATION.md) & [`SIGN_VOCABULARY.md`](./docs/SIGN_VOCABULARY.md)
* [`/labnotes`](./labnotes/LOG_TEMPLATE.md) – Daily bring-up logs, meter readings, & test evidence
* [`/data`](./data) – Raw recorded gesture CSV datasets
