# TalkGlove — Design Documentation (Rev 2.4)

**CE490A Senior Design · Ilia State University**
Arduino Nano V3.0 (CH340 clone, 5 V / ATmega328P; classic Nano A000005 compatible) · five flex sensors · Adafruit MPU6050 #3886 · HC-05 Classic SPP

**Revision:** 2.4 · **Updated:** 20 December 2026 · **Author:** Ilia State University CE490A TalkGlove Project Team

> Converted to Markdown from `TalkGlove_Design_Documentation_Rev_2_4_with_TechDetail.pdf`. Figures (including the Appendix A user-guide figures U1–U4) are in [`design-figures/`](./design-figures). Page numbers in the text refer to the original PDF.
>
> **Repository status (20 Dec 2026, Design Stage):** the firmware ([`firmware/talkglove_telemetry.ino`](../firmware/talkglove_telemetry.ino): TG1 at 20 Hz over the HC-05 at 38,400 baud on AltSoftSerial D8/D9, with a separate USB 115,200 baud bench option; compiles for the ATmega328P with 0 errors, see the [firmware spec](../firmware/FIRMWARE_SPEC.md)) and the Android app ([`android/demo-v2`](../android/demo-v2/): HC-05 link, monitor, calibration, recognition and speech) are written. Neither has been tested on hardware yet; both have been run against the simulator and the virtual glove. Status labels below are updated to match.

<img src="./design-figures/cover.jpg" alt="TalkGlove Rev 2.4 cover page" width="360">

---

## Contents

| PDF page | Subject |
| :--- | :--- |
| 3–5 | [Architecture](#system-architecture); [purchase plan and GEL budget](#procurement-and-gel-budget) |
| 5–8 | [Flex channels](#five-flex-sensors-and-placement); [Nano pin/ADC](#arduino-nano-a000005-and-adc-limits); [MPU6050 and power](#mpu6050-breakout-and-power) |
| 9–10 | [HC-05 / Android data path and UART rate](#hc-05-classic-spp-and-android-data-path); [electrical schematic](#electrical-schematic) |
| 11–14 | [Recognition target and sign list](#recognition-target-and-reject-path); [firmware/calibration](#firmware-and-calibration-plan); [raw-monitor app](#android-raw-sensor-monitor) |
| 14–16 | [Assembly checks and power supply](#assembly-and-verification-checklist); [risks/safety](#engineering-risks-and-troubleshooting); [team assignments](#team-responsibilities) |
| 16 | [Numbered technical references](#technical-references) |
| 17–21 | [Firmware timing](#firmware-timing-budget); [MPU6050 setup](#mpu6050-register-configuration); [flex resolution](#flex-sensor-resolution-and-filtering); [recognition](#recognition-logic); [app](#android-app-architecture) |
| 22–23 | [Requirements and acceptance targets](#requirements-and-acceptance-targets); [test and evaluation plan](#test-and-evaluation-plan) |
| 24–25 | [Planned User Guide (Appendix A)](#appendix-a-planned-user-guide) |

---

## Scope, status and contents

This revision replaces the previous ESP32/BLE proposal architecture with a classic Nano and HC-05 design. It documents a proposed system; it does not describe a completed prototype.

**Rev 2.4 change:** the five flex-sensor dividers now run from the Nano 5 V rail, the same net as the AVCC ADC reference, so their ADC counts are ratiometric. The divider math, pin table, schematic and other affected figures, checklists and power section are updated; the rest of the design is unchanged from Rev 2.3.

### How to read status labels

| Label | Meaning in this document |
| :--- | :--- |
| **VERIFIED** | Checked against a manufacturer datasheet or product listing. This does not mean physically tested. |
| **SELECTED** | Chosen for the design, but not yet purchased, assembled or tested. |
| **TO BE IMPLEMENTED** | Planned software or system work. Nothing has been written or built yet. |
| **TBD / DESIGN-STAGE** | Needs a decision, price, measurement, inventory check, or physical verification. |

### Project boundary

TalkGlove is designed to recognize approximately 10–15 selected American Sign Language (ASL) signs/handshapes, together with a small number of simple gestures. The final vocabulary will be selected during the implementation phase after reviewing ASL references and evaluating which signs can be distinguished using five flex sensors and MPU6050 motion measurements. A proposed version 1 list is given [below](#proposed-sign-and-gesture-list-version-1), pending team and advisor approval. This is not a complete ASL translation system.

The Nano firmware and the Android companion app (raw-sensor monitor, calibration, recognition with confidence/reject logic, and speech) have now been written and run against a simulator and a virtual glove. No hardware has been built, so nothing has been tested on a real glove.

---

## System architecture

The Nano reads raw sensor channels only. Recognition and speech run in the Android app, which also shows the raw data.

![Figure 1. Proposed acquisition and communication path](./design-figures/fig01-architecture.jpg)

*Figure 1. Proposed acquisition and communication path. No sensor or wireless link has been physically tested.*

### Subsystem status

| Subsystem | Selected design | Status |
| :--- | :--- | :--- |
| Controller | Arduino Nano V3.0 (CH340 clone, DAC AR0050) · ATmega328P · 5 V; same pinout as the classic Nano A000005 | SELECTED; not purchased |
| Finger sensing | Five Spectra Symbol FS-L-055-253-ST sensors; independent dividers from the 5 V rail | VERIFIED spec; SELECTED, not purchased or assembled |
| Motion | Adafruit MPU6050 breakout #3886 · I²C | VERIFIED breakout spec; not purchased or tested |
| Wireless | HC-05 Classic SPP · UART | TBD: product listing found, carrier electrical details unknown |
| Firmware | Arduino Nano sketch: read 5 ADC channels and the MPU6050, send TG1 telemetry lines over HC-05 at 38,400 baud | WRITTEN; runs on the virtual glove, not yet on hardware |
| Recognition / speech | Rule-based selected-sign recognition with an UNKNOWN reject path; Android TTS | WRITTEN in the app; tested on simulated data only |
| Phone app | Android Bluetooth Classic SPP app: monitor, calibration, translation, speech | WRITTEN; not yet run with a real HC-05 |

> The Arduino Project Hub article is used only as a practical reference. It reports three flex sensors were damaged during soldering, leaving three functioning sensors; its original motion sensor was ADXL335 and its downloadable circuit shows a Mega. It does not validate this five-sensor / MPU6050 / Nano design.

---

## Procurement and GEL budget

Prices were checked 6 December 2026. These are public listing prices, not purchase confirmations or delivered-to-Georgia quotes.

![Figure 2. Selected parts and representative supplier/manufacturer images](./design-figures/fig02-component-gallery.jpg)

*Figure 2. Selected parts and representative supplier/manufacturer images. Listing variant or availability remains to be checked before ordering.*

| Part (from Figure 2) | Qty | Role |
| :--- | :--- | :--- |
| Arduino Nano V3.0 (CH340 clone; classic A000005 compatible) | 1 | Raw acquisition, ADC, I²C and UART controller |
| Spectra Symbol FS-L-055-253-ST | 5 | Finger bend sensing; five separate channels |
| Adafruit MPU6050 breakout #3886 | 1 | Three-axis accel and angular-rate data |
| HC-05 Classic module | 1 | Bluetooth Classic SPP serial link |
| 10 kΩ ±1% metal-film resistors | 5 | One lower leg in each independent flex divider |
| 0.1 µF capacitors | 5 (proposed) | One proposed node-to-ground filter per flex channel |
| Solderless breadboard | 1 | Temporary prototyping and common rails |
| Jumper wires, 10 pcs/pack | 3 packs | Breadboard-to-board signal and rail connections |
| Glove and mounting materials | 1 set | Holds flex sensors, cable strain relief and wiring |
| USB-A to Mini-B cable | 1 | Power from the power bank and programming for the Nano |

### Budget totals

| Budget view | Known-price subtotal | Status |
| :--- | :--- | :--- |
| Core prototype | ₾232.84 | Not full cost; multiple required prices are TBD. |
| Experimental/spares | ₾168.68 | Not full cost; additional spare/assortment prices TBD. |
| Core + listed spares | ₾401.52 | Known-price subtotal only; full procurement total TBD. |
| Shipping | TBD | Separate cost; no estimate included. |
| Customs / import duty | TBD | Separate cost; no estimate included. |
| Taxes / VAT | TBD | Separate cost; no estimate included. |
| **Grand total (delivered to Georgia)** | **Cannot be determined yet** | **Shipping, customs, VAT, some component prices (incl. power bank) and Nano stock are TBD.** |

> **Final Rev 2.4 selections (proposal, 20 Dec 2026):** Arduino Nano V3.0 CH340 clone (DAC AR0050), Adafruit MPU6050 #3886, HC-05 (DAC AR0380), 10 kΩ ±1% metal-film flex resistors, 6-pin XH connector J1 (5 V + A0–A3, A6) and 4-pin XH J2 for the MPU6050 cable on a ~50 × 40 mm wrist PCB, a plastic wrist box of about 80 × 60 × 30 mm, and a forearm-worn Redmi 10,000 mAh USB power bank. The figure (Figure 2) and prices in this section are from the 6 Dec check; the proposal holds the 20 Dec budget. Nothing has been bought.

Currency conversion: NBG official rate checked 6 Dec 2026, USD 1 = GEL 2.5902. USD prices remain secondary references. Totals use unrounded conversions before displaying two decimals. Nano stock and shipping to Georgia, HC-05 carrier details, and several local component prices are unresolved. No items are recorded as purchased. [6][7][11]

---

## Five flex sensors and placement

Use one sensor over each finger's bend line. Confirm bend direction, comfort and mechanical support on the glove before fixing the layout.

![Figure 3. Proposed five-finger placement](./design-figures/fig03-flex-placement.jpg)

*Figure 3. Proposed five-finger placement; glove fit and mounting require physical review.*

### Five independent channels

| Finger | Nano ADC | Circuit node |
| :--- | :--- | :--- |
| Thumb | A0 | A0 only |
| Index | A1 | A1 only |
| Middle | A2 | A2 only |
| Ring | A3 | A3 only |
| Little | A6 | A6 only |

![Figure 4. One independent 10 kΩ divider and proposed 0.1 µF filter capacitor per flex sensor](./design-figures/fig04-flex-divider.jpg)

*Figure 4. One independent 10 kΩ divider and proposed 0.1 µF filter capacitor per flex sensor.*

**Proposed topology:** 5 V (Nano 5V pin, the same net as AVCC) → flex sensor → its own ADC node → 10 kΩ → ground. Place one proposed 0.1 µF capacitor between each ADC node and ground. Share only the 5 V rail and common ground; never join the five ADC nodes. The selected FS-L-055-253-ST is 25 kΩ nominal flat with ±30% flat tolerance and a 45–125 kΩ bend range that depends on bend radius. [5]

> **Caution:** Flex strips are fragile at solder tabs. Use flexible leads and strain relief; test resistance before mounting. The reference author reports three of five sensors were damaged during soldering.

---

## Arduino Nano V3.0 (CH340 clone) and ADC limits

The selected board is an Arduino Nano V3.0 CH340 clone (5 V, ATmega328P, 16 MHz, Mini-B USB). It has the same pinout as the official classic Nano A000005, so the assignment below applies to both. The clone needs the CH340 USB driver and may need the "ATmega328P (Old Bootloader)" processor option to upload. Nano Every, Nano R4 and Nano 33 are different boards and require review.

![Figure 5. Nano pin map](./design-figures/fig05-nano-pinmap.jpg)

*Figure 5. Nano pin map (classic A000005 shown; the V3.0 CH340 clone has the same pinout); wire labels govern and illustration is not to scale.*

### Pin assignment

| Function | Nano pin | Notes |
| :--- | :--- | :--- |
| Thumb / Index / Middle / Ring flex | A0 / A1 / A2 / A3 | Four independent analog channels |
| Little finger flex | A6 | Analog input only; not a digital I/O |
| MPU6050 SDA / SCL | A4 / A5 | Hardware I²C on classic Nano |
| HC-05 TXD → Nano RX | D8 | AltSoftSerial RX (fixed pin), 38,400 baud |
| Nano TX → HC-05 RXD | D9 | AltSoftSerial TX (fixed pin); 1 kΩ / 2 kΩ divider to ~3.3 V required |
| Not used | D10 | PWM unavailable while AltSoftSerial owns Timer1; TalkGlove does not use it |
| Power / common | 5V / GND (3V3 unused) | 5 V: flex dividers and MPU6050 VIN; 3V3: not used |

### Calculated divider range, not measured

The flex sensor is connected in a voltage-divider configuration with a fixed 10 kΩ resistor. The voltage presented to the Arduino Nano analog-to-digital converter (ADC) is calculated as:

```
V_ADC     = V_5V × R_fixed / (R_flex + R_fixed)
ADC count ≈ 1023 × R_fixed / (R_flex + R_fixed)   (independent of the supply voltage)
```

- **Nominal flat condition.** At a nominal supply voltage of 5 V, a nominal flat sensor resistance of 25 kΩ, and a fixed resistor of 10 kΩ, the calculated ADC voltage is approximately 1.429 V (≈293 counts).
- **Full resistance range.** Using the documented flex sensor resistance range of 17.5–125 kΩ and allowing for the fixed resistor's ±1% metal-film tolerance (9.9–10.1 kΩ), the calculated ADC voltage envelope is 0.367–1.830 V (≈75–374 counts). The app keeps the wider ±5% envelope, 0.353–1.875 V (≈72–384 counts), as its out-of-range limits, which leaves margin around the ±1% values.
- **Flat-only tolerance range.** For a flat sensor condition alone (17.5–32.5 kΩ), the calculated ADC voltage range is 1.167–1.830 V (≈239–374 counts) with ±1% resistors.
- **Bend reference.** With the nominal 10 kΩ resistor, 45 kΩ gives about 0.909 V (≈186 counts) and 125 kΩ about 0.370 V (≈76 counts). Counts are rounded; a real reading can be one count lower.
- **Source impedance.** Each node sees R_flex ∥ R_fixed, 6.36–9.26 kΩ over 17.5–125 kΩ (nominal R_fixed = 10 kΩ), under the ATmega328P 10 kΩ ADC limit [2]; the 0.1 µF capacitor steadies it, and firmware will discard one throwaway `analogRead()` per channel switch.

#### Calculated voltage and ADC count summary

| Condition | Calculated ADC voltage | ADC counts (0–1023) |
| :--- | :--- | :--- |
| Nominal flat condition (25 kΩ, 10 kΩ) | 1.429 V | ≈293 |
| Full sensor and resistor tolerance envelope (±1% metal-film) | 0.367–1.830 V | ≈75–374 |
| App out-of-range limits (±5% envelope, kept for margin) | 0.353–1.875 V | ≈72–384 |
| Flat-only tolerance range (±1%) | 1.167–1.830 V | ≈239–374 |
| Bend reference, 45 kΩ | 0.909 V | ≈186 |
| Full bend reference, 125 kΩ | 0.370 V | ≈76 |

> **Engineering note:** These values are theoretical calculations based on a nominal 5 V supply, not measured results. The dividers and the AVCC ADC reference share one 5 V net, so the counts are ratiometric: USB voltage sag does not shift them. Converting counts to volts still needs the measured 5 V value. A shorted sensor puts at most 5 V on its pin (within the 0–VCC ADC input range), and the 10 kΩ resistor limits that current to 0.5 mA.

---

## MPU6050 breakout and power

This document specifies Adafruit breakout #3886. Do not substitute an undocumented generic GY-521 board and assume identical level shifting.

![Figure 6. Adafruit #3886 pin concept](./design-figures/fig06-mpu6050-wiring.jpg)

*Figure 6. Adafruit #3886 pin concept; not a tested assembly.*

| #3886 signal | Nano connection | Documented detail |
| :--- | :--- | :--- |
| VIN | 5V | Breakout regulator accepts 3–5 V; use matching 5 V Nano logic rail. |
| GND | GND | Common reference. |
| SDA | A4 | 5 V logic-compatible level shifting; 10 kΩ pull-up arrangement on #3886. |
| SCL | A5 | 5 V logic-compatible level shifting; 10 kΩ pull-up arrangement on #3886. |
| AD0 | Default low | Expected I²C address 0x68; AD0 high selects 0x69. |
| INT | Not connected | Not required for initial polling design. |

### What the IMU can and cannot tell you

The MPU6050 combines a three-axis accelerometer and three-axis gyroscope. It can provide hand acceleration and angular-rate measurements for orientation and motion features. A gyroscope accumulates bias and drift; an accelerometer responds to gravity and dynamic acceleration. The IMU alone does not determine absolute hand position. Mounting orientation, axis definitions and calibration remain to be documented on the actual glove. The selected breakout-specific wiring is based on [3]; sensor IC behavior is described in [4].

> No MPU6050 board, I²C scan, axis check, calibration, or physical motion test has been performed for this Nano revision.

#### MPU6050 register settings (details in [MPU6050 register configuration](#mpu6050-register-configuration))

| Register | Value | Setting |
| :--- | :--- | :--- |
| PWR_MGMT_1 (0x6B) | 0x01 | Wake from sleep; X-gyro PLL clock |
| SMPLRT_DIV (0x19) | 0x09 | 100 Hz internal sample rate |
| CONFIG (0x1A) | 0x05 | Low-pass filter about 10 Hz (about 14 ms delay) |
| GYRO_CONFIG (0x1B) | 0x08 | ±500 °/s; mdps = raw × 2000 ÷ 131 |
| ACCEL_CONFIG (0x1C) | 0x08 | ±4 g; mg = raw × 125 ÷ 1024 |

---

## HC-05 Classic SPP and Android data path

The selected radio is Bluetooth Classic Serial Port Profile. BLE/NUS and ESP32 UUIDs belong to the old architecture and are not used here.

![Figure 7. Proposed Classic SPP data path](./design-figures/fig07-spp-data-path.png)

*Figure 7. Proposed Classic SPP data path; the physical link remains untested.*

| HC-05 signal | Nano signal | Caution |
| :--- | :--- | :--- |
| TXD | D8 (AltSoftSerial RX) | HC-05 output to Nano input; confirm exact module. |
| RXD | D9 (AltSoftSerial TX) through 1 kΩ / 2 kΩ divider | Never connect Nano 5 V TX directly to a bare 3.3 V RXD. |
| GND | Common GND | Required shared reference. |
| VCC | TBD by exact carrier documentation | The local product listing does not identify the carrier circuit. |

A proposed 1 kΩ series / 2 kΩ to ground divider gives about 3.33 V from a nominal 5.0 V TX output. That is a calculation only. Do not connect the module until the chosen carrier's VCC range and RXD maximum are documented. The local listing does not identify the carrier variant [10].

**UART rate.** A worst-case TG1 line is about 100 bytes ("TG1" 3; sequence and uptime up to 10 digits each; five ADC values up to 4 characters; three acceleration values up to 6; three gyro values up to 8; 13 commas; 2-byte line ending). With 10 bits per byte at one line every 50 ms: 100 × 10 × 20 = 20,000 bit/s. At 9600 baud one line takes about 104 ms, so 9600 is insufficient.

**Design value: 38,400 baud** (about 26 ms per line, 52% of each period) on **AltSoftSerial, D8 (RX) and D9 (TX)**. AltSoftSerial shifts bits out from a Timer1 interrupt and a 68-byte buffer, so it does not hold interrupts off for whole bytes the way SoftwareSerial (the earlier D2/D3 choice) does, and it can send and receive at the same time. Its pins are fixed on the ATmega328P, and it makes PWM on D10 unavailable, which the design does not use. D0/D1 (hardware serial) were ruled out because they share the USB connection used for uploads. 115,200 is not chosen because a software serial port is not reliable at that rate on a 16 MHz Nano. The firmware uses 38,400 baud. Still required: set the module with `AT+UART=38400,0,0` [15], and check for lost sequence numbers on hardware.

### Proposed message

```
TG1,sequence,uptime_ms,thumb_adc,index_adc,middle_adc,ring_adc,little_adc,ax_mg,ay_mg,az_mg,gx_mdps,gy_mdps,gz_mdps
```

This is the proposed raw telemetry format for the firmware and app. It is not a recognized-word protocol and has no classifier output. It is implemented in the firmware and the app's parser, but has not been transmitted over physical HC-05 hardware.

---

## Electrical schematic

![Figure 8. Electrical schematic of the proposed design](./design-figures/fig08-electrical-schematic.jpg)

*Figure 8. Electrical schematic of the proposed design (pins, supply lines, connections and nominal values). The full-size PDF is supplied separately; not physically verified. Updated 20 Dec 2026 from the Rev 2.4 proposal: Nano V3.0 CH340 clone, HC-05 on D8/D9, R1–R5 10 kΩ ±1% metal-film, J1/J2 wrist-PCB connectors, Redmi 10,000 mAh power bank.*

---

## Recognition target and reject path

Rule-based thresholds are a starting method for future implementation, not an existing feature.

The proposed scope is approximately 10–15 selected ASL signs/handshapes and a small set of simple gestures, subject to feasibility review with five flex sensors and MPU6050 motion data. This is limited scope and does not represent full ASL translation.

![Figure 9. Proposed recognition flow](./design-figures/fig09-recognition-flow.jpg)

*Figure 9. Recognition flow. Implemented in the app; not yet tested on a real glove.*

### Proposed sign and gesture list (version 1)

| ASL sign / gesture | Type | Expected sensor features | Recognition difficulty | Status (provisional) |
| :--- | :--- | :--- | :--- | :--- |
| I | Static | TB·IB·MB·RB·LS | Low | First batch |
| L | Static | TS·IS·MB·RB·LB | Low | First batch |
| W | Static | TB·IS·MS·RS·LB | Low | First batch |
| Y | Static | TS·IB·MB·RB·LS | Low | First batch |
| I LOVE YOU | Static | TS·IS·MB·RB·LS | Low | First batch |
| V | Static | TB·IS·MS·RB·LB (finger spread not sensed) | Low–medium | First batch |
| A | Static | TS·IB·MB·RB·LB | Medium: close to YES | Second batch |
| C | Static | TH·IH·MH·RH·LH (depends on hand size) | Medium | Second batch |
| D | Static | TH·IS·MB·RB·LB | Medium | Second batch |
| F | Static | TH·IH·MS·RS·LS | Medium | Second batch |
| B | Static | TB·IS·MS·RS·LS | High: close to 5 and HELLO | At risk |
| 5 (open hand) | Static | TS·IS·MS·RS·LS | High: close to B and wave | At risk |
| YES | Dynamic | Fist (all B) plus wrist nod: gyroscope pitch | High: same fingers as a fist | At risk |
| HELLO | Dynamic | Flat hand moving outward: accelerometer and gyroscope | High | Test last |
| Gesture: clear text | Dynamic | Open hand, side-to-side wave: gyroscope | Medium: close to 5 | Test last |

*Finger codes: T = thumb, I = index, M = middle, R = ring, L = little; S = straight, H = half bent, B = bent (expected, not measured). Every entry and status is provisional, pending team and supervisor approval and a check against an ASL reference. Any sign that cannot be separated in trials will be replaced.*

### Why retain UNKNOWN / REJECT

Similar handshapes, sensor variation, timing and signs that depend on facial or two-handed features can make an input ambiguous. A future classifier should suppress an output when measured features do not meet a reviewed decision rule. It should not force a word for an uncertain pattern.

> This list is a proposal for future work. The app has starting thresholds and a classifier, tested only on simulated data. No training data, accuracy or response-time result from a real glove is claimed. TalkGlove is not a full ASL translation system.

---

## Firmware and calibration plan

The firmware emits raw sensor telemetry only. It has been written and runs on the virtual glove, but not yet on a real Nano.

![Figure 10. Evidence-gated implementation sequence](./design-figures/fig10-implementation-sequence.png)

*Figure 10. Evidence-gated implementation sequence; all steps remain future work.*

| Step | Future action | Evidence to record |
| :--- | :--- | :--- |
| 1 | Inspect the Nano V3.0 (CH340 clone) and verify pin labels and the ATmega328P marking. | Board marking and revision photo |
| 2 | Check the 5V rail (3V3 for reference only) with no flex sensors attached. | Meter readings and supply source |
| 3 | Measure each divider node before connecting to an ADC pin; expect about 1.43 V flat, falling toward about 0.37 V at full bend. | Flat/bent voltage and rail values |
| 4 | Write and compile a minimal test sketch that reads the 5 ADC channels and the MPU6050 and prints raw values over USB serial. | IDE/core version, warnings, flash/RAM use |
| 5 | Connect flex channels one at a time and log raw ADC counts. | Channel identity, range, noise, repeatability |
| 6 | Initialize #3886 at 0x68; verify axes and orientation. | I²C scan plus controlled-motion records |
| 7 | Write and compile the raw-telemetry sketch (5 ADC channels + MPU6050, TG1 output at 38,400 baud). | IDE/core version, warnings, flash/RAM use |
| 8 | Verify UART levels and baud using exact HC-05 carrier. Also measure the HC-05 TXD high level and confirm D8 (AltSoftSerial RX) reads it reliably, with no lost or garbled lines, at the measured USB voltage: a logic high needs at least 0.6 × VCC, about 3.0 V at 5.0 V and 3.15 V at 5.25 V [2]. | HC-05 TXD high level, USB voltage, baud, pair/stream log |
| 9 | Test the phone link with an existing Bluetooth serial terminal app, then write the Android raw-monitor app and repeat the test. | Phone model, Android version, 10-minute lost-sequence count |
| 10 | Only then define calibration and classifier thresholds. | Versioned calibration protocol and trials |

### Calibration notes

Record relaxed and comfortable-bent readings per finger, repeat several trials, keep the glove sensor orientation fixed, and inspect for sensor hysteresis and noise. Measure AVCC with a meter and use the measured value when converting counts to volts; do not assume exactly 5.000 V. Use raw counts until the meter comparison is documented. Because the dividers are ratiometric to AVCC, calibration is stored in raw counts.

> The firmware does not save calibration on the Nano, filter or normalize channels, classify gestures, or send recognized labels. Calibration readings are taken as raw counts and exported to CSV from the Android app. The 50 ms sampling period is a design target, not measured timing on hardware. Acceptance criterion: compile for Arduino Nano (ATmega328P) and record the IDE/core version, warnings and flash/RAM use.

#### Timing budget per 50 ms frame (calculated; details in [Firmware timing budget](#firmware-timing-budget))

| Stage | Worst case | Share |
| :--- | :--- | :--- |
| ADC reads + MPU6050 I²C burst + formatting | ≈3.3 ms | 7% |
| HC-05 AltSoftSerial send, 100-byte line (airtime; CPU waits only while the 68-byte buffer is full, ≈8.6 ms) | 26.0 ms | 52% |
| Slack before the next frame | ≈20.7 ms | 41% |

---

## Android raw sensor monitor

The Android app connects to a paired Bluetooth Classic SPP device, shows the raw sensors, calibrates and translates. It has been written and tested on the simulator, not yet with a real HC-05.

![Figure 11. Raw sensor monitor concept](./design-figures/fig11-raw-monitor-app.png)

*Figure 11. Raw sensor monitor concept. It displays counts and IMU axes only; no recognition or speech.*

### Software behavior

| Feature | Status |
| :--- | :--- |
| Pair HC-05 in Android Settings; select a paired device in the app | WRITTEN; not yet run with a real HC-05 |
| Open Bluetooth Classic SPP RFCOMM connection | WRITTEN; not yet run with a real HC-05 |
| Parse newline-framed TG1 14-field raw telemetry | WRITTEN; unit-tested |
| Show five raw ADC channels and six IMU values | WRITTEN; tested on the simulator |
| Recognize ASL, confidence/reject, speech output | WRITTEN; tested on the simulator |

Android 12 and later require the `BLUETOOTH_CONNECT` runtime permission for paired-device access. The app will request this permission and will require the user to pair the module in Settings first. Bluetooth Classic RFCOMM is the intended transport [8][9]. Firmware/app protocol parity and connection reliability remain to be validated on an actual phone and HC-05 carrier.

> The earlier ESP32 BLE/NUS architecture is not used here. The custom app for this SPP architecture is written but has not been tried with a real HC-05. Planned phone test: pair the HC-05 with an Android phone, view the TG1 stream in an existing Bluetooth serial terminal app, record the phone model and Android version, stream for 10 minutes and count lost sequence numbers. The same test will be repeated with the custom app once it is built.

---

## Assembly and verification checklist

Assemble only after checking the component markings and measurements. Do not treat the diagram as permission to skip meter checks.

![Figure 12. Proposed assembly arrangement](./design-figures/fig12-assembly-layout.jpg)

*Figure 12. Proposed arrangement only; numbered parts are illustrative and board/module geometry is not a purchasing specification.*

| Order | Check | Stop if |
| :--- | :--- | :--- |
| 1 | Confirm the Nano V3.0 (CH340 clone): ATmega328P, 5 V, 16 MHz, Mini-B USB, same pinout as the classic A000005. | The board is a different Nano variant (Every, R4, 33) or the MCU is not an ATmega328P. |
| 2 | Confirm all five flex sensor model/lead conditions; measure resistance. | Any channel is open, shorted or physically cracked. |
| 3 | Build one divider at a time without connecting to Nano ADC. | Node voltage has not been measured or exceeds 5 V/GND domain. |
| 4 | Check 5 V rail current and all 5 independent channel nodes. | Channels are accidentally bridged or 5 V rail is overloaded. |
| 5 | Verify Adafruit #3886 label and VIN/SDA/SCL/GND mapping. | A generic breakout was substituted without board docs. |
| 6 | Identify HC-05 carrier; verify VCC, UART max and baud. | RXD limit or module supply is unknown. |
| 7 | Inspect common ground, shorts, strain relief and polarity. | Loose wire, exposed conductor or unknown connector polarity. |
| 8 | Power over USB 5 V; test serial/IMU and app in stages. | Any unexpected heating, reset, unstable reading or odor. |

### Autonomous power supply

**Selected design:** a Redmi 10,000 mAh USB power bank (5 V regulated, at least 1 A) in an armband on the forearm feeds the Nano Mini-B port through a short (20–30 cm) USB-A to Mini-B cable. USB power feeds the Nano 5 V rail, which supplies the flex dividers, the MPU6050 and the AVCC reference, and needs no custom charging or cell-protection circuit.

**Estimated load, not measured:** Nano 25 mA, MPU6050 breakout 5 mA, HC-05 50 mA, flex channels about 0.7 mA nominal (about 0.9 mA worst case) on the 5 V rail, about 81 mA in total; design allowance 150 mA. Estimated runtime with the Redmi 10,000 mAh bank: 10,000 mAh × 3.7 V × 80% ≈ 29.6 Wh; 29.6 Wh ÷ (5 V × 0.15 A) ≈ 39 hours at the allowance and about 73 hours at the 81 mA estimate (calculated, not measured).

**To verify:** measure the current with a USB meter, run a 10–15 minute check that the power bank does not switch off at this low load, and run a 2-hour test. Never connect an unregulated battery to the Nano 5 V pin.

> No circuit assembly, firmware, Android app, or hardware test is claimed as completed.

---

## Engineering risks and troubleshooting

Use observed readings to locate faults. The table lists diagnostic steps, not test results.

![Figure 13. Suggested safe bring-up order](./design-figures/fig13-bringup-order.png)

*Figure 13. Suggested safe bring-up order; no step is represented as completed.*

| Risk | Possible effect | Mitigation / next check |
| :--- | :--- | :--- |
| Flex sensor fragility | Open circuit or intermittent readings | Pre-check resistance, low-strain soldering, flexible leads, strain relief. |
| Sensor-to-sensor spread | Thresholds differ by finger or user | Measure and calibrate each channel independently. |
| ADC/reference variation | Counts do not match expected voltage; effect reduced by the ratiometric 5 V design | Check the 5 V rail and that dividers and AVCC share one net; measure nodes and compare ADC counts to meter. |
| MPU mounting / drift | Axes change; dynamic readings drift | Fix orientation, document axes, measure offsets and drift. |
| HC-05 carrier variation | Overvoltage, wrong UART rate, no connection | Verify exact board marking and UART/VCC documentation first. |
| Similar signs / vocabulary | False candidate labels | Select sensor-observable vocabulary, use time features and UNKNOWN. |
| Android pairing / permissions | Connection unavailable | Pair in Settings, grant `BLUETOOTH_CONNECT`, manage reconnect. |
| Nano resources | Limited RAM and processing headroom | The Nano streams raw telemetry only and avoids heavy float/String libraries; classification runs on the Android phone. |

### Safe handling

Disconnect USB power before rewiring. Keep conductive joints insulated; avoid bending flex-sensor tabs. Use only regulated 5 V USB power for the Nano. Do not wear the breadboard assembly until wiring has been checked and secured. Stop if a part warms unexpectedly or any measurement is outside its documented input range.

> Battery operation is through the USB power bank only. No bare LiPo cell, custom charger or protection circuit is part of this revision.

---

## Team responsibilities

The proposal allocation is retained as written. The Nano architecture change does not reassign project roles.

| Primary responsibility | Team members | Supporting responsibilities |
| :--- | :--- | :--- |
| Project coordination, system integration, proposal/report editing. | Sair Raza Mirza / Ahmad Khamayseh | Requirements tracking, schedule, integration planning, presentation coordination. |
| Hardware and sensor subsystem lead. | Sair Raza Mirza / Ahmad Khamayseh | Flex sensor circuits, IMU interface, glove mounting, component testing, hardware documentation. |
| Embedded software and Arduino Nano lead. | Mohammed Noman / Mahmoud Amin Mahmoud Quran | Sensor acquisition, calibration firmware, communication, preprocessing, output integration. |
| Dataset and machine learning evaluation lead. | Ahmad Khamayseh / Mohammed Noman / Sair Raza Mirza | Data protocol, preprocessing analysis, classifier comparison, metrics, evaluation tables. |

> **Shared responsibilities — all members.** All members will contribute to literature review, technical drawings, testing, meeting preparation, and the final report. The team will maintain meeting agendas, action items, and a shared progress record. Procurement and budget decisions will be reviewed with the supervisor before purchases.

Technical specifications, calculation bases, supplier snapshots and reference projects are indexed below. HC-05 listing is not sufficient to identify its carrier-board circuit or input limits.

---

## Technical references

Sources are numbered by first technical topic and identify which specific claims they support.

1. **Arduino.** Arduino Nano A000005 datasheet and pinout, current linked edition (modified 2026). Board SKU, ATmega328P, USB connector, pin descriptions, and 3V3 output maximum; no guaranteed 3V3 tolerance stated.
2. **Microchip.** ATmega48A/PA/88A/PA/168A/PA/328/P megaAVR data sheet, DS40002061A (covers the ATmega328P). 10-bit ADC, 0–VCC ADC input range, AVCC reference, and package-dependent A6 analog-only input.
3. **Adafruit.** MPU6050 6-DoF breakout #3886 pinout guide. This exact breakout's VIN regulator, logic level shifting, pull-ups and address selection; not a generic clone.
4. **TDK InvenSense.** MPU-6000/MPU-6050 Product Specification PS-MPU-6000A-00, Rev 3.4. Sensor chip electrical and functional specifications, not breakout-board circuitry.
5. **Spectra Symbol.** Flex Sensor FS datasheet, Rev A2 (copy hosted by SparkFun; manufacturer downloads at spectrasymbol.com/resources/sensor-info-downloads). Selected FS-L-055-253-ST: 25 kΩ nominal flat, ±30% flat tolerance, 45–125 kΩ bend range depending on radius, 55.37 mm active length.
6. **DigiKey.** FS-L-055-253-ST product listing. Public price $7.87 each and available quantity shown on exact product page when checked 6 Dec 2026; stock/price can change.
7. **Adafruit.** Product listing #3886. Price/stock evidence only; technical breakout claims are supported by [3].
8. **Android Developers.** Connect to Bluetooth devices. Classic Bluetooth pairing and connection guidance; does not validate TalkGlove.
9. **Android Developers.** BluetoothSocket API. RFCOMM client workflow and platform API reference.
10. **EdisonStore Georgia.** Combined HC-05/HC-06 product listing. Listing does not identify carrier PCB variant; exact carrier variant, VCC and RXD limits remain TBD.
11. **National Bank of Georgia.** Official USD/GEL rates. Conversion basis for this package: 1 USD = 2.5902 GEL, dated 6 Dec 2026 (published/displayed 5 Dec, rate for 4 Dec).
12. **Arduino Project Hub.** "Sensor glove for sign language translation," ayooluwa98 (user-supplied PDF/page). Historical reference; the design differs from this Nano/MPU6050 system.
13. **Arduino Project Hub.** "Sign Glove," Rushil Saraswat (user-supplied link). Separate project from [12], not used as selected architecture evidence.
14. **ITead Studio.** HC-05 Bluetooth to Serial Port Module datasheet, 18 June 2010 (copy hosted by the MIT App Inventor community). Module-level SPP description and AT commands; does not identify a specific carrier board.
15. **HC-03/05 Embedded Bluetooth Serial Communication Module**, AT command set, last revised April 2011 (hosted copy). AT command syntax, including the UART setting; confirm against the exact module.

---

## Firmware timing budget

Calculated for one 50 ms TG1 frame on a 16 MHz Nano. The sketch exists ([`firmware/talkglove_telemetry.ino`](../firmware/talkglove_telemetry.ino)) and runs on the virtual glove, but it has not been timed on a real Nano yet.

The firmware sends one TG1 line every 50 ms. It reads all five fingers and the MPU6050 at the start of each frame, so every field in a line describes the same moment to within about 3 ms, then formats and sends the line.

![Figure 14. Calculated time use inside one frame](./design-figures/fig14-frame-timing.jpg)

*Figure 14. Calculated time use inside one frame for the longest possible line and a typical line.*

| Stage | Calculation | Time | Share of 50 ms |
| :--- | :--- | :--- | :--- |
| ADC, 5 fingers | 10 conversions (each channel read twice, first read thrown away) × 13 ADC clocks at 125 kHz (prescaler 128) = 1.04 ms, plus call overhead | ≈1.1 ms | 2% |
| MPU6050 read | One 14-byte burst from register 0x3B: about 156 bit times at 100 kHz, plus Wire library overhead | ≈1.7 ms | 3% |
| Formatting | Integers printed field by field; no `String` objects and no floats | ≈0.5 ms (estimate) | 1% |
| HC-05 send | 100 bytes × 10 bits ÷ 38,400 baud (field-allowance worst case; the longest line the value ranges can actually produce is 94 bytes, 24.5 ms). A typical 63-byte line takes 16.4 ms | 26.0 ms | 52% |
| Total / slack | Work in the worst case, then idle time until the next frame starts | ≈29.3 / 20.7 ms | 59% / 41% |

### What the AltSoftSerial send means

- **Program time.** `print()` copies each byte into AltSoftSerial's 68-byte transmit buffer and a Timer1 interrupt shifts the bits out on D9. The line is still about 26 ms on the wire, but the program waits only when the buffer is full: for the 100-byte worst case that is about 33 bytes, ≈8.6 ms. The rest of the line goes out in the background while `loop()` is idle, well inside the 50 ms frame.
- **Interrupts.** AltSoftSerial uses Timer1 compare and capture interrupts, a few microseconds each, and never holds interrupts off for a whole byte, so Timer0 and `millis()` are not disturbed. The cost is Timer1: PWM on D10 is unavailable (and D9 is the TX pin), which the design does not use.
- **Receiving on D8.** AltSoftSerial can receive while it sends, so a later phone-to-glove command would not be lost during a TG1 line. Version 1 is still one-way (glove to phone).
- **Earlier design.** Rev 2.4 drafts used SoftwareSerial on D2/D3. It was replaced because it blocks interrupts for each byte and blocks the program for the whole line.
- **Keeping 20 Hz.** The loop waits for a fixed schedule (next frame time + 50 ms) instead of `delay(50)`, so the work time does not stretch the period. If the loop falls a whole period or more behind, the missed frames are skipped and their sequence numbers are used up, so the phone sees the gap and the uptime agrees with it.
- **I²C speed and timeout.** 400 kHz would save about 1.2 ms but is not needed. 100 kHz is the Wire default and leaves more margin for the breakout's pull-ups and level shifters. `Wire.setWireTimeout(3000, true)` stops a loose I²C wire from hanging `loop()`: the IMU fields read 0 and the sketch retries the MPU6050 once per second.

> **To measure in bring-up step 7:** record `micros()` at each stage boundary for 1,000 frames and report the slowest frame, and compare `uptime_ms` with the phone clock over the 10-minute stream to confirm that `millis()` does not drift.

---

## MPU6050 register configuration

Register values for the direct 14-byte read without a driver library. Implemented in the firmware; not yet tried on a real MPU6050.

At startup the firmware checks WHO_AM_I at I²C address 0x68, wakes the MPU6050 and writes four setup registers. Every frame it then reads the 14 data bytes in one burst, as timed above. The INT pin stays unconnected: with a 100 Hz internal rate and a 10 Hz filter, polling always finds a fresh, filtered sample.

| Register | Address | Value | Setting | Why |
| :--- | :--- | :--- | :--- | :--- |
| WHO_AM_I | 0x75 | read 0x68 | Startup check | Confirms the right chip answers at address 0x68 before anything is written; otherwise the IMU fields stay 0 and init is retried once per second |
| PWR_MGMT_1 | 0x6B | 0x01 | Wake from sleep; clock from the X-gyro PLL | The chip starts asleep; the datasheet recommends a gyro clock over the internal 8 MHz oscillator for stability |
| SMPLRT_DIV | 0x19 | 0x09 | Sample rate 1 kHz ÷ (1 + 9) = 100 Hz | Five new samples per 50 ms frame, so each read is at most 10 ms old |
| CONFIG | 0x1A | 0x05 | Low-pass filter DLPF_CFG = 5: about 10 Hz bandwidth, about 14 ms delay | 20 Hz sampling can only follow motion up to 10 Hz; the filter removes faster shake that would alias. Hand signs move slower |
| GYRO_CONFIG | 0x1B | 0x08 | ±500 °/s range, 65.5 counts per °/s | Fast wrist turns and waves can pass 250 °/s; 500 keeps headroom |
| ACCEL_CONFIG | 0x1C | 0x08 | ±4 g range, 8,192 counts per g | Quick hand moves can pass 2 g; resolution is still 0.12 mg |
| Data | 0x3B–0x48 | read 14 bytes | Accel X, Y, Z, temperature, gyro X, Y, Z (16-bit, high byte first) | One burst keeps all six axes from the same sample; temperature is not sent |

### Scaling to TG1 units

The Nano converts the raw readings to the TG1 units with whole-number math, because floating point is slow on the ATmega328P. On the Nano an `int` is 16 bits, so each product is done as a 32-bit `long`. Division rounds toward zero, which loses less than one TG1 unit.

| TG1 field | Raw to TG1 | Range | Fits the TG1 field? |
| :--- | :--- | :--- | :--- |
| ax, ay, az (mg) | raw × 1000 ÷ 8192, done as `(long) raw × 125 ÷ 1024` | −4,000 to +3,999 mg in whole mg | "−4000" is 5 characters; TG1 allows 6 |
| gx, gy, gz (mdps) | raw × 1000 ÷ 65.5, done as `(long) raw × 2000 ÷ 131` | −500,274 to +500,259 mdps; step 15.3 mdps | "−500274" is 7 characters; TG1 allows 8 |

### Why these choices

- **Range against resolution.** The wider ranges halve the resolution, but 15 mdps and 0.12 mg are far below what a moving hand produces, while clipping during a fast YES nod or a wave would destroy the feature the recognizer needs.
- **Filter delay.** The 10 Hz filter adds about 14 ms of delay, which is small next to the 300–700 ms hold time for a sign.
- **Offsets.** The datasheet allows a zero-rate offset of about ±20 °/s for the gyroscope and about ±50 mg (X, Y) and ±80 mg (Z) for the accelerometer [4]. The Nano sends uncorrected values. The app never needs them removed: it judges motion by how much each axis varies around its own 1 s mean, so a constant offset (and gravity) cancels out (see [Recognition logic](#recognition-logic)).
- **Axes.** Which glove direction each axis points to is set by how the breakout is mounted, and is recorded in bring-up step 6.

> **Source.** Register addresses and filter settings come from TDK InvenSense, *MPU-6000/MPU-6050 Register Map and Descriptions*, RM-MPU-6000A-00. It is cited here because the reference list is full; reference [4] covers the chip's electrical specifications.

---

## Flex sensor resolution and filtering

Calculated from the 5 V divider in [Calculated divider range](#calculated-divider-range-not-measured). Noise and the bend-to-resistance relationship are assumptions until bring-up step 5.

```
N = 1023 × 10 kΩ / (R_flex + 10 kΩ)
```

The reading N is a curve in R_flex, so each extra kΩ of bend moves the count less as the finger closes. If resistance rises evenly with bend angle, a half-bent finger already reads 61–79% of the way from flat to fist in raw counts (Figure 15, left). Converting each count back to resistance first makes the scale even (right), so the recognizer works in resistance, as described under [Recognition logic](#recognition-logic). On firmware streams from the virtual glove this raised accuracy from about 82% to about 96–98%.

![Figure 15. Calculated ADC counts and resistance-normalized finger value against bend](./design-figures/fig15-flex-resolution.jpg)

*Figure 15. Calculated ADC counts and resistance-normalized finger value against bend, for sensors at both ends of the datasheet bend range.*

| Quantity | Value | Basis |
| :--- | :--- | :--- |
| One ADC count | 4.88 mV at 5 V. Decisions use counts, so the exact rail voltage does not matter | Calculation |
| Sensitivity | 8.4 counts per kΩ when flat (25 kΩ), 3.4 at 45 kΩ, 0.56 at 125 kΩ | Slope of the divider curve |
| Counts over a 90° bend | 107 counts (sensor reaching 45 kΩ) to 217 counts (reaching 125 kΩ): about 1.2–2.4 counts per degree on average | Assumes the bend reaches the datasheet range [5] |
| Expected noise | About ±2 counts | Assumption from the ADC accuracy [2]; measure in step 5 |
| Noise in bend units | ±0.025 of the 0–1 bend scale near fist for nominal sensors; up to ±0.042 for a worst-case tolerance sensor (32.5 kΩ flat, 45 kΩ bent) and ±0.049 for the smallest span the app accepts | After conversion back to resistance |
| Margin to beat | Half the distance between neighbouring S, H and B codes (0.25 per finger) and the 0.3 reject margin | Recognition logic below |

### What the 0.1 µF capacitor does

Each node sees R_flex ∥ 10 kΩ = 6.36–9.26 kΩ, so with 0.1 µF the time constant is 0.64–0.93 ms and the cutoff is about 172–250 Hz. The node settles within about 5 ms of a bend, well inside one 50 ms frame, so the capacitor adds no visible lag. It holds the node steady while the ADC's 14 pF sampling capacitor charges, so the charge-sharing error is about 0.05 count. It is not an anti-alias filter at 20 Hz: anything above 10 Hz folds back. Mains hum at 50 Hz would appear as a 10 Hz ripple (50 − 2 × 20). If step 5 shows hum, a later firmware version could average several reads per channel, or a 1 µF capacitor (cutoff about 17–25 Hz) could be tried.

> **Verdict.** Electrically, S, H and B can be told apart: even the worst-case noise (±0.049) is under a fifth of the 0.25 half-step between codes. The open questions are physical: how far each finger bends its sensor, whether resistance really rises evenly with angle, sensor hysteresis, glove slip and the thumb's different bend line. Half-bent (H) is the weakest state and should be checked first in bring-up step 5.

---

## Recognition logic

What the Android app ([`android/demo-v2`](../android/demo-v2/), module `:classifier`) does. Every threshold is a starting value to tune on the first recorded sessions; it has been tested on the simulator and the virtual glove, not on a real glove.

**Bend per finger.** Calibration records each finger's flat and fist readings (2 s each). Every frame, the app turns each count back into the sensor's resistance (no supply voltage is needed) and scales it to a 0–1 bend value b, then averages b over 5 frames (250 ms):

```
R = 10 kΩ × (1023 / N − 1)          b = clamp( (R − R_flat) / (R_fist − R_flat), 0, 1 )
```

If a finger drops fewer than 40 counts from flat to fist, the app asks for that finger to be calibrated again.

**Hand shape.** Each sign in the list has a finger code (S = 0, H = 0.5, B = 1 per finger). The app picks the code nearest to the five b values by summed distance (L1), as the offline `tools/recognize.py` does. The result is UNKNOWN if the nearest code is more than 1.0 away, or if the second-nearest is less than 0.3 further away. A plain fist (all B) is added as a shape, for YES. The open-hand family (index to little S) and the fist family ignore the thumb on purpose, so B, 5, HELLO and clear text share one gate and the thumb then separates B from 5.

**Motion.** Judged every frame over the last 1 s (20 frames) of IMU data, once at least 8 frames are in the window. Each axis is measured as its spread (standard deviation) around its own 1 s mean. That is a high-pass: gravity and the gyro offset are constant over the window, so they cancel at any hand tilt, and nothing has to be subtracted.

| Motion | Rule (default values) |
| :--- | :--- |
| NOD | Gyro spread on the nod axis (X) ≥ 40 °/s and at least 1.5 × either other axis |
| WAVE | Gyro spread on the wave axis (Z) ≥ 50 °/s and at least 1.5 × either other axis |
| MOVING | Any gyro axis spread ≥ 30 °/s, or any accelerometer axis spread ≥ 80 mg |
| STILL | None of the above |

There is no separate trigger: the window slides every frame, so a straight outward push with a steady wrist still shows up as accelerometer spread. A trigger on the magnitude |a| was tried and dropped, because a push at right angles to gravity hardly changes |a| (0.3 g sideways moves |a| by only 0.045 g).

**Decision.**

| Hand shape | Motion | Result |
| :--- | :--- | :--- |
| Open hand (thumb any state) | WAVE | Clear text |
| Open hand (thumb any state) | NOD or MOVING | HELLO |
| Open hand | STILL | B (thumb bent) or 5 (thumb straight) |
| Fist | NOD | YES |
| Fist | STILL | A |
| Fist | WAVE or MOVING | UNKNOWN |
| Any other listed shape | STILL or MOVING | That sign |
| Any other listed shape | NOD or WAVE | UNKNOWN (the hand is not holding a sign) |
| No shape accepted (reject rule) | Any | UNKNOWN, except that motion alone still decides HELLO, clear text and YES within the open-hand and fist families |

**Hold.** A result must hold for 300 ms (6 frames) to count, or 700 ms (14 frames) for still B, 5 and A and for HELLO, so that the motion signs that start from those shapes have time to show. Each sign is committed once; repeating it needs a break in between. UNKNOWN is shown but never spoken. On the virtual glove, moving signs commit in a median of 0.6–1.0 s.

> **Not on the list.** J would use the I shape (little finger up) with a roll of about 90° one way; Z would use the index finger alone with three yaw strokes of alternating direction. Neither is implemented.

![Figure 16. Recognition as implemented in the app](./design-figures/fig16-recognition-app.png)

*Figure 16. Recognition as implemented in the app, one step per TG1 frame. It replaces the first proposal (S/H/B dead zones, a 60 °/s motion trigger and a 400 ms hold).*

---

## Android app architecture

The app is in [`android/demo-v2`](../android/demo-v2/): Kotlin with Jetpack Compose and Coroutines, for Android 8.0 (API 26) and later. Everything after the source works the same with the real glove, the built-in simulator or a replayed recording, so the parser, counters and classifier are unit-tested on the JVM without hardware, and recorded logs can be replayed.

![Figure 17. App blocks and data flow as implemented](./design-figures/fig17-app-structure.png)

*Figure 17. App blocks and data flow as implemented, in three modules: `:tg1` (protocol, parser, link counters, simulator), `:classifier` and `:app` (sources, screens, speech). The five tabs are Translate, Talk, Monitor, Review and Calibrate.*

### Link counters

| Counter | What it counts | Used for |
| :--- | :--- | :--- |
| bad | Lines that arrive but fail: tag is not TG1, not 14 fields, a field is not an integer or out of range, or the line is over 192 bytes (the frame budget) | Shows garbled data: wrong baud, wiring or level problems |
| lost | Sum of (sequence − last sequence − 1) whenever the sequence jumps forward and the glove's uptime agrees with the jump | Lost-line rate in the 10-minute phone test = lost ÷ (received + lost) |
| seq glitches | Forward jumps that the uptime does not back up (between 0.5× and 1.5× the jump + 2 frames), e.g. one corrupted digit that still parses. Not counted as lost, and the expected sequence follows the uptime | Stops one garbled number from inflating the lost count |
| resets | Sequence and uptime both go backwards | Logged, not counted as lost |
| out of order | Sequence goes backwards while uptime does not | Logged |

> **Why the counters are separate.** A garbled line raises *bad* (and the next good line may show *lost*), while a line lost in the air raises only *lost*. Comparing the two tells a wiring or baud fault apart from a weak radio link during the 10-minute phone test.

### Recording CSV

Calibration and labelled recordings are exported through Android's document picker (`CreateDocument`), so no storage permission is needed on Android 10 and later. Values stay in raw counts, mg and mdps, as the calibration plan requires; the classifier converts counts to resistance when it loads a calibration. One row per frame, in the `tools/collect.py` layout:

| Column | Content |
| :--- | :--- |
| user | Anonymous signer code |
| sign | Label: a sign, UNKNOWN, or `CAL_FLAT` / `CAL_FIST` for the calibration runs |
| rep | Repetition number |
| seq … gz_mdps | The TG1 fields as received (sequence, uptime, five flex counts, six IMU values) |

---

## Requirements and acceptance targets

Every value below is a target for future testing, not a result. Nothing has been measured on hardware yet.

The table turns the design into checkable goals. "Doc" means the value already appears elsewhere in this document; "Proposed" means it is new and needs team and advisor approval. Test IDs (T1–T7) refer to the [test plan](#test-and-evaluation-plan).

| ID | Requirement | Target | Source | How verified |
| :--- | :--- | :--- | :--- | :--- |
| R1 | Vocabulary | 10–15 approved signs, including UNKNOWN as an output | Doc | Approved sign list, after advisor review |
| R2 | Recognition accuracy, static signs | At least 85% correct per signer after calibration | Proposed | T5 confusion matrix |
| R3 | Recognition accuracy, moving signs | At least 70% correct (YES, HELLO, clear text) | Proposed | T5 confusion matrix |
| R4 | Wrong word shown | At most 5% of valid attempts | Proposed | T5: off-diagonal cells |
| R5 | UNKNOWN on valid signs | At most 15% of valid attempts | Proposed | T5: UNKNOWN column |
| R6 | Reject of non-list hand shapes | At least 80% shown as UNKNOWN | Proposed | T5 reject trials |
| R7a | Delay, static sign formed to word shown | At most 1.0 s, including the 300–700 ms hold (about 0.5 s end to end for most signs) | Proposed | T6 latency log |
| R7b | Delay, moving sign started to word shown | At most 1.4 s (needs most of the 1 s motion window) | Proposed | T6 latency log |
| R8 | Telemetry rate | 20 Hz (one TG1 line every 50 ms) at 38,400 baud | Doc | T2 sequence and time stamps |
| R9 | Link reliability | At most 1% lost lines in a 10-minute stream | Doc test, proposed limit | T2 10-minute stream |
| R10 | Bluetooth range | Reliable link (R9) at 3 m, phone in pocket or hand | Proposed | T2 range test |
| R11 | Supply current and runtime | At most 150 mA; about 21 h calculated; 2-hour run with no power-bank shutoff | Doc | T3 USB meter and 2-hour run |
| R12 | Calibration time | About 30 s per session | Proposed (user guide) | T4 timed calibration |
| R13 | Electrical safety | ADC nodes within 0–5 V; no unexpected heating | Doc | T1 meter checks (steps 1–8) |

> **Note on the proposed numbers.** The accuracy, delay, range and reject targets are starting points chosen for a five-sensor glove with a small vocabulary. They should be agreed with the advisor before testing begins and may be revised once bench data exists; any revision will be recorded with its reason.

---

## Test and evaluation plan

Planned tests only. No hardware test has been run and no result is claimed.

Tests follow the evidence-gated bring-up order: no recognition testing starts until steps 1–9 of the bring-up checklist have passed. Each test names the requirements it checks.

### Test stages

| Test | What is done | Checks |
| :--- | :--- | :--- |
| T1 Bench bring-up | Steps 1–8 of the bring-up checklist: rail, divider nodes, ADC channels, IMU axes, UART levels | R13; all meter readings recorded |
| T2 Link and range | 10-minute TG1 stream to a serial terminal app, then to the TalkGlove app; repeat at 1 m and 3 m | R8, R9, R10 |
| T3 Power | USB meter current during streaming; 2-hour run on the power bank | R11 |
| T4 Calibration | Flat and fist readings per finger, repeated after re-wearing; time each calibration | R12; spread recorded per finger |
| T5 Recognition | Protocol below; confusion matrix with an UNKNOWN column | R1–R6 |
| T6 Delay | App log time stamps from the first frame of a sign to the word on screen | R7a, R7b: median and slowest 5% |
| T7 End-to-end session | One full session per signer following the planned user guide | All targets; issues logged |

### Recognition protocol (proposed)

| Item | Plan |
| :--- | :--- |
| Signers | At least 4 (team members); more volunteers only with written consent |
| Sessions | 3 per signer on different days; the glove is taken off, re-worn and recalibrated each time |
| Tries | 10 per sign per session in random order, plus 10 tries of 2 hand shapes that are not in the list (reject test) |
| Total | About 1,800 sign attempts and 240 reject attempts for 15 signs (4 × 3 × 10 × 15, and 4 × 3 × 10 × 2), of which 1,200 and 160 (sessions 2–3) are scored |
| Tuning vs. testing | Thresholds are set from session 1 only; sessions 2–3 are used for scoring. A leave-one-signer-out check shows how well the rules carry over to a new hand |
| Recorded data | Raw TG1 logs (CSV), calibration file, phone model and Android version, glove-fit notes |

### Metrics and pass rule

Results will be reported as a 15 × 16 confusion matrix (true sign by shown word, plus UNKNOWN), per-sign and per-signer accuracy, wrong-word rate, UNKNOWN rate, reject rate, median and slowest-5% delay, and lost-line percentage. The system passes when R2–R11 are met on sessions 2–3. A sign that stays below its accuracy target, or is often confused with one other sign, will be replaced, as the sign list already allows.

> **Honesty rule.** All tables in the final report will state the number of signers, sessions and attempts behind each figure, and will keep the raw logs so the numbers can be checked.

---

## Appendix A: Planned user guide

**Planned use.** Nothing has been built or tested yet. This appendix describes how the finished glove and app are meant to be used.

TalkGlove will be a one-hand glove that recognizes about 15 selected American Sign Language (ASL) signs and gestures and shows each one as a word on an Android phone, with optional spoken output. It is meant for short, simple exchanges between a signer and a hearing person who does not sign. It is not a full ASL translator: it reads one hand only, will not read facial expressions, two-handed signs, full fingerspelled words or sentence grammar, and understands only the signs in the list (Figure U4).

**What the user will need:** the glove, with five bend sensors and a small motion-sensor pod on the back of the hand and an electronics box on the forearm just behind the wrist (see hardware/3d-model/; final mounting to be confirmed during assembly); a USB power bank, giving about 21 hours calculated at a 150 mA design allowance (not measured; power-bank auto-shutoff at low load still to be verified); and an Android phone with Bluetooth and the TalkGlove app.

![Figure U1. What the user will wear and hold](./design-figures/figU1-what-user-wears.jpg)

*Figure U1. What the user will wear and hold. Simplified illustration, not to scale.*

### A session, step by step

![Figure U2. Planned session](./design-figures/figU2-session-steps.jpg)

*Figure U2. Planned session, from charging the power bank to reading and hearing the word.*

Before the first session, the user pairs the glove in the phone's Bluetooth settings, where it appears as HC-05 (or TalkGlove once renamed via `AT+NAME`); after that, the app connects from its device list. Calibration is repeated every session because readings change with hand size, how the glove sits and temperature. Both times are targets to be set during testing: about 30 seconds for calibration and about half a second of holding per sign.

### What the app will show

![Figure U3. Simplified end-user concept](./design-figures/figU3-app-screens.jpg)

*Figure U3. Simplified end-user concept: a recognized word (left) and an UNKNOWN result (right). The final app layout may differ.*

### Planned signs (version 1)

![Figure U4. Planned version 1 signs](./design-figures/figU4-planned-signs.jpg)

*Figure U4. Planned version 1 signs with expected finger positions. Provisional and not measured.*

### Tips, care and troubleshooting

> **Tips.** Sign slowly, hold each sign steady and pause briefly between signs. If the glove shifts during use, straighten it and recalibrate. Keep the phone within a few meters.

> **Care and safety.** Power the glove only from a USB power bank, never a loose or bare battery. Do not fold or crease the bend sensors, and do not bend them where the wires attach. Keep the glove dry and take it off before washing hands. If the electronics box feels warm, unplug the power bank and stop using the glove.

| Problem | What to do |
| :--- | :--- |
| TalkGlove does not appear in the app's list | Check the USB cable and power bank, then pair HC-05 (or TalkGlove once renamed via `AT+NAME`) in the phone's Bluetooth settings. |
| The app says Disconnected | Check the power bank, move the phone closer and reconnect in the app. |
| UNKNOWN appears often | Recalibrate, then sign more slowly and hold each sign steady (about half a second). |
| Wrong word appears | Straighten the glove and recalibrate. Note the confused pair of signs for the team. |
| No speech | Turn on speech in the app and raise the phone's media volume. |

---

## Revision history

| Revision | Changes |
| :--- | :--- |
| **2.4** | Flex dividers moved to the 5 V rail; divider math, schematic, checklist and power section updated. Technical detail added (firmware timing, MPU6050 registers, flex resolution, recognition logic, app architecture, requirements, test plan) and aligned with the firmware and app: tilt-proof motion window, split delay targets R7a/R7b, sequence-glitch guard, corrected gyro range and line length. |
| 2.3 | Updated after advisor review: electrical schematic, UART rate, proposed sign list, power supply design and layout corrections. |

No purchases or physical validation are recorded. The firmware and the Android app exist and have been run against the simulator and the virtual glove, not on hardware.
