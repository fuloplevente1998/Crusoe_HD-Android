import { log, row, stone, WOOD } from './carpentry.js';
import { slopeAt, tent } from './hut-plan.js';
import { goesOn } from './hut-walls.js';
import { mix, tone } from './sculpt.js';
import { across, CANE, cloth, SAND } from './tent-shell.js';

// The tent goes on behind a side that is left out, as the hut does (hut-more.js): behind an end
// it is longer, behind a slope it is wider, with level cloth up at the ridge.
const { wallZ: Z, ridge: TOP, more: MORE } = tent, { sin, PI, abs, ceil } = Math;

export const tentMore = goesOn('tent more', (s, gone) => {
    const [n, e, south, w] = [0, 1, 2, 3].map(i => gone.includes(i) ? MORE : 0), z0 = -Z - n, z1 = Z + south, X = 2.68, L = Z + .06;
    const sand = (a, b, c, d) => s.sheet((u, v) => { const x = a + (b - a) * u, z = d - (d - c) * v; return [x, .066 + .010 * sin(x * 3 + z * 2) * sin(z * 4), z]; }, ceil((b - a) / .4), ceil((d - c) / .4),
        (x, y, z) => mix(SAND, 0xd9ab70, .30 + .14 * sin(x * 2.6 + z) * sin(z * 2.1)), 'soil', { grain: (u, v, p) => [p[0], p[2], 0, 1] });
    if (e) sand(X - .14, X + e + .3, -L, L);
    if (w) sand(-X - w - .3, .14 - X, -L, L);
    if (n) sand(-X - w - .3, X + e + .3, z0 - .3, .14 - L);
    if (south) sand(-X - w - .3, X + e + .3, L - .14, z1 + .3);
    for (const [side, off] of [[1, e], [-1, w]]) for (const [a, b] of off ? [[z0, z1]] : [[z0, -Z], [Z, z1]]) if (b > a) {
        s.sheet((u, v) => { const [x, y] = across(v), z = a + (b - a) * u, sag = .05 * sin(PI * v) * sin(PI * u) + .010 * sin(z * 7 + y * 2) * sin(PI * v); return [side * (x + off - sag), y - sag * .6 * v, z]; }, ceil((b - a) / .4), 14,
            (x, y, z) => cloth(y, z + side), 'sail', { flip: side < 0, grain: (u, v, p) => [p[2] + 2.79, v * 4.9, p[1]] });
        // A bent cane, and the rail along the shoulder.
        const cane = (t, u) => mix(CANE, tone(CANE, .66), abs((t * 9) % 1 - .5) < .05 ? .9 : .3 + .3 * sin(u * 9)), [x, y] = [2.10, 1.85], mid = abs(a) > abs(b) ? a + .95 : b - .95;
        s.tube(Array.from({ length: 9 }, (_, i) => { const [p, q] = across(i / 8); return [side * (p + off - .055), q - .03, mid]; }), .034, cane, 'skin', { sides: 6, steps: 14, cap: false });
        s.tube([[side * (x + off - .10), y - .02, a], [side * (x + off - .10), y - .02, b]], .032, cane, 'skin', { sides: 6, steps: 8, cap: false });
    }
    // Level between the ridge and where the slope begins now.
    if (e || w) s.sheet((u, v) => [-w + (e + w) * v, TOP - .04 * sin(PI * v), z0 + (z1 - z0) * u], 12, 4, (x, y, z) => cloth(y, z), 'sail', { flip: true, grain: (u, v, p) => [p[2], p[0], TOP] });
    for (const [d, off] of [[-1, n], [1, south]]) {
        const end = (from, to) => s.sheet((u, v) => { const y = TOP * v, a = from(y), b = to(y); return [a + (b - a) * u, y, d * (Z + off - .02)]; }, 8, 14, (x, y) => cloth(y, x + d * 2), 'sail', { flip: d > 0, grain: (u, v, p) => [p[0], p[1], p[1]] });
        if (off) end(y => -slopeAt(y) - w - .07, y => slopeAt(y) + e + .07);
        else {
            if (e) end(y => slopeAt(y) - .09, y => slopeAt(y) + e + .07);
            if (w) end(y => -slopeAt(y) - w - .07, y => .09 - slopeAt(y));
        }
        if (off) log(s, [0, TOP - .07, d * Z], [0, TOP - .07, d * (Z + off)], .062, WOOD, { steps: 4, ends: false });
    }
    row(6, i => stone(s, [(i % 2 ? 1 : -1) * (1.2 + .2 * i) + (e - w) * .4, .05, (south ? 1 : -1) * (Z + .3 + .2 * i) * (n || south ? 1 : .3)], [.04, .022, .03], [0xb8ad9c, 0x8f857a][i % 2], [6, 4]));
});
