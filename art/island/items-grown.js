import { mix, smooth, tone } from './sculpt.js';

// Plants that Robinson harvests where they grow. They are modelled at their
// true size, one unit to a unit of the world; he is 2.43 tall. The proportions
// follow the pictures of the 2D view (GameView.sizeFor).
const { sin, cos, PI, min, max } = Math, TAU = 2 * PI;

const heart = t => t < .24 ? .55 + .45 * Math.sqrt(t / .24) : (1 - ((t - .24) / .76) ** 1.5);
const jungle = [0x4f9a33, 0x6fb53e, 0x3c8436, 0x86c24a];

// A bower of lianas, higher than his head: two old woody stems arch over, thin
// ones wind round them, and leafy strands hang down from both.
function vine(s) {
    const arches = [
        [[-.86, -.05, .10], [-.92, .9, .02], [-.70, 1.95, .10], [-.12, 2.62, .0], [.48, 2.30, -.10], [.80, 1.25, .02], [.74, -.05, -.12]],
        [[.12, -.05, .82], [.24, 1.0, .74], [.10, 2.0, .52], [-.06, 2.76, .06], [-.16, 2.28, -.46], [-.04, 1.1, -.76], [-.20, -.05, -.80]],
    ].map(path => smooth(path, 26));
    const on = (k, t) => { const line = arches[k], at = t * (line.length - 1), i = min(line.length - 2, Math.floor(at)); return line[i].map((v, n) => v + (line[i + 1][n] - v) * (at - i)); };
    arches.forEach((line, k) => {
        s.tube(line, t => .085 - .03 * sin(PI * t) + .008 * sin(t * 40), t => mix(0x5b4028, 0x9a7448, .5 + .5 * sin(t * 46 + k)), 'wood', { sides: 8, steps: 26 });
        // The younger stem twists round the old one.
        s.tube(line.map(([x, y, z], i) => [x + .10 * sin(i * 1.15 + k), y + .05 * sin(i * .7), z + .10 * cos(i * 1.15 + k)]), .034, t => mix(0x4c6b2c, 0x7d8a45, .5 + .5 * sin(t * 30)), 'wood', { sides: 5, steps: 34 });
    });
    const leaf = (p, a, size, i) => s.leaf(p, [sin(a), -.35 - .4 * s.random(), cos(a)], size, size * .46, jungle[i % 4], { droop: .35, fold: .3, steps: 5, shape: heart });
    let n = 0;
    for (let k = 0; k < 2; k++) for (let j = 0; j < 11; j++) {
        const t = .20 + .60 * j / 10 + .02 * sin(j * 5), [x, y, z] = on(k, t), a = j * 2.4 + k, reach = min(y - .12, .75 + 1.25 * s.random());
        const sway = .10 + .08 * s.random(), end = [x + sway * sin(a), y - reach, z + sway * cos(a)];
        const strand = [[x, y, z], [x + .5 * sway * sin(a + 1), y - reach * .4, z + .5 * sway * cos(a + 1)], [end[0], y - reach * .86, end[2]], [end[0] + .09 * sin(a), y - reach, end[2] + .09 * cos(a)], [end[0] + .11 * sin(a + 1.2), y - reach + .09, end[2] + .11 * cos(a + 1.2)]];
        s.tube(strand, t => .021 * (1 - .6 * t), j % 3 ? 0x5d8a35 : 0x7b6238, 'leaf', { sides: 4, steps: 9, cap: false });
        const line = smooth(strand, 12);
        for (let i = 1; i < 11; i += j % 2 ? 2 : 1.5) leaf(line[Math.floor(i)], a + i * 2.1, .30 + .14 * s.random(), n++);
    }
    // Garlands from one stem to the other.
    for (const [t, u, sag] of [[.30, .28, .75], [.70, .74, .95], [.62, .36, .55]]) {
        const a = on(0, t), b = on(1, u), low = [(a[0] + b[0]) / 2, min(a[1], b[1]) - sag, (a[2] + b[2]) / 2];
        s.tube([a, a.map((v, i) => (v + low[i]) / 2 - (i === 1 ? .16 : 0)), low, b.map((v, i) => (v + low[i]) / 2 - (i === 1 ? .16 : 0)), b], .036, t => mix(0x6b4c2e, 0x9a7a4c, .5 + .5 * sin(t * 40)), 'wood', { sides: 5, steps: 16 });
        for (const [q, w] of [[.5, .5], [.8, .2], [.2, .8]]) leaf(low.map((v, i) => v * q + (q > .5 ? a : b)[i] * w), n, .26, n++);
    }
    // The thick green roof.
    for (let i = 0; i < 74; i++) {
        const [x, y, z] = on(i % 2, .22 + .56 * s.random()), a = i * 2.4, out = .05 + .12 * s.random();
        s.leaf([x + out * sin(a), y + .02 + .08 * s.random(), z + out * cos(a)], [sin(a), .25 - .5 * s.random(), cos(a)], .40 + .16 * s.random(), .20, jungle[i % 4], { droop: .5, fold: .35, steps: 4, shape: heart });
    }
    for (let i = 0; i < 12; i++) { const foot = arches[i % 2][i % 4 < 2 ? 0 : 25], a = i * 2.4; s.leaf([foot[0], .04, foot[2]], [sin(a), .7, cos(a)], .36, .11, jungle[i % 4], { droop: .5, steps: 4 }); }
}

// Thick canes, half as high again as Robinson, cut straight at the top.
function bamboo(s) {
    const canes = [[-.52, .02, 3.42, .115, .12, 2.9], [-.12, -.20, 3.50, .120, .10, .6], [.20, .16, 3.30, .110, .10, 4.4], [.58, -.06, 2.72, .100, .22, 1.5], [-.26, .42, 2.05, .085, .20, 5.5], [.34, -.46, 2.40, .090, .18, 3.6]];
    canes.forEach(([x, z, h, r, lean, a], c) => {
        const joints = Math.round(h * 2.3), at = t => [x + lean * h * .3 * sin(a) * t * t, (h + .05) * t - .05, z + lean * h * .3 * cos(a) * t * t];
        const node = t => { const q = t * joints % 1; return max(0, 1 - 9 * min(q, 1 - q)); };
        s.tube([at(0), at(.35), at(.7), at(1)], t => r * (1 - .20 * t), t => { const q = node(t); return q > .7 ? 0xd8d08a : q > .1 ? 0x3f7a26 : t > .99 ? 0xe6dba0 : mix(0x4d9a2c, 0x86c042, .5 + .5 * sin(t * joints * TAU + c)); }, 'skin', { sides: 7, steps: joints * 9, bump: t => 1 + .16 * node(t) });
        for (let k = Math.ceil(joints * .34); k < joints; k++) {
            const p = at(k / joints), q = k * 2.4 + a, out = .34 + .12 * sin(k * 5 + c), tip = [p[0] + out * sin(q), p[1] + .22, p[2] + out * cos(q)];
            s.tube([p, [(p[0] + tip[0]) / 2, p[1] + .15, (p[2] + tip[2]) / 2], tip], [.018, .009], 0x6fa33a, 'skin', { sides: 3, steps: 3, cap: false });
            for (let f = -2; f <= 2; f++) s.leaf(tip, [sin(q + f * .5), .28 - .12 * Math.abs(f), cos(q + f * .5)], .52 + .10 * sin(k * 3 + f), .052, [0x4f9f33, 0x72b83f, 0x3f8a35][(k + f + 5) % 3], { droop: .5, steps: 4 });
        }
    });
    for (let i = 0; i < 34; i++) {
        const a = i * 2.39996, d = .86 * Math.sqrt((i + 3) / 37);
        s.leaf([d * sin(a) * .9, 0, d * cos(a) * .75], [sin(a + sin(i)), 1.1, cos(a + sin(i))], .44 + .22 * s.random(), .062, jungle[i % 4], { droop: .5, steps: 4 });
    }
}

// Two tussocks of parched grass, to his waist, with seed heads above.
function dryGrass(s) {
    const straw = [0xe0b94e, 0xc79a3c, 0xf0d683, 0xa97f33];
    for (const [cx, cz, size, count] of [[.10, -.06, 1, 62], [-.42, .18, .66, 34]]) {
        for (let i = 0; i < count; i++) {
            const a = i * 2.39996, q = Math.sqrt(i / count), l = size * (1.18 - .34 * q + .16 * s.random());
            s.leaf([cx + .16 * size * q * sin(a), -.02, cz + .16 * size * q * cos(a)], [sin(a) * (.12 + .85 * q), 1.05, cos(a) * (.12 + .85 * q)], l, .024, straw[i % 4], { droop: .10 + .34 * q, fold: .5, steps: 4, kind: 'straw', shape: t => 1 - t ** 3 });
        }
        for (let i = 0; i < count * .26; i++) {
            const a = i * 2.39996 + 1, lean = .10 + .30 * s.random(), h = size * (1.10 + .28 * s.random()), top = [cx + lean * sin(a), h, cz + lean * cos(a)];
            s.tube([[cx + .05 * sin(a), 0, cz + .05 * cos(a)], [cx + lean * .4 * sin(a), h * .6, cz + lean * .4 * cos(a)], top], [.011, .007], 0xd9b45a, 'straw', { sides: 3, steps: 4, cap: false });
            s.at(top, [cos(a) * .35, 0, -sin(a) * .35], 1, e => e.ball([0, .05, 0], [.026, .12, .026], tone(0xcf9f48, 1.05), 'straw', { nu: 5, nv: 5 }));
        }
    }
}

export const grown = { vine, bamboo, dryGrass };
