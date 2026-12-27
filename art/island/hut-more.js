import { branch, row } from './carpentry.js';
import { hut, roofAt, WALL } from './hut-plan.js';
import { frames, logRow, rows, STRAW, thatch } from './hut-shell.js';
import { goesOn } from './hut-walls.js';
import { mix, tone } from './sculpt.js';

// The hut goes on behind a wall that is left out, so the camera can stand farther off from
// Robinson in a corner and still sees nothing but the room: floor, roof and the walls that
// meet the missing one run on by MORE, and end at a wall behind her.
const { halfX: X, halfZ: Z, more: MORE } = hut, { sin, ceil, abs } = Math;

function floor(s, x0, x1, z0, z1) {
    const n = Math.max(1, Math.round((z1 - z0) / .47)), wide = (z1 - z0) / n, tints = [0xa87f52, 0x8f7150, 0xb98d58, 0x8c8069, 0x9d774c];
    s.sheet((u, v) => [x0 + (x1 - x0) * u, -.05, z1 - (z1 - z0) * v], 1, 1, 0x20150d, 'stone');
    row(n, i => {
        const mid = z0 + wide * (i + .5), colour = tone(tints[(i * 3) % 5], .9 + .16 * ((i * .618) % 1));
        s.sheet((u, v) => [x0 + (x1 - x0) * u, abs(v - .5) > .49 ? -.03 : .004, mid - (v - .5) * wide * .965 + .008 * sin(u * 9 + i)], ceil((x1 - x0) / .7), 3, (x, y) => tone(colour, y < 0 ? .4 : 1), 'plank');
    });
}
function shape(s, gone) {
    const [n, e, south, w] = [0, 1, 2, 3].map(i => gone.includes(i) ? MORE : 0), x0 = -X - w, x1 = X + e, z0 = -Z - n, z1 = Z + south;
    // The floor: beside the room first, then before and behind all of it.
    const back = n ? .12 : .4, front = south ? .12 : .4;
    if (e) floor(s, X + .13, x1 + .3, -Z - back, Z + front);
    if (w) floor(s, x0 - .3, -X - .13, -Z - back, Z + front);
    if (n) floor(s, x0 - .3, x1 + .3, z0 - .3, -Z - .11);
    if (south) floor(s, x0 - .3, x1 + .3, Z + .11, z1 + .3);
    for (const { wall, long, at, turn, way } of frames) {
        const [from, to] = wall % 2 ? [z0, z1] : [x0, x1], out = gone.includes(wall), k = out ? 1 + MORE / (wall % 2 ? X : Z) : 1;
        const parts = (out ? [[from, to]] : [[from, -long - .13], [long + .13, to]]).filter(([a, b]) => b - a > .2).map(([a, b]) => way > 0 ? [a, b] : [-b, -a]);
        s.at([at[0] * k, 0, at[2] * k], turn, 1, q => {
            for (let i = 0; i < rows; i++) logRow(q, i, wall, parts, parts, out ? 1.1 : .55);
            // Up to the thatch.
            if (out) q.sheet((u, v) => { const x = from + (to - from) * u; return [way * x, WALL - .3 + v * (.5 + (wall % 2 ? Math.max(0, roofAt(x) - WALL) : 0)), 0]; }, 24, 1, 0x7b5f3e, 'skin');
        });
    }
    // The slopes run on along the ridge, before the long walls it is level.
    if (e) thatch(s, X + .33, x1 + .1);
    if (w) thatch(s, x0 - .1, -X - .33);
    for (const [there, dir] of [[n, -1], [south, 1]]) if (there) {
        const courses = 5, wide = (MORE + .1) / courses;
        row(courses, c => s.sheet((u, v) => { const x = x0 - .1 + (x1 - x0 + .2) * u; return [x, WALL + .02 - .09 * (1 - v) + .012 * sin(x * 3.7 + c * 2), dir * (Z + .20 + (c + 1.34 - 1.42 * v) * wide + .025 * sin(x * 2.7 + c * 2))]; }, ceil((x1 - x0) / .4), 2,
            (x, y, z, u, v) => mix(mix(STRAW, 0xd8b472, .5 + .5 * sin(x * 13 + c * 5)), 0x6b472a, .30 + .55 * v + .16 * sin(x * 31 + c) + .16 * sin(x * 3.1 + c * 4)), 'thatch', { flip: dir < 0, grain: (u, v, p) => [p[2] * 1.1, p[0], v] }));
        s.sheet((u, v) => [x0 + (x1 - x0) * u, WALL + .06, dir * (Z + .1 + MORE * v)], 6, 1, 0x4c321d, 'straw', { flip: dir < 0 });
        row(8, i => { const x = -X + .02 + (2 * X - .04) * i / 7; branch(s, [x, WALL - .08, dir * (Z + .2)], [x + .06 * sin(i * 4), WALL - .08, dir * (Z + MORE)], .060, 0x84603d, { sides: 6, steps: 5, bend: .03 }); });
    }
}
export const hutMore = goesOn('hut more', shape);
