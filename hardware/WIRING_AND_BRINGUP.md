# Hardware Wiring & Bring-Up Checklist

## 1. Core Components (Rev 2.4)
* **Controller:** Official Arduino Nano A000005 (ATmega328P, 5 V, Mini-B USB)
* **Flex Sensors:** 5x Spectra Symbol FS-L-055-253-ST (25 kOhm nominal flat +-30%, 45-125 kOhm bent)
* **Motion Sensor:** Adafruit MPU6050 Breakout #3886 (Do NOT use generic GY-521 clones)
* **Bluetooth:** HC-05 Classic SPP Module (Verify carrier board VCC/RXD limits before powering)
* **Power Supply:** Regulated 5 V USB Power Bank (>=1 A, >=5000 mAh) via Mini-B USB

## 2. Flex Sensor Divider Circuit (Build 5 Independent Channels)
* **Topology:** Nano 5V (same net as AVCC) -> Flex Sensor -> ADC Node -> 10 kOhm Resistor (+-5%) -> GND
* **Filtering:** Place one 0.1 uF ceramic capacitor between each ADC Node and GND.
* **Rule:** Share ONLY the 5V and GND rails. Never connect the 5 ADC nodes together.

## 3. HC-05 Logic Level Divider (Mandatory)
* Nano D3 (5 V TX) -> 1 kOhm resistor -> HC-05 RXD -> 2 kOhm resistor -> GND (~3.33 V).

## 4. Safe Bring-Up Order (Stop if any check fails)
1. **Board Check:** Confirm official A000005 SKU.
2. **Power Rails:** Measure the 5V rail (3V3 unused, reference only) with a multimeter before connecting sensors.
3. **Flex Channels:** Measure flat/bent resistance first. Build dividers one by one and verify node voltage (~1.43 V flat, falling toward ~0.37 V at full bend) before connecting to A0, A1, A2, A3, A6.
4. **IMU Check:** Wire Adafruit #3886 (VIN->5V, GND->GND, SDA->A4, SCL->A5) and confirm 0x68 on I2C scan.
5. **Bluetooth Check:** Verify HC-05 carrier PCB regulator before connecting VCC.
