# TalkGlove wrist box

A printable enclosure for the electronics that sit on the forearm: the Arduino Nano (V3.0 CH340 clone or classic A000005, both 18 × 45 mm), the soldered divider board and the HC-05.

> **3D-printed option.** The Rev 2.4 documents plan a ready-made plastic project box of about 80 × 60 × 30 mm holding a ~50 × 40 mm wrist PCB, and note the box could also be 3D printed. This folder is that printed option, about 88 × 60 × 27 mm, laid out around a 30 × 40 mm protoboard. If the team moves to the 50 × 40 mm PCB, change the board size and standoff spacing at the top of `wrist_box.scad`. The MPU6050 is not in this box; it goes in its own pod on the back of the hand.

| File | What it is |
| :--- | :--- |
| `wrist_box_base.stl` | Base, 88.4 × 60.4 × 24 mm (71.4 mm wide across the strap lugs). Print open side up. |
| `wrist_box_lid.stl` | Lid, 2.5 mm plate with a 2 mm locating lip. Print outer face down. |
| `wrist_box.scad` | OpenSCAD source. Every size is a parameter at the top. |

![Lid lifted](renders/open.png)
![Closed](renders/closed.png)

The long side runs along the forearm, so the box is narrower than the arm. Closed, it is about 88 × 60 × 27 mm.

## What goes where

![Base](renders/base.png)

- **Nano** (towards the power bank end): drops onto two end cradles that hold the PCB 11 mm above the floor. That leaves room underneath for the down-facing header pins and the wires soldered to them. Its Mini-B USB lines up with the notch in the side wall. A dab of hot glue on each cradle holds it.
- **Divider protoboard**, 30 × 40 mm (cut from a 30 × 70 board): four standoffs 5 mm high, 22.4 × 32.4 mm apart, take M2 × 6 self-tapping screws. Drill the four matching grid holes out to 2.2 mm.
- **HC-05** (towards the hand end): sits on two rails in a three-sided pocket, header end facing the middle of the box. The 3 mm hole in the lid is for its status LED; check where the LED is on your carrier and move `hc_y` or the hole if it differs.
- **Wire notch** in the hand-end wall (26 × 7 mm once the lid is on): the five flex leads and the 4-wire IMU cable come in here. Add a cable tie or a dab of glue inside as strain relief.
- **Strap lugs** on both long sides take a 25 mm hook-and-loop strap around the forearm.

The lid closes the tops of both notches with small tabs, and is held by four M2 × 8 self-tapping screws (countersunk) into the corner bosses.

## Printing

- PLA or PETG, 0.2 mm layers, 3 walls, 20 % infill. No supports: every opening is open at the top, so there are no bridges.
- Both STLs are closed solids, checked for open edges.
- Check the fit against your parts first. `fit` (0.3 mm) sets the clearance for the lid lip and board pockets; raise it if your printer runs tight.

## What is not verified

These are drawn from typical part sizes, not measured from your parts: the HC-05 carrier (16.5 × 37.5 mm), the Mini-B plug body, the header pin length under the Nano, and the status LED position. Measure those before printing, and adjust the parameters if they differ.

## Regenerating

```sh
openscad -D 'part="base"' -o wrist_box_base.stl wrist_box.scad
openscad -D 'part="lid"'  -o wrist_box_lid.stl  wrist_box.scad
```

`part` can also be `assembly` (lid lifted, stand-in boards) or `closed`.
