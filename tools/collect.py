#!/usr/bin/env python3
import argparse
import csv
import os
import time
from check_stream import FIELDS, parse_line

def record(ser, seconds):
    ser.reset_input_buffer()
    rows = []
    end = time.time() + seconds
    while time.time() < end:
        row = parse_line(ser.readline().decode("ascii", errors="ignore"))
        if row:
            rows.append(row)
    return rows

def main():
    import serial
    ap = argparse.ArgumentParser()
    ap.add_argument("port")
    ap.add_argument("--baud", type=int, default=115200)
    ap.add_argument("--user", required=True)
    ap.add_argument("--signs", required=True)
    ap.add_argument("--reps", type=int, default=10)
    ap.add_argument("--hold", type=float, default=2.0)
    ap.add_argument("--out", required=True)
    args = ap.parse_args()

    signs = [s.strip() for s in args.signs.split(",") if s.strip()]
    new_file = not os.path.exists(args.out)
    with serial.Serial(args.port, args.baud, timeout=1) as ser, open(args.out, "a", newline="") as fh:
        w = csv.writer(fh)
        if new_file:
            w.writerow(["user", "sign", "rep"] + FIELDS)
        for sign in signs:
            print(f"\n=== Next sign: {sign} ===")
            for rep in range(1, args.reps + 1):
                input(f"{sign} rep {rep}/{args.reps}: relax your hand, press Enter...")
                for n in (3, 2, 1):
                    print(n, end=" ", flush=True)
                    time.sleep(1)
                print("HOLD")
                rows = record(ser, args.hold)
                for r in rows:
                    w.writerow([args.user, sign, rep] + r)
                fh.flush()
                warn = "   <-- too few lines, redo" if len(rows) < args.hold * 15 else ""
                print(f"  saved {len(rows)} lines{warn}")

if __name__ == "__main__":
    main()
