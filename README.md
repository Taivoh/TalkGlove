# TalkGlove 🧤🤟
**Smart Gloves ASL Translation System**  
*Ilia State University · School of Technology · CE490A Senior Design Project*

> **Project Status:** Design-Stage (Rev 2.3) — Hardware assembly, Nano firmware, and Android monitor app are currently `TO BE IMPLEMENTED`.

---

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
| **Thumb Flex Sensor** | `A0` | Independent 10 kΩ divider + 0.1 µF cap (3.3 V rail) |
| **Index Flex Sensor** | `A1` | Independent 10 kΩ divider + 0.1 µF cap (3.3 V rail) |
| **Middle Flex Sensor** | `A2` | Independent 10 kΩ divider + 0.1 µF cap (3.3 V rail) |
| **Ring Flex Sensor** | `A3` | Independent 10 kΩ divider + 0.1 µF cap (3.3 V rail) |
| **Little Flex Sensor** | `A6` | Analog-only input; independent divider + cap |
| **MPU6050 SDA** | `A4` | Adafruit #3886 breakout (`VIN` to 5V, I²C `0x68`) |
| **MPU6050 SCL** | `A5` | Adafruit #3886 breakout |
| **HC-05 TXD → Nano RX** | `D2` | SoftwareSerial RX (38,400 baud) |
| **Nano TX → HC-05 RXD** | `D3` | SoftwareSerial TX (**Must use 1 kΩ / 2 kΩ 3.3 V divider**) |

---

## 📡 Telemetry Format (`TG1` @ 20 Hz / 38,400 baud)
`TG1,sequence,uptime_ms,thumb_adc,index_adc,middle_adc,ring_adc,little_adc,ax_mg,ay_mg,az_mg,gx_mdps,gy_mdps,gz_mdps`

---

## 📁 Repository Folders
* [`/docs`](./docs) – Design documentation (Rev 2.3) and 10-stage build plan
* [`/firmware`](./firmware) – Arduino Nano `.ino` sketches
* [`/android`](./android) – Kotlin Bluetooth Classic SPP raw monitor app
* [`/tools`](./tools) – Python serial verification, data collection, and analysis scripts
* [`/data`](./data) – Raw recorded gesture CSV datasets
* [`/labnotes`](./labnotes) – Daily bring-up logs, multimeter readings, and test evidence
