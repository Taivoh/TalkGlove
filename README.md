# TalkGlove Repository¤Ÿ
**Smart Gloves ASL Translation System**  
*Ilia State University Â· School of Technology Â· CE490A Senior Design Project*

> **Project Status:** Design-Stage (Rev 2.3) â€” Hardware assembly, Nano firmware, and Android monitor app are currently `TO BE IMPLEMENTED`.

---

## Repositoryeam & Responsibilities
* **Sair Raza Mirza** - Project Coordination, Hardware & Sensor Lead, ML Evaluation
* **Ahmad Khamayseh** - Project Coordination, Hardware & Sensor Lead, ML Evaluation
* **Mohammed Noman** - Embedded Software & Arduino Nano Lead, ML Evaluation
* **Mahmoud Amin Mahmoud Quran** - Embedded Software & Arduino Nano Lead
* **Faculty Advisors:** Paata Gogishvili, Giorgi Modebadze

---

## Repositoryardware Pinout (Classic Arduino Nano A000005)
*Warning: Applies strictly to official classic Nano A000005 (5 V / ATmega328P).*

| Component / Function | Nano Pin | Notes |
| :--- | :--- | :--- |
| **Thumb Flex Sensor** | `A0` | Independent 10 kOhm divider + 0.1 uF cap (3.3 V rail) |
| **Index Flex Sensor** | `A1` | Independent 10 kOhm divider + 0.1 uF cap (3.3 V rail) |
| **Middle Flex Sensor** | `A2` | Independent 10 kOhm divider + 0.1 uF cap (3.3 V rail) |
| **Ring Flex Sensor** | `A3` | Independent 10 kOhm divider + 0.1 uF cap (3.3 V rail) |
| **Little Flex Sensor** | `A6` | Analog-only input; independent divider + cap |
| **MPU6050 SDA** | `A4` | Adafruit #3886 breakout (`VIN` to 5V, IÂ²C `0x68`) |
| **MPU6050 SCL** | `A5` | Adafruit #3886 breakout |
| **HC-05 TXD ->’ Nano RX** | `D2` | SoftwareSerial RX (38,400 baud) |
| **Nano TX ->’ HC-05 RXD** | `D3` | SoftwareSerial TX (**Must use 1 kOhm / 2 kOhm 3.3 V divider**) |

---

## Repositoryelemetry Format (`TG1` @ 20 Hz / 38,400 baud)
`TG1,sequence,uptime_ms,thumb_adc,index_adc,middle_adc,ring_adc,little_adc,ax_mg,ay_mg,az_mg,gx_mdps,gy_mdps,gz_mdps`

---

## Repositoryepository Folders
* [`/hardware`](./hardware/WIRING_AND_BRINGUP.md) - Schematic specs, voltage divider math, & multimeter bring-up checklist
* [`/firmware`](./firmware/FIRMWARE_SPEC.md) - Arduino Nano A000005 pinout, `TG1` packet spec, & starter `.ino` code
* [`/android`](./android/APP_SPEC.md) - Kotlin Bluetooth Classic SPP app milestones & permissions
* [`/tools`](./tools/DATA_PIPELINE.md) - Python stream checker, data collection, & offline classifier scripts
* [`/docs`](./docs) - Full Rev 2.3 design documentation & [`SIGN_VOCABULARY.md`](./docs/SIGN_VOCABULARY.md)
* [`/labnotes`](./labnotes/LOG_TEMPLATE.md) - Daily bring-up logs, meter readings, & test evidence
* [`/data`](./data) - Raw recorded gesture CSV datasets

