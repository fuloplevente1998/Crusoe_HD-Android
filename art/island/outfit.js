import * as T from 'three';
import { BARK, BONE, CORD, SINEW, bound, laced, scrap, seam, stitch, toggle } from './needlework.js';
import { Sculpt, mix, smooth, tone } from './sculpt.js';

// What Robinson wears was made on the island. castaway.js dyes the exported
// shirt, trousers and boots with the cloth listed here; `outfits` sews on the
// seams, patches, fringes, fleece and thongs, bound to the same skeleton.
const TAU = Math.PI * 2, { sin, cos, abs, max, min, PI, hypot } = Math;

const denim = (x, y) => mix(0x26364c, 0x455d7c, .42 + .22 * sin(x * 31 + y * 17) + .20 * sin(y * 47 - x * 13) + .16 * sin(x * 83));
// How light a place of the trousers is: folds pulled out of the crotch, longer ones down the legs, the
// seams, and the shade below the sash and between the thighs.
export function creases(x, y, z) {
    const out = abs(x), up = y - .872, r = hypot(out, up), a = Math.atan2(out - .117 - .073 * min(1, (.9 - y) / .5), z), front = z > 0 ? 1 : .55;
    const pulled = sin(Math.atan2(up, out + .02) * 9 + 1.5 * sin(r * 24) + (z > 0 ? 0 : 1.3)) * Math.exp(-((r / .17) ** 2)), hung = sin(a * 5 + 1.4 * sin(y * 11 + x * 6)) * T.MathUtils.smoothstep(.84 - y, 0, .14);
    const dark = .42 * T.MathUtils.smoothstep(y, .885, .945) + .50 * Math.exp(-((out / .030) ** 2)) * T.MathUtils.smoothstep(.90 - y, 0, .06) + .34 * Math.exp(-((out / .012) ** 2)) * front + .22 * Math.exp(-(((abs(a) - PI / 2) / .10) ** 2)) * (out > .16);
    return max(.42, 1.02 + .38 * front * pulled + .28 * hung - dark);
}
// The same for a shirt, on far fewer points: shade under the arms, above the sash and inside the sleeves.
// Its folds are in wornPaint (attire.js).
export function rumples(x, y, z) {
    const out = abs(x), step = T.MathUtils.smoothstep;
    if (out > .29) return 1.02 - .26 * step(-z, -.02, .10) * step(.42 - out, 0, .12) - .16 * step(1.24 - y, 0, .10);
    return 1.04 - .34 * step(out, .16, .27) * step(1.46 - y, 0, .10) - .24 * step(1.12 - y, 0, .12);
}
export const cuts = {
    tops: [
        // Two lengths of cotton that do not match, and one odd sleeve.
        { kind: 'cloth', brace: 0x8a5f38, buckle: BONE, dye: (x, y) => x > .29 ? 0xc4a572 : y < 1.24 + .06 * x && abs(x) < .29 ? 0xc0a06c : 0xd8c49c },
        // The coat of the old crew, faded where the sun reached it.
        { kind: 'cloth', brace: 0x4b2f25, buckle: 0xc99a48, dye: (x, y, z) => mix(0x6a2430, 0x8f5a50, .25 + .3 * sin(x * 7 + y * 9) + .3 * max(0, y - 1.4) * 4) },
        { kind: 'straw', brace: 0x7a5233, buckle: 0x8a6a4a, dye: (x, y) => x < -.29 ? 0xb49a70 : y < 1.17 ? 0xb9a078 : 0xcdb78f },
        { kind: 'leather', brace: 0x5e3720, buckle: BONE, dye: (x, y, z) => abs(x) > .29 ? (x > 0 ? 0x6f4024 : 0x8f5a34) : x > .12 ? 0xa06c40 : 0x84502c },
    ],
    legs: [
        { kind: 'cloth', dye: (x, y) => y < (x > 0 ? .60 : .74) ? 0xb99a68 : 0xcdb88e },
        { kind: 'leather', short: true, dye: () => 0xa87a4e },
        { kind: 'fur', dye: (x, y) => y < (x > 0 ? .66 : .56) ? 0x5e3d24 : 0x7d5532 },
        { kind: 'straw', dye: (x, y) => y < (x > 0 ? .70 : .58) ? 0x6f6a60 : 0x8a8476 },
    ],
    // The blue trousers he was wrecked in, torn off above the knee.
    rags: { kind: 'cloth', short: true, hem: .605, wide: .038, dye: denim },
    shoes: [
        { kind: 'leather', soleKind: 'leather', sole: 0x4a2c1a, dye: y => y > .30 ? 0x7a4a2a : 0x955a34 },
        { kind: 'cloth', soleKind: 'straw', sole: 0xb08a48, dye: y => y > .28 ? 0xb99a68 : 0xcfbb92 },
        { open: true },
        { kind: 'fur', soleKind: 'leather', sole: 0x4a2c1a, dye: y => y > .26 ? 0x8f6238 : 0x6b4428 },
    ],
};

// The coordinates craft.js weaves along: down the limb and around it, the same way to the back on both sides,
// so nothing breaks off where the two sides meet.
export function threads(geometry) {
    if (geometry.attributes.grain) return;
    const { position } = geometry.attributes, grain = new Float32Array(position.count * 4);
    for (let i = 0; i < position.count; i++) {
        const x = position.getX(i), y = position.getY(i), z = position.getZ(i), side = Math.sign(x);
        if (y > .9 && abs(x) > .27) { // sleeve
            const t = (1.477 - y) / .344, cx = side * (.296 + .142 * t);
            grain.set([y * .92 - abs(x) * .38, .12 * abs(Math.atan2(x - cx, z - .04 * t)), 0], 4 * i);
        } else if (y < .92) grain.set([y, .12 * abs(Math.atan2(x - side * (.117 + .073 * min(1, (.9 - y) / .5)), z)), side], 4 * i);
        else grain.set([y, .24 * abs(Math.atan2(x, z)), 0], 4 * i);
    }
    geometry.setAttribute('grain', new T.BufferAttribute(grain, 4));
}

// The surface of some of the exported parts in their bind pose: how far it
// lies from a point inside, and which bones carry it.
const SLAB = .05;
function fitting(hero, names, below = Infinity, skip) {
    const bins = new Map(), near = new Map(), corners = [], carried = [];
    const put = (map, y, v) => { const k = Math.floor(y / SLAB); map.has(k) ? map.get(k).push(v) : map.set(k, [v]); };
    for (const name of names) {
        const mesh = hero.children.find(o => o.name.startsWith(name)) ?? hero.getObjectByName(name);
        const { index, attributes: { position, skinIndex, skinWeight } } = mesh.geometry;
        for (let i = 0; i < position.count; i++) if (position.getY(i) < below)
            put(near, position.getY(i), [position.getX(i), position.getY(i), position.getZ(i), [0, 1, 2, 3].map(k => skinIndex.getComponent(i, k)), [0, 1, 2, 3].map(k => skinWeight.getComponent(i, k))]);
        for (let i = 0; i < index.count; i += 3) {
            const t = [0, 1, 2].map(k => new T.Vector3().fromBufferAttribute(position, index.getX(i + k)));
            if (skip?.(mesh, index.getX(i))) continue;
            const low = min(t[0].y, t[1].y, t[2].y), high = max(t[0].y, t[1].y, t[2].y);
            if (high > below) continue;
            for (let k = Math.floor(low / SLAB); k <= Math.floor(high / SLAB); k++) put(bins, (k + .5) * SLAB, t);
        }
    }
    const ray = new T.Ray(), hit = new T.Vector3();
    return {
        // The outermost surface within reach.
        reach(from, along, limit, fallback) {
            ray.origin.copy(from); ray.direction.copy(along);
            let far = -1;
            const a = from.y, b = from.y + along.y * limit;
            for (let k = Math.floor(min(a, b) / SLAB); k <= Math.floor(max(a, b) / SLAB); k++) for (const [p, q, r] of bins.get(k) ?? [])
                if (ray.intersectTriangle(p, q, r, false, hit)) { const d = hit.distanceTo(from); if (d <= limit && d > far) far = d; }
            return far < 0 ? fallback : far;
        },
        // With `half`, only the bones of his right (1) or left (-1) half. With `only`, what mostly hangs on these bones:
        // the inside of a cuff lies nearer to the shirt than to its own sleeve, and has to come along when he lifts his arm.
        carry(x, y, z, half = 0, only) {
            let best = Infinity, bones;
            const k = Math.floor(y / SLAB);
            for (let ring = 0; ring < 9 && (!bones || ring < 2); ring++) for (const s of ring ? [k - ring, k + ring] : [k]) for (const v of near.get(s) ?? []) {
                if (v[0] * half < 0 || only && v[3].reduce((sum, bone, i) => only.includes(bone) ? sum + v[4][i] : sum, 0) < .5) continue;
                const d = (v[0] - x) ** 2 + (v[1] - y) ** 2 + (v[2] - z) ** 2;
                if (d < best) { best = d; bones = v; }
            }
            return [bones[3], bones[4]];
        },
    };
}
// A chart wrapped around a limb: p metres around (0 in front, to +x), q down.
function wrapped(fit, from, to, r, limit) {
    const a = new T.Vector3(...from), down = new T.Vector3(...to).sub(a).normalize(), front = new T.Vector3(0, 0, 1).addScaledVector(down, -down.z).normalize();
    const side = new T.Vector3().crossVectors(front, down).multiplyScalar(-1), c = new T.Vector3(), d = new T.Vector3();
    if (side.x < 0) side.negate();
    const at = (p, q, lift = 0) => {
        const t = p / r;
        c.copy(a).addScaledVector(down, q); d.copy(side).multiplyScalar(sin(t)).addScaledVector(front, cos(t));
        return c.addScaledVector(d, fit.reach(c, d, limit, r) + lift).toArray();
    };
    at.girth = TAU * r; at.r = r;
    return at;
}
// Seen from above: x and z, lifted off the top of the foot.
const laid = (fit, x0) => (x, z, lift = 0) => { const y = fit.reach(new T.Vector3(x0 + x, .02, z), new T.Vector3(0, 1, 0), .30, .05); return [x0 + x, .02 + y + lift, z]; };

const hang = (s, at, from, to, q, n, long, r, colour, kind = 'straw', wave = .3) => {
    for (let i = 0; i < n; i++) {
        const p = from + (to - from) * i / (n - 1), [x, y, z] = at(p, q, .004), a = p / at.r, l = long * (1 + wave * sin(i * 4.3));
        s.tube([[x, y, z], [x + .010 * sin(a), y - l * .5, z + .010 * cos(a)], [x + .014 * sin(a) + .010 * sin(i * 3), y - l, z + .014 * cos(a)]], [r, r * .45], typeof colour === 'function' ? colour(i) : colour, kind, { sides: 4, steps: 2, cap: false });
    }
};
const fleece = k => (t, a) => 1 + k * sin(t * 95) * sin(a * 3) + k * .5 * sin(t * 41);

// ---- tops ---------------------------------------------------------------
const BACK = PI * .24;
// The tail of a coat, open in front and split behind; swings with the legs.
const tail = (s, { hips, soft }, { top = .94, long, gap = .36, dye, kind, flare = .05, hem = 0 }) => soft(() => {
    const shape = Array.from({ length: 37 }, (_, i) => { const p = i / 36 * hips.girth; return max(...[.17, .20, .24].map(q => { const [x, , z] = hips(p, q); return hypot(x, z); })); });
    const wide = shape.map((_, i) => max(shape[i], shape[(i + 1) % 36], shape[(i + 35) % 36]) + .036);
    s.sheet((u, v) => {
        // Flatter over the thigh where the red sash hangs.
        const a = gap + u * (TAU - 2 * gap), sash = Math.exp(-(((a - TAU + 1.05) / .42) ** 2)), i = a / TAU * 36, f = i % 1, r = wide[Math.floor(i)] * (1 - f) + wide[Math.ceil(i)] * f;
        const fold = .014 * v * sin(a * 9) + flare * v - sash * (.030 + flare * v), l = long * (1 + hem * sin(a * 7) + hem * .6 * sin(a * 13));
        return [(r + fold) * sin(a), top - v * l, (r + fold) * cos(a)];
    }, 48, 7, (x, y, z, u, v) => mix(tone(dye(x, y, z), .78), dye(x, y, z), .55 + .35 * sin(u * 57) + .1 * v), kind, { grain: (u, v) => [v * long, u * 1.6, 0], flip: true });
});
const tops = [
    fit => s => {
        const { torso, sleeve } = fit;
        seam(s, torso, [[-.17, .435], [0, .425], [.17, .41]], { n: 8, w: .017, r: .0052 });
        scrap(s, torso, [.085, .52], [.105, .095], .15, 0x6f8f84, 'cloth', { r: .0046, thick: .008, thread: 0xf5e8c8 });
        seam(s, torso, [[BACK + .02, .16], [BACK - .015, .36], [BACK + .01, .60]], { n: 11, w: .019, r: .0056, colour: CORD });
        scrap(s, torso, [BACK - .12, .34], [.13, .13], -.2, 0xa8703f, 'leather', { r: .005, thick: .008 });
        laced(s, torso, 0, [.17, .27], 2, CORD, .048, .0065);
        for (const e of [-1, 1]) {
            const arm = sleeve[e];
            seam(s, arm, [[e * -.07, .045], [e * .06, .03], [e * .21, .05]], { n: 8, w: .017, r: .0052 });
            fit.arm(e, () => hang(s, fit.cuff[e], 0, arm.girth * .97, .315, 22, .035, .0042, 0xe9dcb8));
        }
        scrap(s, sleeve[1], [.17, .20], [.085, .10], .1, 0xe3d3ac, 'cloth', { r: .0046, thick: .008 });
    },
    fit => s => {
        const { torso, sleeve } = fit, dye = cuts.tops[1].dye;
        tail(s, fit, { long: .30, dye, kind: 'cloth', hem: .05, flare: .06 });
        s.sheet((u, v) => torso((u - .5) * .10, .14 + v * .47, .006), 4, 14, (x, y, z) => mix(0xb98a3a, 0x7a6440, .4 + .4 * sin(y * 23)), 'cloth', { flip: false, grain: (u, v) => [v * .5, u * .1, 0] });
        for (let i = 0; i < 4; i++) for (const e of [-1, 1]) {
            if (e > 0 && i === 2) { stitch(s, [torso(.072, .19 + i * .115, .004), torso(.08, .205 + i * .115, .010), torso(.088, .225 + i * .115, .003)], 0x2f1a1c, .0045); continue; }
            const c = torso(e * .075, .19 + i * .115, .008);
            s.ball(c, [.019, .019, .013], e < 0 && i === 3 ? BONE : 0xc99a48, e < 0 && i === 3 ? 'shell' : 'brass', { nu: 9, nv: 6 });
        }
        scrap(s, torso, [.13, .47], [.10, .10], .2, 0x8a5a36, 'leather', { r: .0046, thick: .008 });
        scrap(s, torso, [BACK + .09, .40], [.15, .13], -.15, 0x4f5f58, 'cloth', { r: .005, thick: .008 });
        seam(s, torso, [[BACK - .14, .18], [BACK - .08, .28], [BACK - .10, .40]], { n: 7, w: .018, r: .0052, cross: true });
        for (const e of [-1, 1]) {
            fit.arm(e, () => bound(s, fit.cuff[e], fit.cuff[e].girth, .305, .020, 0xa87c38, { lift: .008, kind: 'cloth', steps: 24 }));
            seam(s, sleeve[e], [[e * -.07, .045], [e * .06, .03], [e * .21, .05]], { n: 7, w: .017, r: .0052 });
        }
    },
    fit => s => {
        const { torso, sleeve, neck } = fit, wool = cuts.tops[2].dye;
        tail(s, fit, { long: .20, dye: wool, kind: 'straw', gap: .22, flare: .045 });
        neck(s, .058, (t) => mix(0xd9c8a4, 0xf4ead4, .5 + .5 * sin(t * 60)), 'fur', fleece(.13));
        s.sheet((u, v) => torso(-.016 + .032 * u + .006 * sin(v * 9), .17 + v * .45, .005), 2, 14, 0x7a5c3c, 'cloth', { grain: (u, v) => [v * .5, u * .1, 0] });
        [.22, .33, .44, .55].forEach((q, i) => toggle(s, torso, -.022 + .006 * sin(i * 4), q, i % 2 ? 0x7a5a3c : 0xa9845c, .062, .62));
        scrap(s, torso, [.13, .50], [.10, .11], .1, 0x8a5631, 'leather', { r: .005, thick: .009 });
        scrap(s, torso, [BACK + .08, .30], [.13, .12], .25, 0x6f8f84, 'cloth', { r: .005, thick: .009 });
        seam(s, torso, [[BACK - .20, .47], [BACK, .485], [BACK + .20, .465]], { n: 10, w: .019, r: .0056, colour: CORD });
        for (const e of [-1, 1]) {
            fit.arm(e, () => bound(s, fit.cuff[e], fit.cuff[e].girth, .315, .032, 0xe3d6b8, { lift: .004, kind: 'fur', steps: 26, bump: fleece(.12) }));
            seam(s, sleeve[e], [[e * -.07, .045], [e * .06, .03], [e * .21, .05]], { n: 7, w: .018, r: .0056, colour: CORD });
        }
    },
    fit => s => {
        const { torso, sleeve } = fit, hide = i => [0x7f4c2b, 0x99623a, 0x6a3f24][i % 3];
        tail(s, fit, { long: .15, dye: cuts.tops[3].dye, kind: 'leather', gap: .20, flare: .03, hem: .06 });
        fit.soft(() => hang(s, fit.hem(.155), .26 * .25, .26 * (TAU - .25), 0, 34, .085, .0085, hide, 'leather', .4));
        laced(s, torso, 0, [.17, .60], 6, SINEW, .040, .0065);
        seam(s, torso, [[-.16, .40], [-.10, .395], [-.055, .41]], { n: 4, w: .018, r: .0054, cross: true });
        for (const [p, q] of [[.075, .20], [.105, .215], [.135, .235]]) s.tube([torso(p, q, .008), torso(p + .004, q + .045, .012)], t => .0078 * (1 - t) + .002, BONE, 'shell', { sides: 6, steps: 3 });
        seam(s, torso, [[BACK, .14], [BACK + .012, .36], [BACK - .008, .61]], { n: 10, w: .022, r: .006, cross: true });
        scrap(s, torso, [BACK + .13, .36], [.13, .15], .2, 0xb98350, 'leather', { r: .0052, thick: .008 });
        hang(s, torso, BACK - .23, BACK + .23, .22, 15, .075, .0065, hide, 'leather', .35);
        for (const e of [-1, 1]) {
            seam(s, sleeve[e], [[e * -.07, .045], [e * .06, .03], [e * .21, .05]], { n: 6, w: .020, r: .006, cross: true });
            for (let i = 0; i < 8; i++) { // fringe down the outside of the sleeve
                const q = .07 + i * .034, [x, y, z] = sleeve[e](e * .19, q, .004), l = .07 * (1 + .3 * sin(i * 4.3));
                s.tube([[x, y, z], [x + e * .022, y - l * .5, z - .006], [x + e * .024, y - l, z + .008 * sin(i * 3)]], [.0068, .003], hide(i), 'leather', { sides: 4, steps: 2, cap: false });
            }
            fit.arm(e, () => bound(s, fit.cuff[e], fit.cuff[e].girth, .31, .009, BARK, { kind: 'leather', steps: 22 }));
        }
    },
];

// ---- legs ---------------------------------------------------------------
const sides = [-1, 1];
const legs = [
    ({ leg }) => s => {
        for (const e of sides) {
            seam(s, leg[e], [[e * .185, .10], [e * .19, .25], [e * .185, .44]], { n: 9, w: .017, r: .0052, colour: e > 0 ? CORD : SINEW });
            const q = e > 0 ? .30 : .16; seam(s, leg[e], [[-.10, q], [0, q + .008], [.10, q - .006]], { n: 6, w: .016, r: .005 });
            hang(s, leg[e], 0, leg[e].girth * .96, .425, 18, .034, .0042, 0xe3d2a6);
        }
        scrap(s, leg[-1], [-.012, .32], [.105, .11], .12, 0x6f8f84, 'cloth', { r: .0046, thick: .008, thread: 0xf5e8c8 });
        scrap(s, leg[1], [.02, .18], [.095, .09], -.2, 0xa8703f, 'leather', { r: .0046, thick: .008 });
        scrap(s, leg[1], [.377, .10], [.10, .10], .1, 0x9c8a5e, 'cloth', { r: .0046, thick: .008 });
    },
    fit => s => {
        const { hips, soft } = fit;
        kneeWraps(s, fit.leg);
        soft(() => {
            for (const back of [0, 1]) {
                const mid = back * PI * hips.r, d = back ? -1 : 1, [, , z0] = hips(mid, .20, .012);
                const face = (u, v) => { const w = .25 - .05 * v + .010 * sin(v * 9), x = (u - .5) * w, y = .945 - v * (.33 - .10 * abs(2 * u - 1) ** 2 + .014 * sin(u * 23)); return [x * d, y, z0 + d * (.028 - .05 * (2 * u - 1) ** 2 + .035 * v + .006 * sin(u * 15 + v * 4))]; };
                s.sheet(face, 16, 8, (x, y, z, u, v) => mix(0x8f6238, 0xc79a68, .5 + .3 * sin(u * 9 + v * 5) + .25 * v), 'leather', { flip: true, grain: (u, v) => [v * .3, u * .25, 0] });
                const at = (p, q, l = 0) => { const [x, y, z] = face(p / .25 + .5, q / .33); return [x, y, z + d * l]; };
                seam(s, at, [[-.07, .10], [-.02, .15], [.03, .25]], { n: 6, w: .018, r: .0052, cross: true });
                if (!back) scrap(s, at, [.065, .11], [.07, .07], .3, 0xe0cda2, 'cloth', { r: .0044, thick: .007 });
                for (let i = 0; i < 9; i++) { const [x, y, z] = face(.06 + i * .11, .97); s.tube([[x, y, z], [x * 1.04, y - .035 - .014 * sin(i * 4), z + d * .006]], [.0062, .003], 0x7a4f2e, 'leather', { sides: 4, steps: 1, cap: false }); }
                if (!back) for (let i = 0; i < 6; i++) { const [x, y, z] = face(.08 + i * .13, .12 + .05 * sin(i * 2)); s.ball([x, y - .012, z + .010], [.012, .015, .009], i % 2 ? 0xf5ead2 : 0xd98f6a, 'shell', { nu: 7, nv: 5 }); }
            }
        });
    },
    ({ leg }) => s => {
        for (const e of sides) {
            seam(s, leg[e], [[e * .185, .10], [e * .19, .25], [e * .185, .42]], { n: 9, w: .019, r: .006, cross: true });
            bound(s, leg[e], leg[e].girth, .42, .034, t => mix(0x9a6f42, 0xd0a878, .5 + .5 * sin(t * 60)), { lift: .004, kind: 'fur', steps: 28, bump: fleece(.14) });
        }
        scrap(s, leg[1], [-.01, .27], [.115, .13], .1, 0x8a5631, 'leather', { r: .0054, thick: .009 });
        scrap(s, leg[-1], [-.377, .12], [.11, .10], -.15, 0xa8703f, 'leather', { r: .005, thick: .009 });
    },
    ({ leg }) => s => {
        for (const e of sides) {
            seam(s, leg[e], [[e * .185, .10], [e * .19, .25], [e * .185, .43]], { n: 9, w: .018, r: .0054, colour: CORD });
            bound(s, leg[e], leg[e].girth, .425, .020, 0x8a8476, { lift: .004, steps: 24, bump: t => 1 + .16 * sin(t * 70) });
        }
        scrap(s, leg[-1], [.0, .31], [.115, .12], -.12, 0x9a6238, 'leather', { r: .005, thick: .009 });
        scrap(s, leg[1], [-.012, .30], [.10, .10], .2, 0xc4ae82, 'cloth', { r: .005, thick: .009 });
        scrap(s, leg[-1], [.377, .12], [.10, .11], .2, 0x7a4a2c, 'leather', { r: .005, thick: .009 });
    },
];
// Strips of hide tied below bare knees.
const kneeWraps = (s, leg) => { for (const e of sides) { for (const [q, t] of [[.385, .008], [.405, -.010]]) bound(s, leg[e], leg[e].girth, q, .0085, CORD, { tilt: t, steps: 24 }); bow(s, leg[e](.02 * e, .395, .012), CORD); } };
// Before he owns anything: ship's trousers, torn off above the knee.
const rags = ({ leg, half }) => s => {
    // The torn edge: long points all round, no two of them alike.
    for (const e of sides) {
        const points = 9, tooth = u => { const t = u % 1 * points, i = Math.floor(t), k = .5 + .5 * sin(i * 4.7 + e); return (.40 + .60 * k) * (1 - abs(2 * (t - i) - 1)); };
        half(e, () => s.sheet((u, v) => {
            // On the cloth down to its hem; below it the points hang free.
            const p = (u % 1) * leg[e].girth, q = .15 + v * (.125 + .135 * tooth(u)), low = max(0, q - .262), [x, y, z] = leg[e](p, min(q, .262), .006 + .008 * v + .10 * low + .004 * v * sin(u * 40));
            return [x + e * .125 * low, y - .99 * low, z + .037 * low];
        }, 54, 5, (x, y, z, u, v) => tone(mix(denim(x, y), v > .9 ? 0x5d7894 : 0x162233, v > .9 ? .22 : .30 * v), creases(x, y, z)), 'cloth', { flip: true, grain: (u, v) => [v * .2, u * .6, 0] }));
    }
    scrap(s, leg[1], [.035, .10], [.075, .070], .2, 0x4c6a86, 'cloth', { r: .0040, thick: .006, thread: 0xb8c4c8 });
};

// ---- feet ---------------------------------------------------------------
const cord = (s, shaft, qs, colour, r = .0085) => qs.forEach((q, i) => bound(s, shaft, shaft.girth, q, r, colour, { tilt: i % 2 ? .012 : -.012, n: 14, steps: 24 }));
const bow = (s, [x, y, z], colour, r = .0078) => {
    s.ball([x, y, z], [.017, .013, .013], colour, 'straw', { nu: 7, nv: 5 });
    for (const e of sides) s.tube(smooth([[x, y, z], [x + e * .026, y - .006, z + .014], [x + e * .030, y - .034, z + .016]], 5), r * .8, colour, 'straw', { sides: 4, steps: 4 });
};
const welt = (s, rim, colour, n = 22) => { for (let i = 0; i < n; i++) { const p = i / n * rim.girth; stitch(s, [rim(p, .012, .004), rim(p + .006, -.030, .003)], colour, .0050); } };
const shoes = [
    ({ shaft, rim, foot }) => s => {
        for (const e of sides) {
            cord(s, shaft[e], [.13, .17, .21, .25], SINEW);
            welt(s, rim[e], SINEW);
            s.tube(smooth([[-.062, .07], [-.060, .12], [-.032, .165], [0, .178], [.032, .165], [.060, .12], [.062, .07]].map(([x, z]) => foot[e](x, z, .004)), 13), .0095, SINEW, 'straw', { sides: 5, steps: 22, bump: t => 1 + .28 * sin(t * 80) });
            bow(s, shaft[e](0, .235, .016), SINEW);
            hang(s, shaft[e], 0, shaft[e].girth * .96, .06, 14, .040, .008, i => [0x6a3f24, 0x8a5631][i % 2], 'leather', .4);
        }
    },
    ({ shaft, rim, foot }) => s => {
        for (const e of sides) {
            for (const y of [.006, -.024]) bound(s, (p, q, l) => rim[e](p, q, l), rim[e].girth, y, .017, y > 0 ? 0xb98f4c : 0xd9b670, { lift: .004, n: 22, steps: 40, bump: (t, a) => 1 + .16 * sin(t * 150 + a * 2) });
            cord(s, shaft[e], [.10, .16, .22], CORD);
            scrap(s, foot[e], [e * .012, .13], [.065, .06], .3 * e, 0xa8703f, 'leather', { r: .0044, thick: .006 });
            bow(s, shaft[e](0, .19, .014), CORD);
            hang(s, shaft[e], 0, shaft[e].girth * .96, .055, 16, .030, .0042, 0xe9dcb8);
        }
    },
    // Straw sandals over bare feet.
    ({ rim, foot, ankle }) => s => {
        for (const e of sides) {
            for (const [y, c, out] of [[.034, 0xc79f52, .004], [.012, 0xd9b765, .012]]) bound(s, rim[e], rim[e].girth, y, .018, c, { lift: out, n: 22, steps: 40, bump: (t, a) => 1 + .17 * sin(t * 150 + a * 2) });
            for (const z of [.165, .10]) { const w = z > .13 ? .085 : .075; s.tube(smooth([[-1, 0], [-.55, 1], [0, 1], [.55, 1], [1, 0]].map(([k, up]) => { const [x, y, d] = foot[e](k * w * (up ? 1 : 1.12), z + .012 * k * e, .010); return [x, up ? y : .020, d]; }), 9), .019, 0xd9b765, 'straw', { sides: 7, steps: 16, flat: .55, bump: (t, a) => 1 + .15 * sin(t * 60 + a * 2) }); }
            for (const k of [-1, 1]) s.tube(smooth([foot[e](.004 * k, .20, .010), foot[e](.030 * k, .12, .024), ankle[e](k * .10, .04, .008)], 7), .0085, CORD, 'straw', { sides: 5, steps: 9 });
            bound(s, ankle[e], ankle[e].girth, .035, .009, CORD, { n: 14, steps: 22 }); bound(s, ankle[e], ankle[e].girth, .0, .009, CORD, { n: 14, steps: 22, tilt: .010 });
            bow(s, ankle[e](0, .018, .012), CORD);
            for (let i = 0; i < 9; i++) { const p = i / 9 * rim[e].girth + .02, a = rim[e](p, .03, .02), b = rim[e](p + .01, .028 + .01 * sin(i * 3), .050); s.tube([a, b], .0032, 0xe9cd84, 'straw', { sides: 3, steps: 1, cap: false }); }
        }
    },
    ({ shaft, rim, foot }) => s => {
        for (const e of sides) {
            cord(s, shaft[e], [.10, .14, .18, .22, .26], SINEW);
            for (const d of [-1, 1]) stitch(s, [shaft[e](-.05 * d, .11, .012), shaft[e](0, .18, .016), shaft[e](.05 * d, .25, .012)], SINEW, .008);
            welt(s, rim[e], SINEW);
            bound(s, shaft[e], shaft[e].girth, .03, .038, t => mix(0xa9804e, 0xe0c49a, .5 + .5 * sin(t * 60)), { lift: .004, kind: 'fur', steps: 28, bump: fleece(.17) });
            scrap(s, foot[e], [-.01 * e, .13], [.07, .065], .2 * e, 0x9c6238, 'leather', { r: .0046, thick: .006 });
        }
    },
];

// One mesh for what is sewn onto the top, the legs and the feet. A garment is
// made when it is first put on.
export function outfits(hero) {
    const beach = hero.getObjectByName('Beach'), bone = name => beach.skeleton.bones.findIndex(b => b.name === name);
    const [hipsBone, left, right] = ['Hips', 'ThighL', 'ThighR'].map(bone), armBones = ['ArmL', 'ForearmL', 'ArmR', 'ForearmR'].map(bone);
    // Seams run underneath the pendant, so note where it is before the dyeing.
    const { color, position } = hero.getObjectByName('Linen').geometry.attributes, jewel = new Set();
    for (let i = 0; i < position.count; i++) if (abs(position.getX(i)) < .05 && position.getY(i) > 1.2 && position.getY(i) < 1.4
        && (color.getZ(i) < color.getX(i) * .3 || color.getZ(i) > color.getX(i) * 1.1)) jewel.add(i);
    const lazy = make => { let value; return () => value ??= make(); };
    const charts = {
        top: lazy(() => {
            const linen = fitting(hero, ['Linen'], Infinity, (mesh, i) => jewel.has(i)), body = fitting(hero, ['Trousers', 'Linen']);
            // The cuffs go around the sleeve alone; the shirt beside it is as near.
            const { skinIndex, skinWeight } = hero.getObjectByName('Linen').geometry.attributes, onArm = i => [0, 1, 2, 3].reduce((sum, k) => armBones.includes(skinIndex.getComponent(i, k)) ? sum + skinWeight.getComponent(i, k) : sum, 0) > .6;
            const sleeves = fitting(hero, ['Linen'], Infinity, (mesh, i) => !onArm(i)), pair = (e, of = linen) => wrapped(of, [e * .296, 1.50, 0], [e * .438, 1.133, .04], .12, .20);
            const fit = {
                on: body, torso: wrapped(linen, [0, 1.66, 0], [0, .9, 0], .24, .30), sleeve: { [-1]: pair(-1), 1: pair(1) }, cuff: { [-1]: pair(-1, sleeves), 1: pair(1, sleeves) },
                hips: wrapped(body, [0, 1.10, 0], [0, .5, 0], .24, .30),
                neck: (s, r, colour, kind, bump) => s.tube(Array.from({ length: 14 }, (_, i) => { const a = i / 14 * TAU, c = cos(a); return [.175 * sin(a), 1.555 + .035 * -c, (c > 0 ? .150 : .145) * c + .005]; }), r, colour, kind, { sides: 9, steps: 34, closed: true, bump }),
            };
            fit.hem = down => { const f = (p, q, l = 0) => { const a = p / .26, [x, , z] = fit.hips(a * fit.hips.r, .22); const r = hypot(x, z) + .045 + l; return [r * sin(a), .94 - down, r * cos(a)]; }; f.r = .26; return f; };
            return fit;
        }),
        // Measured anew each time: trousers hang wider than shorts.
        legs: (() => {
            const cloth = fitting(hero, ['Trousers', 'Beach'], 1.12), pair = e => wrapped(cloth, [e * .117, .90, 0], [e * .175, .44, .017], .12, .165);
            return { on: cloth, leg: { [-1]: pair(-1), 1: pair(1) }, hips: wrapped(cloth, [0, 1.10, 0], [0, .5, 0], .24, .30) };
        }),
        feet: lazy(() => {
            const both = make => ({ [-1]: make(-1), 1: make(1) });
            const boots = fitting(hero, ['Boots']), bare = fitting(hero, ['Beach'], .7);
            const rims = f => both(e => wrapped(f, [e * .20, .06, .05], [e * .20, 0, .05], .13, .24));
            return {
                boots: { on: boots, shaft: both(e => wrapped(boots, [e * .172, .46, .012], [e * .19, .12, 0], .10, .17)), rim: rims(boots), foot: both(e => laid(boots, e * .20)) },
                bare: { on: bare, ankle: both(e => wrapped(bare, [e * .186, .165, 0], [e * .19, .10, 0], .07, .12)), rim: rims(bare), foot: both(e => laid(bare, e * .20)) },
            };
        }),
    };
    function sew(fit, draw) {
        const s = new Sculpt(5), swings = [], halves = [];
        // Loose cloth follows the hips, and the thigh on its side further down.
        fit.soft = part => { const from = s.position.length / 3; part(); swings.push([from, s.position.length / 3]); };
        fit.half = (e, part) => { const from = s.position.length / 3; part(); halves.push([from, s.position.length / 3, e]); };
        fit.arm = (e, part) => { fit.half(e, part); halves.at(-1).push(armBones); };
        draw(fit)(s);
        const geometry = s.geometry(), count = s.position.length / 3, joint = new Uint16Array(count * 4), weight = new Float32Array(count * 4);
        for (let i = 0; i < count; i++) {
            const x = s.position[3 * i], y = s.position[3 * i + 1], z = s.position[3 * i + 2];
            if (swings.some(([a, b]) => i >= a && i < b)) {
                const t = T.MathUtils.smoothstep(.93 - y, 0, .30) * .72, r = T.MathUtils.smoothstep(x, -.13, .13);
                joint.set([hipsBone, right, left, 0], 4 * i); weight.set([1 - t, t * r, t * (1 - r), 0], 4 * i);
            } else { const [j, w] = fit.on.carry(x, y, z, ...(halves.find(([a, b]) => i >= a && i < b)?.slice(2) ?? [])); joint.set(j, 4 * i); weight.set(w, 4 * i); }
        }
        geometry.setAttribute('skinIndex', new T.BufferAttribute(joint, 4));
        geometry.setAttribute('skinWeight', new T.BufferAttribute(weight, 4));
        geometry.setAttribute('finish', new T.BufferAttribute(new Float32Array(count * 2), 2));
        return geometry;
    }
    const slots = ['top', 'legs', 'feet'].map(name => {
        const mesh = new T.SkinnedMesh(new T.BufferGeometry(), beach.material), made = new Map();
        mesh.name = 'Sewn-' + name;
        mesh.castShadow = mesh.receiveShadow = true;
        mesh.frustumCulled = mesh.visible = false;
        mesh.customDepthMaterial = beach.customDepthMaterial;
        beach.parent.add(mesh);
        mesh.bind(beach.skeleton, beach.bindMatrix);
        let worn;
        return (id, pick) => {
            if (worn === id) return;
            worn = id;
            const draw = pick();
            mesh.visible = !!draw;
            if (!draw) return;
            if (!made.has(draw)) { const fit = charts[name](); made.set(draw, sew(name === 'feet' ? fit[id === 109 ? 'bare' : 'boots'] : fit, draw)); }
            mesh.geometry = made.get(draw);
        };
    });
    return (top, feet, leg) => {
        slots[0](top, () => tops[top - 99]);
        slots[1](leg, () => legs[leg - 103] ?? rags);
        slots[2](feet, () => shoes[feet - 107]);
    };
}
