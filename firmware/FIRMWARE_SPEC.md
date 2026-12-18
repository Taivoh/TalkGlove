# Arduino Nano Firmware Specification

## 1. Scope (Version 1)
* Read 5 analog flex channels (A0, A1, A2, A3, A6) and MPU6050 over I2C (0x68).
* Output raw telemetry lines every 50 ms (20 Hz)—no on-board gesture classification in v1.
* **Acceptance Criterion:** Compile for classic Arduino Nano (ATmega328P) and log IDE/core version, compiler warnings, and Flash/RAM usage.

## 2. Pin Map & Interfaces
* **ADC:** A0 (Thumb), A1 (Index), A2 (Middle), A3 (Ring), A6 (Little - analog only). Perform a dummy analogRead() before each real read to let the ADC multiplexer settle.
* **I2C (Wire):** A4 (SDA), A5 (SCL), 100 kHz. At startup check WHO_AM_I (0x75) = 0x68, then PWR_MGMT_1 = 0x01 (PLL clock), SMPLRT_DIV = 0x09 (100 Hz), CONFIG = 0x05 (~10 Hz low-pass), GYRO_CONFIG = 0x08 (+-500 deg/s), ACCEL_CONFIG = 0x08 (+-4 g). See the design doc, "MPU6050 register configuration".
* **UART (SoftwareSerial):** D2 (RX from HC-05 TXD), D3 (TX to HC-05 RXD divider) at 38,400 baud.
* **Output switch:** `#define TG1_OUT_BT 1` (default) sends TG1 to the HC-05. Set it to `0` to send TG1 over USB Serial at 115,200 baud for bench tests with `tools/check_stream.py` and the Wokwi simulation.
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
