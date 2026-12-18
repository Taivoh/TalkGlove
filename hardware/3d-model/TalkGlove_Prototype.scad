// TalkGlove display model (OpenSCAD) - recommended wearable layout.
// Split layout: only the MPU6050 sits on the back of the hand, in a small pod,
// so it moves with the hand; the Nano, HC-05 and divider board sit in a wrist
// box on the forearm, off the knuckles and sensor leads.
// For looking at and presenting (plus a printable desk version); it is not a
// wearable or fitted part. The real build uses an off-the-shelf glove.
//
// Axes: +Y toward the fingertips, -X toward the thumb (right hand, palm down),
// +Z out of the back of the hand. Units are millimetres.
//
//   show = "assembled" : glove, sensors, IMU pod, wrist box, power bank
//   show = "exploded"  : same, with both lids lifted to show the modules
//   show = "electronics": wrist box and IMU pod only, lids off
//   show = "print"     : one solid desk model for FDM printing (flat base,
//                        thickened details, scaled by print_scale)
//
// Render examples:
//   openscad -o TalkGlove_Prototype.stl TalkGlove_Prototype.scad
//   openscad -D 'show="exploded"' -o exploded.png --imgsize=1600,1200 TalkGlove_Prototype.scad

show = "assembled";
print_scale = 0.6;   // print mode only: 0.6 gives ~203 x 83 x 28 mm (fits a 220 mm bed)
$fn = 36;
pr = show == "print";

// ---------- colours ----------
c_glove   = [0.13, 0.17, 0.30];
c_stitch  = [0.10, 0.55, 0.55];
c_flex    = [0.80, 0.55, 0.20];
c_box     = [0.22, 0.24, 0.27];
c_lid     = [0.30, 0.32, 0.36];
c_pcb     = [0.10, 0.30, 0.65];
c_hc05    = [0.10, 0.45, 0.30];
c_perf    = [0.75, 0.62, 0.38];
c_chip    = [0.08, 0.08, 0.08];
c_metal   = [0.75, 0.75, 0.78];
c_bank    = [0.85, 0.85, 0.87];
c_strap   = [0.12, 0.12, 0.14];
c_cable   = [0.05, 0.05, 0.05];
wire_cols = [[0.9,0.2,0.2],[0.95,0.55,0.1],[0.95,0.85,0.1],[0.2,0.7,0.3],[0.2,0.4,0.9]];

// ---------- hand dimensions (adult medium) ----------
palm_w   = 84;   // across the knuckles
palm_l   = 96;   // wrist crease to knuckles
palm_t   = 26;   // thickness
fing_r   = 9;    // finger radius
// [x of knuckle, length, splay angle] for index, middle, ring, little
fingers  = [[ 28, 74,  4], [ 9, 82, 0], [-10, 76, -4], [-29, 60, -9]];
thumb_base = [40, 18];   // x, y of thumb root on the palm
thumb_len  = 62;
thumb_ang  = -48;        // rotation about Z (points up and out)

// ---------- electronics layout ----------
wall = 2.2; lid_t = 2.4;
lift = (show == "exploded") ? 26 : 0;          // lid lift for the exploded view
// IMU pod on the back of the hand (Adafruit #3886 is 25.6 x 17.8 mm)
pod_w = 23; pod_l = 31; pod_h = 7; pod_r = 4;
pod_y = 50;                                    // centre along the hand
pod_z = pr ? 8.5 : 9.5;                        // base height on the glove
// wrist box on top of the forearm, just behind the wrist crease
wb_w = 66; wb_l = 50; wb_h = 15; wb_r = 6;
wb_y = -24;
wb_z = pr ? 19.5 : 21;
wb_front = wb_y + wb_l/2;
bank_y = -100;
lead_z = pr ? 10.5 : 11;
// print mode thickens anything too thin for a 0.4 mm nozzle at print_scale
strip_t  = pr ? 1.5 : 0.6;
sleeve_t = pr ? 3.0 : 1.6;
lead_r   = pr ? 1.6 : 0.8;
emboss   = pr ? 1.2 : 0.5;

// ---------- helpers ----------
module capsule(a, b, r) { hull() { translate(a) sphere(r); translate(b) sphere(r); } }
module rbox(w, l, h, r) {
    hull() for (sx = [-1, 1], sy = [-1, 1])
        translate([sx * (w/2 - r), sy * (l/2 - r), 0]) cylinder(r = r, h = h);
}

// ---------- glove ----------
module palm() {
    hull() {
        for (sx = [-1, 1]) {
            translate([sx * (palm_w/2 - 12), palm_l - 10, 0]) scale([1, 1, 0.75]) sphere(13);
            translate([sx * (palm_w/2 - 16), 12, 0]) scale([1, 1, 0.75]) sphere(12);
        }
    }
}
function knuckle(f) = [f[0], palm_l - 4, 1];
function tip(f)     = knuckle(f) + [sin(-f[2]) * f[1], cos(f[2]) * f[1], -4];

module finger(f) {
    k = knuckle(f); t = tip(f); m = (k + t) / 2;
    capsule(k, m, fing_r);
    capsule(m, t, fing_r - 1.2);
}
function thumb_root() = [thumb_base[0], thumb_base[1], -2];
function thumb_tip()  = thumb_root() + [cos(90 + thumb_ang) * thumb_len, sin(90 + thumb_ang) * thumb_len, 2];
module thumb() {
    r = thumb_root(); t = thumb_tip(); m = (r + t) / 2;
    capsule(r, m, 11);
    capsule(m, t, 9.2);
}
module cuff() {
    // knit cuff and forearm stub
    translate([0, 4, 0]) rotate([90, 0, 0]) scale([1, 0.62, 1]) cylinder(r = 34, h = 34);
    translate([0, -30, 0]) rotate([90, 0, 0]) scale([1, 0.66, 1]) cylinder(r1 = 33, r2 = 36, h = 125);
}
module glove() {
    color(c_glove) { palm(); for (f = fingers) finger(f); thumb(); }
    color(c_stitch) translate([0, -26, 0]) rotate([90, 0, 0]) scale([1, 0.62, 1])
        difference() { cylinder(r = 34.6, h = 3); translate([0, 0, -1]) cylinder(r = 33, h = 5); }
    color(c_glove * 0.85) cuff();
}

// ---------- flex sensors (Spectra Symbol FS-L-055-253-ST, 6.35 mm wide) ----------
// Each sensor sits on the back of its finger, over the knuckle and PIP joint,
// held in a stitched fabric sleeve so it can slide as the finger bends.
module flex_strip(a, b) {
    d = b - a; L = norm(d); ang = atan2(-d[0], d[1]); pitch = atan2(d[2], norm([d[0], d[1]]));
    translate(a) rotate([0, 0, ang]) rotate([pitch, 0, 0]) {
        color(c_flex) translate([-3.2, 0, 0]) cube([6.35, L, strip_t]);
        color(c_metal) translate([-3.2, -8, 0]) cube([6.35, 8, strip_t + 0.2]);   // crimp tab end
        // fabric sleeve loops
        color(c_glove * 1.25) for (s = [0.25, 0.6, 0.92])
            translate([-4.6, s * L - 3, -0.4]) cube([9.2, 6, sleeve_t]);
        if (!pr) color(c_stitch) for (s = [0.25, 0.6, 0.92])
            translate([-4.7, s * L - 3.2, 1.2]) cube([9.4, 0.5, 0.15]);
    }
}
function top_of(p, r) = p + [0, 0, pr ? r - 0.6 : r + 0.2];   // print: sink in so parts fuse

module sensors() {
    for (i = [0 : 3]) {
        f = fingers[i]; k = knuckle(f); t = tip(f);
        a = top_of(k + (t - k) * -0.12, fing_r); b = top_of(k + (t - k) * 0.80, fing_r - 1);
        flex_strip(a, b);
    }
    r = thumb_root(); t = thumb_tip();
    flex_strip(top_of(r + (t - r) * 0.30, 11 - 0.3*1.8), top_of(r + (t - r) * 0.95, 9.2));
}
// leads from each sensor's tab end, past the IMU pod, over the cuff into the
// wrist box. Built before mirroring (thumb on +X here).
module path(pts, r) { for (i = [0 : len(pts) - 2]) capsule(pts[i], pts[i + 1], r); }
function into_box(x, z0) = [[x, 7, z0], [x, 4.6, 21.5], [x, wb_front + 0.8, wb_z + wall + 2.5]];
module leads() {
    lane  = [24, 19, -19, -24];      // where each finger lead passes the pod
    front = [10, 6, -6, -10];        // where it enters the wrist box
    for (i = [0 : 3]) {
        f = fingers[i]; k = knuckle(f); t = tip(f);
        e = top_of(k + (t - k) * -0.2, fing_r);
        color(wire_cols[i]) path(concat([e, [lane[i], pod_y + 8, lead_z], [lane[i], pod_y - 12, lead_z]],
                                         into_box(front[i], lead_z)), lead_r);
    }
    r = thumb_root(); t = thumb_tip(); e = top_of(r + (t - r) * 0.2, 11 - 0.2 * 1.8);
    color(wire_cols[4]) path(concat([e], into_box(14, lead_z)), lead_r);
}
// 4-wire I2C + power cable from the pod to the wrist box (VIN, GND, SDA, SCL)
module imu_cable() {
    color([0.55, 0.55, 0.6]) path(concat([[0, pod_y - pod_l/2 + 1, pod_z + 3], [0, 12, lead_z]], into_box(0, lead_z)), pr ? 1.8 : 1.3);
}

// ---------- module stand-ins ----------
module header_row(n, pitch = 2.54) { for (i = [0 : n - 1]) translate([i * pitch, 0, 0]) cube([0.64, 0.64, 2.5]); }

module nano() {          // Arduino Nano A000005: 18 x 45 mm, Mini-B USB at one end
    color(c_pcb) cube([18, 45, 1.6]);
    color(c_chip) translate([5.5, 20, 1.6]) rotate([0, 0, 45]) cube([7, 7, 1]);
    color(c_metal) translate([5.2, -1.5, 1.6]) cube([7.6, 9, 4]);          // Mini-B socket
    color(c_metal) translate([7, 33, 1.6]) cube([4, 2.2, 1.6]);            // reset button
    color(c_chip) for (x = [1.2, 15.6]) translate([x, 3, -2.5]) cube([1.2, 38.1, 2.5]); // pin headers
}
module hc05() {          // HC-05 on ZS-040 style carrier: ~16 x 37 mm
    color(c_hc05) cube([16, 37, 1.6]);
    color(c_pcb * 1.1) translate([1.5, 9, 1.6]) cube([13, 27, 2.2]);       // BT module
    color(c_metal) translate([3, 30, 3.8]) cube([10, 5, 0.2]);             // antenna trace
    color([0.9, 0.1, 0.1]) translate([12, 4, 1.6]) cube([1.6, 1, 0.8]);    // status LED
    color(c_chip) translate([1, -2.5, 0.4]) cube([14, 2.5, 2.5]);         // right-angle header
}
module mpu6050() {       // Adafruit #3886: 25.6 x 17.8 mm, STEMMA QT both ends
    color(c_pcb) cube([17.8, 25.6, 1.6]);
    color(c_chip) translate([6.4, 10, 1.6]) cube([4, 4, 0.9]);
    color([0.95, 0.95, 0.95]) for (y = [-0.5, 21.6]) translate([4.9, y, 1.6]) cube([8, 4.5, 2.9]);
    // axis marks: X toward the fingertips, Y toward the little finger, Z out of the hand
    color([0.95, 0.95, 0.95]) translate([8.4, 15.5, 1.65]) cube([1, 5, 0.1]);
}
module perfboard() {     // soldered protoboard: five 10 kOhm dividers + 0.1 uF caps, HC-05 RX divider
    color(c_perf) cube([20, 24, 1.6]);
    for (i = [0 : 4]) {
        color([0.85, 0.75, 0.55]) translate([3, 2.5 + i * 4.2, 2.4]) rotate([0, 90, 0]) cylinder(r = 1.1, h = 7);
        color([0.9, 0.55, 0.15]) translate([13.5, 2.5 + i * 4.2, 1.6]) cube([3, 1.4, 3]);
        color(wire_cols[i]) translate([10.5, 2.5 + i * 4.2, 1.6]) cylinder(r = 0.6, h = 1);
    }
}

// ---------- enclosures ----------
// display: hollow shell with a slight saddle; print: solid, filled to the base
module shell(w, l, h, r, depth) {
    color(c_box) if (pr) {
        translate([0, 0, -depth - 5]) rbox(w, l, h + depth + 5, r);
    } else difference() {
        union() {
            rbox(w, l, h, r);
            intersection() {
                translate([0, 0, -4]) rbox(w, l, 4, r);
                translate([0, 0, -150]) rotate([90, 0, 0]) cylinder(r = 152, h = l + 2, center = true, $fn = 180);
            }
        }
        translate([0, 0, wall]) rbox(w - 2*wall, l - 2*wall, h, r - wall);
    }
}
module lid(w, l, r) { color(c_lid) rbox(w, l, lid_t, r); }

module imu_pod() {
    shell(pod_w, pod_l, pod_h, pod_r, pod_z);
    if (!pr) translate([-17.8/2, -25.6/2, wall]) mpu6050();
    if (show != "electronics") translate([0, 0, pod_h + lift]) {
        lid(pod_w, pod_l, pod_r);
        // axis marks on the lid: X toward the fingertips
        color([0.9, 0.9, 0.9]) translate([0, 0, lid_t]) linear_extrude(emboss) {
            translate([-1, -6]) square([2, 12]);
            translate([0, 9]) polygon([[-3.5, -3], [3.5, -3], [0, 3]]);
            translate([0, -11]) text("IMU", size = 3.6, halign = "center", valign = "center", font = "Liberation Sans:style=Bold");
        }
    }
}

module wrist_box() {
    difference() {
        shell(wb_w, wb_l, wb_h, wb_r, wb_z);
        if (!pr) {
            color(c_box) translate([-22 - 5, -wb_l/2 - 1, wall + 3]) cube([10, 6, 7]);            // USB Mini-B port, faces the power bank
            color(c_box) translate([-17, wb_l/2 - 3, wall + 1]) cube([34, 6, 5]);                // lead and IMU-cable grommet
        }
    }
    if (!pr) color(c_strap) translate([-17, wb_l/2 - 1.5, wall + 1]) cube([34, 2, 5]);
    // strap lugs
    color(c_box) for (sx = [-1, 1]) translate([sx * (wb_w/2 + 2.5), 0, 0]) difference() {
        translate([-3, -14, pr ? -wb_z - 5 : -2]) cube([6, 28, pr ? wb_z + 11 : 8]);
        translate([-1.2, -12, -wb_z - 6]) cube([2.4, 24, wb_z + 13]);
    }
    if (!pr) {
        translate([-wb_w/2 + wall + 1.5, -wb_l/2 + wall + 0.3, wall + 1]) nano();         // USB toward the power bank
        translate([-10, -wb_l/2 + wall + 6, wall + 0.5]) perfboard();
        translate([wb_w/2 - wall - 18, -wb_l/2 + wall + 6, wall]) hc05();
        color(c_cable) for (i = [0 : 3]) capsule([-wb_w/2 + 21, -8 + i * 4, wall + 5], [-8, -12 + i * 4, wall + 3], 0.5);
        color(c_cable) for (i = [0 : 3]) capsule([9, -12 + i * 3, wall + 3], [wb_w/2 - 18, -14 + i * 4, wall + 3], 0.5);
    }
    if (show != "electronics") translate([0, 0, wb_h + lift]) difference() {
        union() {
            lid(wb_w, wb_l, wb_r);
            color([0.9, 0.9, 0.9]) translate([-4, 4, lid_t]) linear_extrude(emboss)
                text("TalkGlove", size = 7, halign = "center", valign = "center", font = "Liberation Sans:style=Bold");
            color(c_stitch) translate([-4, -9, lid_t]) linear_extrude(emboss)
                text("CE490A", size = pr ? 5.5 : 4.5, halign = "center", valign = "center", font = "Liberation Sans");
        }
        translate([wb_w/2 - 8, -wb_l/2 + 12, -1]) cylinder(r = 1.6, h = 5);         // HC-05 LED window
    }
}
module wrist_strap() {
    lug_x = wb_w/2 + 2.5;
    color(c_strap) translate([0, wb_y, 0]) {
        for (sx = [-1, 1]) translate([sx * lug_x - 1, -11, 0]) cube([2, 22, wb_z + 6]);
        rotate([90, 0, 0]) scale([1, 0.62, 1]) difference() {
            cylinder(r = lug_x + 1, h = 22, center = true, $fn = 96);
            cylinder(r = lug_x - 1, h = 24, center = true, $fn = 96);
            translate([-60, 0, -20]) cube([120, 60, 40]);
        }
    }
}

// ---------- power bank on the forearm ----------
module power_bank() {
    translate([0, bank_y, pr ? 22 : 24]) {
        color(c_bank) rbox(42, 92, 21, 6);
        color([0.2, 0.7, 0.9]) for (i = [0 : 3]) translate([-6 + i * 4, -36, 21]) cylinder(r = 1, h = 0.4);
    }
    for (y = [bank_y - 30, bank_y + 30]) color(c_strap) translate([0, y, 0]) rotate([90, 0, 0])
        if (pr) let(rf = 33 + (-30 - y) / 125 * 3) scale([1, 0.66, 1])
            difference() { cylinder(r = rf + 2, h = 22, center = true, $fn = 96); cylinder(r = rf - 1, h = 24, center = true, $fn = 96); }
        else scale([1, 0.7, 1])
            difference() { cylinder(r = 40, h = 22, center = true, $fn = 96); cylinder(r = 38, h = 24, center = true, $fn = 96); }
    // short USB-A to Mini-B cable from the bank's front end to the wrist box
    port = [-22, wb_y - wb_l/2 - 1, wb_z + wall + 6.5];
    color(c_cable) path([[-8, bank_y + 46 + 1, (pr ? 22 : 24) + 9], [-18, bank_y + 49, port[2]], port], pr ? 2.5 : 1.8);
    if (!pr) color(c_metal) translate(port + [-4, -3, -3]) cube([8, 5, 6]);
}

// ---------- scene ----------
module scene() {
    mirror([1, 0, 0]) { glove(); sensors(); leads(); }   // right hand: thumb on -X
    imu_cable();
    translate([0, pod_y, pod_z]) imu_pod();
    translate([0, wb_y, wb_z]) wrist_box();
    wrist_strap();
    power_bank();
}
if (show == "electronics") {
    translate([0, 0, 0]) wrist_box();
    translate([0, 48, 0]) imu_pod();
} else if (pr) {
    // one solid, flat base at z = 0, cut 3 mm below the hand's centre plane
    cut = -3;
    scale(print_scale) translate([0, 0, -cut]) difference() {
        scene();
        translate([-500, -500, cut - 100]) cube([1000, 1000, 100]);
    }
} else {
    scene();
}
