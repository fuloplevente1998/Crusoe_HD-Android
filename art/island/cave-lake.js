import { mix, smooth, tone } from './sculpt.js';

// The lake at the end of the third cave: still black water between wet boulders, broken stone at its shore and a pale fish
// that has never seen light. Generators like the chambers of cave-things.js.
const { sin, cos, PI, max, min, hypot } = Math, TAU = 2 * PI;
const WET = 0x7a6e64, BROWN = 0x8a735a, MOSS = 0x5d6326;

function rock(s, x, y, z, [a, b, c], colour, fine) {
    const seed = s.random() * 40, w = (k, t) => sin(k * t + seed * k);
    // Flat faces and edges as of a broken block, lit on their upper sides.
    const face = (u, v, q) => 1 - .17 * max(0, sin(u * 2.6 + seed) * cos(q * 2.2 + seed * 2)) - .10 * max(0, w(3.4, v + u * .6)) + .05 * w(6, q - v) + .025 * w(13, u + q * .7);
    s.at([x, y, z], [0, seed, 0], 1, r => r.ball([0, 0, 0], [a, b, c], (u, v, q) => {
        const lit = mix(tone(colour, .46), tone(colour, 1.25), .42 + .55 * v + .16 * w(7, u + q)).getHex();
        return mix(lit, MOSS, max(0, .5 * w(4, u - q) - .1) * (v > 0 ? .8 : .3));
    }, 'rock', { nu: fine ? 22 : 9, nv: fine ? 14 : 6, bump: face }));
}

/** The blind fish, head to +z, its back at y = 0. */
export const paleFish = s => {
    const skin = (x, y, z) => mix(mix(0xd9d3c6, 0xf4efe6, .5 + 6 * y).getHex(), 0xe4b3a8, max(0, z - .14) * 1.6 * (.5 + .5 * sin(x * 60)));
    s.tube(smooth([[.10, -.035, -.40], [.03, -.03, -.22], [-.02, -.03, 0], [0, -.03, .20], [.03, -.034, .34]], 11), t => .012 + .068 * sin(PI * min(1, .12 + .88 * t)) ** .7 * (.55 + .45 * t), skin, 'skin', { sides: 9, steps: 14, flat: .7 });
    s.sheet((u, v) => [.10 + .06 * u * (1 - u * .3) + .012 * sin(v * PI), -.03 + (.5 - v) * .02, -.39 - .17 * u + (v - .5) * .20 * u], 3, 4, 0xe9e2d6, 'skin');
    for (const e of [-1, 1]) {
        s.sheet((u, v) => [e * (.055 + .13 * u), -.034, .15 - .10 * u - .06 * v * (1 - .5 * u)], 3, 1, 0xe9e2d6, 'skin', { flip: e < 0 });
        s.ball([.028 + e * .040, -.018, .285], .009, 0xb99a92, 'skin', { nu: 5, nv: 4 });
    }
    s.sheet((u, v) => [-.018 + .01 * sin(v * 3), .012 + .03 * u * sin(PI * v), -.16 + .26 * v], 1, 6, 0xe9e2d6, 'skin');
};

/** The lake { x, z, r }, its water at `level`, blocks around it unless `free(x, z)` says that nobody would see them there.
 * @param {{x: number, z: number, r: number, level: number, floorAt: Function, free?: Function, boulders?: number[][]}} place */
export function* lake(s, { x: lx, z: lz, r: lr, level, floorAt, free: inside = () => false, boulders = [] }) {
    // Almost black, a little blue at its edge. It is glass and not the water of the pool: nothing moves on it, the lamp shines back.
    const edge = a => (lr + .10) * (1 + .03 * sin(a * 3 + 1) + .02 * sin(a * 5));
    s.at([lx, level, lz], null, 1, p => p.sheet((u, v) => { const a = -u * TAU, r = v * edge(a); return [r * sin(a), 0, r * cos(a)]; }, 34, 14, (x, y, z) => mix(0x0b2833, 0x2f6473, .75 * (hypot(x, z) / lr) ** 3 + .45 * max(0, sin(x * 2.2 + 1.5 * sin(z * 3)) * sin(z * 5 - x)) ** 2), 'glass'));
    yield;
    for (const [x, z, r] of boulders) { rock(s, x, floorAt(x, z) + r * .42, z, [r * .98, r * .95, r * .9], WET, true); yield; }
    // The far shore: a wall of blocks, tall to the left as on the picture, lower to the right.
    for (let i = 0; i < 11; i++) {
        const a = PI * .56 + i / 10 * PI * .92, tall = .36 + .74 * max(0, sin((i - 1.5) / 10 * PI)) ** 2 * (.7 + .6 * s.random()), r = lr + .02 + tall * .42, x = lx + r * sin(a), z = lz + r * cos(a);
        if (inside(x, z)) continue;
        rock(s, x, level + tall * .36, z, [tall * 1.05, tall, tall * .92], i % 3 ? WET : BROWN, tall > .5);
        yield;
    }
    // Broken stone all around, flat where he stands to fish.
    for (let i = 0; i < 40; i++) {
        const a = i / 40 * TAU + .1 * s.random(), near = cos(a) > .25, k = (near ? .12 : .22) + .12 * s.random(), r = edge(a) + .02 + .13 * s.random(), x = lx + r * sin(a), z = lz + r * cos(a);
        rock(s, x, level + (near ? .02 : .06), z, [k * 1.25, near ? k * .5 : k * .8, k], i % 4 ? WET : BROWN, false);
        if (i % 6 === 5) yield;
    }
    for (let i = 0; i < 46; i++) { const a = i * 2.4, r = lr + .28 + .55 * s.random(), x = lx + r * sin(a), z = lz + r * cos(a), k = .025 + .045 * s.random(); s.ball([x, floorAt(x, z) + k * .25, z], [k * 1.2, k * .6, k], tone(i % 5 ? BROWN : MOSS, .7 + .5 * s.random()), 'rock', { nu: 6, nv: 4 }); }
    yield;
    // It rests just below the surface, near the side he comes from.
    s.at([lx - lr * .46, level + .030, lz + lr * .34], [0, 1.25, 0], 1.6, paleFish);
}

/** Fallen rock that fills the way `from` [x, z, x, z] just behind its beginning: big blocks below, smaller ones up to the roof. */
export function* rubble(s, { from: [x0, z0, x1, z1], wide, high, floorAt }) {
    const way = [x1 - x0, z1 - z0], long = hypot(...way);
    // Along the way, across it, how high its middle lies, size.
    for (const [i, [along, across, up, r]] of [[2.3, -.95, .55, 1.0], [2.2, .75, .50, 1.05], [2.7, -.1, 1.25, 1.1], [2.6, 1.25, 1.45, .85], [2.7, -1.25, 1.60, .85], [2.9, .35, 2.25, .95], [2.9, -.75, 2.55, .85], [3.1, .1, 3.2, .95], [3.0, 1.1, 2.9, .75], [3.1, -1.0, 3.35, .7],
        [1.55, -.25, .22, .42], [1.45, .75, .18, .34], [1.5, -1.05, .20, .38], [1.75, .25, .62, .36], [1.2, .2, .10, .20], [1.15, -.7, .09, .17], [1.0, .9, .08, .15]].entries()) {
        const k = along / long, x = x0 + way[0] * k + across * wide / 1.2 * .9, z = z0 + way[1] * k;
        rock(s, x, floorAt(x, z) + up * high / 3.9, z, [r * 1.05, r * .85, r * .9], i % 3 ? BROWN : 0x9a8468, r > .5);
        yield;
    }
}
