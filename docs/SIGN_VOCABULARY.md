# Target Sign Vocabulary & Classification Rules

## 1. Version 1 Target Signs (Provisional, Rev 2.4)
15 signs: **12 static** (finger shape only) and **3 dynamic** (shape plus MPU6050 motion). The list still needs supervisor approval and a check against an ASL reference; any sign that cannot be separated in trials will be replaced. Finger patterns are expected shapes, not measurements.

Codes: T=Thumb, I=Index, M=Middle, R=Ring, L=Little | S=Straight, H=Half-bent, B=Bent. Order: T I M R L.

### Static signs (12)

#### Batch 1 (low difficulty, planned first)
* I: B B B B S
* L: S S B B B
* W: B S S S B
* Y: S B B B S
* I LOVE YOU: S S B B S
* V: B S S B B

#### Batch 2 (medium difficulty)
* A: S B B B B
* C: H H H H H
* D: H S B B B
* F: H H S S S

#### Batch 3 (at risk, test last)
* B: B S S S S (thumb folded across the palm; hold still)
* 5: S S S S S (all fingers spread; hold still)

### Dynamic signs (3, test last)
* YES: Fist (B B B B B) + wrist nod (gyro pitch). At risk against A.
* HELLO: Open hand (S S S S S) moved outward, any motion other than a side-to-side wave (accel + gyro). At risk against 5 and B.
* CLEAR (clear-text gesture): Open hand waved side to side (gyro). Wipes the current sentence; never spoken.

## 2. Reject Path (UNKNOWN)
Any gesture exceeding REJECT_DIST or falling below REJECT_MARGIN must output UNKNOWN and suppress speech.

The app's sign list is `Sign` in [`android/demo-v2/classifier/.../Signs.kt`](../android/demo-v2/classifier/src/main/kotlin/com/talkglove/classifier/Signs.kt) (same 15 entries).
