# TalkGlove 3D display model

This model is for **looking at and presenting**. It is not a wearable or fitted part; the real glove is built from an off-the-shelf glove and the real modules. Dimensions of the modules are approximate. A separate one-piece desk version is ready to 3D print (below).

| File | What it is |
| :--- | :--- |
| `TalkGlove_Prototype.stl` | Whole scene as one mesh. GitHub shows it in an interactive 3D viewer. |
| `TalkGlove_Prototype.scad` | OpenSCAD source (colours, three views). |
| `TalkGlove_Print_60pct.stl` | Printable desk model: one solid at 60 % scale. |
| `renders/*.png` | Coloured still renders. |

![Assembled](renders/assembled.png)

## Recommended wearable layout

![Box opened](renders/exploded_box.png)

- **Electronics box on the back of the hand, not on the wrist.** The MPU6050 must move with the hand: YES is a fist nodding at the wrist and HELLO is a wave, so an IMU on a wrist strap would barely see the motion that separates A from YES and B/5 from HELLO.
- **MPU6050 flat on the hand centreline**, fixed rigidly in the box. Axes as modelled: X toward the fingertips, Y across the hand, Z out of the back of the hand. Record the real orientation once mounted.
- **Five flex sensors on the back of the fingers** (thumb, index, middle, ring, little), each in a stitched fabric sleeve that lets it slide as the finger bends. The sensor sits over the knuckle and middle joint; the crimped tab end stays on the back of the hand, where it does not bend.
- **Leads** run from the tab ends into one grommet on the finger side of the box. The thumb lead runs along the box's thumb side.
- **Inside the box:** Nano (Mini-B USB facing the wrist), MPU6050 in the middle, a small soldered protoboard with the five 10 kΩ dividers, 0.1 µF caps and the HC-05 RX divider, and the HC-05 with its status LED under a lid window. A soldered board is used for the wearable instead of the solderless breadboard, which loosens with movement.
- **Palm strap** through both side lugs holds the box down.
- **USB power bank on the forearm** with two straps; a short USB-A to Mini-B cable goes to the box's wrist side.

![Box contents](renders/electronics.png)
![Top view](renders/top_view.png)

## Printing the desk model

![Printable desk model](renders/print_model.png)

`TalkGlove_Print_60pct.stl` is one closed solid, 194 × 83 × 28 mm, with a flat base, so it fits a 220 mm bed. The flex sensors, sleeves, leads and lid lettering are thickened to print with a 0.4 mm nozzle, and the box is solid (no electronics inside).

- Print it flat as exported, base down. No supports are needed apart from, optionally, under the thumb lead.
- 0.2 mm layers, 3 walls, 15 % infill: about 113 cm³ of solid volume, roughly 45 g of PLA at that infill.
- For a multi-colour look, pause at the height of the sensor strips and change filament, or paint the strips, box and power bank after printing.
- Another size: change `print_scale` and run `openscad -D 'show="print"' -D print_scale=0.75 -o print.stl TalkGlove_Prototype.scad`. At 1.0 the model is about 323 mm long.

## Regenerating

OpenSCAD 2021.01 or later:

```sh
openscad -o TalkGlove_Prototype.stl TalkGlove_Prototype.scad
openscad -D 'show="exploded"' --imgsize=1600,1200 --colorscheme=Tomorrow --projection=p \
  --camera=-120,-160,210,0,45,20 -o renders/exploded_box.png TalkGlove_Prototype.scad
```

`show` can be `assembled`, `exploded`, `electronics` or `print`.
