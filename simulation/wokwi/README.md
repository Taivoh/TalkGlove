# TalkGlove Wokwi Simulation

## Purpose
Test TalkGlove Arduino firmware virtually before purchasing physical hardware.

## Components
- Arduino Nano
- 5 potentiometers (simulating flex sensors)
- MPU6050 accelerometer and gyroscope

## Tests
1. Read five analog inputs.
2. Read MPU6050 sensor values.
3. Display sensor readings in Serial Monitor.
4. Test TG1 telemetry output.

## Limitations
Potentiometers simulate flex sensor readings but do not reproduce actual flex sensor behavior. Physical hardware testing will still be required.
