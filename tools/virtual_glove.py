#!/usr/bin/env python3
"""Virtual glove: play a TG1 stream into a serial port so the phone app can connect to it.

The stream comes from the real firmware running on the virtual Nano (simulation/host), either a
recorded .tg1 file or live from `virtual_nano --realtime` on stdin.

On Windows the phone reaches it over real Bluetooth SPP, like an HC-05:
  1. Pair the phone with the PC.
  2. Bluetooth settings > More Bluetooth options > COM Ports > Add > Incoming. Note the port (e.g. COM5).
  3. python tools/virtual_glove.py simulation/host/samples/wearer1.tg1 --port COM5
  4. In the app: Connect glove > pick the PC.

Examples:
  python tools/virtual_glove.py simulation/host/samples/wearer1.tg1 --port COM5
  ./simulation/host/virtual_nano --realtime --reps 50 | python tools/virtual_glove.py - --port /dev/rfcomm0
  python tools/virtual_glove.py simulation/host/samples/wearer2.tg1 --stdout   # check without a port
"""
import argparse
import sys
import time

PERIOD_S = 0.050  # 20 Hz, one TG1 frame every 50 ms


def file_frames(path, loop):
    """Yields (seconds since start, line) from a .tg1 file, paced by the frames' own uptime.

    When looping, sequence and uptime keep counting up, so the app sees one unbroken session
    instead of a glove reset every pass.
    """
    with open(path, "rb") as f:
        lines = [l.rstrip(b"\r\n") for l in f if l.startswith(b"TG1,")]
    if not lines:
        sys.exit(f"{path}: no TG1 lines")
    first = lines[0].split(b",")
    seq0, up0 = int(first[1]), int(first[2])
    last = lines[-1].split(b",")
    span_seq = int(last[1]) - seq0 + 1
    span_ms = int(last[2]) - up0 + int(PERIOD_S * 1000)
    passes = 0
    while True:
        for line in lines:
            p = line.split(b",")
            seq = int(p[1]) + passes * span_seq
            up = int(p[2]) + passes * span_ms
            p[1], p[2] = str(seq).encode(), str(up).encode()
            yield (up - up0) / 1000.0, b",".join(p) + b"\r\n"
        passes += 1
        if not loop:
            return


def stdin_frames():
    """Passes stdin through as it arrives. virtual_nano --realtime already paces it."""
    for line in sys.stdin.buffer:
        yield None, line


def open_output(args):
    if args.stdout:
        return sys.stdout.buffer
    try:
        import serial  # pyserial, see tools/requirements.txt
    except ImportError:
        sys.exit("pyserial is missing: pip install pyserial")
    return serial.Serial(args.port, args.baud, write_timeout=2)


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("source", help=".tg1 file from simulation/host, or - for stdin")
    out = ap.add_mutually_exclusive_group(required=True)
    out.add_argument("--port", help="serial port, e.g. COM5 or /dev/rfcomm0")
    out.add_argument("--stdout", action="store_true", help="write to stdout instead of a port")
    ap.add_argument("--baud", type=int, default=38400, help="HC-05 baud (ignored by Bluetooth COM ports)")
    ap.add_argument("--once", action="store_true", help="play the file once instead of looping")
    ap.add_argument("--speed", type=float, default=1.0, help="playback speed, 1 = real time")
    args = ap.parse_args()

    frames = stdin_frames() if args.source == "-" else file_frames(args.source, loop=not args.once)
    port = open_output(args)
    start = time.monotonic()
    sent = 0
    try:
        for at, line in frames:
            if at is not None:
                wait = start + at / args.speed - time.monotonic()
                if wait > 0:
                    time.sleep(wait)
            port.write(line)
            if args.stdout:
                port.flush()
            sent += 1
            if not args.stdout and sent % 200 == 0:
                print(f"\r{sent} frames sent", end="", file=sys.stderr, flush=True)
    except KeyboardInterrupt:
        pass
    finally:
        print(f"\n{sent} frames sent", file=sys.stderr)


if __name__ == "__main__":
    main()
