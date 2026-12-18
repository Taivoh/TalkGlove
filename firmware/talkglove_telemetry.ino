#include <Wire.h>
#include <SoftwareSerial.h>

// Output link. 1 = HC-05 on D2/D3 at 38,400 baud (normal glove use).
//              0 = USB Serial at 115,200 baud (bench tests with tools/check_stream.py).
#define TG1_OUT_BT 1

const uint8_t  FLEX_PINS[5] = {A0, A1, A2, A3, A6};  // thumb, index, middle, ring, little
const uint32_t PERIOD_MS    = 50;                    // 20 lines per second (20 Hz)
const uint8_t  MPU_ADDR     = 0x68;

const uint32_t BT_BAUD      = 38400;
const uint32_t USB_BAUD     = 115200;
const uint32_t MPU_RETRY_MS = 1000;     // retry a missing or failed MPU6050 once per second

#if TG1_OUT_BT
SoftwareSerial bt(2, 3);      // RX = D2 (from HC-05 TXD), TX = D3 (to HC-05 RXD via 1k/2k divider)
Print &out = bt;
#else
Print &out = Serial;
#endif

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

uint8_t mpuRead8(uint8_t reg) {
  Wire.beginTransmission(MPU_ADDR);
  Wire.write(reg);
  if (Wire.endTransmission(false) != 0) return 0xFF;
  if (Wire.requestFrom(MPU_ADDR, (uint8_t)1) != 1) return 0xFF;
  return Wire.read();
}

// Register setup from the design doc (Rev 2.4, "MPU6050 register configuration").
bool mpuInit() {
  Wire.beginTransmission(MPU_ADDR);
  if (Wire.endTransmission() != 0) return false;
  if (mpuRead8(0x75) != 0x68) return false;   // WHO_AM_I: the right chip answers at 0x68
  mpuWrite(0x6B, 0x01);   // PWR_MGMT_1: wake up, clock from the X-gyro PLL
  mpuWrite(0x19, 0x09);   // SMPLRT_DIV: 1 kHz / (1 + 9) = 100 Hz
  mpuWrite(0x1A, 0x05);   // CONFIG: low-pass filter ~10 Hz (~14 ms delay), no aliasing at 20 Hz
  mpuWrite(0x1B, 0x08);   // GYRO_CONFIG: +-500 deg/s, 65.5 counts per deg/s
  mpuWrite(0x1C, 0x08);   // ACCEL_CONFIG: +-4 g, 8,192 counts per g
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
uint32_t mpuRetry = 0;
uint32_t seq      = 0;
uint32_t nextTick = 0;

void setup() {
  Serial.begin(USB_BAUD);
#if TG1_OUT_BT
  bt.begin(BT_BAUD);
#endif
  Wire.begin();
  Wire.setWireTimeout(3000, true);   // a stuck I2C bus must not freeze the 20 Hz loop
  mpuOk = mpuInit();
  mpuRetry = millis() + MPU_RETRY_MS;
  nextTick = millis();
}

void loop() {
  uint32_t now = millis();
  if ((int32_t)(now - nextTick) < 0) return;
  nextTick += PERIOD_MS;
  if ((int32_t)(now - nextTick) >= 0) {
    // Fell a whole period or more behind: skip the missed frames instead of bursting, but use up
    // their sequence numbers so the phone sees the gap (and the uptime agrees with it).
    uint32_t missed = (now - nextTick) / PERIOD_MS + 1;
    seq += missed;
    nextTick += missed * PERIOD_MS;
  }

  int flex[5];
  for (uint8_t i = 0; i < 5; i++) {
    analogRead(FLEX_PINS[i]);                  // dummy read for ADC multiplexer settling
    flex[i] = analogRead(FLEX_PINS[i]);
  }

  int32_t imu[6] = {0, 0, 0, 0, 0, 0};
  if (!mpuOk && (int32_t)(now - mpuRetry) >= 0) {
    mpuOk = mpuInit();
    mpuRetry = now + MPU_RETRY_MS;
  }
  if (mpuOk && !mpuRead(imu)) {
    mpuOk = false;               // IMU fields read 0 until a retry succeeds
    mpuRetry = now + MPU_RETRY_MS;
    for (uint8_t k = 0; k < 6; k++) imu[k] = 0;
  }

  out.print(F("TG1,"));
  out.print(seq++);
  out.print(',');
  out.print(now);
  for (uint8_t i = 0; i < 5; i++) { out.print(','); out.print(flex[i]); }
  for (uint8_t i = 0; i < 6; i++) { out.print(','); out.print(imu[i]); }
  out.println();
}
