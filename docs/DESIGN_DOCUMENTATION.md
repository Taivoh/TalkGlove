# TalkGlove — Design Documentation (Rev 2.4)

**CE490A Senior Design · Ilia State University**
Arduino Nano A000005 · five flex sensors · Adafruit MPU6050 #3886 · HC-05 Classic SPP

**Revision:** 2.4 · **Updated:** 18 December 2026 · **Author:** Ilia State University CE490A TalkGlove Project Team

> Converted to Markdown from `TalkGlove_Design_Documentation_Rev_2_4_with_UserGuide.pdf`. Figures (including the Appendix A user-guide figures U1–U4) are in [`design-figures/`](./design-figures). Page numbers in the text refer to the original PDF.
>
> **Repository status vs. this document (18 Dec 2026):** the text below is the Rev 2.4 document as written. Since it was drafted, the repository has gained a first firmware sketch, [`firmware/talkglove_telemetry.ino`](../firmware/talkglove_telemetry.ino) (TG1 at 20 Hz over USB serial at 115,200 baud; HC-05 at 38,400 baud not wired in yet), and the Android companion app, [`android/demo-v2`](../android/demo-v2/), with the HC-05 Bluetooth link, recognition and speech. Neither has been tested on hardware yet; both have been run against the simulator and the virtual glove.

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
| 17–18 | [Planned User Guide (Appendix A)](#appendix-a-planned-user-guide) |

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

No firmware or app source code has been written yet. The Nano firmware, the HC-05 Android companion app (first as a raw-sensor monitor), recognition, confidence/reject logic and speech are all TO BE IMPLEMENTED.

---

## System architecture

The Nano will read raw sensor channels. Recognition is future work; the first app version will be a raw-data monitor.

![Figure 1. Proposed acquisition and communication path](./design-figures/fig01-architecture.jpg)

*Figure 1. Proposed acquisition and communication path. No sensor or wireless link has been physically tested.*

### Subsystem status

| Subsystem | Selected design | Status |
| :--- | :--- | :--- |
| Controller | Official Arduino Nano A000005 · ATmega328P · 5 V | VERIFIED spec; not purchased |
| Finger sensing | Five Spectra Symbol FS-L-055-253-ST sensors; independent dividers from the 5 V rail | VERIFIED spec; SELECTED, not purchased or assembled |
| Motion | Adafruit MPU6050 breakout #3886 · I²C | VERIFIED breakout spec; not purchased or tested |
| Wireless | HC-05 Classic SPP · UART | TBD: product listing found, carrier electrical details unknown |
| Firmware | Arduino Nano sketch: read 5 ADC channels and the MPU6050, send TG1 telemetry lines over HC-05 at 38,400 baud | TO BE IMPLEMENTED |
| Recognition / speech | Rule-based selected-sign recognition; optional Android TTS | TO BE IMPLEMENTED |
| Phone app | Android Bluetooth Classic SPP raw sensor monitor | TO BE IMPLEMENTED |

> The Arduino Project Hub article is used only as a practical reference. It reports three flex sensors were damaged during soldering, leaving three functioning sensors; its original motion sensor was ADXL335 and its downloadable circuit shows a Mega. It does not validate this five-sensor / MPU6050 / Nano design.

---

## Procurement and GEL budget

Prices were checked 6 December 2026. These are public listing prices, not purchase confirmations or delivered-to-Georgia quotes.

![Figure 2. Selected parts and representative supplier/manufacturer images](./design-figures/fig02-component-gallery.jpg)

*Figure 2. Selected parts and representative supplier/manufacturer images. Listing variant or availability remains to be checked before ordering.*

| Part (from Figure 2) | Qty | Role |
| :--- | :--- | :--- |
| Arduino Nano A000005 | 1 | Raw acquisition, ADC, I²C and UART controller |
| Spectra Symbol FS-L-055-253-ST | 5 | Finger bend sensing; five separate channels |
| Adafruit MPU6050 breakout #3886 | 1 | Three-axis accel and angular-rate data |
| HC-05 Classic module | 1 | Bluetooth Classic SPP serial link |
| 10 kΩ ±5% resistors | 5 | One lower leg in each independent flex divider |
| 0.1 µF capacitors | 5 (proposed) | One proposed node-to-ground filter per flex channel |
| Solderless breadboard | 1 | Temporary prototyping and common rails |
| Jumper wires, 10 pcs/pack | 3 packs | Breadboard-to-board signal and rail connections |
| Glove and mounting materials | 1 set | Holds flex sensors, cable strain relief and wiring |
| USB-A to Mini-B cable | 1 | Development/programming power for Nano A000005 |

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

## Arduino Nano A000005 and ADC limits

The pin assignment applies to the official classic A000005 only. Nano Every, Nano R4, Nano 33, and clones are different boards and require review.

![Figure 5. Official classic Nano A000005 pin map](./design-figures/fig05-nano-pinmap.jpg)

*Figure 5. Official classic Nano A000005 pin map; wire labels govern and illustration is not to scale.*

### Pin assignment

| Function | Nano pin | Notes |
| :--- | :--- | :--- |
| Thumb / Index / Middle / Ring flex | A0 / A1 / A2 / A3 | Four independent analog channels |
| Little finger flex | A6 | Analog input only; not a digital I/O |
| MPU6050 SDA / SCL | A4 / A5 | Hardware I²C on classic Nano |
| HC-05 TXD → Nano RX | D2 | SoftwareSerial RX |
| Nano TX → HC-05 RXD | D3 | SoftwareSerial TX; level conversion required |
| Power / common | 5V / GND (3V3 unused) | 5 V: flex dividers and MPU6050 VIN; 3V3: not used |

### Calculated divider range, not measured

The flex sensor is connected in a voltage-divider configuration with a fixed 10 kΩ resistor. The voltage presented to the Arduino Nano analog-to-digital converter (ADC) is calculated as:

```
V_ADC     = V_5V × R_fixed / (R_flex + R_fixed)
ADC count ≈ 1024 × R_fixed / (R_flex + R_fixed)   (independent of the supply voltage)
```

- **Nominal flat condition.** At a nominal supply voltage of 5 V, a nominal flat sensor resistance of 25 kΩ, and a fixed resistor of 10 kΩ, the calculated ADC voltage is approximately 1.429 V (≈293 counts).
- **Full resistance range.** Using the documented flex sensor resistance range of 17.5–125 kΩ and allowing for the fixed resistor's ±5% tolerance (9.5–10.5 kΩ), the calculated ADC voltage envelope is 0.353–1.875 V (≈72–384 counts).
- **Flat-only tolerance range.** For a flat sensor condition alone, the calculated ADC voltage range is 1.131–1.875 V (≈232–384 counts).
- **Bend reference.** With the nominal 10 kΩ resistor, 45 kΩ gives about 0.909 V (≈186 counts) and 125 kΩ about 0.370 V (≈76 counts). Counts are rounded; a real reading can be one count lower.
- **Source impedance.** Each node sees R_flex ∥ R_fixed, 6.36–9.26 kΩ over 17.5–125 kΩ (nominal R_fixed = 10 kΩ), under the ATmega328P 10 kΩ ADC limit [2]; the 0.1 µF capacitor steadies it, and firmware will discard one throwaway `analogRead()` per channel switch.

#### Calculated voltage and ADC count summary

| Condition | Calculated ADC voltage | ADC counts (of 1024) |
| :--- | :--- | :--- |
| Nominal flat condition (25 kΩ, 10 kΩ) | 1.429 V | ≈293 |
| Full sensor and resistor tolerance envelope | 0.353–1.875 V | ≈72–384 |
| Flat-only tolerance range | 1.131–1.875 V | ≈232–384 |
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

---

## HC-05 Classic SPP and Android data path

The selected radio is Bluetooth Classic Serial Port Profile. BLE/NUS and ESP32 UUIDs belong to the old architecture and are not used here.

![Figure 7. Proposed Classic SPP data path](./design-figures/fig07-spp-data-path.jpg)

*Figure 7. Proposed Classic SPP data path; the physical link remains untested.*

| HC-05 signal | Nano signal | Caution |
| :--- | :--- | :--- |
| TXD | D2 (SoftwareSerial RX) | HC-05 output to Nano input; confirm exact module. |
| RXD | D3 (SoftwareSerial TX) through divider | Never connect Nano 5 V TX directly to a bare 3.3 V RXD. |
| GND | Common GND | Required shared reference. |
| VCC | TBD by exact carrier documentation | The local product listing does not identify the carrier circuit. |

A proposed 1 kΩ series / 2 kΩ to ground divider gives about 3.33 V from a nominal 5.0 V TX output. That is a calculation only. Do not connect the module until the chosen carrier's VCC range and RXD maximum are documented. The local listing does not identify the carrier variant [10].

**UART rate.** A worst-case TG1 line is about 100 bytes ("TG1" 3; sequence and uptime up to 10 digits each; five ADC values up to 4 characters; three acceleration values up to 6; three gyro values up to 8; 13 commas; 2-byte line ending). With 10 bits per byte at one line every 50 ms: 100 × 10 × 20 = 20,000 bit/s. At 9600 baud one line takes about 104 ms, so 9600 is insufficient.

**Design value: 38,400 baud** (about 26 ms per line, 52% of each period). SoftwareSerial transmission blocks the program, so sampling must fit in the remaining time. 115,200 is not chosen because SoftwareSerial is unreliable at that rate on a 16 MHz Nano. Still required: write the firmware to use 38,400 baud, set the module with `AT+UART=38400,0,0` [15], and check for lost sequence numbers on hardware.

### Proposed message

```
TG1,sequence,uptime_ms,thumb_adc,index_adc,middle_adc,ring_adc,little_adc,ax_mg,ay_mg,az_mg,gx_mdps,gy_mdps,gz_mdps
```

This is the proposed raw telemetry format for the firmware and app. It is not a recognized-word protocol and has no classifier output. It has not been implemented or transmitted over physical HC-05 hardware.

---

## Electrical schematic

![Figure 8. Electrical schematic of the proposed design](./design-figures/fig08-electrical-schematic.jpg)

*Figure 8. Electrical schematic of the proposed design (pins, supply lines, connections and nominal values). The full-size PDF is supplied separately; not physically verified.*

---

## Recognition target and reject path

Rule-based thresholds are a starting method for future implementation, not an existing feature.

The proposed scope is approximately 10–15 selected ASL signs/handshapes and a small set of simple gestures, subject to feasibility review with five flex sensors and MPU6050 motion data. This is limited scope and does not represent full ASL translation.

![Figure 9. Proposed recognition flow](./design-figures/fig09-recognition-flow.jpg)

*Figure 9. Proposed recognition flow. Every step, including raw acquisition, is TO BE IMPLEMENTED.*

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

> This list is a proposal for future work. No decision thresholds, training data, classifier, accuracy or response-time result is claimed. TalkGlove is not a full ASL translation system.

---

## Firmware and calibration plan

The first firmware version will emit raw sensor telemetry only. No firmware has been written yet.

![Figure 10. Evidence-gated implementation sequence](./design-figures/fig10-implementation-sequence.png)

*Figure 10. Evidence-gated implementation sequence; all steps remain future work.*

| Step | Future action | Evidence to record |
| :--- | :--- | :--- |
| 1 | Inspect the official A000005 board and verify pin labels. | Board SKU and revision photo |
| 2 | Check the 5V rail (3V3 for reference only) with no flex sensors attached. | Meter readings and supply source |
| 3 | Measure each divider node before connecting to an ADC pin; expect about 1.43 V flat, falling toward about 0.37 V at full bend. | Flat/bent voltage and rail values |
| 4 | Write and compile a minimal test sketch that reads the 5 ADC channels and the MPU6050 and prints raw values over USB serial. | IDE/core version, warnings, flash/RAM use |
| 5 | Connect flex channels one at a time and log raw ADC counts. | Channel identity, range, noise, repeatability |
| 6 | Initialize #3886 at 0x68; verify axes and orientation. | I²C scan plus controlled-motion records |
| 7 | Write and compile the raw-telemetry sketch (5 ADC channels + MPU6050, TG1 output at 38,400 baud). | IDE/core version, warnings, flash/RAM use |
| 8 | Verify UART levels and baud using exact HC-05 carrier. Also measure the HC-05 TXD high level and confirm D2 (RX) reads it reliably, with no lost or garbled lines, at the measured USB voltage: a logic high needs at least 0.6 × VCC, about 3.0 V at 5.0 V and 3.15 V at 5.25 V [2]. | HC-05 TXD high level, USB voltage, baud, pair/stream log |
| 9 | Test the phone link with an existing Bluetooth serial terminal app, then write the Android raw-monitor app and repeat the test. | Phone model, Android version, 10-minute lost-sequence count |
| 10 | Only then define calibration and classifier thresholds. | Versioned calibration protocol and trials |

### Calibration notes

Record relaxed and comfortable-bent readings per finger, repeat several trials, keep the glove sensor orientation fixed, and inspect for sensor hysteresis and noise. Measure AVCC with a meter and use the measured value when converting counts to volts; do not assume exactly 5.000 V. Use raw counts until the meter comparison is documented. Because the dividers are ratiometric to AVCC, calibration is stored in raw counts.

> Firmware is TO BE IMPLEMENTED. The first version will not save calibration on the Nano, filter or normalize channels, classify gestures, or send recognized labels. Calibration readings will be taken as raw counts and exported to CSV from the Android app. The proposed 50 ms sampling period is a design target, not measured timing. Acceptance criterion: compile for Arduino Nano (ATmega328P) and record the IDE/core version, warnings and flash/RAM use.

---

## Android raw sensor monitor

The Android app is planned as a raw sensor monitor for a paired Bluetooth Classic SPP device. It has not been written or tested.

![Figure 11. Raw sensor monitor concept](./design-figures/fig11-raw-monitor-app.png)

*Figure 11. Raw sensor monitor concept. It displays counts and IMU axes only; no recognition or speech.*

### Planned software behavior

| Feature | Status |
| :--- | :--- |
| Pair HC-05 in Android Settings; select a paired device in the app | TO BE IMPLEMENTED |
| Open Bluetooth Classic SPP RFCOMM connection | TO BE IMPLEMENTED |
| Parse newline-framed TG1 14-field raw telemetry | TO BE IMPLEMENTED |
| Show five raw ADC channels and six IMU values | TO BE IMPLEMENTED |
| Recognize ASL, confidence/reject, speech output | TO BE IMPLEMENTED |

Android 12 and later require the `BLUETOOTH_CONNECT` runtime permission for paired-device access. The app will request this permission and will require the user to pair the module in Settings first. Bluetooth Classic RFCOMM is the intended transport [8][9]. Firmware/app protocol parity and connection reliability remain to be validated on an actual phone and HC-05 carrier.

> The earlier ESP32 BLE/NUS architecture is not used here. No custom app exists yet for this SPP architecture. Planned phone test: pair the HC-05 with an Android phone, view the TG1 stream in an existing Bluetooth serial terminal app, record the phone model and Android version, stream for 10 minutes and count lost sequence numbers. The same test will be repeated with the custom app once it is built.

---

## Assembly and verification checklist

Assemble only after checking the component markings and measurements. Do not treat the diagram as permission to skip meter checks.

![Figure 12. Proposed assembly arrangement](./design-figures/fig12-assembly-layout.jpg)

*Figure 12. Proposed arrangement only; numbered parts are illustrative and board/module geometry is not a purchasing specification.*

| Order | Check | Stop if |
| :--- | :--- | :--- |
| 1 | Confirm official Nano A000005, ATmega328P and Mini-B USB. | The board is a different Nano variant or unidentified clone. |
| 2 | Confirm all five flex sensor model/lead conditions; measure resistance. | Any channel is open, shorted or physically cracked. |
| 3 | Build one divider at a time without connecting to Nano ADC. | Node voltage has not been measured or exceeds 5 V/GND domain. |
| 4 | Check 5 V rail current and all 5 independent channel nodes. | Channels are accidentally bridged or 5 V rail is overloaded. |
| 5 | Verify Adafruit #3886 label and VIN/SDA/SCL/GND mapping. | A generic breakout was substituted without board docs. |
| 6 | Identify HC-05 carrier; verify VCC, UART max and baud. | RXD limit or module supply is unknown. |
| 7 | Inspect common ground, shorts, strain relief and polarity. | Loose wire, exposed conductor or unknown connector polarity. |
| 8 | Power over USB 5 V; test serial/IMU and app in stages. | Any unexpected heating, reset, unstable reading or odor. |

### Autonomous power supply

**Selected design:** a USB power bank (5 V regulated, at least 1 A and 5000 mAh) feeds the Nano Mini-B port through the USB-A to Mini-B cable and is worn on the forearm or kept in a pocket. USB power feeds the Nano 5 V rail, which supplies the flex dividers, the MPU6050 and the AVCC reference, and needs no custom charging or cell-protection circuit.

**Estimated load, not measured:** Nano 25 mA, MPU6050 breakout 5 mA, HC-05 50 mA, flex channels about 0.7 mA nominal (about 0.9 mA worst case) on the 5 V rail, about 81 mA in total; design allowance 150 mA. Estimated runtime: 5000 mAh × 3.7 V × 85% ≈ 15.7 Wh; 15.7 Wh ÷ (5 V × 0.15 A) ≈ 21 hours.

**To verify:** measure the current with a USB meter, confirm the power bank does not switch off at this low load, and run a 2-hour test. Never connect an unregulated battery to the Nano 5 V pin.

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
| UNKNOWN appears often | Recalibrate, then sign more slowly and hold each sign steady. |
| Wrong word appears | Straighten the glove and recalibrate. Note the confused pair of signs for the team. |
| No speech | Turn on speech in the app and raise the phone's media volume. |

---

## Revision history

| Revision | Changes |
| :--- | :--- |
| **2.4** | Flex dividers moved to the 5 V rail; divider math, schematic, checklist and power section updated. |
| 2.3 | Updated after advisor review: electrical schematic, UART rate, proposed sign list, power supply design and layout corrections. |

No purchases or physical validation are recorded. No firmware or app source code has been written.
