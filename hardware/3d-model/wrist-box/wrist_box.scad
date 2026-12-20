// TalkGlove wrist box: printable enclosure for the forearm electronics.
// Holds the Arduino Nano (V3.0 CH340 clone or classic A000005), a soldered divider protoboard and the HC-05.
// The MPU6050 is NOT in here; it sits in its own pod on the back of the hand.
//
// Orientation when worn: +X toward the hand, -X toward the power bank,
// Y across the forearm, +Z up. The long side runs along the forearm.
//
//   part = "base"     : printable base, open side up
//   part = "lid"      : printable lid, outer face down
//   part = "assembly" : both, lid lifted, with stand-in boards, for previews
//   part = "closed"   : both, lid on
//
//   openscad -D 'part="base"' -o wrist_box_base.stl wrist_box.scad
//   openscad -D 'part="lid"'  -o wrist_box_lid.stl  wrist_box.scad
//
// Check every board against the parts you actually have before printing:
// HC-05 carriers and protoboards vary.

part = "assembly";
$fn = 48;

// ---------- parameters (mm) ----------
wall    = 2.2;
floor_t = 2.0;
in_x    = 84;      // inside length (along the forearm)
in_y    = 56;      // inside width (across the forearm)
base_h  = 24;      // base height including floor
lid_t   = 2.5;
lip_h   = 2.0;     // locating lip under the lid
fit     = 0.3;     // clearance per side for the lid lip and board pockets
corner_r = 4;

// lid screws: 4x M2 x 8 self-tapping (or M2.5 with pilot 2.1)
screw_pilot = 1.7;
screw_clear = 2.4;
screw_head  = 4.2;
boss_r      = 3.3;

// strap lugs for a 25 mm hook-and-loop strap around the forearm
strap_w = 25;
strap_t = 2.6;
lug_t   = 6;
lug_h   = 10;

// Arduino Nano V3.0 / A000005: 18 x 45 mm (1.6 mm PCB), Mini-B USB on one short end.
// Headers point down, so the board sits on end cradles with room underneath
// for the pins and the wires soldered to them.
nano_w = 18.0; nano_l = 45.0;
nano_lift = 11;            // floor to underside of the PCB (header pins + soldered wires)
nano_x = 6.0;              // gap from the -X wall (clears the corner screw boss)

// Divider protoboard (cut from a 30 x 70 board): 30 x 40 mm on four
// standoffs (22.4 x 32.4 mm apart); drill those grid holes out for M2 screws.
perf_w = 30; perf_l = 40;
perf_lift = 5;
perf_hole_inset = 2.54 * 1.5;

// HC-05 on its carrier (~16 x 37.5 mm), header end toward +Y
hc_w = 16.5; hc_l = 37.5;
hc_y = 6;                  // gap from the -Y wall
hc_lift = 2;

// layout along X (inside, from the -X wall)
gap = 5;
nano_cx = nano_x + nano_w / 2;
perf_cx = nano_x + nano_w + gap + perf_w / 2;
hc_cx   = nano_x + nano_w + gap + perf_w + gap + hc_w / 2;

out_x = in_x + 2 * wall;
out_y = in_y + 2 * wall;

// ---------- helpers ----------
module rbox(x, y, h, r) {
    hull() for (sx = [-1, 1], sy = [-1, 1])
        translate([sx * (x/2 - r), sy * (y/2 - r), 0]) cylinder(r = r, h = h);
}
// inside coordinates: origin at the inside -X/-Y corner, on top of the floor
module inside() { translate([-in_x/2, -in_y/2, floor_t]) children(); }
boss_in = 2.5;   // boss centre inset from the inside corner
boss_pts = [for (sx = [-1, 1], sy = [-1, 1]) [sx * (in_x/2 - boss_in), sy * (in_y/2 - boss_in)]];

// ---------- base ----------
module base() {
    difference() {
        union() {
            difference() {
                rbox(out_x, out_y, base_h, corner_r + wall);
                translate([0, 0, floor_t]) rbox(in_x, in_y, base_h, corner_r);
            }
            // screw bosses in the inside corners
            for (p = boss_pts) intersection() {
                translate([p[0], p[1], 0]) cylinder(r = boss_r, h = base_h - lip_h - 0.5);
                rbox(out_x, out_y, base_h, corner_r + wall);
            }
            // strap lugs on both long sides
            for (sy = [-1, 1]) translate([0, sy * (out_y/2 + lug_t/2 - 0.5), 0]) difference() {
                translate([-(strap_w + 8)/2, -lug_t/2, 0]) cube([strap_w + 8, lug_t, lug_h]);
                translate([-(strap_w + 1)/2, -strap_t/2, -1]) cube([strap_w + 1, strap_t, lug_h + 2]);
            }
            inside() mounts();
        }
        for (p = boss_pts) translate([p[0], p[1], floor_t + 1]) cylinder(d = screw_pilot, h = base_h);
        inside() openings();
    }
}

// board mounts, in inside coordinates
module mounts() {
    // Nano: two end cradles with low side lips; the pin rows sit between them
    cr_d = 3.2;    // how far each cradle reaches under the PCB end
    for (end = [0, 1]) {
        y0 = (in_y - nano_l) / 2 + (end == 0 ? -1.2 : nano_l - cr_d);
        translate([nano_x - 1.2, y0, 0]) difference() {
            cube([nano_w + 2.4, cr_d + 1.2, nano_lift + 1.6]);
            translate([1.2 - fit, end == 0 ? 1.2 : 0, nano_lift]) cube([nano_w + 2 * fit, cr_d + 0.01, 5]);
        }
    }
    // protoboard standoffs
    for (sx = [-1, 1], sy = [-1, 1])
        translate([perf_cx + sx * (perf_w/2 - perf_hole_inset), in_y/2 + sy * (perf_l/2 - perf_hole_inset), 0])
            difference() { cylinder(d = 5, h = perf_lift); cylinder(d = screw_pilot, h = perf_lift + 1); }
    // HC-05: two rails under the long edges plus corner stops
    hc_y0 = hc_y;
    for (sx = [-1, 1]) translate([hc_cx + sx * (hc_w/2 - 1.5) - 1.5, hc_y0, 0]) cube([3, hc_l, hc_lift]);
    for (sx = [-1, 1]) translate([hc_cx + sx * (hc_w/2 + fit + 0.6) - 0.6, hc_y0, 0]) cube([1.2, 5, hc_lift + 3]);
    translate([hc_cx - hc_w/2, hc_y0 - fit - 1.2, 0]) cube([hc_w, 1.2, hc_lift + 3]);
}

// openings, in inside coordinates (all open at the top edge, so no bridges)
module openings() {
    // Mini-B USB at the Nano's -Y end, on the long side wall
    usb_z = nano_lift + 1.6 + 2;     // socket centre above the floor
    translate([nano_cx - 6.5, -wall - 1, usb_z - 4.5]) cube([13, wall + 2, base_h]);
    // flex-lead and IMU-cable notch on the +X (hand) wall
    translate([in_x - 1, in_y/2 - 13, base_h - floor_t - 9]) cube([wall + 2, 26, 10]);
}

// ---------- lid ----------
// Modelled as worn: outer face up at z = lid_t, lip hanging below z = 0.
module lid() {
    difference() {
        union() {
            rbox(out_x, out_y, lid_t, corner_r + wall);
            // locating lip, cut back around the screw bosses
            difference() {
                translate([0, 0, -lip_h]) rbox(in_x - 2 * fit, in_y - 2 * fit, lip_h, corner_r - fit);
                translate([0, 0, -lip_h - 1]) rbox(in_x - 2 * fit - 3.2, in_y - 2 * fit - 3.2, lip_h + 2, corner_r - 2);
                for (p = boss_pts) translate([p[0], p[1], -lip_h - 1]) cylinder(r = boss_r + 0.5, h = lip_h + 2);
            }
            // tabs that close the tops of the USB and lead notches
            translate([-in_x/2 + nano_cx - 6.5 + fit, -in_y/2 + fit, -lip_h]) cube([13 - 2 * fit, 1.6, lip_h]);
            translate([in_x/2 - fit - 1.6, -13 + fit, -lip_h]) cube([1.6, 26 - 2 * fit, lip_h]);
        }
        for (p = boss_pts) {
            translate([p[0], p[1], -lip_h - 1]) cylinder(d = screw_clear, h = lid_t + lip_h + 2);
            translate([p[0], p[1], lid_t - (screw_head - screw_clear) / 2 + 0.01])
                cylinder(d1 = screw_clear, d2 = screw_head, h = (screw_head - screw_clear) / 2);
        }
        // HC-05 status LED window (check against your carrier)
        translate([-in_x/2 + hc_cx, -in_y/2 + hc_y + 6, -lip_h - 1]) cylinder(d = 3, h = lid_t + lip_h + 2);
        // engraved label on the outer face
        translate([-4, 4, lid_t - 0.6]) linear_extrude(1)
            text("TalkGlove", size = 8, halign = "center", valign = "center", font = "Liberation Sans:style=Bold");
        translate([-4, -9, lid_t - 0.6]) linear_extrude(1)
            text("CE490A", size = 5, halign = "center", valign = "center", font = "Liberation Sans");
    }
}

// ---------- stand-in boards for previews ----------
module boards() {
    inside() {
        color([0.1, 0.3, 0.65]) translate([nano_x, (in_y - nano_l) / 2, nano_lift]) {
            cube([nano_w, nano_l, 1.6]);
            color([0.75, 0.75, 0.78]) translate([nano_w/2 - 3.8, -1.5, 1.6]) cube([7.6, 9, 4]);
            color([0.1, 0.1, 0.1]) for (x = [1.4, nano_w - 2.6]) translate([x, 3.5, -8.5]) cube([1.2, 38.1, 8.5]);
        }
        color([0.75, 0.62, 0.38]) translate([perf_cx - perf_w/2, in_y/2 - perf_l/2, perf_lift]) cube([perf_w, perf_l, 1.6]);
        color([0.1, 0.45, 0.3]) translate([hc_cx - hc_w/2, hc_y, hc_lift]) {
            cube([hc_w, hc_l, 1.6]);
            color([0.1, 0.3, 0.65]) translate([1.5, 10, 1.6]) cube([13.5, 27, 2.2]);
            color([0.1, 0.1, 0.1]) translate([1, hc_l, 0.4]) cube([14.5, 8, 2.5]);
        }
    }
}

if (part == "base") base();
else if (part == "lid") translate([0, 0, lid_t]) rotate([180, 0, 0]) lid();   // outer face on the bed
else {
    color([0.22, 0.24, 0.27]) base();
    boards();
    color([0.30, 0.32, 0.36]) translate([0, 0, base_h + (part == "closed" ? 0 : 25)]) lid();
}
