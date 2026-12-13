# Python Data & Evaluation Pipeline

## 1. Setup
pip install pyserial pandas numpy matplotlib

## 2. Scripts
* check_stream.py: Verifies TG1 14-field formatting and counts lost_seq lines over 10 minutes.
* collect.py: Records labeled gesture trials (CAL_FLAT, CAL_FIST, target signs, UNKNOWN) into /data/sessionX.csv.
* analyze.py: Ranks sign pairs by separation score (flags pairs < 3.0).
* recognize.py: Offline rule-based classifier generating confusion matrices before Kotlin port.
