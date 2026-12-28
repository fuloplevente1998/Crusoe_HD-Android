import * as T from 'three';
import { ball, carve, fine, limb, skin } from './organic.js';
import { Sculpt, mix, smooth } from './sculpt.js';

// His hair and beard, as wild as in the 2D game: thick locks that stand off
// his head in tiers above and below the headband, each bent and pointed on its
// own. In the frame of the head bone, one mesh.
const { sin, cos, abs, atan2, max, min, PI } = Math;
export const HAIR = 0x24160e, BROWN = 0x4a3021, SUN = 0x7e5a3c, DARK = 0x140b07;
const hash = (a, b) => { const v = sin(a * 127.1 + b * 311.7) * 43758.5; return v - Math.floor(v); };

const cap = [
    ball([0, 2.075, -.045], [.252, .205, .250], .04),
    ball([0, 1.930, -.130], [.236, .200, .175], .08),
    ball([0, 1.780, -.170], [.190, .130, .120], .08),
    limb([.232, 2.060, .070], [.238, 1.975, .062], .024, .014, .020),
];
const beard = [
    limb([.222, 1.955, .064], [.192, 1.815, .104], .016, .040, .03),
    ball([0, 1.748, .096], [.176, .088, .128], .04),
    limb([.104, 1.800, .172], [.182, 1.826, .096], .030, .038, .03),
    limb([0, 1.742, .176], [0, 1.640, .200], .068, .026, .030),
    limb([.052, 1.742, .168], [.050, 1.652, .188], .050, .014, .020),
    limb([.098, 1.748, .142], [.098, 1.664, .158], .046, .013, .020),
    limb([.142, 1.766, .106], [.142, 1.688, .114], .043, .012, .020),
    limb([.176, 1.792, .066], [.180, 1.722, .064], .038, .012, .020),
    carve(ball([0, 1.810, .240], [.052, .017, .070], .012)),
];
// The moustache reaches into the beard at both corners of the mouth.
const whiskers = [limb([.008, 1.850, .254], [.058, 1.838, .236], .017, .025, .012), limb([.060, 1.838, .236], [.108, 1.815, .200], .024, .021, .015), limb([.108, 1.815, .200], [.138, 1.792, .168], .020, .011, .010)];

// Tiers of locks below the headband: how many, from which angle (0 in front) to where at the back,
// how high they leave the head; then their distance from its middle and their
// rise at the root, at half length and at the tip, and how far they sweep back.
const tiers = [
    { n: 18, from: 1.36, to: PI, y: 2.040, away: [.205, .305, .400], rise: [-.040, -.080], sweep: .26, w: .068 },
    { n: 17, from: 1.70, to: PI, y: 1.960, away: [.195, .300, .385], rise: [-.095, -.180], sweep: .10, w: .068 },
    { n: 15, from: 1.80, to: PI, y: 1.870, away: [.175, .265, .335], rise: [-.130, -.260], sweep: .08, w: .064 },
];
// Above it broad locks lie over each other like the leaves of an artichoke, from the brow over the
// crown to the back: angle and height of their roots on the skull (radians), how long and how wide.
const crown = [
    { n: 9, from: 0, to: 1.42, up: .52, long: .30, w: .076, lift: .085 },
    { n: 13, from: .15, to: PI, up: .86, long: .31, w: .080, lift: .085 },
    { n: 9, from: .30, to: PI, up: 1.20, long: .28, w: .082, lift: .050 },
    { n: 13, from: 1.40, to: PI, up: .58, long: .30, w: .076, lift: .125 },
    { n: 13, from: 1.40, to: PI, up: .34, long: .27, w: .070, lift: .160 },
];
const SKULL = [0, 2.050, -.045], WIDE = [.246, .222, .250], MIDDLE = new T.Vector3(0, 2, -.05);

/** With `covered`, what is left of it under a hat. */
export function hairAndBeard(covered = false) {
    const s = new Sculpt(9);
    const shade = (x, y, z) => { const a = atan2(x, z), strand = .5 + .5 * sin(a * 31 + 3 * sin(y * 13)); return mix(mix(HAIR, BROWN, .15 + .55 * strand), SUN, .12 * strand); };
    skin(s, cap, shade, 'fur', fine(.042));
    skin(s, beard, (x, y, z) => mix(shade(x, y, z), BROWN, .30), 'fur', fine(.027));
    const tash = s.grain.length, across = (x, y) => y + .42 * abs(x);
    skin(s, whiskers, (x, y, z) => mix(0x2f1d12, 0x5a3a26, .5 + .5 * sin(across(x, y) * 330)), 'fur', fine(.0190));
    for (let i = tash; i < s.grain.length; i += 4) { const x = s.position[.75 * i], y = s.position[.75 * i + 1]; s.grain[i] = abs(x); s.grain[i + 1] = across(x, y); }
    for (let i = 0; i < tash; i += 4) {
        const n = 3 * i / 4, x = s.position[n], y = s.position[n + 1], z = s.position[n + 2];
        s.grain[i] = y - .4 * z; s.grain[i + 1] = .30 * atan2(x, z);
    }
    // Dark where a lock comes out from under the others, pale where it bends to the light, and no two of the same brown.
    // Broad across the head and thin away from it, with a crest along the middle.
    const lock = (path, r, k, flat = .55) => {
        const rows = 6, line = smooth(path, 2 * rows + 1).map(p => new T.Vector3(...p)), frame = line.map((p, i) => {
            const along = line[min(2 * rows, i + 1)].clone().sub(line[max(0, i - 1)]).normalize(), out = p.clone().sub(MIDDLE);
            out.addScaledVector(along, -out.dot(along)).normalize();
            return [p, out, new T.Vector3().crossVectors(out, along)];
        });
        s.sheet((u, v) => {
            const [p, out, across] = frame[Math.round(v * 2 * rows)], a = u % 1 * 2 * PI, w = r * min(1, .58 + 1.7 * v) * (1 - v ** 2.1) + .001, high = cos(a);
            return p.clone().addScaledVector(across, w * sin(a)).addScaledVector(out, w * flat * (high > 0 ? high : .6 * high)).toArray();
        }, 6, rows, (x, y, z, u, v) => mix(mix(mix(HAIR, BROWN, .25 + .65 * k), SUN, (.18 + .60 * k) * sin(PI * min(1, .12 + v)) ** 2 * (u % 1 === 0 ? 1 : .35)), DARK, .70 * (1 - min(1, v / .28)) + .30 * max(0, v - .8)), 'fur',
        { grain: (u, v) => [v * .32, r * 1.1 * sin(u * 2 * PI) + k, 0, 1] });
    };
    tiers.forEach(({ n, from, to, y, away, rise, sweep, w }, row) => {
        for (let i = 0; i < n; i++) {
            const k = hash(i, row + 3), q = hash(i, row + 17), side = i % 2 ? 1 : -1, step = (to - from) / (n / 2);
            const a = side * min(PI, from + step * ((i >> 1) + (from ? .1 : side > 0 ? .5 : 0) + .40 * (k - .5)));
            const long = .84 + .34 * q, at = (t, r, up) => {
                const b = a + side * sweep * long * t * (.7 + .6 * k), c = cos(b);
                return [r * sin(b), y + up + .13 * t * min(0, c), r * c - .030];
            };
            const [root, middle, tip] = away, [half, end] = rise, flick = .045 * (hash(i, row + 31) - .3);
            // It lies along the head for most of its way; only the point turns out and up.
            lock([at(0, root, 0), at(.30, root + (middle - root) * .75, half * .55 * long), at(.66, middle, (half + (end - half) * .35) * long), at(1, root + (tip - root) * long, end * long + flick)], w * (.84 + .32 * k), k);
        }
    });
    if (!covered) crown.forEach(({ n, from, to, up, long, w, lift }, row) => {
        for (let i = 0; i < n; i++) {
            const k = hash(i, row + 41), q = hash(i, row + 57), side = i % 2 ? 1 : -1, a = side * (from + (to - from) * ((i >> 1) + (from ? .2 : side > 0 ? .5 : 0) + .45 * (k - .5)) / (n / 2)), e = up + .12 * (q - .5);
            // Combed back, out to its own side, and down where the head falls away.
            const p = [sin(a) * cos(e), sin(e), cos(a) * cos(e)], back = max(0, -p[2]), way = [side * (.30 * (1 - back) + .45 * abs(p[0])) + .30 * (k - .5), .10 - .75 * back - .35 * abs(p[0]), -.95 + .5 * back];
            const along = p[0] * way[0] + p[1] * way[1] + p[2] * way[2], flow = way.map((v, j) => v - along * p[j]), size = Math.hypot(...flow), l = long * (.80 + .50 * q);
            const at = (t, high) => { const d = p.map((v, j) => v + flow[j] / size * t * l / .25), m = Math.hypot(...d); return d.map((v, j) => SKULL[j] + v / m * (WIDE[j] + high)); };
            const tip = at(1, lift * (.45 + 1.9 * hash(i, row + 73) ** 1.5)), flick = .010 + .045 * k * (1 - .5 * back);
            lock([at(0, -.030), at(.34, .030 + .3 * lift), at(.70, .030 + .55 * lift), [tip[0], tip[1] + flick, tip[2]]], w * (.86 + .28 * k), k, .52);
        }
    });
    // One down the middle behind, over the band.
    if (!covered) lock([[.030, 2.200, -.290], [.022, 2.110, -.352], [.014, 2.010, -.370], [.030, 1.900, -.376]], .084, .4, .5);
    // Pointed tufts along the edge of the beard.
    for (const [x, y, z, l] of [[-.150, 1.735, .110, .075], [-.095, 1.700, .160, .085], [-.035, 1.680, .196, .080], [.030, 1.675, .198, .095], [.090, 1.700, .164, .075], [.150, 1.735, .110, .085]]) lock([[x * .92, y + .03, z - .012], [x * 1.03, y - l * .4, z + .010], [x * 1.0 + .010 * sin(x * 70), y - l, z + .002]], .030, .5);
    return s.geometry();
}
