#pragma once
#include "Arduino.h"

// I2C master as the sketch uses it. The only device on the bus is the virtual MPU6050.
class TwoWire {
public:
    void begin();
    void setWireTimeout(uint32_t timeoutUs, bool resetOnTimeout);
    void beginTransmission(uint8_t addr);
    size_t write(uint8_t b);
    uint8_t endTransmission(bool sendStop = true);
    uint8_t requestFrom(uint8_t addr, uint8_t count);
    int read();
};
extern TwoWire Wire;
