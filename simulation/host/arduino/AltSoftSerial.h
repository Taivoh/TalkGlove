#pragma once
#include "Arduino.h"

// Timer1 UART to the HC-05 on D8 (RX) / D9 (TX). Like the real PJRC library, write() only copies
// the byte into a 68-byte ring buffer and a Timer1 interrupt shifts it out at the baud rate, so the
// sketch keeps running while a line is on the wire. write() waits only when the buffer is full.
class AltSoftSerial : public Print {
public:
    AltSoftSerial() {}
    void begin(unsigned long baud);
    size_t write(uint8_t b) override;
};
