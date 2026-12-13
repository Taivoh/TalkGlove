# Target Sign Vocabulary & Classification Rules

## 1. Version 1 Target Signs (Provisional)
Codes: T=Thumb, I=Index, M=Middle, R=Ring, L=Little | S=Straight, H=Half-bent, B=Bent

### Batch 1 (Static - Low Difficulty)
* I: B B B B S
* L: S S B B B
* W: B S S S B
* Y: S B B B S
* I LOVE YOU: S S B B S
* V: B S S B B

### Batch 2 (Static - Medium Difficulty)
* A: S B B B B
* C: H H H H H
* D: H S B B B
* F: H H S S S

### Batch 3 (At Risk / Dynamic - Test Last)
* B / 5: B S S S S vs S S S S S
* YES: Fist (B B B B B) + wrist nod (Gyro pitch)
* HELLO: Flat hand + outward wave (Accel + Gyro)
* Clear Text Gesture: Open hand side-to-side wave (Gyro)

## 2. Reject Path (UNKNOWN)
Any gesture exceeding REJECT_DIST or falling below REJECT_MARGIN must output UNKNOWN and suppress speech.
