#include <Wire.h>

const uint8_t  FLEX_PINS[5] = {A0, A1, A2, A3, A6};  // thumb, index, middle, ring, little
const uint32_t PERIOD_MS    = 50;                    // 20 lines per second (20 Hz)
const uint8_t  MPU_ADDR     = 0x68;

Print &out = Serial;          // Stage 5: switch to SoftwareSerial bt(2, 3) at 38400 baud

void mpuWrite(uint8_t reg, uint8_t val) {
  Wire.beginTransmission(MPU_ADDR);
  Wire.write(reg);
  Wire.write(val);
  Wire.endTransmission();
}

int16_t read16() {
  uint8_t hi = Wire.read();
  uint8_t lo = Wire.read();
  return (int16_t)((hi << 8) | lo);
}

bool mpuInit() {
  Wire.beginTransmission(MPU_ADDR);
  if (Wire.endTransmission() != 0) return false;
  mpuWrite(0x6B, 0x00);   // wake up
  mpuWrite(0x1C, 0x08);   // accelerometer +-4 g
  mpuWrite(0x1B, 0x08);   // gyroscope +-500 deg/s
  return true;
}

bool mpuRead(int32_t v[6]) {   // ax ay az (mg), gx gy gz (mdps)
  Wire.beginTransmission(MPU_ADDR);
  Wire.write(0x3B);
  if (Wire.endTransmission(false) != 0) return false;
  if (Wire.requestFrom(MPU_ADDR, (uint8_t)14) != 14) return false;
  int16_t ax = read16(), ay = read16(), az = read16();
  read16();                    // skip temperature
  int16_t gx = read16(), gy = read16(), gz = read16();
  v[0] = (int32_t)ax * 125 / 1024;
  v[1] = (int32_t)ay * 125 / 1024;
  v[2] = (int32_t)az * 125 / 1024;
  v[3] = (int32_t)gx * 2000 / 131;
  v[4] = (int32_t)gy * 2000 / 131;
  v[5] = (int32_t)gz * 2000 / 131;
  return true;
}

bool     mpuOk    = false;
uint32_t seq      = 0;
uint32_t nextTick = 0;

void setup() {
  Serial.begin(115200);
  Wire.begin();
  mpuOk = mpuInit();
  nextTick = millis();
}

void loop() {
  uint32_t now = millis();
  if ((int32_t)(now - nextTick) < 0) return;
  nextTick += PERIOD_MS;

  int flex[5];
  for (uint8_t i = 0; i < 5; i++) {
    analogRead(FLEX_PINS[i]);                  // dummy read for ADC multiplexer settling
    flex[i] = analogRead(FLEX_PINS[i]);
  }

  int32_t imu[6] = {0, 0, 0, 0, 0, 0};
  if (mpuOk) mpuRead(imu);

  out.print(F("TG1,"));
  out.print(seq++);
  out.print(',');
  out.print(now);
  for (uint8_t i = 0; i < 5; i++) { out.print(','); out.print(flex[i]); }
  for (uint8_t i = 0; i < 6; i++) { out.print(','); out.print(imu[i]); }
  out.println();
}
