#!/usr/bin/env python3
import argparse
import csv
import time

FIELDS = ["seq", "uptime_ms", "thumb", "index", "middle", "ring", "little",
          "ax_mg", "ay_mg", "az_mg", "gx_mdps", "gy_mdps", "gz_mdps"]

def parse_line(line):
    parts = line.strip().split(",")
    if len(parts) != 14 or parts[0] != "TG1":
        return None
    try:
        return [int(p) for p in parts[1:]]
    except ValueError:
        return None

class Checker:
    def __init__(self):
        self.good = 0
        self.bad = 0
        self.lost = 0
        self.out_of_order = 0
        self.prev_seq = None

    def feed(self, line):
        row = parse_line(line)
        if row is None:
            self.bad += 1
            return None
        seq = row[0]
        if self.prev_seq is not None:
            if seq > self.prev_seq + 1:
                self.lost += seq - self.prev_seq - 1
            elif seq <= self.prev_seq:
                self.out_of_order += 1
        self.prev_seq = seq
        self.good += 1
        return row

    def summary(self):
        return f"good={self.good} bad={self.bad} lost_seq={self.lost} out_of_order={self.out_of_order}"

def main():
    import serial
    ap = argparse.ArgumentParser()
    ap.add_argument("port")
    ap.add_argument("--baud", type=int, default=115200)
    ap.add_argument("--seconds", type=int, default=60)
    ap.add_argument("--csv", help="save good lines to CSV")
    args = ap.parse_args()

    chk = Checker()
    fh = open(args.csv, "w", newline="") if args.csv else None
    writer = csv.writer(fh) if fh else None
    if writer:
        writer.writerow(["host_time_s"] + FIELDS)

    start = time.time()
    last_report = start
    with serial.Serial(args.port, args.baud, timeout=1) as ser:
        while time.time() - start < args.seconds:
            raw = ser.readline().decode("ascii", errors="ignore")
            if not raw:
                continue
            row = chk.feed(raw)
            if row is not None and writer:
                writer.writerow([round(time.time() - start, 3)] + row)
            if time.time() - last_report >= 10:
                print(f"{int(time.time() - start):5d} s  {chk.summary()}")
                last_report = time.time()
    if fh:
        fh.close()
    print("FINAL  " + chk.summary())

if __name__ == "__main__":
    main()
