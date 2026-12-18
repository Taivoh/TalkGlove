# TalkGlove 🧤🤟
**Smart Gloves ASL Translation System**  
*Ilia State University · School of Technology · CE490A Senior Design Project*

> **Project Status:** Design-Stage (Rev 2.4). Hardware is not yet assembled or tested. A first Nano sketch exists ([`firmware/talkglove_telemetry.ino`](firmware/talkglove_telemetry.ino): TG1 at 20 Hz over USB serial at 115,200 baud; the HC-05 link at 38,400 baud is not wired in yet). [`android/demo-v1`](android/demo-v1/) is a simulator-only demo kept as a reference archive; the Bluetooth companion app is `TO BE IMPLEMENTED`.

---


## Latest Deliverables (Available Now)

- **[Android Demo v1 App (app-debug.apk)](android/demo-v1/app-debug.apk)** — Download & install on Android (20 Hz TG1 simulator, 15-sign v1 classifier, UNKNOWN reject path, Text-to-Speech, & CSV dataset recorder).

Test Now Online - https://appetize.io/app/b_drw7aml7xkw7fx3ed7htu7qew4
- **[Android Demo v1 Source Code (android/demo-v1/)](android/demo-v1/)** — Complete Kotlin + Jetpack Compose project.
- **[3D Display Model (TalkGlove_Prototype.stl)](hardware/3d-model/TalkGlove_Prototype.stl)** — Click to view & spin in 3D in your browser. Shows the recommended wearable layout: 5 flex sensors in sleeves on the back of the fingers, MPU6050 in a small pod on the back of the hand, wrist box (Nano, HC-05, divider board) on the forearm, power bank further up the forearm. A printable one-piece desk version is included; see [hardware/3d-model/README.md](hardware/3d-model/README.md) for renders.
- **[Printable Wrist Box (hardware/3d-model/wrist-box/)](hardware/3d-model/wrist-box/)** — Base and lid STLs for the forearm electronics box (Nano, HC-05, divider board), about 88 × 60 × 27 mm.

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
