# Arduino Nano Firmware Specification

## 1. Scope (Version 1)
* Read 5 analog flex channels (A0, A1, A2, A3, A6) and MPU6050 over I2C (0x68).
* Output raw telemetry lines every 50 ms (20 Hz)—no on-board gesture classification in v1.
* **Acceptance Criterion:** Compile for classic Arduino Nano (ATmega328P) and log IDE/core version, compiler warnings, and Flash/RAM usage.

## 2. Pin Map & Interfaces
* **ADC:** A0 (Thumb), A1 (Index), A2 (Middle), A3 (Ring), A6 (Little - analog only). Perform a dummy analogRead() before each real read to let the ADC multiplexer settle.
* **I2C (Wire):** A4 (SDA), A5 (SCL). Configure MPU6050 to +-4 g and +-500 deg/s.
* **UART (SoftwareSerial):** D2 (RX from HC-05 TXD), D3 (TX to HC-05 RXD divider) at 38,400 baud.

## 3. HC-05 Configuration (AT Mode)
Configure at 38,400 baud (Both NL & CR):
* AT+NAME=TalkGlove
* AT+ROLE=0
* AT+UART=38400,0,0

## 4. TG1 Telemetry Packet Format
Comma-separated ASCII ending in CR+LF (14 fields):
TG1,sequence,uptime_ms,thumb_adc,index_adc,middle_adc,ring_adc,little_adc,ax_mg,ay_mg,az_mg,gx_mdps,gy_mdps,gz_mdps
