#pragma once
#include "Arduino.h"

// Bit-banged UART to the HC-05. Like the real library, write() blocks for the byte's airtime
// (10 bits at the baud rate), which is what limits the sketch's time budget.
class SoftwareSerial : public Print {
public:
    SoftwareSerial(uint8_t rxPin, uint8_t txPin);
    void begin(unsigned long baud);
    size_t write(uint8_t b) override;
};
