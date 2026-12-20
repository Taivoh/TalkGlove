# Hardware Wiring & Bring-Up Checklist

## 1. Core Components (Rev 2.4)
* **Controller:** Arduino Nano V3.0 (CH340 clone, ATmega328P, 5 V, 16 MHz, Mini-B USB); same pinout as the classic Nano A000005
* **Flex Sensors:** 5x Spectra Symbol FS-L-055-253-ST (25 kOhm nominal flat +-30%, 45-125 kOhm bent)
* **Motion Sensor:** Adafruit MPU6050 Breakout #3886 (Do NOT use generic GY-521 clones)
* **Bluetooth:** HC-05 Classic SPP Module (Verify carrier board VCC/RXD limits before powering)
* **Power Supply:** Forearm-worn Redmi 10,000 mAh USB power bank (5 V regulated, >=1 A) via a short USB-A to Mini-B cable
* **Connectors (wrist PCB):** J1 6-pin XH for the five flex sensors (5 V, A0, A1, A2, A3, A6); J2 4-pin XH for the MPU6050 cable (5 V, GND, SDA, SCL)

## 2. Flex Sensor Divider Circuit (Build 5 Independent Channels)
* **Topology:** Nano 5V (same net as AVCC) -> Flex Sensor -> ADC Node -> 10 kOhm Resistor (+-1% metal-film) -> GND
* **Filtering:** Place one 0.1 uF ceramic capacitor between each ADC Node and GND.
* **Rule:** Share ONLY the 5V and GND rails. Never connect the 5 ADC nodes together.

## 3. HC-05 Logic Level Divider (Mandatory)
* HC-05 TXD -> Nano D8 (AltSoftSerial RX).
* Nano D9 (AltSoftSerial TX, 5 V) -> 1 kOhm resistor -> HC-05 RXD -> 2 kOhm resistor -> GND (~3.33 V).
* Link: 38,400 baud 8N1 (`AT+UART=38400,0,0`). D10 PWM is unavailable while AltSoftSerial runs. Keep the HC-05 off D0/D1: those are the USB debug link (115,200 baud).

## 4. Safe Bring-Up Order (Stop if any check fails)
1. **Board Check:** Confirm the Nano V3.0 (CH340 clone) has an ATmega328P, 5 V / 16 MHz, and install the CH340 driver (upload may need "ATmega328P (Old Bootloader)").
2. **Power Rails:** Measure the 5V rail (3V3 unused, reference only) with a multimeter before connecting sensors.
3. **Flex Channels:** Measure flat/bent resistance first. Build dividers one by one and verify node voltage (~1.43 V flat, falling toward ~0.37 V at full bend) before connecting to A0, A1, A2, A3, A6.
4. **IMU Check:** Wire Adafruit #3886 (VIN->5V, GND->GND, SDA->A4, SCL->A5; AD0 not connected = 0x68; INT not connected, firmware polls) and confirm 0x68 on I2C scan.
5. **Bluetooth Check:** Verify HC-05 carrier PCB regulator before connecting VCC.
