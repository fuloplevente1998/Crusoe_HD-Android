import * as T from 'three';
import { isWater, TILE } from './landscape.js';
import { crafted } from './craft.js';
import { Sculpt, mix, tone } from './sculpt.js';
import { flames } from './fire.js';
import { quality } from './quality.js';
import { banks } from './banks.js';
import { crossed, hollowLog, reefLog, rootwood, stump } from './logs.js';

// What makes the three small islands places of their own (native/docs/SZIGETEK.md): the wreckage of the cove, the coral,
// the cairn and the glowing plants of the reef, the ruined lighthouse, the spring and the camp of Fog Island. Scenery only.
// Tall things stand on barred tiles or in the water, on open ground lies only what he can step over.
const { sin, cos, PI, min, max, abs } = Math;
const GREY = 0xa89c8a, OLD = 0x7d6650, DARK = 0x54402f, SAILCLOTH = 0xf2e6c8, ROPE = 0xc7a067, STONE = 0xb4b0a4, MOSS = 0x5d7d36;
const timber = (from, to, seed = 0) => (t, u, x = 0) => mix(from, to, .5 + .5 * sin(t * 9 + seed + 3 * u) * cos(x + seed));

function driftwood(s, seed = 0) {
    const paint = timber(0xc4b8a2, 0x958876, seed);
    s.tube([[-1.25, .10, .12], [-.4, .13, -.05], [.5, .11, .08], [1.3, .16, -.08]], t => .13 * (1 - .55 * t), paint, 'wood', { sides: 7, steps: 9, bump: (t, a) => 1 + .14 * sin(a * 3 + t * 8) });
    s.tube([[-.5, .12, -.03], [-.85, .20, -.45], [-1.1, .17, -.75]], t => .075 * (1 - .6 * t), paint, 'wood', { sides: 5, steps: 4 });
    s.tube([[.35, .12, .06], [.75, .26, .40], [1.05, .30, .52]], t => .06 * (1 - .7 * t), paint, 'wood', { sides: 5, steps: 4 });
}
function crate(s) {
    s.box([0, .36, 0], [.68, .66, .68], timber(0x9b7347, 0x7f5b38), 'wood', { worn: .05 });
    for (const y of [.09, .63]) for (const [x, z, w, d] of [[0, .35, .74, .05], [0, -.35, .74, .05], [.35, 0, .05, .74], [-.35, 0, .05, .74]])
        s.box([x, y, z], [w, .12, d], 0xb48a58, 'wood', { worn: .1 });
}
function barrel(s, hoop = 0x59544d) {
    const width = y => .27 + .07 * sin(PI * y / .86);
    s.lathe([[.03, 0], ...[0, .14, .3, .43, .56, .72, .86].map(y => [width(y), y]), [.25, .83], [.03, .82]], (x, y, z) => mix(0x94673c, 0x744d2c, .5 + .5 * sin(Math.atan2(x, z) * 9)), 'wood', { sides: 14 });
    for (const y of [.13, .3, .57, .73]) s.lathe([[width(y) + .004, y - .03], [width(y) + .018, y], [width(y) + .004, y + .03]], hoop, 'iron', { sides: 14 });
}
// Cords that lie on the sand, with floats at the rim.
function net(s) {
    const lie = (u, v) => [2.0 * (u - .5) + .16 * sin(v * 5), .035 + .10 * max(0, sin(u * 7 + v * 3)) * sin(PI * v), 1.6 * (v - .5) + .18 * sin(u * 6)];
    for (let i = 0; i <= 7; i++) for (const way of [0, 1])
        s.tube([0, .25, .5, .75, 1].map(t => way ? lie(i / 7, t) : lie(t, i / 7)), .013, 0x7f8a5c, 'straw', { sides: 3, steps: 7, cap: false });
    [[.02, .1], [.0, .62], [.4, .02], [.98, .2], [.95, .85], [.45, .98]].forEach(([u, v], i) => {
        const [x, , z] = lie(u, v);
        s.ball([x, .09, z], .095, i % 2 ? 0xf0e3cd : 0xd8542e, 'wood', { nu: 9, nv: 6 });
    });
}
function planks(s, count = 4) {
    for (let i = 0; i < count; i++) s.at([.5 * sin(i * 2.4), .04 + .035 * i, .42 * cos(i * 1.9)], [0, i * 1.3, .02 * i], 1, p =>
        p.box([0, 0, 0], [1.3 + .3 * sin(i * 3), .05, .19], timber(0xab9c86, 0x7b6550, i), 'wood', { worn: .25 }));
}

// Half a ship on its side: the keel, ribs that stand like those of a whale, and a few strakes.
function wreck(s) {
    s.at([0, .2, 0], [.30, 0, .05], 1, r => {
        r.tube([[-4.1, 1.7, 0], [-3.6, .45, 0], [-2, .05, 0], [1.6, .02, 0], [3.4, .35, 0]], .16, OLD, 'wood', { sides: 7, steps: 14 });
        const half = x => 1.75 * (1 - .75 * abs((x + .1) / 4) ** 2.2);
        for (let i = 0; i < 11; i++) {
            const x = -3.1 + .6 * i, w = half(x);
            for (const side of [-1, 1]) {
                const broken = side > 0 ? [2.5, 2.9, 2.2, 1.4, 2.7, 1.9, 2.4, 1.0, 1.7, .8, .6][i] : [2.7, 2.4, 2.8, 2.6, 2.1, 2.6, 1.5, 2.3, 1.9, 1.2, .7][i];
                r.tube([[x, .05, 0], [x, .35, side * w * .62], [x, .35 + broken * .45, side * w], [x + .06 * sin(i * 3), .35 + broken, side * w * .92]], t => .095 - .03 * t, timber(OLD, DARK, i), 'wood', { sides: 6, steps: 7 });
            }
        }
        for (const [side, high, from, to] of [[-1, .62, -3.3, 2.7], [-1, 1.0, -3.4, 1.4], [-1, 1.4, -3.4, .2], [-1, 1.8, -3.3, -1.0], [1, .62, -3.3, 1.7], [1, 1.0, -3.4, -.3], [1, 1.75, -3.3, -2.0]])
            r.sheet((u, v) => {
                const x = from + (to - from) * u, w = half(x) * (.80 + .17 * min(1, high - .35 + .3 * v)) + .10;
                return [x, .02 + high * (1 + .16 * ((x + .2) / 4) ** 2) + .36 * (side > 0 ? v : 1 - v) - (u > .97 ? .1 : 0), side * w];
            }, 12, 2, (x, y, z, u, v) => mix(tone(0x957c60, 1), DARK, v === .5 ? .1 + .3 * sin(x * 5) : .75), 'wood', { grain: (u, v) => [u * (to - from), v * .36, high] });
        r.box([-.6, .42, 0], [2.3, .08, 1.5], timber(0xa28c70, DARK, 3), 'wood');
        r.tube([[-4.15, 1.6, 0], [-4.5, 2.8, .05], [-5.3, 3.4, .1]], [.13, .06], OLD, 'wood', { sides: 6, steps: 6 });
    });
}
// A broken mast that leans, its yard askew, and what the wind has left of the sail.
function mast(s) {
    s.tube([[0, -.5, 0], [.45, 2.2, .1], [1.05, 5.1, .2]], [.17, .10], timber(0x9a7c5a, DARK), 'wood', { sides: 8, steps: 9 });
    const a = [-1.35, 4.15, -.1], b = [2.6, 3.65, .45], at = (u, v) => a[v] + (b[v] - a[v]) * u;
    s.tube([a, b], [.085, .06], OLD, 'wood', { sides: 6, steps: 5 });
    for (const front of [1, -1]) s.sheet((u, v) => {
        const long = (1.55 + .8 * sin(u * 8.5 + .6) + .45 * sin(u * 23)) * (.55 + .45 * sin(PI * min(1, u * 1.25)));
        return [at(u, 0) + .10 * sin(v * 5 + u * 4), at(u, 1) - v * long - .03, at(u, 2) + .34 * sin(PI * v) * (.5 + .5 * sin(u * 5)) + front * .012];
    }, 22, 6, (x, y, z, u, v) => mix(tone(SAILCLOTH, 1 - .25 * v), 0x7ea6bd, .22 + .35 * sin(u * 6.5 + 1)), 'cloth', { flip: front < 0 });
    for (const [x, y, z] of [[-1.5, 0, 1.2], [2.3, 0, -.9]]) s.tube([[1.0, 4.8, .2], [x * .6, 2.2, z * .5], [x, y, z]], .022, ROPE, 'straw', { sides: 4, steps: 7 });
}

// Staghorns and brains that just reach the surface.
function coral(s, i) {
    const colour = tone([0xf2707f, 0xf39a4a, 0xe860a4, 0x42b5b0, 0xf4c46a][i % 5], 1.7);
    if (i % 3 === 1) return s.ball([0, .16, 0], [.42, .30, .38], (x, y, z) => mix(colour, 0xfff0d8, .5 + .5 * sin(14 * x + 6 * sin(7 * z))), 'stone', { nu: 16, nv: 9, bump: (x, y, z) => 1 + .05 * sin(14 * x + 6 * sin(7 * z)) });
    for (let k = 0; k < 7; k++) {
        const a = k * 2.4 + i, w = .12 + .045 * k, tall = .62 - .035 * k;
        s.tube([[0, 0, 0], [w * cos(a), tall * .5, w * sin(a)], [1.7 * w * cos(a + .3), tall, 1.7 * w * sin(a + .3)]], t => .065 - .02 * t, t => mix(colour, 0xfff2e2, t * t * .8), 'stone', { sides: 5, steps: 4 });
        s.tube([[w * cos(a), tall * .5, w * sin(a)], [2.0 * w * cos(a - .5), tall * .85, 2.0 * w * sin(a - .5)]], [.045, .032], t => mix(colour, 0xfff2e2, t * .8), 'stone', { sides: 4, steps: 2 });
    }
}
function starfish(s, colour) {
    s.ball([0, .02, 0], [.24, .055, .24], (x, y, z) => mix(colour, 0xffd9a0, .35 + .5 * sin(30 * x) * sin(30 * z)), 'skin', { nu: 30, nv: 6, bump: (x, y, z) => .42 + .58 * max(0, cos(2.5 * Math.atan2(x, z))) ** 2.4 + .1 * abs(y) });
}
function cairn(s) {
    const stones = [[0, 7, .95, .30], [.42, 6, .75, .27], [.80, 5, .55, .25], [1.15, 4, .38, .22], [1.46, 3, .22, .20]];
    stones.forEach(([y, n, wide, high], row) => {
        s.ball([0, y + .15, 0], [wide * .9, high, wide * .9], 0x5d5a55, 'stone', { nu: 9, nv: 6 });
        for (let i = 0; i < n; i++) {
            const a = i / n * 2 * PI + row;
            s.at([wide * cos(a), y + .18, wide * sin(a)], [.1 * sin(i * 3), -a, .1 * cos(i * 5)], 1, r => r.ball([0, 0, 0], [high * 1.05, high * .78, .40 * wide + .16],
                mix(0x9a968c, 0x6f6d68, .5 + .5 * sin(i * 4 + row * 2)), 'stone', { nu: 9, nv: 6, bump: (x, y, z) => 1 + .09 * sin(5 * x + i) * cos(4 * z + row) }));
        }
    });
    for (let i = 0; i < 6; i++) {
        const a = i * PI / 3;
        s.tube([[.12 * cos(a), 1.62, .12 * sin(a)], [.30 * cos(a), 1.80, .30 * sin(a)], [.36 * cos(a), 2.12, .36 * sin(a)]], .025, 0x4b423b, 'iron', { sides: 4, steps: 4 });
    }
    s.lathe([[.33, 1.93], [.355, 1.96], [.33, 1.99]], 0x4b423b, 'iron', { sides: 12 });
    for (let i = 0; i < 6; i++) s.tube([[.24 * cos(i * 2.1), 1.76, .24 * sin(i * 2.1)], [-.22 * cos(i * 2.1), 2.14, -.22 * sin(i * 2.1)]], .042, i % 2 ? 0x6d4a2e : 0x3a2a20, 'wood', { sides: 5, steps: 1 });
}
function flag(s, colour, high = 2.7) {
    s.tube([[0, -.2, 0], [.05, high * .5, .02], [.16, high, .03]], [.045, .03], 0x7f5c3c, 'wood', { sides: 6, steps: 5 });
    for (const front of [1, -1]) s.sheet((u, v) => [.15 + 1.15 * u, high - .08 - .62 * v * (1 - .55 * u) - .25 * u + .05 * sin(u * 17 + v * 9), .03 + .10 * sin(u * 6) + front * .008], 9, 4,
        (x, y, z, u) => mix(colour, 0x5a2a20, .5 * u), 'cloth', { flip: front < 0 });
}
const stems = i => [[.0, 0, 0], [.10 * cos(i), .30, .10 * sin(i)], [.24 * cos(i), .52 + .1 * sin(i * 3), .24 * sin(i)]];
function lanternStems(s) {
    for (let i = 0; i < 5; i++) {
        s.tube(stems(i * 1.3), .012, 0x3f8f6c, 'leaf', { sides: 4, steps: 4 });
        s.leaf([0, 0, 0], [cos(i * 1.3 + .6), 1.1, sin(i * 1.3 + .6)], .5, .07, 0x2f9a78, { steps: 4 });
    }
}

const TOWER = 11;
/** What is left of the lighthouse: a tapering shaft of pale stone, torn open on top, the gallery and one side of the lamp room. */
function tower(s) {
    const top = u => TOWER - .5 + .35 * sin(u * 41) + .3 * sin(u * 17) - 3.4 * T.MathUtils.smoothstep(cos((u - .34) * 2 * PI), .35, .95), wide = v => 2.35 - .85 * v + .5 * max(0, .12 - v) * 6;
    const rows = 22, course = v => Math.floor(v * rows);
    const brick = (x, y, z, u, v) => {
        const k = course(v), b = Math.floor(u * 18 + (k % 2) * .5), h = abs(sin(k * 12.9 + b * 78.2) * 43758) % 1;
        const wet = max(0, .42 - v) * (.5 + .5 * sin(u * 25 + v * 9));
        return tone(mix(mix(0xa8a497, 0xf2ecdc, h), MOSS, .95 * wet + (v > .97 ? .35 : 0)), Math.round(v * 2 * rows) % 2 ? .62 : 1.08);
    };
    s.sheet((u, v) => { const a = (u % 1) * 2 * PI, w = wide(v) * (1 - .018 * (Math.round(v * 2 * rows) % 2)); return [w * sin(a), min(top(u % 1), -.9 + v * (TOWER + 1)), w * cos(a)]; }, 72, 2 * rows, brick, 'stone', { grain: (u, v) => [u * 34, v * 29, 0] });
    s.sheet((u, v) => { const a = (u % 1) * 2 * PI, y = 5 + v * (top(u % 1) - 5), w = wide(y / TOWER) - .45; return [w * sin(a), y, w * cos(a)]; }, 36, 6, 0x57534c, 'stone', { flip: true });
    s.sheet((u, v) => { const a = (u % 1) * 2 * PI, w = wide(1) - .45 * v; return [w * sin(a), top(u % 1) + .02, w * cos(a)]; }, 54, 1, 0xc5bfae, 'stone');
    // Doorway and windows: dark openings in a frame of larger stones.
    for (const [turn, y, w, h] of [[-PI / 2, .1, 1.0, 1.9], [-PI / 2, 4.3, .55, .95], [-1.0, 7.0, .5, .85], [.4, 3.0, .5, .9], [PI, 5.6, .5, .9]]) {
        const out = wide((y + h / 2) / TOWER);
        s.at([0, y, 0], [0, turn, 0], 1, d => {
            d.box([0, h / 2, out - .10], [w, h, .30], 0x17181a, 'skin', { worn: .02 });
            d.tube([[-w / 2, 0, out + .06], [-w / 2, h * .8, out + .02], [0, h + .12, out], [w / 2, h * .8, out + .02], [w / 2, 0, out + .06]], .12, 0xd5cfbf, 'stone', { sides: 5, steps: 14 });
        });
    }
    // The gallery on its corbels, broken on the open side, and the bars of the lamp room.
    s.sheet((u, v) => { const a = (.55 + u * .62) * 2 * PI, [w, y] = [[1.55, 8.6], [2.25, 8.95], [2.3, 9.15], [1.55, 9.17]][Math.round(v * 3)]; return [w * sin(a), y, w * cos(a)]; }, 24, 3, 0xaaa597, 'stone');
    for (let i = 0; i < 9; i++) {
        const a = (.57 + i * .072) * 2 * PI, p = [2.17 * sin(a), 9.1, 2.17 * cos(a)];
        s.tube([p, [p[0], 9.95 - .3 * (i % 4 === 3), p[2]]], .035, 0x5b4436, 'iron', { sides: 4, steps: 1 });
    }
    s.tube(Array.from({ length: 9 }, (_, i) => { const a = (.57 + i * .072) * 2 * PI; return [2.17 * sin(a), 9.92 - .1 * sin(i * 2), 2.17 * cos(a)]; }), .03, 0x5b4436, 'iron', { sides: 4, steps: 16 });
    for (let i = 0; i < 5; i++) {
        const a = (.62 + i * .11) * 2 * PI;
        s.tube([[1.25 * sin(a), 10, 1.25 * cos(a)], [1.18 * sin(a), 12.1, 1.18 * cos(a)]], .055, 0x5b4436, 'iron', { sides: 5, steps: 2 });
    }
    s.at([-.35, 12.1, -.15], [.16, 0, .22], 1, r => r.lathe([[1.45, 0], [1.2, .35], [.7, .85], [.12, 1.15], [.08, 1.5], [.01, 1.62]], (x, y, z) => mix(0x6d4433, 0x4f7a6c, .5 + .5 * sin(3 * Math.atan2(x, z) + y * 4)), 'iron', { sides: 14 }));
    // What has fallen lies around its foot.
    for (let i = 0; i < 13; i++) {
        const a = .9 + i * .46, d = 2.7 + .8 * abs(sin(i * 5));
        s.at([d * sin(a), .05, d * cos(a)], [.4 * sin(i), i * 1.7, .3 * cos(i * 2)], .5 + .5 * abs(sin(i * 3)), r => r.box([0, .16, 0], [.72, .42, .5], mix(0xc3bdad, MOSS, .5 * abs(sin(i * 2))), 'stone', { worn: .3 }));
    }
    for (let i = 0; i < 5; i++) {
        const a = [-.4, .5, 2.0, 2.9, 4.0][i], high = 2.6 + 1.5 * abs(sin(i * 3));
        const on = t => { const w = wide(t * high / TOWER) + .05, b = a + .16 * sin(t * 6 + i); return [w * sin(b), t * high - .4, w * cos(b)]; };
        s.tube([on(0), on(.35), on(.7), on(1)], .03, 0x4c5a2b, 'wood', { sides: 4, steps: 7 });
        for (let k = 1; k < 9; k++) { const p = on(k / 9), b = a + (k % 2 ? .5 : -.5); s.leaf(p, [sin(b), .1, cos(b)], .34, .13, k % 3 ? 0x4c7d35 : 0x6b9a40, { steps: 3, droop: .5 }); }
    }
}
// Mossy stones around still water, a gap to the north and the south, and a spout that feeds it.
function spring(s) {
    s.sheet((u, v) => { const a = u * 2 * PI, r = 1 - v; return [2.65 * r * sin(a), .085, 1.35 * r * cos(a)]; }, 24, 4, (x, y, z) => mix(0x0f5f66, 0x59b8a8, (x * x / 7 + z * z / 1.8) ** 1.5), 'glass');
    for (let i = 0; i < 21; i++) {
        const a = i / 21 * 2 * PI + .1;
        if (abs(sin(a)) < .28) continue;
        const big = sin(a) > .55 ? 1.35 : 1;
        s.ball([2.85 * sin(a), .12 * big, 1.55 * cos(a)], [.40 * big, .30 * big, .36], (x, y, z) => mix(0x7e7e78, 0x587c35, y > .1 ? .85 : .15), 'stone', { nu: 10, nv: 7, bump: (x, y, z) => 1 + .1 * sin(5 * x + i) * cos(4 * z) });
    }
}
function lantern(s) {
    s.tube([[0, -.1, 0], [.04, 1.2, 0], [.10, 2.1, .02], [.52, 2.3, .03]], [.06, .035], 0x6b4a30, 'wood', { sides: 6, steps: 8 });
    s.at([.5, 1.72, .03], null, 1, r => {
        r.lathe([[.16, 0], [.17, .04], [.13, .06]], 0x5b3b26, 'iron', { sides: 8 });
        r.lathe([[.14, .40], [.19, .42], [.10, .52], [.02, .56]], 0x5b3b26, 'iron', { sides: 8 });
        for (let i = 0; i < 4; i++) r.tube([[.13 * cos(i * PI / 2), .04, .13 * sin(i * PI / 2)], [.13 * cos(i * PI / 2), .41, .13 * sin(i * PI / 2)]], .012, 0x4c3323, 'iron', { sides: 4, steps: 1 });
    });
}

// [what, x, z, turn, size, sunk below the ground or the sea]. Each list is one mesh, so what is out of sight costs nothing.
const places = {
    cove: [
        [[wreck, 20.45, 15.55, 1.35, 1.0, .1], [mast, 20.6, 13.75, .5, 1.05, .1], [crate, 19.35, 15.1, .5, 1, .25], [barrel, 19.15, 14.45, .9, 1, .35], [net, 18.1, 17.45, .5, .9], [planks, 17.1, 18.75, .4, 1],
            [driftwood, 18.5, 19.75, 2.2, .9], [crossed, 15.85, 18.35, .9, .95, .12], [rootwood, 16.45, 21.1, 2.2, 1.05, .16], [planks, 20.9, 18.6, 1.4, .8, .05], [crate, 20.75, 17.95, 1.1, .9, .3]],
        [[driftwood, 4.9, 21.35, .3, 1.0], [rootwood, 9.15, 20.1, 2.5, 1, .2], [crossed, 2.3, 19.6, .4, .9, .1], [net, 4.75, 19.35, 1.3, .8], [barrel, 6.65, 19.1, .3, 1, .4], [planks, 4.4, 16.4, .7, .8], [crate, 3.0, 18.0, .2, .9, .25], [mast, 6.85, 18.35, 2.6, .8, .3]],
        [[driftwood, 9.45, 5.6, .5, .85], [driftwood, 13.6, 10.4, 2.7, .8], [planks, 8.6, 11.55, 1.9, .8], [net, 11.5, 12.35, .1, .75], [driftwood, 1.6, 9.35, 1.4, .8], [driftwood, 20.5, 8.4, 1.9, .8], [barrel, 12.6, 14.6, 1.2, .9, .4]],
    ],
    reef: [
        [[cairn, 24, 3.05, .4, 1.15, .05], [flag, 25.15, 3.1, .3, .95, .05]],
        [[reefLog, 14.55, 27.45, .5, 1, .18, coral], [reefLog, 3.05, 17.75, 1.9, .9, .15, coral], [flag, 7.45, 17.5, .5, .8], [planks, 11.5, 20.5, .8, .55], [crate, 6.0, 16.05, .4, .8, .1], [driftwood, 5.4, 26.4, .5, .8], [driftwood, 11.5, 28.5, 2.5, .8]],
        [[starfish, 6.6, 28.75, .4, 1, 0, 0xf08a3c], [starfish, 9.2, 28.35, 1.4, .8, 0, 0xe86a7c], [starfish, 4.4, 28.6, 2, .9, 0, 0xf2a24a], [starfish, 24.4, 27.6, .4, 1, 0, 0xf08a3c]],
    ],
    fog: [
        [[tower, 32.05, 8.1, 0, 1, 1.0]],
        [[spring, 24.5, 20, 0, 1]],
        [[crate, 6.55, 28.2, .3, 1], [barrel, 6.4, 27.2, .4, 1], [crate, 7.45, 26.55, .9, .8], [flag, 6.45, 29.3, .4, 1], [lantern, 10.55, 27.45, .3, 1]],
        [[stump, 13.05, 33.75, .6, 1.05, .1], [hollowLog, 14.75, 35.1, .75, 1, .2], [hollowLog, 29.2, 28.8, 2.3, .95, .22], [stump, 29.7, 28.0, 2, .8, .1], [driftwood, 12.4, 32.2, .6, .9], [driftwood, 35.6, 21.4, 1.3, .9], [planks, 36.4, 22.3, .5, .9], [planks, 34.5, 26.2, 1.5, .8], [lantern, 21.45, 36.35, 2.7, 1]],
    ],
};
// Where something burns or glows: [x, z, height above the ground, size].
const lights = { fog: [[10.55, 27.45, .3, 1], [21.45, 36.35, 2.7, 1]] };
// The plants that shine along the edge of the water, brighter the darker it is around them.
const shining = [[6.1, 25.6], [4.35, 26.6], [3.5, 27.35], [7.6, 27.4], [10.4, 27.5], [12.6, 27.4], [22.6, 26.35], [26.6, 25.6], [28.5, 27.6], [4.4, 23.5], [4.5, 17.4], [7.3, 9.4], [6.5, 6.5]];

function bulbs(s) {
    for (let i = 0; i < 5; i++) {
        const [x, y, z] = stems(i * 1.3)[2];
        s.ball([x, y + .05, z], [.055, .085, .055], (a, b) => mix(0x0fae9c, 0x8af7e2, .5 + .5 * b), 'skin', { nu: 8, nv: 6 });
    }
}

const built = new Map();
let shine;
function cluster(key, list) {
    if (!built.has(key)) built.set(key, crafted((s => (list(s), s.geometry()))(new Sculpt(key.length * 7 + 3)), 'islet'));
    return built.get(key);
}

/** Everything of the island `map`, below the root of its world. The main island has none of it. */
export function islets(map, world) {
    const root = new T.Group(), lists = places[map.area], drift = map.area === 'fog' && quality.name !== 'low' ? banks(quality.name === 'medium' ? 3 : 5) : undefined;
    const ground = (x, z) => Math.max(.02, world.height(x, z));
    const mesh = (key, draw) => {
        const model = new T.Mesh(cluster(key, draw), world.weathered);
        model.castShadow = model.receiveShadow = true;
        root.add(model);
        return model;
    };
    lists?.forEach((list, k) => mesh(map.area + k, s => {
        for (const [draw, x, z, turn, size, sunk = 0, extra] of list) {
            s.at([x * TILE, ground(x, z) - sunk, z * TILE], [0, turn, 0], size, r => draw(r, extra));
        }
    }));
    for (const [x, z, turn] of lights[map.area] ?? []) {
        const flame = flames();
        flame.scale.setScalar(.21);
        flame.position.set(x * TILE + .5 * cos(turn), ground(x, z) + 1.74, z * TILE - .5 * sin(turn));
        root.add(flame);
    }
    if (map.area === 'reef') {
        // Heads of coral stand in the shallows next to the land, in four meshes, so that those behind him are not drawn.
        const heads = [[], [], [], []], half = map.size / 2;
        for (let z = 1; z < map.size - 1; z++) for (let x = 1; x < map.size - 1; x++) {
            const wet = (a, b) => isWater(map.cell(a, b)[0]), chance = abs(sin(x * 12.9898 + z * 78.233) * 43758.5453) % 1;
            if (chance < .24 && wet(x, z) && !map.cell(x, z)[4] && !(wet(x - 1, z) && wet(x + 1, z) && wet(x, z - 1) && wet(x, z + 1))) heads[(x > half) + 2 * (z > half)].push([x, z, chance * 25]);
        }
        heads.forEach((list, k) => list.length && mesh('coral' + k, s => {
            for (const [x, z, c] of list) for (let i = 0; i < 2; i++)
                s.at([(x + .3 * cos(c * 9 + i * 3)) * TILE, -.24, (z + .3 * sin(c * 9 + i * 3)) * TILE], [0, c, 0], .8 + .12 * (c % 5) - .2 * i, r => coral(r, Math.floor(c) + i));
        }));
        const all = draw => s => { for (const [i, [x, z]] of shining.entries()) s.at([x * TILE, ground(x, z), z * TILE], [0, i * 2, 0], .9 + .3 * sin(i), draw); };
        mesh('stems', all(lanternStems));
        // Of one flat colour, by day and by night: the native engine knows such a mesh by this name (native.js).
        const light = new T.Mesh(cluster('bulbs', all(bulbs)), shine ??= new T.MeshBasicMaterial({ vertexColors: true }));
        light.name = 'Selection';
        root.add(light);
    }
    if (drift) {
        drift.floor = (x, z) => ground(x / TILE, z / TILE);
        root.add(drift.root);
    }
    world.root.add(root);
    return { root, update: (x, z) => drift?.update(x * TILE, z * TILE) };
}

const golden = new T.Color(0xffb469), pearl = new T.Color(0xdfe9e6), slate = new T.Color(0xb2bfb9), dim = new T.Color(0x2c3b4c), amber = new T.Color(0xffc48a);
/** The light of each small island, after the hour and the weather have set theirs (daylight.js): the cove is always late
 * in the afternoon, the reef clear, Fog Island grey. */
export function mood(area, light, sun, fill, fog) {
    const day = light.phase.value.x, high = light.phase.value.y;
    if (area === 'cove') {
        sun.color.lerp(golden, .42 * high);
        fill.color.lerp(amber, .16 * high);
        fog.color.lerp(amber, .30 * high);
        light.phase.value.y *= .74;
    } else if (area === 'reef') sun.intensity *= 1 + .05 * high;
    else if (area === 'fog') {
        sun.color.lerp(pearl, .6 * day);
        sun.intensity *= 1 - .30 * day;
        fill.intensity *= 1 + .12 * day;
        fog.color.lerp(slate, .88 * day).lerp(dim, .3 * (1 - day));
        light.phase.value.z = max(light.phase.value.z, .72);
        light.veil.value = max(light.veil.value, .9);
    }
}
/** How much thicker the haze is there. */
export const hazeOf = area => area === 'fog' ? 1.75 : 1;
