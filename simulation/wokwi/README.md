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

## How to run
1. Create a new Arduino Nano project at wokwi.com.
2. Paste `firmware/talkglove_telemetry.ino` into `sketch.ino` and change `#define TG1_OUT_BT 1` to `0`, so TG1 lines go to the Serial Monitor (USB debug link, 115,200 baud) instead of the HC-05 link on AltSoftSerial D8/D9. With `0` the sketch does not include AltSoftSerial, so no extra library is needed in Wokwi.
3. Replace the project's `diagram.json` with the one in this folder: Nano, MPU6050 on A4/A5 (0x68), and five potentiometers on A0, A1, A2, A3 and A6 (thumb to little).
4. Start the simulation. Turning a potentiometer changes that finger's ADC count. The real glove only spans about 72 to 384 counts (flat about 293, bending lowers it), so keep the knobs in that range to mimic it.
