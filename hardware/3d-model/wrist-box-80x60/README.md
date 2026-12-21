# TalkGlove enclosure prototype, 80 × 60 × 30 mm

A revised wrist box sized to the ~80 × 60 × 30 mm project box in the Rev 2.4 documents.

**[▶ Open the live 3D viewer](https://htmlpreview.github.io/?https://github.com/Taivoh/TalkGlove/blob/main/hardware/3d-model/wrist-box-80x60/viewer.html)**: rotate it, lift the lid, view each part and try filament colours. Or click any `.stl` file in this folder to see it in GitHub's 3D viewer.

| Closed | Lid lifted |
|---|---|
| <img src="renders/closed.png" width="380" alt="Wrist box closed"> | <img src="renders/open.png" width="380" alt="Wrist box with the lid lifted"> |

All dimensions are in millimetres.

## Main dimensions (not counting the strap tabs)

- 80 long × 60 wide × 30 tall when closed
- Base height: 27.5
- Lid thickness: 2.5
- Inside opening: 75 × 55 (2.5 walls)
- Floor thickness: 3
- Base cavity depth: 24.5
- Lid lip: 74 × 54 outside, 3 high, 2 thick
- Lip clearance: 0.5 in total, which is 0.25 per side (see the note below)
- Strap: elastic or Velcro, 25 wide, through 2 slots of 28 × 5
- The strap tabs make the box about 107 long overall.
- PCB supports (provisional): four supports 6.4 in diameter and 4 tall, on 32 × 50 hole spacing, with 2.7 pilot holes. **Not final.**
- USB, flex sensor and MPU6050 cable holes are provisional. Check where they go against the real PCB.
- The MPU6050 and the power bank sit outside the case. The MPU6050 connects by an external cable.
- The lid has a locating lip but nothing that locks it. Add screws or clips if needed.

> **Lid fit:** the lip (74 × 54) is 1 mm smaller than the opening (75 × 55), so the gap is 0.25 mm per side. That is tight for FDM printing and the lid may need sanding. For a 0.5 mm gap per side, make the lip 73 × 53.

## Files

| File | What it is |
| :--- | :--- |
| `box_all_in_one.stl` | Base and lid side by side on the print bed, ready for a slicer. Keep them as separate parts when slicing. |
| `box_assembled.step` | The whole enclosure with the lid in place on the base. Opens directly in FreeCAD. |
| `box_base.stl` | The base alone: PCB supports, USB and sensor cable holes, and the strap slots. |
| `box_lid.stl` | The removable lid alone, with the locating lip that lines it up with the base. |
| `viewer.html` | The live 3D viewer (one self-contained page, no libraries). |
| `renders/*.png` | The two pictures above. |
