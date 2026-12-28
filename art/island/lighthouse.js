import * as T from 'three';
import { mix, tone } from './sculpt.js';

// The lighthouse of Fog Island (islets.js), as a ruin and as he has repaired it: coursed stone whose blocks stand out one by
// one, moss in the joints, a gallery on its corbel, the lamp room, and a door with steps down between the boulders.
const { sin, cos, PI, min, max, abs, floor, round } = Math, TAU = 2 * PI;
const { smoothstep, lerp } = T.MathUtils;
const noise = (a, b = 0) => { const v = sin(a * 12.9898 + b * 78.233) * 43758.5453; return v - floor(v); };
const STONE = [0xb4aa9a, 0xa0968a, 0xc0b7a7, 0x8f887d, 0xa89b87, 0x999790], JOINT = 0x4b453b, GAP = 0x1d1a16, MOSS = [0x5d7a2a, 0x465f24, 0x7a9136], LICHEN = 0x9cbfa0;
const RUST = [0x57301f, 0x774126, 0x3b261d, 0x4f4a3c], BRONZE = [0x573a2a, 0x6a4630, 0x47301f, 0x5a4a38];
const polar = (a, r, y) => [r * sin(a), y, r * cos(a)];

const TOP = 8.55, DOOR = -2.68, SILL = 1.0;
const wide = y => 2.32 - .085 * y + .55 * max(0, 1 - max(0, y + .9) / 1.7) ** 2;
const windows = [[-PI / 2, 4.6, .56, 1.15], [-1.1, 6.6, .54, 1.1], [.4, 3.2, .52, 1.05], [PI - .2, 5.6, .54, 1.1]];
// Where moss has got hold: low down, below what drips, and toward the north-west.
const damp = (a, y) => .62 * smoothstep(4.6 - y, 0, 5) + .20 * cos(a + 2.4) + .34 * (sin(a * 3 + y * .9) * sin(y * 1.7 - a * 2)) + .30 * smoothstep(y, 7.6, 8.5);
// Two cracks run down through the courses.
const cracks = [[1.05, 3.4, 8.6], [-1.9, 5.2, 8.6], [2.6, 1.6, 4.6]].map(([a, low, high]) => ({ low, high, at: y => a + .10 * sin(y * 3.1 + a) + .06 * sin(y * 7.3) }));
const apart = (a, b) => abs(((a - b) % TAU + TAU + PI) % TAU - PI);

/** One course of blocks round the shaft: each stands out as far as it likes, the joints lie deep between them. */
function course(s, k, low, high, { radius, count, old, seed = 0 }) {
    const n = count, mid = (low + high) / 2, shift = (k % 2) * .5 + .3 * noise(k, 3 + seed);
    const joints = Array.from({ length: n }, (_, b) => ({ a: (b + shift + .34 * (noise(b, k * 7 + seed) - .5)) / n * TAU, deep: .055 }));
    if (old) for (const crack of cracks) if (mid > crack.low && mid < crack.high) {
        const at = crack.at(mid), near = joints.reduce((p, q) => apart(p.a, at) < apart(q.a, at) ? p : q);
        near.a += ((at - near.a) % TAU + TAU + PI) % TAU - PI;
        near.deep = .24; near.crack = true;
    }
    const of = i => { const b = floor(i / 3), e = i % 3, turn = floor(b / n), from = joints[b % n], to = joints[(b + 1) % n]; return { b: b % n, e, turn, from, to }; };
    const lip = .035, place = (i, v) => {
        const { b, e, turn, from, to } = of(i), own = noise(b, k * 3 + seed), next = to.a + (b === n - 1 ? TAU : 0) + turn * TAU, a = from.a + turn * TAU;
        const gone = old && noise(b * 3 + 1, k + seed) < .05, r0 = radius(v < 2 ? low : high) - from.deep, inside = v === 0 || v === 3;
        const wider = from.crack ? .06 + .05 * noise(k, 8) : lip / 2.2, other = to.crack ? .06 + .05 * noise(k, 9) : lip / 2.2;
        const y = [low, low + lip * (1 + noise(b, k)), high - lip * (1 + noise(b + 5, k)), high][v] + (inside ? 0 : .03 * (noise(b + e * 9, k + v) - .5));
        // The courses have settled over the years.
        const sunk = t => (old ? 1 : .35) * (.050 * sin(2 * t + (v < 2 ? k : k + 1) * 1.9) + .035 * sin(5 * t + (v < 2 ? k : k + 1) * 2.7)) * min(1, k / 2);
        return laid(b, e, from, to, a, next, wider, other, r0, y + sunk(e === 0 ? a : e === 1 ? a + wider : next - other), inside, gone, own, v);
    };
    const laid = (b, e, from, to, a, next, wider, other, r0, y, inside, gone, own, v) => {
        if (e === 0 || inside) return polar(e === 0 ? a : e === 1 ? a + wider : next - other, e === 0 ? r0 : radius(y) - .055, y);
        // Broken corners on some.
        const chip = old && noise(b * 5 + e, k * 11 + v) < .16 ? .13 : 0;
        return polar(e === 1 ? a + wider : next - other, radius(y) + (gone ? -.13 : (old ? .17 : .06) * own) - chip + .02 * noise(b + e, k + v), y);
    };
    s.sheet((u, v) => place(round(u * 3 * n), round(v * 3)), 3 * n, 3, (x, y, z, u, v) => {
        const { b, e, from } = of(round(u * 3 * n)), row = round(v * 3), a = Math.atan2(x, z), wet = damp(a, y) - (old ? 0 : .34), seam = e === 0 || row === 0 || row === 3;
        if (e === 0 && from.crack) return GAP;
        if (seam) return wet > .10 + .3 * noise(b, k) ? MOSS[(b + k) % 3] : JOINT;
        const plain = tone(STONE[floor(noise(b, k + 4 + seed) * 6)], (row === 2 ? 1.10 : .84) * (.90 + .2 * noise(b * 3 + e, k)));
        const green = wet - .20 - .42 * noise(b * 7 + e, k * 5 + row);
        return green > 0 ? mix(plain, MOSS[(b * 3 + e + k) % 3], min(.85, .30 + 1.6 * green)) : old && noise(b * 11 + e, k * 3 + row) < .06 ? mix(plain, LICHEN, .75) : plain;
    }, 'stone');
}

const arched = (w, h, t) => w / 2 * (t < .52 ? 1 : max(0, 1 - ((t - .52) / .48) ** 2.1) ** .72);
/** The dark, or the light, of an opening with a pointed arch. */
const opening = (s, w, h, out, colour, kind = 'skin') => s.sheet((u, v) => [lerp(-1, 1, u) * arched(w, h, v), h * v, out], 2, 8, colour, kind);
/** Its frame of single stones. */
function frame(s, w, h, wideness, out, thick, stones, old) {
    const outline = Array.from({ length: stones * 2 + 1 }, (_, i) => {
        const side = i < stones ? -1 : 1, up = 1 - abs(i - stones) / stones, t = up ** .72;
        return [side * (i === stones ? 0 : arched(w, h, t)), h * t];
    });
    const away = i => { const [ax, ay] = outline[max(0, i - 1)], [bx, by] = outline[min(outline.length - 1, i + 1)], l = Math.hypot(bx - ax, by - ay); return [-(by - ay) / l, (bx - ax) / l]; };
    for (let i = 0; i + 1 < outline.length; i++) {
        const [p, q] = [outline[i], outline[i + 1]], [m, n] = [away(i), away(i + 1)], far = wideness * (1 + .22 * (noise(i, stones) - .4)), gap = .06;
        const on = (t, d) => [lerp(p[0], q[0], t) + lerp(m[0], n[0], t) * d, lerp(p[1], q[1], t) + lerp(m[1], n[1], t) * d];
        const green = old && noise(i, 3) < .55;
        s.at([0, 0, out + .04 * noise(i, 9)], null, 1, r => r.plate([on(gap, 0), on(gap, far), on(1 - gap, far), on(1 - gap, 0)], thick,
            (x, y, z, k) => green && k % 3 ? mix(STONE[i % 6], MOSS[i % 3], .75) : tone(STONE[(i * 5 + 2) % 6], z > 0 ? 1.12 : .8), 'stone', { bevel: .16 }));
    }
}
const planks = (x, y) => tone([0x6b4427, 0x7a5030, 0x5c3a21, 0x74492a, 0x634025][floor((x + 2) * 4.6) % 5], .82 + .3 * noise(floor(x * 13), floor(y * 3)));

function door(s, whole) {
    const w = 1.16, h = 2.05, out = wide(SILL + 1) + .02;
    s.at([0, SILL, 0], [0, DOOR, 0], 1, d => {
        // The wall behind the frame, then the leaf of five boards.
        d.box([0, h * .5 - .15, out - .28], [w + .3, h + .3, .5], JOINT, 'stone', { worn: .02 });
        for (let i = 0; i < 5; i++) {
            const x0 = -w / 2 + i * w / 5 + .012, x1 = x0 + w / 5 - .024, top = x => { let t = 1; while (t > .5 && arched(w, h, t) < abs(x)) t -= .01; return h * t; };
            d.at([0, 0, out + .02 + .012 * (i % 2)], null, 1, b => b.plate([[x0, .02], [x1, .02], [x1, top(x1)], [(x0 + x1) / 2, top((x0 + x1) / 2)], [x0, top(x0)]], .09, planks, 'wood', { bevel: .12 }));
        }
        for (const y of [.42, 1.28]) d.box([-.10, y, out + .10], [.86, .11, .035], (x) => mix(0x4a3a30, 0x7a4a30, .5 + .5 * sin(x * 9)), 'iron', { worn: .2 });
        d.tube(Array.from({ length: 10 }, (_, i) => [.36 + .105 * sin(i / 10 * TAU), .86 + .105 * cos(i / 10 * TAU), out + .13]), .02, 0x3f342d, 'iron', { sides: 5, steps: 14, closed: true });
        frame(d, w, h, .34, out + .02, .36, 6, !whole);
        if (whole) {
            d.tube([[1.02, 1.98, out - .40], [1.08, 2.14, out - .05], [1.12, 1.98, out + .14]], .022, 0x3b291c, 'iron', { sides: 4, steps: 4 });
            for (const [y, r] of [[1.90, .13], [1.60, .10]]) d.at([1.12, y, out + .14], null, 1, l => l.lathe([[r, 0], [r * .9, .03], [.02, y > 1.8 ? .11 : .04]], 0x3b291c, 'iron', { sides: 7 }));
        }
        // Worn steps, down to where the boulders leave a way.
        for (let i = 0; i < 5; i++) {
            const long = i ? .36 : .95, z = out + (i ? .60 + .32 * i : .42), y = -.04 - .33 * i, high = .62 + .24 * i;
            d.box([.05 * sin(i * 5), y - high / 2, z], [1.58 + .12 * sin(i * 3), high, long + .12], (x, b, c) => b > high * .3 && noise(round(x * 3), i) < (whole ? .25 : .55) ? mix(0xa59a87, MOSS[i % 3], .8) : tone(STONE[i % 6], b > high * .3 ? 1.08 : .72), 'stone', { worn: .14 });
        }
    });
}

const POSTS = 10;
function gallery(s, whole) {
    s.lathe([[wide(TOP) - .1, 8.05], [wide(TOP) + .10, 8.2], [wide(TOP) + .22, 8.45], [2.28, 8.86], [2.42, 8.92], [2.42, 9.12], [2.34, 9.19], [1.2, 9.22]],
        (x, y, z) => { const a = Math.atan2(x, z), n = noise(round(a * 4), round(y * 3)); return y > 9.1 && n < (whole ? .08 : .5) || y > 8.8 && n < (whole ? 0 : .22) ? MOSS[round(n * 20) % 3] : tone(0xb09f84, (y < 8.8 ? .74 : 1) * (.86 + .28 * n)); }, 'stone',
        { sides: 30, bump: (a, y) => 1 + (y > 8.6 && y < 9.2 ? (whole ? .008 : .035) * (noise(round(a * 4.8)) - .7) : 0) });
    // The rail: of the ruin a stretch has gone and the rest hangs.
    const iron = whole ? BRONZE : RUST, painted = (t, u, x) => tone(iron[floor(4 * noise(round(t * 9), round(3 * (x ?? 0))))], 1.05), reach = 2.28;
    const from = whole ? 0 : 1.9, span = whole ? TAU : TAU * .76, lean = i => whole ? 0 : .10 * sin(i * 2.7), n = whole ? POSTS : 9;
    for (let i = 0; i < n; i++) {
        const a = from + i / (whole ? n : n - 1) * span;
        s.tube([polar(a, reach, 9.12), polar(a + lean(i) * .4, reach + lean(i), 10.0 - (whole ? 0 : .12 * (i % 3 === 2)))], .036, painted, 'iron', { sides: 5, steps: 1 });
    }
    for (const [y, r] of [[9.98, .034], [9.58, .022]]) s.tube(Array.from({ length: 18 }, (_, i) => {
        const t = i / (whole ? 18 : 17), a = from + t * span, k = t * (n - 1), sag = whole ? 0 : .16 * sin(t * 13) ** 2 + (t > .94 ? .35 : 0);
        return polar(a, reach + (whole ? 0 : .08 * sin(k * 2.7)), y - sag);
    }), r, painted, 'iron', { sides: 4, steps: 22, closed: whole });
}

// Above the gallery: a drum of single blocks. In the ruin the upper ones are missing.
function drum(s, whole) {
    const n = 11, rows = 4, high = .40;
    s.lathe([[1.16, 9.1], [1.16, whole ? 10.7 : 9.7], [.2, whole ? 10.7 : 9.6]], JOINT, 'stone', { sides: 11 });
    for (let k = 0; k < rows; k++) for (let b = 0; b < n; b++) {
        const a = (b + (k % 2) * .5) / n * TAU, left = 1.4 + 2.2 * max(0, cos(a - 2.3)) + 1.3 * noise(b, 2);
        if (!whole && k > left) continue;
        const loose = whole ? 0 : .09 * (noise(b, k) - .5) * (k > 1 ? 1.6 : 1);
        s.at(polar(a, 1.25 + .05 * noise(b, k + 9), 9.2 + high * (k + .5)), [loose, a, loose], 1, r => {
            const w = TAU * 1.36 / n * (.5 - .015), h = high / 2 - .012, slope = !whole && k + 1 > left ? .22 * (noise(b, 7) - .2) : 0;
            r.plate([[-w, -h], [w, -h], [w * .98, h - max(0, slope)], [-w * .98, h + min(0, slope) - (slope ? .05 : 0)]], .40, (x, y, z) => !whole && y > .1 && noise(b, k * 3) < .6 ? mix(STONE[b % 6], MOSS[b % 3], .7) : tone(STONE[floor(6 * noise(b, k))], z > 0 ? (y > 0 ? 1.12 : .92) : .7), 'stone', { bevel: .13 });
        });
    }
}

const ROOM = 10.82, EAVES = 12.35;
function lampRoom(s, whole) {
    const iron = whole ? BRONZE : RUST, paint = (x, y, z) => tone(iron[floor(4 * noise(round(Math.atan2(x, z) * 5), round(y * 4)))], 1.1);
    const dome = [[1.46, -.10], [1.50, 0], [1.30, .10], [1.22, .30], [.92, .66], [.42, .90], [.16, .96], [.13, 1.08], [.21, 1.20], [.13, 1.34], [.03, 1.46]];
    if (whole) {
        s.lathe([[1.30, 10.72], [1.36, 10.76], [1.36, 10.88], [1.18, 10.94]], paint, 'iron', { sides: 20 });
        for (let i = 0; i < 8; i++) { const a = i / 8 * TAU; s.tube([polar(a, 1.13, 10.9), polar(a, 1.13, EAVES)], .05, paint, 'iron', { sides: 5, steps: 1 }); }
        s.at([0, EAVES, 0], null, 1, r => r.lathe(dome, (x, y, z) => tone(paint(x, y, z), y < .05 ? .8 : 1.15), 'iron', { sides: 20 }));
        s.lathe([[1.40, EAVES - .10], [1.02, EAVES - .08]], 0x3b291c, 'iron', { sides: 16 });
        return;
    }
    // The rusted ring lies askew on what stands; posts without glass, one snapped, half the roof still up.
    s.at([.05, 10.42, .02], [.05, 0, -.07], 1, r => {
        r.lathe([[1.02, 0], [1.26, 0], [1.30, .06], [1.30, .20], [1.10, .24], [1.02, .20]], paint, 'iron', { sides: 18 });
        for (let i = 0; i < 7; i++) {
            const a = i / 7 * TAU, snapped = i === 1 || i === 5, tall = snapped ? [.7, 1.05][i >> 2] : 1.88, bent = snapped ? .16 : .05 * sin(i * 3);
            r.tube([polar(a, 1.13, .2), polar(a + .02, 1.13 + bent * .3, tall * .6), polar(a + .06, 1.13 + bent, tall)], .055, (t, u) => tone(iron[floor(4 * noise(round(t * 6), i))], u > .5 ? .8 : 1.15), 'iron', { sides: 5, steps: 3 });
        }
        r.tube(Array.from({ length: 8 }, (_, i) => polar(1.9 + i * .52, 1.13, 1.05 + .05 * sin(i * 2))), .035, iron[0], 'iron', { sides: 4, steps: 12 });
        r.tube([polar(.95, 1.1, .95), polar(1.2, .5, .5), polar(2.6, .3, .24)], .035, iron[1], 'iron', { sides: 4, steps: 4 });
        // The plates of the roof on one side have fallen in.
        r.at([.06, 1.90, -.05], [.07, 0, .10], 1, d => {
            d.sheet((u, v) => { const [w, y] = dome[round(v * 10)], a = 1.05 + .9 + u * (TAU - 1.8); return polar(a, w, y - .05 * (u < .04 || u > .96) * (v < .5)); }, 18, 10, paint, 'iron');
            d.sheet((u, v) => { const [w, y] = dome[2 + round(v * 3)], a = 1.05 + .9 + u * (TAU - 1.8); return polar(a, w - .05, y - .03); }, 14, 3, 0x2e211b, 'iron', { flip: true });
            for (const a of [.55, 1.05, 1.5]) d.tube([1, 3, 4, 5].map(i => polar(a, dome[i][0] - .02, dome[i][1])), .035, iron[2], 'iron', { sides: 4, steps: 5 });
        });
    });
}

function tower(s, whole) {
    let y = -.95, k = 0;
    while (y < TOP - .3) {
        const high = min(TOP - .05, y + .36 + .15 * noise(k, 5));
        course(s, k, y, TOP - high < .3 ? TOP - .05 : high, { radius: wide, count: 15 - floor(k / 9), old: !whole });
        y = TOP - high < .3 ? TOP : high;
        k++;
    }
    for (const [turn, low, w, h] of windows) s.at([0, low, 0], [0, turn, 0], 1, d => {
        const out = wide(low + h / 2) + .11;
        d.at([0, 0, 0], [-.085, 0, 0], 1, r => {
            if (!whole) opening(r, w, h, out + .06 + .04, 0x14120f);
            frame(r, w, h, .15, out + .10, .30, 4, !whole);
        });
    });
    door(s, whole);
    gallery(s, whole);
    drum(s, whole);
    lampRoom(s, whole);
    // What has fallen lies between the boulders; of the repaired one it has been cleared away.
    if (!whole) for (let i = 0; i < 9; i++) {
        const a = [1.0, 1.45, .3, 2.2, -.4, -1.2, 1.9, .75, -1.75][i], d = 2.9 + .5 * noise(i);
        s.at([d * sin(a), .75 + .2 * noise(i, 2), d * cos(a)], [.6 * sin(i), i * 1.7, .5 * cos(i * 2)], .55 + .4 * noise(i, 4), r => r.box([0, .1, 0], [.80, .44, .56], (x, h) => h > .1 && noise(round(x * 4), i) < .6 ? MOSS[i % 3] : STONE[i % 6], 'stone', { worn: .22 }));
    }
}
export const ruin = s => tower(s, false);
export const repaired = s => tower(s, true);

/** What shines of the repaired one, in flat colours: the glass of the lamp room, the windows, the lamp by the door. */
export function beacon(s) {
    s.lathe([[1.08, 10.92], [1.10, 11.3], [1.10, 11.9], [1.08, 12.3]], (x, y) => mix(0xffb24a, 0xfff0b8, 1 - (abs(y - 11.6) / .8) ** 1.5), 'glass', { sides: 16 });
    for (const [turn, low, w, h] of windows) s.at([0, low, 0], [0, turn, 0], 1, d => d.at([0, 0, 0], [-.085, 0, 0], 1, r => opening(r, w, h, wide(low + h / 2) + .21, (x, y) => mix(0xf09a3c, 0xffd486, y / h), 'glass')));
    s.at([0, SILL, 0], [0, DOOR, 0], 1, d => d.ball([1.12, 1.75, wide(SILL + 1) + .16], [.085, .13, .085], 0xffd078, 'glass', { nu: 7, nv: 5 }));
}
