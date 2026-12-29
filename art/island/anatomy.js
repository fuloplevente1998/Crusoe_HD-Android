import * as T from 'three';
import { ball, carve, drawn, field, furrow, limb, muscle } from './organic.js';
import { mix } from './sculpt.js';

// Robinson's muscles, hands and feet, and their paint, after the drawn figures in
// art/robinson.png. The muscles are volumes, which the light has to find by itself; the paint only
// deepens the furrows between them. All of it is in the points of the skin, so it costs nothing to draw.
const { cos, sin, abs, max, exp, PI } = Math, { smoothstep, clamp } = T.MathUtils;
export const SKIN = 0xcc8854, PALE = 0xedb486, WARM = 0xb5623a, DEEP = 0x74401f, INK = 0x44200f, NAIL = 0xd9a583;
const on = (bone, ...parts) => parts.flat().map(part => ({ ...part, bone }));
// A muscle from a to b through the middle of its belly. Points are [x, y, z, radius].
const fibre = (blend, a, m, b) => muscle(a.slice(0, 3), b.slice(0, 3), a[3], b[3], blend, m.map((v, k) => v - (a[k] + b[k]) / 2));

// ---- lines on the surface ------------------------------------------------
// The lines are given as they are drawn, and find the skin below them.
function finder(solids) {
    const distance = field(solids), reach = (from, way) => {
        const p = [...from];
        for (let i = 0; i < 40; i++) { const d = distance(...p); if (d < .0006) break; for (const k of [0, 1, 2]) p[k] += .85 * d * way[k]; }
        return p;
    };
    return {
        front: (x, y) => reach([x, y, .42], [0, 0, -1]), back: (x, y) => reach([x, y, -.42], [0, 0, 1]),
        // Round a bone from a to b: `t` along it, `turn` in degrees from the front to the outside and behind.
        round: (a, b) => (t, turn) => {
            const w = turn * PI / 180, away = [sin(w), 0, cos(w)], c = a.map((v, k) => v + (b[k] - v) * t);
            return reach(c.map((v, k) => v + .16 * away[k]), away.map(v => -v));
        },
    };
}
const ARM = [[.305, 1.45, 0], [.437, 1.137, .030]], FORE = [[.437, 1.137, .030], [.453, .945, .088]], SHIN = [[.172, .53, .008], [.189, .15, -.006]];

// How stout the arm is at a height, core and muscles alike: most from the shoulder's lower half to the thick of the
// forearm, less where it joins the chest and the hand.
const STOUT = [[.945, 1.20], [1.060, 1.22], [1.137, 1.25], [1.320, 1.25], [1.440, 1.13], [1.520, 1.04]];
const stouter = STOUT => part => {
    const at = y => { const i = STOUT.findIndex(([h]) => h > y); if (i < 1) return (i ? STOUT.at(-1) : STOUT[0])[1]; const [a, b] = [STOUT[i - 1], STOUT[i]]; return a[1] + (b[1] - a[1]) * smoothstep(y, a[0], b[0]); };
    // Away from the bone, and thicker.
    const swell = ([x, y, z], radius) => {
        const [a, b] = y > ARM[1][1] ? ARM : FORE, t = clamp((a[1] - y) / (a[1] - b[1]), 0, 1), k = at(y);
        return [x + (k - 1) * (x - a[0] - t * (b[0] - a[0])), y, z + (k - 1) * (z - a[2] - t * (b[2] - a[2])), radius * k];
    };
    if (part.centre) { const [x, y, z, k] = swell(part.centre, 1); return { ...part, centre: [x, y, z], radii: part.radii.map(v => v * k) }; }
    const a = swell(part.from, part.start), b = swell(part.to, part.end), half = k => (a[k] + b[k]) / 2, out = { ...part, from: a.slice(0, 3), to: b.slice(0, 3), start: a[3], end: b[3] };
    if (part.belly) { const m = part.belly.map((v, k) => v + (k < 3 ? (part.from[k] + part.to[k]) / 2 : (part.start + part.end) / 2)); out.belly = swell(m.slice(0, 3), m[3]).map((v, k) => v - half(k)); }
    return out;
};

// ---- the volumes ---------------------------------------------------------
// Each muscle stands on a leaner core and rises two to five hundredths above it, or neither the light nor the outline finds it.
const forearmOf = stout => on('Forearm',
    limb(FORE[0], FORE[1], .044, .031, .030),
    fibre(.018, [.438, 1.215, .034, .020], [.477, 1.086, .054, .036], [.468, .968, .092, .017]),
    fibre(.018, [.418, 1.140, .040, .024], [.418, 1.070, .070, .035], [.443, .962, .098, .017]),
    fibre(.018, [.440, 1.150, -.002, .024], [.460, 1.056, .020, .032], [.462, .955, .074, .018]),
    ball([.438, 1.130, -.014], [.026, .034, .022], .016),
    ball([.476, .962, .064], [.015, .017, .015], .014)).map(stout);
const bulkOf = stout => [
    ...on('Hips', ball([0, .95, -.005], [.212, .12, .148], .08)),
    ...on('Chest',
        ball([0, 1.098, .001], [.186, .212, .150], .070),
        ball([0, 1.340, -.007], [.222, .230, .160], .070),
        // The belly, three to a side, the flank beside it and the saw teeth of the ribs above that.
        [1.268, 1.186, 1.104].map((y, i) => ball([.051, y, .104 - .003 * i], [.055, .049, .059], .028)),
        limb([.146, 1.040, .050], [.156, 1.215, .052], .056, .046, .034),
        [[1.352, 1.306], [1.306, 1.262], [1.260, 1.220]].map(([a, b], i) => limb([.224 - .006 * i, a, .020], [.152 - .006 * i, b, .092], .020, .017, .026)),
        // The broad muscle of the back, out to the armpit; the two cords beside the spine.
        fibre(.026, [.090, 1.075, -.085, .036], [.178, 1.270, -.070, .066], [.222, 1.420, -.052, .050]),
        fibre(.026, [.047, 1.030, -.108, .038], [.048, 1.250, -.140, .041], [.034, 1.500, -.128, .022]),
        // Shoulder blade, the muscle below it, and the hood from the neck to both.
        limb([.122, 1.478, -.106], [.236, 1.432, -.080], .062, .048, .046), limb([.140, 1.380, -.120], [.262, 1.408, -.076], .038, .034, .040),
        limb([.040, 1.640, -.052], [.236, 1.520, -.034], .062, .062, .050), limb([.034, 1.610, -.078], [.018, 1.325, -.146], .052, .024, .036),
        limb([.030, 1.540, .010], [.250, 1.512, .000], .064, .054, .055),
        // The chest: a plate on either side, drawn out to the arm.
        ball([.092, 1.421, .104], [.100, .080, .085], .024), ball([.164, 1.432, .092], [.090, .076, .082], .030), limb([.150, 1.448, .104], [.284, 1.468, .046], .060, .042, .026),
        ball([.095, 1.490, .054], [.135, .060, .074], .050),
        limb([0, 1.50, -.030], [0, 1.72, -.012], .098, .094, .06),
        limb([.090, 1.70, -.014], [.018, 1.562, .082], .022, .016, .014)),
    ...on('Arm',
        limb(ARM[0], ARM[1], .046, .040, .040),
        // The three heads of the shoulder meet halfway down the arm.
        fibre(.013, [.284, 1.512, .034, .036], [.322, 1.436, .046, .053], [.368, 1.328, .026, .020]),
        fibre(.013, [.312, 1.518, -.002, .036], [.356, 1.432, -.002, .056], [.386, 1.318, .006, .022]),
        fibre(.013, [.284, 1.508, -.040, .034], [.318, 1.436, -.048, .050], [.368, 1.330, -.018, .020]),
        fibre(.016, [.338, 1.385, .030, .022], [.386, 1.268, .051, .046], [.430, 1.160, .046, .018]),
        fibre(.016, [.330, 1.405, -.034, .026], [.384, 1.292, -.041, .043], [.432, 1.170, -.016, .021]),
        fibre(.014, [.372, 1.350, -.012, .022], [.416, 1.248, -.004, .033], [.440, 1.160, .004, .020])).map(stout),
    ...forearmOf(stout),
];
const line = (find, points, ...how) => furrow(points.map(p => find(...p)), ...how);
const foreLinesOf = fore => [
    line(fore, [[-.10, 14], [.16, 26], [.46, 34], [.80, 30]], .0135, .006, .62),
    line(fore, [[.04, 118], [.34, 122], [.74, 116]], .0135, .005, .50),
    line(fore, [[.02, -128], [.30, -118], [.70, -104]], .0135, .005, .42),
    line(fore, [[-.05, -30], [-.03, 0], [-.05, 30]], .0135, .004, .45),
    // A vein down to the thumb.
    line(fore, [[.12, 62], [.40, 52], [.66, 60], [.98, 34]], .0055, -.0030)];
/** Chest, belly, back and arms, with the furrows between their muscles. Friday has the same, leaner (friday-build.js). */
export function trunkOf(arms = STOUT) {
    const bulk = bulkOf(stouter(arms)), torso = finder(bulk), arm = torso.round(...ARM), fore = torso.round(...FORE), side = (turn, y) => torso.round([0, y, 0], [0, y, 0])(0, turn);
    return [...bulk, ...on('Chest',
    // Under the chest, between its halves, and where it slips below the shoulder.
    line(torso.front, [[.022, 1.352], [.070, 1.326], [.130, 1.327], [.190, 1.356], [.236, 1.412]], .0177, .009, 1),
    line(torso.front, [[0, 1.545], [0, 1.45], [0, 1.335]], .0153, .008, .62),
    line(torso.front, [[.170, 1.550], [.222, 1.500], [.262, 1.425]], .0160, .007, .58),
    // Collarbones, and the hollows above them.
    line(torso.front, [[.018, 1.548], [.080, 1.560], [.150, 1.566], [.236, 1.548]], .0125, -.0085),
    line(torso.front, [[.050, 1.588], [.110, 1.594], [.170, 1.590]], .0165, .008, .60),
    // The belly.
    line(torso.front, [[0, 1.325], [0, 1.2], [0, 1.050]], .0135, .007, .66),
    line(torso.front, [[.030, 1.318], [.092, 1.298], [.108, 1.200], [.090, 1.050]], .0153, .007, .74),
    line(torso.front, [[.002, 1.231], [.050, 1.228], [.098, 1.238]], .0135, .006, .66),
    line(torso.front, [[.002, 1.152], [.050, 1.149], [.098, 1.158]], .0135, .006, .60),
    line(torso.front, [[.192, 1.120], [.160, 1.075], [.112, 1.035]], .0153, .006, .55),
    [[1.334, 1.290], [1.294, 1.250], [1.254, 1.214]].map(([a, b], i) => line(side, [[50 - i, a], [66, (a + b) / 2], [84, b]], .0135, .005, .50)),
    carve(ball([0, 1.104, .178], [.011, .014, .020], .010)),
    // The back.
    line(torso.back, [[0, 1.640], [0, 1.45], [0, 1.25], [0, 1.040]], .017, .012, .85),
    line(torso.back, [[.066, 1.520], [.074, 1.430], [.118, 1.356], [.200, 1.352]], .0189, .008, .62),
    line(torso.back, [[.052, 1.120], [.108, 1.205], [.172, 1.312]], .0189, .006, .46),
    line(torso.back, [[.206, 1.520], [.246, 1.452], [.262, 1.385]], .0153, .008, .72)), ...on('Arm',
    line(arm, [[.20, -18], [.36, 34], [.46, 84], [.37, 128], [.20, 172]], .0190, .008, .60),
    line(arm, [[.46, 78], [.68, 84], [.96, 66]], .0142, .007, .70),
    line(arm, [[.24, -74], [.55, -88], [.92, -76]], .0153, .007, .66),
    line(arm, [[.44, 176], [.66, 164], [.84, 170]], .0142, .006, .46)), ...on('Forearm', foreLinesOf(fore))];
}
export const trunk = trunkOf();
const forearm = forearmOf(stouter(STOUT)), foreLines = foreLinesOf(finder(bulkOf(stouter(STOUT))).round(...FORE));

// A little larger than life, like his head.
const larger = 1.18, wristAt = [.453, .945, .090], grow = p => p.map((v, k) => wristAt[k] + (v - wristAt[k]) * larger);
const bigger = p => p.path ? { ...p, path: p.path.map(grow) } : p.centre ? { ...p, centre: grow(p.centre), radii: p.radii.map(r => r * larger), blend: p.blend * larger }
    : { ...p, from: grow(p.from), to: grow(p.to), start: p.start * larger, end: p.end * larger, blend: p.blend * larger };
const FINGER = i => .060 + i * .034, KNUCKLE = i => .830 - .005 * abs(i - 1.6);
// Both skins have the forearm, so they meet without a seam at the wrist.
export const CUFF = .985;
const palm = on('Forearm',
    ball([.457, .872, .108], [.029, .064, .060], .032),
    ball([.440, .872, .146], [.026, .046, .026], .020), ball([.446, .858, .068], [.022, .040, .020], .018),
    [0, 1, 2, 3].map(i => ball([.468, KNUCKLE(i) + .002, FINGER(i)], [.0165, .016, .0155], .010)),
    limb([.446, .898, .150], [.420, .862, .186], .026, .020, .018), limb([.420, .862, .186], [.410, .822, .192], .0185, .0165, .010), ball([.408, .806, .192], [.0155, .020, .0165], .008),
    // Cords from the wrist to the knuckles, and the webs between them.
    [0, 1, 2, 3].map(i => furrow([[.476, .930, .094 + (i - 1.5) * .012], [.484, .880, .102 + (i - 1.5) * .023], [.483, .842, FINGER(i)]], .0065, -.0042)),
    [0, 1, 2].map(i => furrow([[.480, .880, .104 + (i - 1) * .022], [.480, .820, (FINGER(i) + FINGER(i + 1)) / 2]], .0135, .0030, .55)),
    furrow([[.424, .900, .120], [.420, .866, .128], [.424, .836, .150]], .0135, .0045, .55), furrow([[.428, .846, .060], [.424, .842, .100], [.426, .834, .150]], .0135, .0035, .45));
export const hands = [...forearm, ...palm.map(bigger), ...on('Forearm', foreLines)];

const stand = [
    ...on('Hips', ball([0, .94, -.005], [.205, .115, .145], .07)),
    ...on('Thigh',
        ball([.098, .885, -.068], [.098, .100, .088], .06),
        ball([0, .860, 0], [.080, .065, .090], .05),
        limb([.124, .885, 0], [.170, .560, .002], .124, .066, .05),
        ball([.158, .745, .040], [.092, .145, .080], .04),
        // The drops of muscle over the knee, and the tendons behind it.
        ball([.132, .642, .034], [.037, .062, .042], .034), ball([.216, .664, .032], [.038, .070, .046], .030), ball([.172, .700, .062], [.040, .090, .034], .034),
        limb([.126, .700, -.050], [.132, .530, -.040], .040, .024, .020), limb([.216, .700, -.046], [.214, .530, -.036], .038, .022, .020)),
    ...on('Shin',
        limb([.172, .550, .004], SHIN[1], .062, .037, .035),
        ball([.172, .552, .052], [.036, .044, .033], .030), ball([.176, .486, .048], [.021, .034, .020], .022),
        limb([.172, .480, .034], [.186, .190, .016], .028, .021, .018),
        fibre(.016, [.204, .505, .024, .022], [.218, .392, .026, .043], [.198, .195, .022, .015]),
        fibre(.018, [.208, .530, -.030, .030], [.223, .408, -.057, .057], [.198, .250, -.044, .018]),
        fibre(.018, [.146, .530, -.032, .032], [.141, .386, -.063, .062], [.180, .225, -.050, .018]),
        limb([.189, .290, -.046], [.189, .085, -.062], .022, .018, .024),
        ball([.158, .136, .004], [.017, .022, .021], .014), ball([.223, .122, -.006], [.016, .022, .021], .014)),
    ...on('Foot',
        ball([.189, .108, -.004], [.050, .050, .050], .03),
        ball([.189, .052, -.062], [.050, .048, .050], .032),
        limb([.186, .098, .002], [.182, .054, .118], .050, .030, .030),
        limb([.216, .044, -.030], [.232, .036, .120], .030, .030, .030),
        ball([.193, .043, .138], [.082, .036, .064], .026), ball([.140, .046, .160], [.034, .034, .036], .016)),
];
// What long trousers hang on: the leg without its tendons and hollows (castaway.js).
export const breeches = [stand[0],
    ...on('Thigh',
        ball([.098, .885, -.068], [.098, .100, .088], .06),
        ball([0, .860, 0], [.080, .065, .090], .05),
        limb([.124, .885, 0], [.170, .560, .008], .126, .078, .05),
        ball([.158, .745, .040], [.092, .145, .080], .04)),
    ...on('Shin', limb([.172, .550, .006], SHIN[1], .074, .056, .045), ball([.180, .390, -.050], [.076, .150, .066], .05)),
];
const ground = finder(stand), shin = ground.round(...SHIN), thigh = ground.round([.172, .80, .004], [.172, .55, .006]);
const above = (x, z) => { const d = field(stand); let y = .26; for (let i = 0; i < 40; i++) y -= .8 * max(0, d(x, y, z)); return [x, y, z]; };
export const legs = [...stand,
    ...on('Thigh', line(thigh, [[.72, -16], [.86, -30], [1.02, -44]], .0142, .006, .55), line(thigh, [[.66, 22], [.82, 34], [1.00, 48]], .0142, .006, .55)),
    ...on('Shin',
        line(ground.front, [[.136, .566], [.146, .516], [.172, .502], [.200, .516], [.210, .566]], .0150, .006, .55),
        line(ground.front, [[.146, .588], [.172, .594], [.198, .588]], .0142, .005, .50),
        line(shin, [[.10, 34], [.40, 26], [.78, 22]], .0150, .005, .34),
        line(shin, [[.10, 84], [.38, 84], [.74, 90]], .0150, .006, .42),
        line(shin, [[.10, -52], [.42, -58], [.78, -60]], .0150, .006, .36),
        line(shin, [[.10, 182], [.32, 180], [.56, 178]], .0142, .008, .66),
        line(shin, [[.50, 132], [.64, 154], [.80, 150]], .0153, .005, .46), line(shin, [[.54, -128], [.68, -152], [.82, -150]], .0153, .005, .46),
        line(ground.back, [[.130, .552], [.172, .542], [.216, .552]], .0135, .005, .60)),
    ...on('Foot',
        [[.140, .150], [.172, .160], [.202, .156], [.228, .142], [.250, .124]].map(([x, z], i) => furrow([above(.176 + .006 * i, .030), above((x + .190) / 2, .085), above(x, z)], .0070, -.0044)),
        [[.158, .172], [.188, .172], [.216, .160], [.240, .144]].map(([x, z]) => furrow([above(x * .55 + .085, .100), above(x, z)], .0075, .0030, .60)),
        furrow([above(.150, .036), above(.186, .052), above(.222, .036)], .011, .004, .45))];

// ---- fingers and toes ----------------------------------------------------
// The tips are narrower than a cell of the skin. Each has its own curved outline with joints
// and a nail, rooted inside the palm or the ball of the foot.
const near = (t, at, wide) => exp(-(((t - at) / wide) ** 2));
const jointed = (r, a, b) => t => r * (1 - .20 * t + .11 * near(t, a, .07) + .09 * near(t, b, .06) - .10 * near(t, (a + b) / 2, .08) - .42 * t ** 14);
const fleshOf = (a, b) => (t, u) => mix(mix(mix(SKIN, WARM, .16 + .24 * t), PALE, .42 * max(0, sin(u * 2 * PI))), DEEP, .55 * near(t, a, .035) + .50 * near(t, b, .030) + .40 * near(t, .06, .08));
export function fingers(s) {
    for (const e of [-1, 1]) for (const [i, length] of [.76, .95, 1, .90].entries()) {
        const z = FINGER(i), y = KNUCKLE(i), lean = (i - 1.5) * .003;
        const point = (x, t, out) => grow([x, y - length * t, z + lean * t * 11 + out]).map((v, k) => k ? v : v * e);
        const path = [point(.462, -.024, 0), point(.470, .010, 0), point(.467, .040, .002), point(.450, .070, .004), point(.428 + i * .004, .092, .006)];
        const thick = larger * (.0172 - .0012 * abs(i - 1.8));
        s.tube(path, jointed(thick, .40, .70), fleshOf(.40, .70), 'skin', { sides: 8, steps: 11 });
        const [a, b] = path.slice(-2);
        s.at([b[0] + e * .0110 - .10 * (b[0] - a[0]), b[1] + .0085, b[2]], [0, 0, e * -.60], 1, k => k.ball([0, 0, 0], [.0058, .0125, .0098], NAIL, 'skin', { nu: 8, nv: 5 }));
    }
    for (const e of [-1, 1]) { const [x, y, z] = grow([.410, .808, .2075]); s.at([e * x, y, z], [.10, 0, 0], 1, k => k.ball([0, 0, 0], [.0125, .0145, .0055], NAIL, 'skin', { nu: 8, nv: 5 })); }
}
export function toes(s) {
    for (const e of [-1, 1]) for (const [i, [x, z, r]] of [[.137, .246, .0265], [.180, .243, .0195], [.213, .231, .0178], [.242, .213, .0162], [.266, .190, .0145]].entries()) {
        const base = e * (.193 + (x - .193) * .78);
        s.tube([[base, .044, .140], [e * x * .995, i ? .046 : .040, z - .048], [e * x, .034, z - .018], [e * x, .010 + r * .92, z]],
            t => r * (1.02 - .10 * t + .12 * near(t, .86, .14) - .16 * near(t, .62, .10) - .40 * t ** 12), (t, u) => mix(mix(mix(SKIN, WARM, .10 + .30 * t), PALE, .5 * max(0, sin(u * 2 * PI))), DEEP, .46 * near(t, .60, .05)), 'skin', { sides: 8, steps: 7 });
        s.at([e * x, .012 + r * 1.62, z - .004], [.42, 0, 0], 1, k => k.ball([0, 0, 0], [r * .60, r * .24, r * .62], NAIL, 'skin', { nu: 8, nv: 5 }));
    }
}

// ---- paint ---------------------------------------------------------------
export const blotch = (x, y, z) => .5 + .25 * sin(x * 19 + y * 7) + .25 * sin(y * 23 - z * 17 + 1);
/** How deep in a fold a place on these parts lies, and how far out on a ridge: [shade, ridge], 0 to 1. */
export function shading(parts, wide = 1.25) {
    const distance = field(parts), lines = parts.filter(p => p.ink).map(p => [drawn({ ...p, wide: p.wide * wide }), p.ink]);
    return (x, y, z, n) => {
        const out = abs(x), at = h => distance(x + n.x * h, y + n.y * h, z + n.z * h);
        const hollow = clamp(.50 * (1 - at(.030) / .030) + .50 * (1 - at(.085) / .085), 0, 1), ridge = clamp(1.6 * (1 + at(-.022) / .022), 0, 1);
        let ink = 0;
        for (const [there, much] of lines) ink = max(ink, much * there(out, y, z));
        return [clamp(.72 * hollow + .42 * ink + .30 * smoothstep(-n.y, .05, .9), 0, 1), ridge];
    };
}
/** The colour of a place on these parts: hollows dark, ridges a little paler, sunburnt shoulders and joints, dusty soles.
 *  Pale only in traces: a light painted on a ridge looks like the shine of oil. */
export function painted(parts, wide) {
    const depth = shading(parts, wide);
    return (x, y, z, n) => {
        const out = abs(x), [shade, ridge] = depth(x, y, z, n);
        let c = mix(SKIN, PALE, .16 * blotch(x, y, z) + .22 * smoothstep(n.y, -.10, .85) + .22 * ridge);
        const joint = .30 * exp(-(((y - .55) / .05) ** 2)) * max(0, n.z) + .34 * exp(-(((y - 1.13) / .05) ** 2)) * max(0, -n.z) * (out > .3) + .24 * (out > .4 && y < .84) + .28 * (y < .11);
        c = mix(c, WARM, joint + .34 * smoothstep(n.y, .2, .9) * smoothstep(y, 1.40, 1.56));
        const nipple = exp(-(((out - .128) / .015) ** 2 + ((y - 1.383) / .013) ** 2)) * (n.z > .3);
        c = mix(c, 0x7a3a22, .75 * nipple);
        // Shade in two steps, as with a brush: a warm one, and a dark one deep in the furrow.
        c = mix(mix(c, DEEP, .80 * smoothstep(shade, .10, .85)), INK, .70 * smoothstep(shade, .62, 1.15));
        return y < .10 ? mix(c, 0xb98a58, .40 * (1 - y / .10)) : c;
    };
}
