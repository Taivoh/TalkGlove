# Virtual glove (host simulation)

Runs the real `firmware/talkglove_telemetry.ino`, unchanged, on a PC. Thin Arduino shims
(`arduino/`) stand in for the Nano, and `virtual_nano.cpp` simulates everything around it:

- **Nano timing**: a virtual microsecond clock. `analogRead` costs 112 µs, I2C 90 µs per byte, and
  AltSoftSerial (HC-05 on D8/D9) at 38,400 baud puts 10 bits per byte on the wire from a 68-byte
  buffer, so `print()` waits only while that buffer is full, and `loop()` takes as long as it would
  on a 16 MHz ATmega328P.
- **Flex sensors**: 5 V → flex sensor → ADC node → 10 kΩ → GND, read ratiometrically. Each wearer gets
  sensors between 17.5 and 32.5 kΩ flat and 2.8 to 4.6 times that bent (capped at 45–125 kΩ), plus
  ADC noise. Bending raises resistance, so counts fall, and not linearly.
- **MPU6050**: answers at register level (sleep bit, full-scale config, 14-byte burst from 0x3B).
  Gravity turns with the hand, so accel and gyro agree. NOD is ±15° pitch at 1.2 Hz, WAVE ±20° yaw at
  1.5 Hz, and every wearer has a gyro offset of up to ±40 °/s.
- **Hand script**: boot, 2 s flat, 2 s fist (for calibration), then every sign held for 2 s in a
  shuffled order with a rest between, with sloppy finger bends and a random motion start.

The output on stdout is the HC-05 byte stream, CR+LF included. A timing report goes to stderr, and the
program exits with 3 if a frame overran the 50 ms period or the 192-byte budget.

## Build and run

Needs g++ (Linux, macOS, or MSYS2/WSL on Windows).

```
make
./virtual_nano --seed 4 --reps 3 --labels glove.labels.csv > glove.tg1
```

| Option | What it does |
|---|---|
| `--seed N` | picks the wearer and the sign order |
| `--reps N` | repetitions of each of the 15 signs |
| `--sloppy X` | finger bend spread, 0–1 (default 0.10) |
| `--labels FILE` | writes `seq,label,rep` for every frame |
| `--realtime` | paces output at 20 Hz, for streaming to a phone |
| `--start-ms N` | starts `millis()` at N, e.g. 4294960000 to cross the 49.7-day wrap |
| `--mpu-late-ms N` | the MPU6050 does not answer until N ms (tests the 1 s retry) |
| `--mpu-unplug-ms N` | the MPU6050 stops answering at N ms |
| `--no-mpu` | no MPU6050 on the bus |

## Checks

- `make samples` regenerates `samples/wearer{1,2,3}.tg1`. The Android `FirmwareSamplesTest` reads
  them through the app's own parser and recognizer: every line must parse with no lost frames, and
  signs must be recognized at 90% or better. Run it after a firmware change, so firmware and app can't
  drift apart on field order, units or line endings.
- Accuracy table on one stream, from `android/demo-v2`:
  `./gradlew :classifier:evaluate --args="--tg1 ../../simulation/host/samples/wearer1.tg1 ../../simulation/host/samples/wearer1.labels.csv"`

## Stream to the phone

`tools/virtual_glove.py` plays a `.tg1` file (or `virtual_nano --realtime` on stdin) into a serial
port. On Windows, add an incoming Bluetooth COM port and the phone app connects to the PC as if it
were the HC-05. See the top of that script for the steps.
