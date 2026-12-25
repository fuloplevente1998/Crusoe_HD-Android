import { both, BRASS, cord, cushion, lantern, LINEN, RED, ROPE, row, TEAL } from './carpentry.js';
import { mix, smooth, tone } from './sculpt.js';

// What he puts in his tent, like the furniture of the hut: the back toward -z, the middle of
// its (first) cell at the origin.
const { sin, cos, PI, abs, min, max, sign } = Math, TAU = 2 * PI;

// Clear glass: what makes it glow is the light in it (hut-light.js).
export const clear = (x, y, z) => mix(0x5d7478, 0xb9cdc8, .45 + .35 * sin(Math.atan2(x, z) * 2 + 1) - abs(y) * 2);
export function hanging(s, flame, cordEnd) {
    lantern(s, [0, flame, 0], 1.16, clear);
    cord(s, [[0, flame + .30, 0], [0, cordEnd, 0]], .012);
    s.at([0, cordEnd - .06, 0], [PI / 2, 0, 0], 1, c => c.at([0, -.03, 0], null, 1, q => q.coil(.072, .012, 3, ROPE)));
}

const DEEP = 0x2f827a;
export function sleepingBag(s) {
    // Quilted sailcloth, open at the head, with a lining of linen.
    const long = 2.24, from = -.52;
    s.at([0, 0, from], null, 1, b => {
        cushion(b, [0, .075, long / 2], [.90, .15, long], (x, y, z) => mix(DEEP, tone(DEEP, .70), .4 + .4 * sin(z * 14)), 'cloth', { power: 5, nu: 30, nv: 8 });
        // The upper side, turned down at one corner.
        b.sheet((u, v) => {
            const x = 2 * u - 1, z = .56 + .10 * x + (long - .60 - .10 * x) * v, round = (1 - abs(x) ** 5) * min(1, (1 - v) * 9 + .12);
            return [x * .455, .10 + round * (.115 + .018 * abs(sin(v * PI * 6)) + .020 * cos(x * 4)), z];
        }, 18, 26, (x, y, z, u, v) => v < .09 ? LINEN : abs(sin(v * PI * 6)) < .16 ? tone(DEEP, .62) : (v > .40 && v < .50) ? 0xe0a437 : (v > .52 && v < .58) ? RED : mix(DEEP, 0x57a89c, .5 + .3 * sin(x * 9)), 'cloth', { flip: true });
        b.sheet((u, v) => { const x = 2 * u - 1, a = v * PI * .92; return [x * .45, .175 + .040 * sin(a) + .055 * (1 - abs(x) ** 5), .60 + .10 * x - .16 * sin(a / 2) + .03 * cos(a)]; }, 14, 5, (x, y, z, u) => mix(LINEN, 0xdcc79c, .5 + .5 * sin(u * 30)), 'cloth', { flip: true });
        cushion(b, [.01, .20, .27], [.62, .17, .36], (x, y, z) => mix(0xf3e6c8, 0xd9c090, .4 + .3 * sin(x * 22)), 'cloth', { nu: 20, nv: 9 });
        // Straps to roll it up with.
        both(e => { b.tube(smooth([[e * .22, .05, long - .02], [e * .23, .06, long + .06], [e * .28, .015, long + .15], [e * .25, .012, long + .25]], 7), .016, 0x8a4f2c, 'leather', { sides: 5, steps: 8, flat: .45 }); b.box([e * .225, .10, long + .01], [.07, .06, .02], BRASS, 'brass'); });
    });
}

// Around a rounded rectangle: `a` in turns, half sizes w and d.
function around(a, w, d) {
    const t = (a % 1) * TAU, round = q => sign(q) * abs(q) ** .42;
    return [round(sin(t)) * w, round(cos(t)) * d];
}
export function wickerChest(s) {
    const W = .47, D = .30, H = .46;
    s.at([0, .01, -.16], null, 1, c => {
        const straw = [0xc99a52, 0xb07f3c, 0xdcb36c];
        // Thick canes in rows, each over and under the ribs.
        c.sheet((u, v) => { const [x, z] = around(u, 1, 1), rows = v * 9, weave = .010 * cos(u * TAU * 24 + PI * Math.round(rows)), f = .93 + .07 * v; return [x * (W * f + weave), H * v, z * (D * f + weave)]; }, 96, 9,
            (x, y, z, u, v) => tone(straw[Math.round(v * 9) % 3], .84 + .24 * (.5 + .5 * cos(u * TAU * 24 + PI * Math.round(v * 9)))), 'straw', { grain: (u, v, p) => [u * 2.4, p[1], 0] });
        for (const [y, r, f] of [[.012, .024, .94], [H, .026, 1.0], [H + .045, .024, 1.03]]) c.tube(Array.from({ length: 24 }, (_, i) => { const [x, z] = around(i / 24, W * f, D * f); return [x, y, z]; }), r, (t, u) => mix(0xa9763a, 0xd9ac62, .5 + .5 * sin(t * 260 + u * TAU)), 'straw', { sides: 6, steps: 48, closed: true });
        // The lid, a little arched.
        c.sheet((u, v) => { const [x, z] = around(u, 1, 1), r = 1 - v, up = .13 * (1 - r ** 2.4); return [x * r * W * 1.02, H + .05 + up + .005 * cos(u * TAU * 20 + PI * Math.round(v * 7)), z * r * D * 1.02]; }, 60, 7,
            (x, y, z, u, v) => tone(straw[(Math.round(v * 7) + 1) % 3], .86 + .22 * (.5 + .5 * cos(u * TAU * 20 + PI * Math.round(v * 7)))), 'straw', { grain: (u, v, p) => [u * 2.4, v * .4, 0] });
        both(e => {
            c.tube(smooth([[e * .22, H - .20, D + .022], [e * .22, H + .03, D + .036], [e * .22, H + .135, D * .62], [e * .22, H + .185, 0], [e * .22, H + .135, -D * .62], [e * .22, H - .02, -D - .02]], 13), .026, 0x7f4727, 'leather', { sides: 6, steps: 18, flat: .5 });
            c.box([e * .22, H - .05, D + .040], [.082, .070, .020], BRASS, 'brass');
            // Handles of rope at the ends.
            c.tube(smooth([[e * (W - .005), .30, -.12], [e * (W + .055), .25, -.07], [e * (W + .065), .235, .07], [e * (W - .005), .30, .12]], 9), .017, ROPE, 'straw', { sides: 6, steps: 9 });
            for (const z of [-.12, .12]) c.at([e * (W - .005), .29, z], [0, 0, PI / 2], 1, q => q.coil(.026, .010, 2, ROPE));
        });
        // A folded blanket lies on it.
        row(2, i => cushion(c, [.0, H + .205 + i * .045, -.01], [.34 - i * .02, .055, .30], (x, y, z) => abs(z) < .03 ? LINEN : [RED, TEAL][i], 'cloth', { power: 6, nu: 18, nv: 6, turn: [0, .15 * i - .05, 0] }));
    });
}
