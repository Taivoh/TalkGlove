# TalkGlove 3D model

These files are for **looking at, presenting and printing the wrist box**. The real glove is built from an off-the-shelf glove and the real modules; nothing here is a fitted wearable part.

| File | What it is |
| :--- | :--- |
| `TalkGlove_Prototype.stl` | The 80 × 60 × 30 mm wrist box from [wrist-box-80x60/](wrist-box-80x60/), with the lid on, as one mesh. GitHub shows it in an interactive 3D viewer. |
| `wrist-box-80x60/` | The 80 × 60 × 30 mm enclosure (base, lid, print layout, assembled STEP, renders and a live viewer). See [wrist-box-80x60/README.md](wrist-box-80x60/README.md). |

The earlier whole-glove display model (OpenSCAD source, 55 % desk print and its renders) showed a superseded 88 × 60 × 27 mm box and was removed in Dec 2026. It is still in the git history.

## Recommended wearable layout (split)

- **Only the MPU6050 goes on the back of the hand**, in a small pod (about 23 × 31 × 9 mm) glued or sewn flat on the hand's centreline. The IMU has to move with the hand: YES is a fist nodding at the wrist and HELLO is a wave, so an IMU on a wrist strap would barely see the motion that separates A from YES and B/5 from HELLO.
- **Everything else goes in a wrist box on top of the forearm**, just behind the wrist crease: the 80 × 60 × 30 mm enclosure in [wrist-box-80x60/](wrist-box-80x60/), with its long side along the forearm. A full box on the back of the hand would press on the knuckles, pull on the sensor leads (shifting the flex readings), wobble (adding false IMU motion) and tire the hand.
- **The pod's axis mark** points to the fingertips (X). Z points out of the back of the hand. Record the real orientation once it is mounted.
- **Five flex sensors on the back of the fingers** (thumb, index, middle, ring, little), each in a stitched fabric sleeve that lets it slide as the finger bends. The sensor sits over the knuckle and middle joint; the crimped tab end stays on the back of the hand, where it does not bend.
- **Wiring:** five flex leads run over the cuff into the wrist box. A 4-wire cable (VIN, GND, SDA, SCL) runs from the pod to the same box.
- **Inside the wrist box:** Nano (Mini-B USB facing the power bank), a small soldered board with the five 10 kΩ ±1% metal-film dividers, 0.1 µF caps and the HC-05 RXD divider on D9, and the HC-05. A soldered board replaces the solderless breadboard, which works loose with movement.
- **Wrist strap** around the box; **USB power bank** (Redmi 10,000 mAh in the Rev 2.4 budget) further up the forearm, with a short USB-A to Mini-B cable.
