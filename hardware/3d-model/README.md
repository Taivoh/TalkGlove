# TalkGlove 3D display model

This model is for **looking at and presenting**. It is not a wearable or fitted part; the real glove is built from an off-the-shelf glove and the real modules. Dimensions of the modules are approximate. A separate one-piece desk version is ready to 3D print (below).

| File | What it is |
| :--- | :--- |
| `TalkGlove_Prototype.stl` | The 80 × 60 × 30 mm wrist box from [wrist-box-80x60/](wrist-box-80x60/), with the lid on, as one mesh. GitHub shows it in an interactive 3D viewer. |
| `TalkGlove_Prototype.scad` | OpenSCAD source of the earlier whole-glove display model (colours, three views). It no longer produces `TalkGlove_Prototype.stl`. |
| `TalkGlove_Print_55pct.stl` | Printable desk model: one solid at 55 % scale. |
| `wrist-box-80x60/` | Revised 80 × 60 × 30 mm enclosure prototype (base, lid, print layout, assembled STEP). See [wrist-box-80x60/README.md](wrist-box-80x60/README.md). |
| `renders/*.png` | Coloured still renders. |

![Assembled](renders/assembled.png)

## Recommended wearable layout (split)

![Lids lifted](renders/exploded_box.png)

- **Only the MPU6050 goes on the back of the hand**, in a small pod (about 23 × 31 × 9 mm) glued or sewn flat on the hand's centreline. The IMU has to move with the hand: YES is a fist nodding at the wrist and HELLO is a wave, so an IMU on a wrist strap would barely see the motion that separates A from YES and B/5 from HELLO.
- **Everything else goes in a wrist box on top of the forearm**, just behind the wrist crease. The printable box is the 80 × 60 × 30 mm enclosure in [wrist-box-80x60/](wrist-box-80x60/), with its long side along the forearm. (The whole-glove display model and the renders on this page still show an earlier 88 × 60 × 27 mm box.) A full box on the back of the hand would press on the knuckles, pull on the sensor leads (shifting the flex readings), wobble (adding false IMU motion) and tire the hand.
- **The pod's axis mark** points to the fingertips (X). Z points out of the back of the hand. Record the real orientation once it is mounted.
- **Five flex sensors on the back of the fingers** (thumb, index, middle, ring, little), each in a stitched fabric sleeve that lets it slide as the finger bends. The sensor sits over the knuckle and middle joint; the crimped tab end stays on the back of the hand, where it does not bend.
- **Wiring:** five flex leads run around the pod and over the cuff into one grommet on the wrist box. A 4-wire cable (VIN, GND, SDA, SCL) runs from the pod to the same grommet.
- **Inside the wrist box:** Nano (Mini-B USB facing the power bank), a small soldered board with the five 10 kΩ ±1% metal-film dividers, 0.1 µF caps and the HC-05 RXD divider on D9, and the HC-05 with its status LED under a lid window. A soldered board replaces the solderless breadboard, which works loose with movement.
- **Wrist strap** through both side lugs of the box; **USB power bank** (Redmi 10,000 mAh in the Rev 2.4 budget) further up the forearm on two straps, with a short USB-A (or USB-C) to Mini-B cable.

![Wrist box and IMU pod contents](renders/electronics.png)
![Top view](renders/top_view.png)

## Printing the desk model

![Printable desk model](renders/print_model.png)

`TalkGlove_Print_55pct.stl` is one closed solid, about 210 × 76 × 27 mm, with a flat base, so it fits a 220 mm bed. The flex sensors, sleeves, leads and lid lettering are thickened to print with a 0.4 mm nozzle, and the pod and wrist box are solid (no electronics inside).

- Print it flat as exported, base down. Check the slicer preview for overhangs; most of the model sits on the base or on the hand.
- 0.2 mm layers, 3 walls, 15 % infill: about 115 cm³ of solid volume, roughly 50 g of PLA.
- For a multi-colour look, pause at the height of the sensor strips and change filament, or paint the strips, pod, box and power bank after printing.
- Another size: change `print_scale` and run `openscad -D 'show="print"' -D print_scale=0.5 -o print.stl TalkGlove_Prototype.scad`. At 1.0 the model is about 382 mm long.

## Regenerating

The whole-glove display model needs `wrist-box/wrist_box.scad`, which has been removed from the repo. Restore it from git history before running these commands.

OpenSCAD 2021.01 or later:

```sh
openscad -o TalkGlove_Display.stl TalkGlove_Prototype.scad   # whole-glove scene; keep TalkGlove_Prototype.stl as the wrist box
openscad -D 'show="exploded"' --imgsize=1600,1200 --colorscheme=Tomorrow --projection=p \
  --camera=-200,-200,250,0,-10,20 -o renders/exploded_box.png TalkGlove_Prototype.scad
```

`show` can be `assembled`, `exploded`, `electronics` or `print`.
