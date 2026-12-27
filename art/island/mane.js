import { ball, carve, fine, limb, skin } from './organic.js';
import { Sculpt, mix, smooth } from './sculpt.js';

// His hair and beard, as wild as in the 2D game: thick locks that stand off
// his head in tiers above and below the headband, each bent and pointed on its
// own. In the frame of the head bone, one mesh.
const { sin, cos, abs, atan2, min, PI } = Math;
export const HAIR = 0x24160e, BROWN = 0x4a3021, SUN = 0x7a5536;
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
// The moustache droops into the beard at both corners of the mouth.
const whiskers = [limb([.008, 1.850, .254], [.058, 1.838, .236], .017, .025, .012), limb([.060, 1.838, .236], [.104, 1.800, .200], .024, .022, .015), limb([.104, 1.800, .200], [.122, 1.755, .172], .021, .012, .010)];

// Tiers of locks: how many, from which angle (0 in front) to where at the back,
// how high they leave the head; then their distance from its middle and their
// rise at the root, at half length and at the tip, and how far they sweep back.
const tiers = [
    // over the headband
    { n: 13, from: 0, to: 1.35, y: 2.110, away: [.200, .240, .235], rise: [.110, .200], sweep: .42, w: .064, crown: true },
    { n: 15, from: 0, to: PI, y: 2.200, away: [.110, .175, .265], rise: [.100, .135], sweep: .55, w: .068, crown: true },
    { n: 18, from: .95, to: PI, y: 2.120, away: [.205, .300, .385], rise: [.055, .035], sweep: .36, w: .066, crown: true },
    // under it
    { n: 18, from: 1.36, to: PI, y: 2.040, away: [.205, .305, .400], rise: [-.040, -.080], sweep: .26, w: .066 },
    { n: 17, from: 1.70, to: PI, y: 1.960, away: [.195, .300, .385], rise: [-.095, -.180], sweep: .10, w: .066 },
    { n: 15, from: 1.80, to: PI, y: 1.870, away: [.175, .265, .335], rise: [-.130, -.260], sweep: .08, w: .062 },
];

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
    const lock = (path, r, k) => s.tube(smooth(path, 7), t => r * min(1, .62 + 1.6 * t) * (1 - t ** 1.9) + .001, (t, u) => mix(mix(HAIR, BROWN, .25 + .6 * k), SUN, (.10 + .55 * t) * (.5 + .5 * sin(u * 19))), 'fur', { sides: 5, steps: 7, flat: .60, cap: false });
    tiers.forEach(({ n, from, to, y, away, rise, sweep, w, crown }, row) => {
        if (covered && crown) return;
        for (let i = 0; i < n; i++) {
            const k = hash(i, row + 3), q = hash(i, row + 17), side = i % 2 ? 1 : -1, step = (to - from) / (n / 2);
            const a = side * min(PI, from + step * ((i >> 1) + (from ? .1 : side > 0 ? .5 : 0) + .40 * (k - .5)));
            const long = .84 + .34 * q, at = (t, r, up) => {
                const b = a + side * sweep * long * t * (.7 + .6 * k), c = cos(b);
                return [r * sin(b), y + up + .13 * t * min(0, c), r * c - .030 - (row ? 0 : .55 * up)];
            };
            const [root, middle, tip] = away, [half, end] = rise, flick = .045 * (hash(i, row + 31) - .3);
            // It lies along the head for most of its way; only the point turns out and up.
            lock([at(0, root, 0), at(.30, root + (middle - root) * .75, half * .55 * long), at(.66, middle, (half + (end - half) * .35) * long), at(1, root + (tip - root) * long, end * long + flick)], w * (.84 + .32 * k), k);
        }
    });
    // Pointed tufts along the edge of the beard.
    for (const [x, y, z, l] of [[-.150, 1.735, .110, .075], [-.095, 1.700, .160, .085], [-.035, 1.680, .196, .080], [.030, 1.675, .198, .095], [.090, 1.700, .164, .075], [.150, 1.735, .110, .085]]) lock([[x * .92, y + .03, z - .012], [x * 1.03, y - l * .4, z + .010], [x * 1.0 + .010 * sin(x * 70), y - l, z + .002]], .030, .5);
    return s.geometry();
}
