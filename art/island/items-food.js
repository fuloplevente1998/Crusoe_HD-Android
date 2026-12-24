import { mix, tone } from './sculpt.js';

// Food of the island: fruit, roots, mushrooms and what the camp makes of it.
const TAU = Math.PI * 2, { sin, cos, abs, max, min } = Math;
const GREEN = 0x4c9a35, DARKGREEN = 0x2f7434, STRAW = 0xdcb46a, WOOD = 0x8f5a33, CLAY = 0xb5623a;
const ring = (n, draw, turn = 0) => { for (let i = 0; i < n; i++) draw(turn + i / n * TAU, i); };

function mango(s) {
    const one = (at, turn, size) => s.at(at, turn, size, m => {
        m.ball([0, .4, 0], [.34, .42, .30], (x, y, z) => mix(mix(0xf5b52a, 0xe85a26, .5 + .75 * x + .3 * y), 0x9db53a, .55 * max(0, -y - .2 - x)), 'skin',
            { nu: 18, nv: 12, bump: (x, y) => 1 + .10 * x * (y < 0 ? 1 : .3) + .05 * y });
        m.tube([[0, .8, 0], [.01, .87, 0], [.05, .94, .01]], [.032, .024], 0x6b4a2a, 'wood', { sides: 6, steps: 4 });
    });
    one([-.2, 0, 0], [0, .2, .12], 1);
    one([.42, .06, .16], [.3, 1.2, -1.05], .86);
    s.leaf([-.15, .84, 0], [-1, .5, .3], .52, .12, GREEN, { droop: .35 });
    s.leaf([-.13, .86, 0], [.7, .55, -.7], .46, .11, DARKGREEN, { droop: .4 });
}

function coconut(s) {
    const husk = (x, y, z) => mix(0x7a4a29, 0x4e2e1c, .5 + .5 * sin(z * 17 + x * 9) * cos(x * 13));
    s.at([-.26, .40, -.12], [.5, 0, .35], 1, c => {
        c.ball([0, 0, 0], [.40, .43, .40], husk, 'straw', { nu: 18, nv: 12, bump: (x, y, z) => 1 + .025 * sin(x * 21) * sin(z * 19 + y * 6) });
        ring(3, a => c.ball([.10 * sin(a), .415, .10 * cos(a)], [.045, .02, .045], 0x25150e, 'wood', { nu: 8, nv: 5 }));
    });
    s.at([.42, .27, .24], [.62, .3, -.12], 1, c => {
        const bowl = [[0, -.30], [.17, -.26], [.29, -.15], [.345, 0], [.345, .03], [.325, .035]];
        c.lathe(bowl, husk, 'straw', { sides: 22 });
        c.lathe([[.325, .035], [.255, .035], [.235, -.02], [.17, -.13], [.08, -.18], [0, -.19]], (x, y) => mix(0xfffaf0, 0xe4e2d2, -y * 4), 'skin', { sides: 22 });
    });
}

function banana(s) {
    for (let i = 0; i < 6; i++) {
        const back = i > 3, a = back ? (i - 4.5) * .42 : (i - 1.5) * .33, r = back ? .8 : 1;
        s.at([0, back ? .30 : .12, back ? -.10 : .0], [0, a, 0], 1, b => b.tube(
            [[0, .50, -.30], [.03, .36, -.10], [.05, .10 * r, .22], [.03, .04, .52], [0, .16, .78]],
            t => .108 * (t < .16 ? .34 + t * 4.1 : t > .84 ? 1 - (t - .84) * 4.6 : 1),
            (t, u) => t > .955 ? 0x3d2c1b : t < .09 ? mix(0x8f9b35, 0xe9bd2e, t * 9) : mix(0xffd23b, 0xe2a31f, .5 + .5 * cos(u * TAU * 5)),
            'skin', { sides: 10, steps: 13, bump: (t, q) => 1 + .05 * cos(q * 5) }));
    }
    s.tube([[0, .52, -.24], [0, .62, -.34], [.02, .76, -.40]], [.10, .07], (t) => t > .9 ? 0x3d2c1b : 0x9aa038, 'wood', { sides: 9, steps: 5 });
}

function papaya(s) {
    const shape = y => .35 * Math.sqrt(max(0, 1 - y * y)) * (1 - .26 * y);
    s.at([-.12, .33, -.24], [0, .35, 1.42], 1, p => {
        p.lathe(Array.from({ length: 15 }, (_, i) => { const y = cos(Math.PI * i / 14); return [shape(y), y * .58]; }),
            (x, y, z) => mix(mix(0xf3a32c, 0xe0752a, .5 + 2 * x), 0x7fa339, max(0, y * 1.5 - .25)), 'skin', { sides: 20 });
        p.tube([[0, .57, 0], [.02, .68, 0]], [.05, .035], 0x57622c, 'wood', { sides: 7, steps: 2 });
    });
    s.at([.12, .20, .36], [0, .5, 0], 1, p => {
        const at = (u, v, depth) => { const y = cos(Math.PI * v), a = (u - .5) * Math.PI; return [y * .55, -shape(y) * depth * cos(a), shape(y) * sin(a)]; };
        p.sheet((u, v) => at(u, v, .62), 14, 14, (x) => mix(0xf3a32c, 0x7fa339, max(0, -x * 2 - .3)), 'skin');
        p.sheet((u, v) => { const y = cos(Math.PI * v), r = shape(y), q = 2 * u - 1, hollow = max(0, 1 - (q * q * 3.2 + y * y * 1.9));
            return [y * .55, -.14 * hollow ** .6, r * q]; }, 14, 14, (x, y, z) => mix(0xff8a3a, 0xe8552a, -y * 6), 'skin', { flip: true });
        for (let i = 0; i < 26; i++) {
            const y = (s.random() * 2 - 1) * .27, z = (s.random() * 2 - 1) * .10;
            p.ball([y, -.10 + .03 * s.random(), z], [.030, .026, .026], 0x241c1c, 'glass', { nu: 6, nv: 4 });
        }
    });
}

function potato(s) {
    for (const [x, y, z, a, r] of [[-.27, .23, .06, .3, 1], [.29, .20, .16, 1.9, .86], [.06, .21, -.30, 2.7, .9], [.05, .52, -.02, .9, .82]]) {
        s.at([x, y, z], [.15, a, .1], r, p => {
            p.ball([0, 0, 0], [.34, .23, .25], (x, y, z) => mix(0xc79a5c, 0x9c6e3c, .5 + .5 * sin(x * 7 + a) * cos(z * 6 + y * 4)), 'stone',
                { nu: 14, nv: 10, bump: (x, y, z) => 1 + .07 * sin(x * 4 + a * 3) * cos(z * 5 + y * 3) });
            for (let i = 0; i < 5; i++) { const q = i * 2.4 + a, h = .3 * sin(i * 3 + a); p.ball([.27 * cos(q), .19 * h + .11, .20 * sin(q)], [.028, .014, .022], 0x6d4a2a, 'stone', { nu: 6, nv: 4 }); }
        });
    }
}

function pineapple(s) {
    const n = 11;
    s.at([0, .02, 0], null, 1, p => {
        const cell = (a, y) => { const u = a / TAU * n, v = y * 7.2; return abs(sin((u + v / 2) * Math.PI)) * abs(sin((u - v / 2) * Math.PI)); };
        p.sheet((u, v) => {
            const y = v * .92, b = sin(Math.PI * min(1, .09 + .86 * v)) ** .5, a = u % 1 * TAU, r = .37 * b * (.90 + .17 * cell(a, y));
            return v === 0 || v === 1 ? [0, y, 0] : [r * sin(a), y, r * cos(a)];
        }, 44, 24, (x, y, z, u, v) => mix(mix(0x8a5a1d, 0xf3b530, cell(u * TAU, v * .92) * 1.35), 0x6f8f31, max(0, .32 - v) * 1.3), 'skin');
        for (let i = 0; i < 24; i++) {
            const a = i * 2.39996, t = i / 23;
            p.leaf([.09 * (1 - t) * sin(a), .88 + .03 * t, .09 * (1 - t) * cos(a)], [sin(a) * (1.1 - t), .75 + t, cos(a) * (1.1 - t)], .34 + .30 * t, .052,
                t < .5 ? DARKGREEN : 0x5a9b3f, { droop: .55 * (1 - t), fold: .5, steps: 4, shape: q => (1 - q) ** .6 });
        }
    });
}

function berry(s) {
    const spots = [[-.24, .22, .10, 1], [.20, .24, .20, 1.05], [.02, .22, -.24, .95], [.33, .20, -.12, .8], [0, .50, .02, .92]];
    for (const [x, y, z, r] of spots) {
        s.ball([x, y, z], .22 * r, (a, b, c) => mix(0xd41f35, 0x7d1026, .5 - .55 * b), 'glass', { nu: 14, nv: 9 });
        ring(5, a => s.leaf([x, y + .205 * r, z], [sin(a), .25, cos(a)], .11, .035, 0x5c8f36, { droop: .5, steps: 2 }), x * 3);
        s.tube([[x, y + .2 * r, z], [x * .6, y + .34, z * .6], [0, .95, 0]], .014, 0x5f6b2f, 'wood', { sides: 5, steps: 5 });
    }
    s.tube([[0, .92, 0], [.03, 1.06, -.02]], [.03, .035], 0x6b4a2a, 'wood', { sides: 6, steps: 2 });
    s.leaf([0, .95, 0], [-1, .12, .45], .60, .19, GREEN, { droop: .45, steps: 6 });
    s.leaf([0, .95, 0], [.9, .2, .5], .54, .17, 0x5aa53c, { droop: .5, steps: 6 });
    s.leaf([0, .97, 0], [.1, .2, -1], .50, .16, DARKGREEN, { droop: .45, steps: 6 });
}

const mushroom = ({ cap, edge, gills = 0xeadfc6, stem = 0xf2e8d2, spots, funnel }) => s => {
    for (const [x, z, r, a] of [[-.06, 0, 1, .1], [.42, .20, .58, -.25], [.26, -.34, .42, .3]]) s.at([x, 0, z], [a * .5, x * 5, -a], r, m => {
        m.lathe([[0, 0], [.15, .01], [.165, .08], [.125, .22], [.105, .40], [.115, .56], [0, .58]], (x, y) => mix(tone(stem, .78), stem, y * 3), 'skin',
            { sides: 14, bump: (a, y) => 1 + .05 * sin(a * 3 + y * 8) });
        if (!spots && !funnel) m.lathe([[.115, .43], [.18, .40], [.17, .42], [.115, .46]], stem, 'cloth', { sides: 14 });
        const top = funnel
            ? [[0, .50], [.10, .53], [.22, .62], [.36, .73], [.46, .75], [.485, .715], [.44, .66]]
            : [[0, .93], [.13, .915], [.26, .85], [.38, .735], [.455, .60], [.475, .52], [.45, .49]];
        const wave = funnel ? (a, y) => 1 + (y > .6 ? .07 * sin(a * 6) : 0) : a => 1 + .012 * sin(a * 5);
        m.lathe(top.toReversed(), (x, y, z) => mix(cap, edge, (Math.hypot(x, z) / .47) ** 3), 'skin', { sides: 24, bump: wave });
        m.lathe([[.11, .47 + (funnel ? -.14 : .05)], [.28, .52], top.at(-1)], (x, y, z) => mix(tone(gills, .62), gills, .5 + .5 * sin(Math.atan2(x, z) * 30)), 'leaf', { sides: 48, bump: wave });
        if (spots) for (let i = 0; i < 15; i++) {
            const a = i * 2.39996, q = .10 + .85 * (i / 14) ** .8, h = .93 - .43 * q ** 2.2, w = .455 * q;
            m.ball([w * sin(a), h, w * cos(a)], [.045 + .02 * sin(i * 5), .022, .045], spots, 'cloth', { nu: 8, nv: 4 });
        }
    });
    ring(7, a => s.leaf([.1 + .16 * sin(a), 0, .12 * cos(a)], [sin(a), 1.1, cos(a)], .30, .022, 0x6da23a, { droop: .5, steps: 3 }));
};

function egg(s) {
    for (let i = 0; i < 34; i++) {
        const a = i * 2.4, r = .40 + .10 * s.random(), h = .05 + .20 * s.random(), w = 1.0 + .5 * s.random(), rise = .10 * (s.random() - .5);
        s.tube([0, .5, 1].map(t => { const q = a + w * t; return [(r + .05 * sin(t * 3)) * sin(q), h + rise * t, r * cos(q)]; }), .017, [0xc89a55, 0xa5763b, 0xe0bb77][i % 3], 'straw', { sides: 4, steps: 5 });
    }
    s.lathe([[0, .04], [.30, .05], [.42, .14]], 0x8a6334, 'straw', { sides: 16 });
    const speck = (x, y, z) => mix(0xfff6e4, 0xe3c9a2, .5 - y * .4 + .25 * sin(x * 31 + z * 17) * sin(y * 27));
    s.at([-.12, .30, .03], [.25, .4, .35], 1, e => e.ball([0, 0, 0], [.20, .26, .20], speck, 'skin', { nu: 18, nv: 14, bump: (x, y) => 1 - .06 * y }));
    s.at([.18, .25, .10], [.9, 1.4, .2], .92, e => e.ball([0, 0, 0], [.20, .26, .20], speck, 'skin', { nu: 18, nv: 14, bump: (x, y) => 1 - .06 * y }));
}

function root(s) {
    const bark = t => mix(0x8a5a36, 0xb98552, t);
    s.tube([[-.05, 1.0, 0], [0, .72, .03], [.03, .42, -.02], [-.02, .10, .06]], t => .17 - .06 * t + .02 * sin(t * 19), bark, 'wood', { sides: 11, steps: 12 });
    for (let i = 0; i < 9; i++) {
        const a = i * 2.4, l = .42 + .22 * s.random(), y = .12 + .055 * i;
        s.tube([[0, y + .10, 0], [.22 * sin(a), y + .02, .22 * cos(a)], [l * sin(a + .3), .05, l * cos(a + .3)], [(l + .22) * sin(a + .1), .03, (l + .22) * cos(a + .1)]],
            t => .072 * (1 - t) ** .8 + .010, bark, 'wood', { sides: 7, steps: 8 });
    }
    s.lathe([[0, 1.02], [.13, 1.02], [.15, .98]], (x, y, z) => mix(0xe6c08a, 0xb98552, .5 + .5 * sin(Math.hypot(x, z) * 90)), 'skin', { sides: 12 });
}

function herb(s) {
    for (let i = 0; i < 16; i++) {
        const a = i * 2.4, t = i / 15;
        s.leaf([.04 * sin(a), .02, .04 * cos(a)], [sin(a), .55 + t * 1.1, cos(a)], .52 + .1 * sin(i), .085, i % 3 ? GREEN : 0x6bb047, { droop: .55 * (1 - .5 * t), steps: 5 });
    }
    for (let i = 0; i < 9; i++) {
        const a = i * 2.4 + 1, r = .10 + .26 * Math.sqrt(i / 9), y = .80 - .25 * r + .10 * sin(i * 4), x = r * sin(a), z = r * cos(a);
        s.tube([[0, .1, 0], [x * .4, y * .6, z * .4], [x, y, z]], .013, 0x4f7d33, 'leaf', { sides: 5, steps: 5 });
        ring(7, q => s.leaf([x, y, z], [sin(q), .28, cos(q)], .095, .030, i % 3 ? 0xffffff : 0xcf9be6, { droop: .3, steps: 2, kind: 'skin' }), i);
        s.ball([x, y + .012, z], [.034, .024, .034], 0xf5bf2f, 'skin', { nu: 8, nv: 5 });
    }
}

function cup(s, liquid, clay = CLAY) {
    s.lathe([[0, .01], [.22, .01], [.26, .05], [.33, .26], [.345, .46], [.355, .52], [.335, .54], [.315, .52], [.31, .44]],
        (x, y) => abs(y - .36) < .05 ? 0xf0dcb4 : mix(tone(clay, .72), clay, y * 2.2), 'skin', { sides: 26 });
    s.lathe([[.312, .45], [.16, .452], [0, .452]], (x, y, z) => mix(liquid, 0xffffff, max(0, .24 - Math.hypot(x - .1, z + .08)) * 1.3), 'glass', { sides: 26 });
}
function herbTea(s) {
    s.lathe([[0, 0], [.34, 0], [.50, .05], [.52, .07], [.36, .035], [0, .03]], 0x9c5434, 'skin', { sides: 26 });
    s.at([0, .03, 0], null, 1, c => {
        cup(c, 0xb98a2c);
        c.tube([[.33, .42, 0], [.50, .42, 0], [.52, .26, 0], [.42, .15, 0], [.30, .16, 0]], .038, CLAY, 'skin', { sides: 8, steps: 12 });
    });
    s.leaf([-.03, .49, .05], [.8, .06, .5], .22, .06, 0x5fae3d, { droop: .05 });
    s.leaf([-.05, .49, .02], [-.6, .06, .5], .18, .05, GREEN, { droop: .05 });
}
function rainwater(s) {
    s.lathe([[0, .02], [.20, .02], [.38, .12], [.48, .28], [.50, .42], [.48, .445], [.455, .42], [.44, .36]],
        (x, y, z) => mix(0x7a4a29, 0x553320, .5 + .5 * sin(Math.atan2(x, z) * 23 + y * 9)), 'straw', { sides: 28 });
    s.lathe([[.445, .37], [.30, .375], [.16, .372], [.07, .378], [0, .375]], (x, y, z) => mix(0x3fb7cf, 0xc8f4f5, .5 + .5 * sin(Math.hypot(x, z) * 46)), 'glass', { sides: 28 });
    s.leaf([.36, .40, -.10], [-.5, .10, .6], .26, .07, GREEN, { droop: .1 });
    s.at([.36, .01, .40], null, 1, d => d.lathe([[.12, .004], [.10, .022], [0, .03]], 0x86dbe6, 'glass', { sides: 14 }));
}

const cured = (flesh, skin) => s => {
    // Two split fish tied by the tail to a stick over a leaf.
    s.leaf([-.62, .02, .30], [1, .02, -.1], 1.25, .36, 0x4a8f38, { droop: .0, fold: .12, steps: 8 });
    for (const [z, a] of [[-.02, .06], [.30, -.10]]) s.at([0, .12, z], [-1.1, 0, a], 1, f => {
        const half = t => .20 * sin(Math.PI * min(1, .10 + .82 * t)) ** .7;
        const line = [...Array.from({ length: 12 }, (_, i) => [-.52 + .90 * i / 11, half(i / 11)]), [.42, .05], [.62, .19], [.56, 0], [.62, -.19], [.42, -.05],
            ...Array.from({ length: 12 }, (_, i) => [.38 - .90 * i / 11, -half(1 - i / 11)])];
        f.plate(line, .075, (x, y) => mix(flesh, skin, max(abs(y) * 4.6 - .2, x > .4 ? 1 : 0)), 'leather', { bevel: .4 });
        for (let i = 0; i < 6; i++) f.tube([[-.30 + i * .10, .015, .040], [-.33 + i * .10, .12, .040]], .010, tone(skin, .62), 'leather', { sides: 5, steps: 2 });
        f.ball([-.42, .05, .035], [.026, .026, .012], 0x2a1a14, 'glass', { nu: 7, nv: 5 });
    });
    s.tube([[.50, .16, -.28], [.53, .20, .10], [.49, .17, .56]], .034, WOOD, 'wood', { sides: 8, steps: 6 });
    s.at([.51, .19, .12], [Math.PI / 2, 0, 0], 1, r => r.coil(.05, .014, 4, STRAW));
};

function preservedFruit(s) {
    s.lathe([[0, 0], [.27, .01], [.36, .10], [.39, .30], [.34, .52], [.26, .60], [.255, .68]], (x, y) => abs(y - .30) < .035 ? 0xf0dcb4 : mix(tone(CLAY, .7), CLAY, y * 2), 'skin', { sides: 24 });
    s.lathe([[.40, .51], [.38, .53], [.31, .60], [.30, .66], [.28, .73], [.18, .775], [0, .78]], (x, y, z) => y < .56 ? 0xc8402e : 0xf0e2c2, 'cloth', { sides: 30, bump: (a, y) => y < .64 ? 1 + .07 * sin(a * 9) : 1 });
    s.at([0, .63, 0], null, 1, c => c.coil(.305, .018, 2, STRAW));
    const slice = (at, turn) => s.at(at, turn, 1, c => {
        c.lathe([[0, 0], [.165, 0], [.175, .015], [.165, .03], [.13, .035], [0, .035]], (x, y, z) => { const r = Math.hypot(x, z); return r > .15 ? 0xd8761f : abs(sin(Math.atan2(x, z) * 4)) < .2 || r > .125 ? 0xffdf9a : 0xf59a26; }, 'skin', { sides: 32 });
    });
    slice([.40, .02, .36], [0, .3, 0]); slice([.22, .03, .48], [.22, 1, .1]); slice([.50, .08, .16], [.2, 0, .75]);
}

function worm(s) {
    const body = (path, r) => s.tube(path, t => r * (.25 + .75 * sin(Math.PI * min(1, .05 + t * .91)) ** .4), (t) => abs(t - .3) < .05 ? 0xe9a08f : mix(0xc9655c, 0x9c3f43, .5 + .5 * sin(t * 90)), 'glass', { sides: 9, steps: 44, bump: t => 1 + .06 * sin(t * 150) });
    body([[-.62, .06, .10], [-.36, .07, .26], [-.12, .08, .02], [.12, .16, -.18], [.32, .08, .06], [.62, .06, -.02]], .062);
    body([[-.30, .05, -.34], [-.05, .06, -.20], [.16, .05, -.42], [.44, .06, -.30]], .050);
    for (let i = 0; i < 12; i++) { const a = i * 2.4, r = .28 + .3 * s.random(); s.ball([r * sin(a), .025, r * .7 * cos(a)], [.06, .04, .05], [0x5b3a24, 0x744c2f][i % 2], 'stone', { nu: 7, nv: 5 }); }
}

export const food = {
    mango, coconut, banana, papaya, potato, pineapple, berry, egg, root, herb, herbTea, rainwater, preservedFruit, worm,
    driedFish: cured(0xeab25c, 0xb9742f), smokedFish: cured(0xa85a2c, 0x54291b),
    capFFF1CE: mushroom({ cap: 0xfffaf0, edge: 0xe6d6b8 }),
    capE04228: mushroom({ cap: 0xe33a24, edge: 0xb51f1c, spots: 0xfff6e2 }),
    capE2B36E: mushroom({ cap: 0xc98a4a, edge: 0xefcf98, gills: 0xf3deb0 }),
    capF88736: mushroom({ cap: 0xf08a26, edge: 0xffb347, stem: 0xf4b45c, gills: 0xf7a640, funnel: true }),
};
