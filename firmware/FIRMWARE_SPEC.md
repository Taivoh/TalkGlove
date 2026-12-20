# Arduino Nano Firmware Specification

## 1. Scope (Version 1)
* Read 5 analog flex channels (A0, A1, A2, A3, A6) and MPU6050 over I2C (0x68).
* Output raw telemetry lines every 50 ms (20 Hz)—no on-board gesture classification in v1.
* **Board:** Arduino Nano V3.0 (CH340 clone, 5 V / ATmega328P, 16 MHz); same pinout as the classic Nano A000005. FQBN `arduino:avr:nano` (`cpu=atmega328old` if the clone has the old bootloader).
* **Acceptance Criterion:** Compile for Arduino Nano (ATmega328P) and log IDE/core version, compiler warnings, and Flash/RAM usage (see section 6).

## 2. Pin Map & Interfaces
* **ADC:** A0 (Thumb), A1 (Index), A2 (Middle), A3 (Ring), A6 (Little - analog only). Perform a dummy analogRead() before each real read to let the ADC multiplexer settle.
* **I2C (Wire):** A4 (SDA), A5 (SCL), 100 kHz. At startup check WHO_AM_I (0x75) = 0x68, then PWR_MGMT_1 = 0x01 (PLL clock), SMPLRT_DIV = 0x09 (100 Hz), CONFIG = 0x05 (~10 Hz low-pass), GYRO_CONFIG = 0x08 (+-500 deg/s), ACCEL_CONFIG = 0x08 (+-4 g). See the design doc, "MPU6050 register configuration".
* **HC-05 link (AltSoftSerial):** D8 (RX from HC-05 TXD), D9 (TX to HC-05 RXD through the 1 kΩ / 2 kΩ divider, ~3.3 V) at 38,400 baud 8N1. Library: PJRC [AltSoftSerial](https://github.com/PaulStoffregen/AltSoftSerial) (Library Manager: "AltSoftSerial"). It uses Timer1, so its pins are fixed and PWM on D10 is unavailable (not used by TalkGlove).
* **USB debug link (hardware Serial):** D0/D1 via the Mini-B USB port at 115,200 baud. Separate from the HC-05 link; never wire the HC-05 to D0/D1.
* **Output switch:** `#define TG1_OUT_BT 1` (default) sends TG1 to the HC-05 link only. Set it to `0` to send TG1 over the USB debug link instead, for bench tests with `tools/check_stream.py` and the Wokwi simulation (AltSoftSerial is then not compiled in).
* **IMU fault handling:** if the MPU6050 is missing or a read fails, IMU fields are sent as 0 and the sketch retries init once per second. `Wire.setWireTimeout` keeps a stuck I2C bus from freezing the 20 Hz loop.

## 3. HC-05 Configuration (AT Mode)
Configure at 38,400 baud (Both NL & CR):
* AT+NAME=TalkGlove
* AT+ROLE=0
* AT+UART=38400,0,0

## 4. TG1 Telemetry Packet Format
Comma-separated ASCII ending in CR+LF (14 fields):
TG1,sequence,uptime_ms,thumb_adc,index_adc,middle_adc,ring_adc,little_adc,ax_mg,ay_mg,az_mg,gx_mdps,gy_mdps,gz_mdps

## 5. Timing
* Fixed 50 ms schedule (`nextTick += 50`), not `delay(50)`. If the loop falls a whole period or more behind, the missed frames are skipped and their sequence numbers are used up, so the phone sees the gap and `uptime_ms` agrees with it.

## 6. Compilation Status
Design Stage: the sketch compiles, but it has **not** been run on a Nano or with a real HC-05. It has only run on the virtual glove (`simulation/host`).

Build (20 Dec 2026): arduino-cli 1.3.1, core `arduino:avr` 1.8.6, avr-gcc 7.3.0, AltSoftSerial 1.4, board `arduino:avr:nano:cpu=atmega328`. 0 errors and 0 warnings in the sketch (`--warnings all`; the only warnings are unused parameters inside the Arduino core's `new.cpp`). The old-bootloader option (`cpu=atmega328old`) gives the same sizes.

Default build (`TG1_OUT_BT 1`, HC-05 on AltSoftSerial D8/D9):
```
Sketch uses 6996 bytes (22%) of program storage space. Maximum is 30720 bytes.
Global variables use 615 bytes (30%) of dynamic memory, leaving 1433 bytes for local variables. Maximum is 2048 bytes.
```

USB bench build (`TG1_OUT_BT 0`, TG1 on USB Serial at 115,200 baud):
```
Sketch uses 5618 bytes (18%) of program storage space. Maximum is 30720 bytes.
Global variables use 421 bytes (20%) of dynamic memory, leaving 1627 bytes for local variables. Maximum is 2048 bytes.
```
