// Virtual TalkGlove: runs the real firmware/talkglove_telemetry.ino, unchanged, on a PC against a
// simulated Nano (clock, ADC, I2C, AltSoftSerial timing) and a simulated hand (five flex dividers on
// the 5 V rail and an MPU6050 that answers at the register level).
//
// What comes out is exactly what the HC-05 would receive: the TG1 bytes, CR+LF included.
//
//   ./virtual_nano [options] > glove.tg1
//
// See README.md for the options and what each check means.

#include "Arduino.h"
#include "Wire.h"
#include "AltSoftSerial.h"

#include <deque>

#include <algorithm>
#include <chrono>
#include <cmath>
#include <cstdio>
#include <cstdlib>
#include <random>
#include <string>
#include <thread>
#include <vector>

// ---------------------------------------------------------------------------------------------
// Virtual time. Every hardware call costs what it costs on a 16 MHz ATmega328P.
// ---------------------------------------------------------------------------------------------

static uint64_t g_us = 0;           // microseconds since power-on
static uint64_t g_startOffsetUs = 0; // lets millis() start near its 32-bit wrap
uint32_t micros() { return static_cast<uint32_t>(g_us + g_startOffsetUs); }
uint32_t millis() { return static_cast<uint32_t>((g_us + g_startOffsetUs) / 1000); }

namespace cost {
constexpr uint64_t ADC_US = 112;        // 13 ADC clocks at 125 kHz, plus call overhead
constexpr uint64_t I2C_BYTE_US = 90;    // 9 bits at 100 kHz
constexpr double UART_BITS = 10.0;      // start + 8 data + stop
constexpr size_t ALT_TX_SLOTS = 67;     // AltSoftSerial TX_BUFFER_SIZE 68, ring buffer keeps one free
constexpr uint64_t ALT_ISR_US = 20;     // CPU taken per byte by the Timer1 TX interrupts (estimate)
}

// ---------------------------------------------------------------------------------------------
// The hand: what each finger and the wrist are doing at time t.
// ---------------------------------------------------------------------------------------------

enum class Motion { NONE, NOD, WAVE, PUSH };

struct Segment {
    std::string label;   // CSV label (I, L, ..., ILOVEYOU, 5, YES, HELLO, CLEAR, CAL_FLAT, CAL_FIST, REST)
    double bend[5];      // 0 = straight, 1 = fully bent, thumb..little
    Motion motion;
    uint64_t startUs, endUs;
    uint64_t motionStartUs;
    int rep;
};

struct Wearer {
    double rFlat[5];       // ohms, sensor straight (Spectra Symbol 2.2": 25 k nominal)
    double rBent[5];       // ohms, sensor fully bent (45-125 k in the design doc's bend references)
    double motionScale;    // how big this person's nods and waves are
    double gyroBiasDps[3]; // un-zeroed MPU6050 offset
    double adcNoise;       // counts
};

static std::mt19937_64 g_rng(1);
static double gauss(double sd) { std::normal_distribution<double> d(0.0, sd); return d(g_rng); }
static double uniform(double a, double b) { std::uniform_real_distribution<double> d(a, b); return d(g_rng); }

static Wearer g_wearer;
static std::vector<Segment> g_script;
static size_t g_seg = 0;

static const Segment &segmentAt(uint64_t t) {
    while (g_seg + 1 < g_script.size() && t >= g_script[g_seg].endUs) g_seg++;
    return g_script[g_seg];
}

// Fingers move between poses over ~150 ms instead of jumping.
static double fingerBend(int f, uint64_t t) {
    const Segment &s = segmentAt(t);
    double target = s.bend[f];
    if (g_seg == 0) return target;
    const Segment &prev = g_script[g_seg - 1];
    double k = std::min(1.0, double(t - s.startUs) / 150000.0);
    return prev.bend[f] + (target - prev.bend[f]) * k;
}

// ---------------------------------------------------------------------------------------------
// ADC: 5 V -> flex sensor -> ADC node -> 10 k -> GND, read ratiometric to AVCC (same 5 V net).
// Bending raises the sensor's resistance, so the node voltage and the count FALL.
// ---------------------------------------------------------------------------------------------

constexpr double R_FIXED = 10000.0;
static int g_flexPinOf[8] = {0, 1, 2, 3, -1, -1, 4, -1};   // A0..A7 -> finger (A4/A5 are I2C)

int analogRead(uint8_t pin) {
    g_us += cost::ADC_US;
    int idx = pin >= A0 ? pin - A0 : pin;
    int f = (idx >= 0 && idx < 8) ? g_flexPinOf[idx] : -1;
    if (f < 0) return 0;
    double b = std::clamp(fingerBend(f, g_us), 0.0, 1.0);
    double rFlex = g_wearer.rFlat[f] + b * (g_wearer.rBent[f] - g_wearer.rFlat[f]);
    double ratio = R_FIXED / (rFlex + R_FIXED);            // V_node / 5 V
    double counts = ratio * 1023.0 + gauss(g_wearer.adcNoise);
    return std::clamp(static_cast<int>(std::lround(counts)), 0, 1023);
}

// ---------------------------------------------------------------------------------------------
// MPU6050 at 0x68, at register level: sleep bit, full-scale settings, 14-byte burst from 0x3B.
// Orientation is integrated as pitch/yaw angles, so gyro and accelerometer agree with each other.
// ---------------------------------------------------------------------------------------------

struct Mpu {
    bool present = true;
    uint64_t presentFromUs = 0;      // NACK until this time (late power-up)
    uint64_t unplugAtUs = UINT64_MAX;
    uint8_t reg[128] = {};
    Mpu() { reg[0x6B] = 0x40; reg[0x75] = 0x68; }  // powers up asleep; WHO_AM_I = 0x68
    bool acks() const { return present && g_us >= presentFromUs && g_us < unplugAtUs; }
};
static Mpu g_mpu;

struct ImuSample { double axG, ayG, azG, gxDps, gyDps, gzDps; };

static ImuSample imuAt(uint64_t t) {
    const Segment &s = segmentAt(t);
    double pitch = 0, yaw = 0, pitchRate = 0, yawRate = 0, pushG = 0;
    if (s.motion != Motion::NONE && t >= s.motionStartUs) {
        double tt = double(t - s.motionStartUs) / 1e6;
        double k = g_wearer.motionScale;
        switch (s.motion) {
        case Motion::NOD: {       // YES: wrist nods +-15 deg at 1.2 Hz
            double w = 2 * M_PI * 1.2, a = 15.0 * k;
            pitch = a * std::sin(w * tt); pitchRate = a * w * std::cos(w * tt);
            break;
        }
        case Motion::WAVE: {      // CLEAR: side-to-side +-20 deg at 1.5 Hz
            double w = 2 * M_PI * 1.5, a = 20.0 * k;
            yaw = a * std::sin(w * tt); yawRate = a * w * std::cos(w * tt);
            break;
        }
        case Motion::PUSH: {      // HELLO: hand moves outward and back, 0.3 g, small tilt
            double w = 2 * M_PI * 1.0;
            pushG = 0.3 * k * std::sin(w * tt);
            pitch = 3.0 * k * std::sin(w * tt); pitchRate = 3.0 * k * w * std::cos(w * tt);
            break;
        }
        case Motion::NONE: break;
        }
    }
    // Rest pose: fingers up, palm forward, gravity on -Y. Rotate gravity by pitch (about X), then yaw (about Z).
    double p = pitch * M_PI / 180, y = yaw * M_PI / 180;
    double gx = 0, gy = -std::cos(p), gz = std::sin(p);
    double rx = gx * std::cos(y) - gy * std::sin(y);
    double ry = gx * std::sin(y) + gy * std::cos(y);
    ImuSample out;
    out.axG = rx + gauss(0.01);
    out.ayG = ry + gauss(0.01);
    out.azG = gz + pushG + gauss(0.01);
    out.gxDps = pitchRate + g_wearer.gyroBiasDps[0] + gauss(0.3);
    out.gyDps = g_wearer.gyroBiasDps[1] + gauss(0.3);
    out.gzDps = yawRate + g_wearer.gyroBiasDps[2] + gauss(0.3);
    return out;
}

static int16_t toRaw(double v) { return static_cast<int16_t>(std::clamp(std::lround(v), -32768L, 32767L)); }

static void fillBurst(uint8_t start, uint8_t *dst, int n) {
    bool asleep = g_mpu.reg[0x6B] & 0x40;
    ImuSample s = imuAt(g_us);
    double accelLsbPerG = 16384.0 / double(1 << ((g_mpu.reg[0x1C] >> 3) & 3));
    double gyroLsbPerDps = 131.0 / double(1 << ((g_mpu.reg[0x1B] >> 3) & 3));
    int16_t words[7] = {
        toRaw(s.axG * accelLsbPerG), toRaw(s.ayG * accelLsbPerG), toRaw(s.azG * accelLsbPerG),
        toRaw((36.5 - 35.0) * 340.0 - 521.0),   // ~36.5 C, not used by the sketch
        toRaw(s.gxDps * gyroLsbPerDps), toRaw(s.gyDps * gyroLsbPerDps), toRaw(s.gzDps * gyroLsbPerDps),
    };
    uint8_t regs[14];
    for (int i = 0; i < 7; i++) { regs[2 * i] = uint8_t(words[i] >> 8); regs[2 * i + 1] = uint8_t(words[i]); }
    for (int i = 0; i < n; i++) {
        int r = start + i - 0x3B;
        if (r < 0 || r >= 14) dst[i] = g_mpu.reg[(start + i) & 0x7F];  // config regs, WHO_AM_I
        else dst[i] = asleep ? 0 : regs[r];
    }
}

// ---------------------------------------------------------------------------------------------
// I2C master.
// ---------------------------------------------------------------------------------------------

TwoWire Wire;
static uint8_t g_txAddr = 0;
static std::vector<uint8_t> g_txBuf;
static uint8_t g_regPtr = 0;
static uint8_t g_rxBuf[32];
static int g_rxLen = 0, g_rxPos = 0;

void TwoWire::begin() {}
void TwoWire::setWireTimeout(uint32_t, bool) {}
void TwoWire::beginTransmission(uint8_t addr) { g_txAddr = addr; g_txBuf.clear(); }
size_t TwoWire::write(uint8_t b) { g_txBuf.push_back(b); return 1; }

uint8_t TwoWire::endTransmission(bool) {
    g_us += cost::I2C_BYTE_US * (1 + g_txBuf.size());
    if (g_txAddr != 0x68 || !g_mpu.acks()) return 2;   // address NACK
    if (!g_txBuf.empty()) {
        g_regPtr = g_txBuf[0];
        for (size_t i = 1; i < g_txBuf.size(); i++) g_mpu.reg[(g_regPtr + i - 1) & 0x7F] = g_txBuf[i];
    }
    return 0;
}

uint8_t TwoWire::requestFrom(uint8_t addr, uint8_t count) {
    g_us += cost::I2C_BYTE_US * (1 + count);
    g_rxLen = g_rxPos = 0;
    if (addr != 0x68 || !g_mpu.acks()) return 0;
    count = std::min<uint8_t>(count, sizeof g_rxBuf);
    fillBurst(g_regPtr, g_rxBuf, count);
    g_rxLen = count;
    return count;
}

int TwoWire::read() { return g_rxPos < g_rxLen ? g_rxBuf[g_rxPos++] : -1; }

// ---------------------------------------------------------------------------------------------
// Serial ports. The HC-05 link is the one that matters.
// ---------------------------------------------------------------------------------------------

HardwareSerial Serial;
void HardwareSerial::begin(unsigned long) {}
size_t HardwareSerial::write(uint8_t) { return 1; }   // USB debug output: not modelled

struct LineStat { uint64_t firstByteUs, lastByteUs; size_t bytes; };
static unsigned long g_btBaud = 0;
static std::string g_line;
static uint64_t g_lineStartUs = 0;
static std::vector<LineStat> g_lines;
static FILE *g_out = stdout;
static FILE *g_labels = nullptr;
static bool g_realtime = false;
static std::chrono::steady_clock::time_point g_wallStart;

static std::deque<uint64_t> g_txEnds;   // when each byte still in the TX buffer leaves the wire

void AltSoftSerial::begin(unsigned long baud) { g_btBaud = baud; }

size_t AltSoftSerial::write(uint8_t b) {
    const uint64_t byteUs = static_cast<uint64_t>(std::llround(cost::UART_BITS * 1e6 / double(g_btBaud ? g_btBaud : 38400)));
    while (!g_txEnds.empty() && g_txEnds.front() <= g_us) g_txEnds.pop_front();
    if (g_txEnds.size() >= cost::ALT_TX_SLOTS) {          // buffer full: wait for the oldest byte
        g_us = g_txEnds.front();
        g_txEnds.pop_front();
    }
    const uint64_t startUs = g_txEnds.empty() ? g_us : std::max(g_us, g_txEnds.back());
    const uint64_t endUs = startUs + byteUs;
    g_txEnds.push_back(endUs);
    g_us += cost::ALT_ISR_US;                             // interrupt time stolen from loop()
    if (g_line.empty()) g_lineStartUs = startUs;
    g_line.push_back(char(b));
    fputc(b, g_out);
    if (b == '\n') {
        g_lines.push_back({g_lineStartUs, endUs, g_line.size()});
        if (g_labels) {
            // seq is the 2nd field of the line just sent
            size_t c1 = g_line.find(','), c2 = g_line.find(',', c1 + 1);
            const Segment &s = segmentAt(g_lineStartUs);
            fprintf(g_labels, "%s,%s,%d\n", g_line.substr(c1 + 1, c2 - c1 - 1).c_str(), s.label.c_str(), s.rep);
        }
        g_line.clear();
        if (g_realtime) {
            fflush(g_out);
            std::this_thread::sleep_until(g_wallStart + std::chrono::microseconds(endUs));
        }
    }
    return 1;
}

// ---------------------------------------------------------------------------------------------
// The firmware itself, unchanged.
// ---------------------------------------------------------------------------------------------

#include TG1_SKETCH

// ---------------------------------------------------------------------------------------------
// Script: calibration, then every sign several times, with relaxed hands in between.
// ---------------------------------------------------------------------------------------------

struct SignDef { const char *label; const char *code; Motion motion; };
static const SignDef SIGNS[] = {
    {"I", "BBBBS", Motion::NONE}, {"L", "SSBBB", Motion::NONE}, {"W", "BSSSB", Motion::NONE},
    {"Y", "SBBBS", Motion::NONE}, {"ILOVEYOU", "SSBBS", Motion::NONE}, {"V", "BSSBB", Motion::NONE},
    {"A", "SBBBB", Motion::NONE}, {"C", "HHHHH", Motion::NONE}, {"D", "HSBBB", Motion::NONE},
    {"F", "HHSSS", Motion::NONE}, {"B", "BSSSS", Motion::NONE}, {"5", "SSSSS", Motion::NONE},
    {"YES", "BBBBB", Motion::NOD}, {"HELLO", "BSSSS", Motion::PUSH}, {"CLEAR", "SSSSS", Motion::WAVE},
};

static double level(char c) { return c == 'S' ? 0.0 : c == 'H' ? 0.5 : 1.0; }

static void addSegment(const std::string &label, const double bend[5], Motion m, uint64_t durUs, uint64_t onsetUs, int rep) {
    uint64_t start = g_script.empty() ? 0 : g_script.back().endUs;
    Segment s{label, {}, m, start, start + durUs, start + onsetUs, rep};
    std::copy(bend, bend + 5, s.bend);
    g_script.push_back(s);
}

static void buildScript(int reps, double sloppy, uint64_t holdUs) {
    const double flat[5] = {0, 0, 0, 0, 0}, fist[5] = {1, 1, 1, 1, 1};
    const double rest[5] = {0.35, 0.3, 0.35, 0.4, 0.45};
    addSegment("BOOT", rest, Motion::NONE, 1000000, 0, 0);
    addSegment("CAL_FLAT", flat, Motion::NONE, 2000000, 0, 1);
    addSegment("REST", rest, Motion::NONE, 500000, 0, 0);
    addSegment("CAL_FIST", fist, Motion::NONE, 2000000, 0, 1);
    std::vector<int> order(std::size(SIGNS));
    for (size_t i = 0; i < order.size(); i++) order[i] = int(i);
    for (int r = 1; r <= reps; r++) {
        std::shuffle(order.begin(), order.end(), g_rng);
        for (int i : order) {
            addSegment("REST", rest, Motion::NONE, 500000, 0, 0);
            double b[5];
            for (int f = 0; f < 5; f++) b[f] = std::clamp(level(SIGNS[i].code[f]) + gauss(f == 0 ? sloppy * 1.5 : sloppy), 0.0, 1.0);
            uint64_t onset = SIGNS[i].motion == Motion::NONE ? 0 : uint64_t(uniform(0, 400000));
            addSegment(SIGNS[i].label, b, SIGNS[i].motion, holdUs, onset, r);
        }
    }
    addSegment("REST", rest, Motion::NONE, 500000, 0, 0);
}

static void randomWearer() {
    for (int f = 0; f < 5; f++) {
        g_wearer.rFlat[f] = uniform(17500, 32500);          // 25 k +-30 %
        // Fully bent: 2.8-4.6x flat, kept inside the design doc's 45-125 k bend references.
        g_wearer.rBent[f] = std::clamp(g_wearer.rFlat[f] * uniform(2.8, 4.6), 45000.0, 125000.0);
    }
    g_wearer.motionScale = uniform(0.6, 1.4);
    for (double &b : g_wearer.gyroBiasDps) b = uniform(-40, 40);
    g_wearer.adcNoise = uniform(1.0, 3.0);
}

// ---------------------------------------------------------------------------------------------

static void usage() {
    fprintf(stderr,
            "virtual_nano: run firmware/talkglove_telemetry.ino on a simulated Nano and hand.\n"
            "  --seed N          wearer and script randomness (default 1)\n"
            "  --reps N          repetitions of every sign (default 3)\n"
            "  --sloppy X        finger bend spread, 0-1 (default 0.10)\n"
            "  --labels FILE     also write seq,label,rep for every frame\n"
            "  --realtime        pace output at real speed (for streaming to a phone)\n"
            "  --start-ms N      start millis() at N (e.g. 4294960000 to cross the 49.7-day wrap)\n"
            "  --mpu-late-ms N   MPU6050 does not answer until N ms (tests the 1 s retry)\n"
            "  --mpu-unplug-ms N MPU6050 stops answering at N ms\n"
            "  --no-mpu          no MPU6050 on the bus\n"
            "Writes the HC-05 byte stream to stdout and a timing report to stderr.\n");
}

int main(int argc, char **argv) {
    uint64_t seed = 1; int reps = 3; double sloppy = 0.10;
    for (int i = 1; i < argc; i++) {
        std::string a = argv[i];
        auto next = [&]() -> const char * { if (i + 1 >= argc) { usage(); exit(2); } return argv[++i]; };
        if (a == "--seed") seed = std::strtoull(next(), nullptr, 10);
        else if (a == "--reps") reps = std::atoi(next());
        else if (a == "--sloppy") sloppy = std::atof(next());
        else if (a == "--labels") { g_labels = fopen(next(), "w"); if (!g_labels) { perror("labels"); return 1; } }
        else if (a == "--realtime") g_realtime = true;
        else if (a == "--start-ms") g_startOffsetUs = std::strtoull(next(), nullptr, 10) * 1000ULL;
        else if (a == "--mpu-late-ms") g_mpu.presentFromUs = std::strtoull(next(), nullptr, 10) * 1000ULL;
        else if (a == "--mpu-unplug-ms") g_mpu.unplugAtUs = std::strtoull(next(), nullptr, 10) * 1000ULL;
        else if (a == "--no-mpu") g_mpu.present = false;
        else { usage(); return a == "--help" ? 0 : 2; }
    }
    g_rng.seed(seed);
    randomWearer();
    buildScript(reps, sloppy, 2000000);
    if (g_labels) fprintf(g_labels, "seq,label,rep\n");

    g_wallStart = std::chrono::steady_clock::now();
    setup();
    const uint64_t endUs = g_script.back().endUs;
    uint64_t loops = 0, maxLoopUs = 0;
    while (g_us < endUs) {
        uint64_t before = g_us;
        loop();
        loops++;
        maxLoopUs = std::max(maxLoopUs, g_us - before);
        g_us += 4;   // loop() call and return
        // Nothing to do until the next tick: skip ahead, as the real loop would spin.
        uint32_t wait = nextTick - millis();
        if (int32_t(wait) > 1) g_us += uint64_t(wait - 1) * 1000;
    }
    fflush(g_out);
    if (g_labels) fclose(g_labels);

    // ---- Timing report --------------------------------------------------------------------
    size_t maxBytes = 0; uint64_t maxAir = 0; double sumPeriod = 0; uint64_t maxPeriod = 0, minPeriod = UINT64_MAX;
    for (size_t i = 0; i < g_lines.size(); i++) {
        maxBytes = std::max(maxBytes, g_lines[i].bytes);
        maxAir = std::max(maxAir, g_lines[i].lastByteUs - g_lines[i].firstByteUs);
        if (i) {
            uint64_t p = g_lines[i].firstByteUs - g_lines[i - 1].firstByteUs;
            sumPeriod += double(p); maxPeriod = std::max(maxPeriod, p); minPeriod = std::min(minPeriod, p);
        }
    }
    double meanPeriod = g_lines.size() > 1 ? sumPeriod / double(g_lines.size() - 1) : 0;
    fprintf(stderr,
            "virtual_nano: %zu TG1 lines in %.1f s of glove time, wearer seed %llu\n"
            "  HC-05 baud            %lu\n"
            "  longest line          %zu bytes (budget 192)\n"
            "  longest airtime       %.1f ms (period 50 ms)\n"
            "  longest loop() pass   %.1f ms\n"
            "  line period           mean %.2f ms, min %.2f, max %.2f\n",
            g_lines.size(), double(g_us) / 1e6, (unsigned long long)seed, g_btBaud, maxBytes, double(maxAir) / 1000.0,
            double(maxLoopUs) / 1000.0, meanPeriod / 1000.0, double(minPeriod) / 1000.0, double(maxPeriod) / 1000.0);
    bool ok = g_btBaud == 38400 && maxBytes <= 192 && maxLoopUs < 50000 && std::fabs(meanPeriod - 50000) < 500;
    fprintf(stderr, "  %s\n", ok ? "TIMING OK" : "TIMING PROBLEM");
    return ok ? 0 : 3;
}
