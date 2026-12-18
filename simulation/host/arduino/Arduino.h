// Minimal Arduino core for building the TalkGlove sketch on a PC. Only what the sketch uses.
// The behaviour behind these calls (clock, ADC, I2C, serial timing) lives in virtual_nano.cpp.
#pragma once
#include <cstdint>
#include <cstddef>
#include <cstring>

// Arduino Nano analog pin numbers (ATmega328P).
enum : uint8_t { A0 = 14, A1, A2, A3, A4, A5, A6, A7 };

uint32_t millis();
uint32_t micros();
int analogRead(uint8_t pin);

// F("...") keeps strings in flash on AVR; on a PC it is just the string.
class __FlashStringHelper;
#define F(s) (reinterpret_cast<const __FlashStringHelper *>(s))

class Print {
public:
    virtual ~Print() = default;
    virtual size_t write(uint8_t b) = 0;
    size_t write(const char *s) { size_t n = 0; while (*s) n += write(static_cast<uint8_t>(*s++)); return n; }
    size_t print(const __FlashStringHelper *s) { return write(reinterpret_cast<const char *>(s)); }
    size_t print(const char *s) { return write(s); }
    size_t print(char c) { return write(static_cast<uint8_t>(c)); }
    // AVR prints integers in decimal. On the Nano, int is 16-bit and long is 32-bit;
    // the sketch's uint32_t/int32_t map to unsigned long/long there.
    size_t print(int v) { return printSigned(v); }
    size_t print(unsigned int v) { return printUnsigned(v); }
    size_t print(long v) { return printSigned(v); }
    size_t print(unsigned long v) { return printUnsigned(v); }
    size_t println() { return write("\r\n"); }   // Arduino println() ends lines with CR+LF

private:
    size_t printUnsigned(unsigned long long v) {
        char buf[24]; int i = 0;
        do { buf[i++] = char('0' + v % 10); v /= 10; } while (v);
        size_t n = 0; while (i) n += write(static_cast<uint8_t>(buf[--i]));
        return n;
    }
    size_t printSigned(long long v) {
        size_t n = 0;
        if (v < 0) { n += write('-'); return n + printUnsigned(static_cast<unsigned long long>(-v)); }
        return printUnsigned(static_cast<unsigned long long>(v));
    }
};

// USB serial. TG1 goes to the HC-05 in normal builds, so this only sinks bytes.
class HardwareSerial : public Print {
public:
    void begin(unsigned long baud);
    size_t write(uint8_t b) override;
};
extern HardwareSerial Serial;
