import { mix, smooth, tone } from './sculpt.js';

// Tools, instruments and ship's goods.
const TAU = Math.PI * 2, { sin, cos, abs, max, min, PI } = Math;
const WOOD = 0x9a5f36, DARKWOOD = 0x6a3f26, PALE = 0xd9a565, DARKIRON = 0x4a555f, BRASS = 0xe3a93a, ROPE = 0xd8ae70, LEATHER = 0x94552f, RED = 0xc8402e;
const STEEL = (x, y) => mix(0x7f8e9a, 0xc3cfd6, .5 + y * 4);
const ring = (n, draw, turn = 0) => { for (let i = 0; i < n; i++) draw(turn + i / n * TAU, i); };
const rivet = (s, p, r = .022, colour = BRASS) => s.ball(p, [r, r, r * .7], colour, 'brass', { nu: 7, nv: 5 });
// Tools lie on the ground, one cheek up, turned a little toward the eye.
const lying = (y, draw, tilt = -1.12) => s => s.at([0, y, 0], [tilt, 0, 0], 1, draw);
const grip = (s, line, w, colour = WOOD) => {
    s.plate(smooth(line, 26, true), w, colour, 'wood', { bevel: .32 });
};

const hatchet = lying(.16, s => {
    s.tube([[-.72, -.09, 0], [-.45, -.03, 0], [0, .03, 0], [.40, .02, 0], [.66, .01, 0]], t => .056 + .022 * (1 - t) ** 3 + .006 * sin(t * 9), t => t > .97 || t < .03 ? 0xe0b27a : WOOD, 'wood', { sides: 10, steps: 14, flat: .72 });
    s.plate([[.40, .15], [.62, .155], [.63, -.03], [.70, -.20], [.80, -.36], [.62, -.43], [.44, -.42], [.30, -.35], [.39, -.20], [.42, -.03]],
        (x, y) => max(.004, .15 * min(1, (y + .44) * 2.1)), (x, y) => y < -.33 ? 0xdfe8ec : mix(0x56636e, 0x96a5b0, -y * 2 + .3), 'iron', { bevel: .16 });
    for (let i = 0; i < 5; i++) s.tube([[.335 + i * .012, .10, .085], [.375 + i * .022, -.10, .092]], .012, ROPE, 'straw', { sides: 5, steps: 2 });
    s.at([-.55, -.05, 0], [0, 0, PI / 2 - .12], 1, r => r.coil(.072, .013, 5, LEATHER, 'leather'));
});

const handled = (blade, thick) => lying(.09, s => {
    s.plate(blade, thick, (x, y) => STEEL(x, y), 'iron', { bevel: .14 });
    grip(s, [[-.70, .02], [-.66, .10], [-.46, .075], [-.30, .085], [-.12, .08], [-.11, -.07], [-.30, -.085], [-.50, -.065], [-.66, -.115], [-.72, -.06]], .13);
    s.box([-.09, 0, 0], [.055, .22, .16], BRASS, 'brass', { worn: .3 });
    for (const x of [-.24, -.40, -.56]) rivet(s, [x, .005, .066], .021);
});
const knife = handled([[-.08, .075], [.30, .085], [.56, .065], [.80, -.015], [.62, -.060], [.30, -.085], [-.08, -.085]], (x, y) => max(.003, .042 * min(1, (y + .09) * 9)));
const machete = handled([[-.08, .075], [.40, .10], [.72, .15], [.92, .155], [.985, .06], [.92, -.08], [.70, -.135], [.40, -.115], [-.08, -.085]], (x, y) => max(.003, .046 * min(1, (y + .13) * 7)));

const hammer = lying(.17, s => {
    s.tube([[-.75, -.02, 0], [-.4, 0, 0], [.1, .01, 0], [.55, 0, 0]], t => .062 + .018 * (1 - t) ** 2, t => t < .02 ? 0xe0b27a : WOOD, 'wood', { sides: 10, steps: 10, flat: .8 });
    s.at([.52, -.36, 0], null, 1, h => h.lathe([[0, 0], [.125, 0], [.145, .025], [.145, .11], [.105, .15], [.10, .22], [.13, .26], [.13, .46], [.09, .52], [.085, .56], [.12, .60], [.12, .68], [.10, .70], [0, .70]],
        (x, y) => y < .02 || y > .69 ? 0xb9c5cd : 0x65727d, 'iron', { sides: 16 }));
    s.at([.10, .01, 0], [0, 0, PI / 2], 1, r => r.coil(.074, .015, 4, LEATHER, 'leather'));
});

const saw = lying(.08, s => {
    const teeth = [];
    for (let i = 0; i <= 22; i++) { const x = .86 - i * .046; teeth.push([x, -.155 + .010 * i * .1], [x - .010, -.195 + .010 * i * .1]); }
    s.plate([[-.18, .15], [.86, .02], [.90, -.10], ...teeth, [-.18, -.16]], .022, (x, y) => y < -.165 ? 0xe2eaee : STEEL(x, y + .05), 'iron', { bevel: .2 });
    grip(s, [[-.16, .20], [-.34, .24], [-.52, .19], [-.62, .05], [-.60, -.12], [-.48, -.23], [-.30, -.24], [-.14, -.19]], .10);
    s.plate(smooth([[-.30, .10], [-.42, .11], [-.49, .03], [-.47, -.08], [-.38, -.13], [-.29, -.10]], 18, true), .106, 0x3a2418, 'wood', { bevel: .02 });
    for (const y of [.12, -.12]) rivet(s, [-.20, y, .052], .024);
});

function nails(s) {
    const spots = [[-.30, 0, .14, .3], [.02, .0, .30, -.25], [.30, 0, .02, .9], [-.05, .02, -.16, 1.7], [-.36, .01, -.22, -.7], [.20, .07, .16, 2.4], [-.12, .08, .08, .1]];
    for (const [x, y, z, a] of spots) s.at([x, .055 + y, z], [0, a, -.10], 1, n => {
        n.tube([[-.30, 0, 0], [.22, 0, 0], [.36, 0, 0]], t => t > .8 ? .030 * (1 - t) * 5 + .002 : .030, (t) => mix(0x8d9aa4, 0xc9d3d9, t), 'iron', { sides: 6, steps: 7 });
        n.at([-.31, 0, 0], [0, 0, PI / 2], 1, h => h.lathe([[0, -.02], [.072, -.02], [.080, 0], [.06, .025], [0, .03]], 0xa9b5bd, 'iron', { sides: 12 }));
    });
}

function needle(s) {
    s.at([0, .05, 0], [0, .35, .04], 1, n => {
        n.tube([[-.66, 0, 0], [.1, 0, 0], [.72, 0, 0]], t => .034 * sin(PI * min(1, .16 + t * .5)) * (1 - t ** 5) + .003, 0xd9e2e7, 'brass', { sides: 9, steps: 12 });
        n.tube(smooth([[-.64, .0], [-.56, .036], [-.46, 0], [-.56, -.036]], 12, true), .017, 0xc4ced5, 'brass', { sides: 6, steps: 16, closed: true });
    });
    s.at([.12, .16, .24], [PI / 2 - .5, 0, .5], 1, r => {
        for (const y of [-.15, .15]) r.at([0, y, 0], null, 1, d => d.lathe([[0, -.025], [.17, -.025], [.185, 0], [.17, .025], [0, .025]], PALE, 'wood', { sides: 20 }));
        r.lathe([[.10, -.13], [.135, -.08], [.14, 0], [.135, .08], [.10, .13]], (x, y) => mix(RED, 0x8f2a22, .5 + .5 * sin(y * 190)), 'straw', { sides: 18 });
    });
    s.tube(smooth([[.10, .06, .40], [-.20, .02, .46], [-.42, .02, .30], [-.36, .03, .10], [-.52, .05, .20], [-.56, .07, .16]], 14), .011, RED, 'straw', { sides: 5, steps: 26 });
}

const plane = s => {
    s.box([0, .14, 0], [1.30, .24, .34], WOOD, 'wood', { worn: .22 });
    s.box([0, .012, 0], [1.28, .03, .33], 0xc98f52, 'wood');
    s.box([.06, .262, 0], [.26, .012, .22], 0x2c1b12, 'wood', { worn: .05 });
    s.at([-.02, .33, 0], [0, 0, .85], 1, b => { b.box([0, 0, 0], [.34, .028, .20], 0xb7c3cb, 'iron'); b.box([-.02, .035, 0], [.24, .05, .17], PALE, 'wood', { worn: .3 }); });
    s.lathe([[.045, .25], [.04, .30], [.085, .36], [.09, .41], [.05, .455], [0, .46]].map(([r, y]) => [r, y]), DARKWOOD, 'wood', { sides: 16 });
    s.at([.46, 0, 0], null, 1, k => k.lathe([[.045, .25], [.04, .30], [.085, .36], [.09, .41], [.05, .455], [0, .46]], DARKWOOD, 'wood', { sides: 16 }));
    s.at([-.44, .26, 0], null, 1, k => k.plate(smooth([[-.08, 0], [.08, 0], [.06, .10], [.10, .20], [.02, .26], [-.08, .22], [-.05, .10]], 24, true), .10, DARKWOOD, 'wood', { bevel: .34 }));
    for (let i = 0; i < 3; i++) s.at([.30 + .22 * i, .035, .33 + .06 * sin(i * 4)], [.2, i, 0], .8, c => c.tube(Array.from({ length: 14 }, (_, k) => { const a = k * .62, r = .07 * (1 - k * .03); return [r * sin(a) + k * .012, .03 + r + r * cos(a), .02 * k]; }), .020, 0xf0cd92, 'wood', { sides: 5, steps: 26, flat: .12 }));
};

const shears = lying(.08, s => {
    for (const side of [1, -1]) s.at([.08, 0, side * .022], [0, 0, side * .19], 1, h => {
        h.plate([[-.10, .055 * side], [.20, .075 * side], [.50, .06 * side], [.86, 0], [.50, -.035 * side], [.0, -.045 * side], [-.10, -.03 * side]], (x, y) => max(.006, .04 * (1 - x * .8)), (x, y) => STEEL(x, y), 'iron', { bevel: .16 });
        h.tube(smooth([[-.10, .01 * side], [-.26, -.05 * side], [-.34, -.16 * side], [-.52, -.24 * side], [-.68, -.16 * side], [-.66, -.02 * side], [-.48, .015 * side], [-.32, -.05 * side]], 20), .034, side > 0 ? BRASS : 0xd6982f, 'brass', { sides: 8, steps: 34 });
    });
    s.at([.08, 0, 0], [PI / 2, 0, 0], 1, r => r.lathe([[0, -.06], [.05, -.055], [.05, .055], [.03, .07], [0, .07]], BRASS, 'brass', { sides: 12 }));
});

function anchor(s) {
    s.at([0, .02, 0], [-.10, 0, .16], 1, a => {
        const iron = 0x5c6975;
        a.tube([[0, .10, 0], [0, .6, 0], [0, 1.16, 0]], [.075, .052], iron, 'iron', { sides: 12, steps: 4 });
        a.tube(smooth([[-.56, .46], [-.46, .24], [-.24, .09], [0, .05], [.24, .09], [.46, .24], [.56, .46]], 15), t => .072 - .035 * abs(2 * t - 1), iron, 'iron', { sides: 10, steps: 22 });
        for (const x of [-1, 1]) a.plate([[x * .60, .60], [x * .70, .36], [x * .56, .36], [x * .40, .34], [x * .50, .46]], .05, 0x73818d, 'iron', { bevel: .3 });
        a.tube([[0, 1.0, -.36], [0, 1.0, .36]], t => .040 + .022 * (1 - abs(2 * t - 1)), WOOD, 'wood', { sides: 9, steps: 6 });
        for (const z of [-.12, .12]) a.at([0, 1.0, z], [PI / 2, 0, 0], 1, r => r.lathe([[.066, -.02], [.074, 0], [.066, .02]], DARKIRON, 'iron', { sides: 12 }));
        a.tube(smooth([[.13, 1.28, 0], [0, 1.41, 0], [-.13, 1.28, 0], [0, 1.15, 0]], 14, true), .032, iron, 'iron', { sides: 8, steps: 22, closed: true });
        a.tube(smooth([[.02, 1.36, .05], [.16, 1.18, .12], [.10, .92, .10], [-.10, .74, .09], [.10, .54, .09], [-.02, .32, .12], [.18, .06, .24], [.52, .02, .30]], 26), .030, ROPE, 'straw', { sides: 7, steps: 46 });
    });
}

const dial = (s, r, y, face = 0xf6ead0) => {
    s.lathe([[r * 1.0, y], [r * .5, y + .004], [0, y + .005]], face, 'cloth', { sides: 28 });
    ring(16, (a, i) => s.at([0, y + .008, 0], [0, a, 0], 1, d => d.box([0, 0, r * (i % 4 ? .87 : .80)], [r * .035, .006, r * (i % 4 ? .10 : .22)], i % 4 ? 0x7d5b3a : 0x3f2c1e, 'cloth')));
    s.at([0, y + .012, 0], [PI / -2, 0, 0], 1, d => ring(4, (a, i) => d.at([0, 0, 0], [0, 0, a], 1, q => { q.plate([[0, 0], [r * .10, r * .10], [0, r * .62]], .010, i % 2 ? 0x2f6f73 : 0xa6352a, 'cloth'); q.plate([[0, 0], [0, r * .62], [-r * .10, r * .10]], .010, i % 2 ? 0x4c9a9a : 0xd0523c, 'cloth'); })));
};
function compass(s) {
    s.lathe([[0, .0], [.40, .0], [.50, .04], [.52, .12], [.50, .20], [.51, .23], [.485, .25], [.455, .235], [.45, .20]], (x, y) => abs(y - .12) < .03 ? 0xf2c45a : BRASS, 'brass', { sides: 32 });
    dial(s, .45, .195);
    s.at([0, .235, 0], [0, .6, 0], 1, n => { n.at([0, 0, 0], [-PI / 2, 0, 0], 1, q => { q.plate([[-.045, 0], [.045, 0], [0, .37]], .018, RED, 'iron'); q.plate([[.045, 0], [-.045, 0], [0, -.37]], .018, 0xdfe7ea, 'iron'); }); n.ball([0, .012, 0], [.035, .02, .035], BRASS, 'brass', { nu: 10, nv: 5 }); });
    s.at([-.04, .30, -.50], [-1.15, 0, 0], 1, l => l.lathe([[0, -.03], [.46, -.03], [.51, 0], [.48, .03], [.30, .055], [0, .06]], (x, y, z) => abs(Math.hypot(x, z) - .32) < .03 ? 0xb87d22 : BRASS, 'brass', { sides: 32 }));
    s.tube(smooth([[.52, .12, .05], [.66, .13, .08], [.70, .10, .22], [.60, .06, .28], [.55, .05, .18], [.66, .03, .06], [.84, .02, .14], [.90, .02, .32]], 20), .017, BRASS, 'brass', { sides: 6, steps: 34, bump: t => 1 + .35 * sin(t * 190) });
}

function sextant(s) {
    s.at([0, .05, .06], [-.42, .1, 0], 1, f => {
        const arc = (r, a0, a1, n) => Array.from({ length: n }, (_, i) => { const a = a0 + (a1 - a0) * i / (n - 1); return [r * sin(a), 1.02 - r * cos(a), 0]; });
        f.tube(arc(.95, -.62, .62, 15), .052, BRASS, 'brass', { sides: 8, steps: 24, flat: .7 });
        f.tube(arc(.86, -.58, .58, 12), .020, 0xf6ead0, 'cloth', { sides: 5, steps: 18 });
        for (let i = 0; i < 15; i++) { const a = -.56 + i * .08; f.tube([.84, .90].map(r => [r * sin(a), 1.02 - r * cos(a), .024]), .007, 0x4a3524, 'iron', { sides: 4, steps: 1 }); }
        for (const a of [-.62, .62]) f.tube([[0, 1.02, 0], [.95 * sin(a), 1.02 - .95 * cos(a), 0]], [.036, .044], BRASS, 'brass', { sides: 8, steps: 3 });
        f.tube(arc(.50, -.55, .55, 7), .026, 0xc98f2c, 'brass', { sides: 7, steps: 10 });
        f.tube([[0, 1.04, .06], [.25, .06, .07]], [.040, .030], 0xf2c45a, 'brass', { sides: 7, steps: 3 });
        f.box([.26, .05, .08], [.17, .11, .05], 0xc98f2c, 'brass', { worn: .3 });
        f.at([0, 1.02, 0], [PI / 2, 0, 0], 1, d => d.lathe([[0, -.05], [.10, -.05], [.10, .11], [.06, .13], [0, .13]], BRASS, 'brass', { sides: 16 }));
        f.at([.02, 1.10, .10], [0, .5, 0], 1, d => { d.box([0, 0, 0], [.20, .17, .03], BRASS, 'brass'); d.box([0, 0, .016], [.16, .13, .012], 0xcdeef2, 'glass'); });
        f.at([-.16, .60, .11], [0, 0, PI / 2 + .12], 1, t => { t.lathe([[0, -.02], [.055, -.02], [.055, .30], [.072, .31], [.072, .44], [.05, .44], [.04, .42], [0, .42]], (x, y) => y > .3 ? 0xf2c45a : 0x2f2b2a, 'brass', { sides: 16 }); });
        f.at([.36, .62, .09], [0, -.4, 0], 1, d => { d.box([0, 0, 0], [.15, .17, .03], BRASS, 'brass'); d.box([0, 0, .016], [.11, .13, .012], 0xe5705a, 'glass'); });
        f.tube([[-.10, .52, -.06], [-.10, .52, -.16], [.12, .52, -.16], [.12, .52, -.06]], .040, DARKWOOD, 'wood', { sides: 7, steps: 8 });
    });
}

function map(s) {
    const curl = (u, v) => { const x = (u - .5) * 1.36, e = max(0, abs(u - .5) - .33) / .17; return [x * (1 - .10 * e), .03 + .20 * e * e + .018 * sin(u * 9 + v * 5), (v - .5) * .98 + .02 * sin(u * 7)]; };
    s.sheet(curl, 24, 14, (x, y, z, u, v) => { const land = sin(u * 5 + 1) * .5 + cos(v * 6 - .6) * .5 + .25 * sin(u * 13 + v * 9); const edge = max(abs(u - .5), abs(v - .5)) * 2;
        return edge > .92 ? 0xb98a4c : land > .32 ? mix(0xb9b26a, 0x8f9a4e, land - .3) : mix(0xf3dfae, 0xddc084, .5 + .5 * sin(u * 23) * sin(v * 19)); }, 'cloth', { flip: true });
    for (const x of [-1, 1]) {
        s.tube([[x * .68, .17, -.60], [x * .68, .17, .60]], .055, PALE, 'wood', { sides: 10, steps: 2 });
        for (const z of [-1, 1]) s.ball([x * .68, .17, z * .63], .080, DARKWOOD, 'wood', { nu: 12, nv: 8 });
        s.sheet((u, v) => { const a = u * 4.6 - 1.2, r = .085 + .012 * u; return [x * (.68 - r * sin(a) * -1), .17 + r * cos(a) * -1, (v - .5) * .98]; }, 12, 1, 0xe6cb91, 'cloth');
    }
    s.tube(smooth([[-.44, .075, .26], [-.28, .06, .10], [-.10, .06, .18], [.06, .06, -.02], [.20, .06, -.10]], 10).filter((_, i) => i % 1 === 0), t => .016 * (sin(t * 70) > -.2 ? 1 : .05), 0x7a2f22, 'cloth', { sides: 5, steps: 44 });
    for (const a of [.7, -.7]) s.at([.30, .066, -.18], [0, a, 0], 1, c => c.box([0, 0, 0], [.24, .022, .050], RED, 'cloth', { worn: .3 }));
}

const bow = lying(.08, s => {
    const limb = smooth([[-.92, -.20], [-.80, -.10], [-.55, .13], [-.25, .27], [0, .24], [.25, .27], [.55, .13], [.80, -.10], [.92, -.20]], 24);
    s.tube(limb, t => .052 - .026 * abs(2 * t - 1) ** 1.6, t => abs(t - .5) < .085 ? LEATHER : mix(0xb87440, 0x7d4a2a, abs(2 * t - 1)), 'wood', { sides: 9, steps: 38, flat: .75 });
    s.tube([[-.90, -.185, 0], [0, -.188, 0], [.90, -.185, 0]], .010, 0xf5ead2, 'straw', { sides: 5, steps: 4 });
    for (const x of [-.86, .86]) s.at([x, -.155, 0], [0, 0, x > 0 ? .8 : -.8], 1, r => r.coil(.036, .010, 3, ROPE));
    s.at([-.09, .247, 0], [0, 0, -PI / 2], 1, r => r.coil(.058, .012, 7, 0xb9763f, 'leather', { rise: .026 }));
});

const arrow = (s, y, z, turn, x = 0) => s.at([x, y, z], [0, turn, .03], 1, a => {
    a.tube([[-.72, 0, 0], [.66, 0, 0]], .021, PALE, 'wood', { sides: 7, steps: 2 });
    a.plate([[.60, .035], [.70, .075], [.90, 0], [.70, -.075], [.60, -.035]], (x, y) => .05 * (1 - abs(y) * 9), 0x8fa0ab, 'iron', { bevel: .1 });
    a.at([.58, 0, 0], [0, 0, PI / 2], 1, r => r.coil(.028, .009, 3, ROPE));
    ring(3, q => a.at([0, 0, 0], [q, 0, 0], 1, f => f.plate([[-.70, .02], [-.74, .10], [-.66, .115], [-.42, .06], [-.36, .02]], .010, (x, y) => sin(x * 60) > .5 ? 0xe9e2d3 : q ? 0xf7f1e4 : 0xc8452f, 'fur')), .5);
});
function quiver(s) { arrow(s, .10, -.20, .10); arrow(s, .10, .04, -.06, .05); arrow(s, .10, .27, .05, -.04); arrow(s, .17, .10, .42); }

function net(s) {
    s.at([0, .14, 0], [.0, 0, .06], 1, n => {
        const hoop = Array.from({ length: 14 }, (_, i) => { const a = i / 14 * TAU; return [.34 + .44 * cos(a), 0, .40 * sin(a)]; });
        n.tube(hoop, .034, WOOD, 'wood', { sides: 8, steps: 34, closed: true });
        n.tube([[-.10, 0, 0], [-.5, -.01, 0], [-1.0, -.03, 0]], [.040, .050], DARKWOOD, 'wood', { sides: 9, steps: 6 });
        n.at([-.14, 0, 0], [0, 0, PI / 2], 1, r => r.coil(.055, .014, 6, ROPE));
        const sag = (x, z) => -.12 * max(0, 1 - (x * x + z * z));
        for (let i = -4; i <= 4; i++) {
            const q = i / 5, w = Math.sqrt(1 - q * q);
            n.tube(Array.from({ length: 7 }, (_, k) => { const x = w * (k / 3 - 1); return [.34 + .44 * x, sag(x, q), .40 * q]; }), .009, 0xeedcb4, 'straw', { sides: 3, steps: 6, cap: false });
            n.tube(Array.from({ length: 7 }, (_, k) => { const z = w * (k / 3 - 1); return [.34 + .44 * q, sag(q, z), .40 * z]; }), .009, 0xeedcb4, 'straw', { sides: 3, steps: 6, cap: false });
        }
        ring(8, a => n.at([.34 + .44 * cos(a), 0, .40 * sin(a)], [0, -a, 0], 1, r => r.coil(.042, .010, 2, ROPE)), .2);
    });
}

function pole(s) {
    s.at([0, .06, 0], [0, 0, .10], 1, p => {
        p.tube(smooth([[-1.0, 0, .10], [-.4, .02, 0], [.3, .05, -.06], [1.0, .16, -.02]], 9), t => .050 * (1 - .68 * t), t => sin(t * 40) > .86 ? 0x8a6a30 : mix(0xb58a45, 0xd9b868, t), 'wood', { sides: 9, steps: 26, bump: t => 1 + .16 * max(0, sin(t * 40)) ** 8 });
        p.at([-.82, .005, .07], [0, 0, PI / 2], 1, r => r.coil(.058, .014, 7, 0xb9763f, 'leather'));
        p.at([-.52, .10, .02], [PI / 2, 0, 0], 1, r => { r.lathe([[0, -.07], [.10, -.07], [.105, -.05], [.06, -.045], [.06, .045], [.105, .05], [.10, .07], [0, .07]], DARKWOOD, 'wood', { sides: 18 }); r.lathe([[.066, -.04], [.085, 0], [.066, .04]], 0xf3ead6, 'straw', { sides: 16 }); r.tube([[0, .08, 0], [.08, .09, 0], [.08, .15, 0]], .016, BRASS, 'brass', { sides: 6, steps: 4 }); });
        p.tube(smooth([[-.46, .16, .02], [.2, .13, .0], [.7, .165, -.03], [1.0, .17, -.02], [1.03, .05, .10], [.86, -.08, .30], [.60, -.12, .42]], 22), .007, 0xf7f2e6, 'straw', { sides: 4, steps: 40 });
    });
    s.at([.62, .07, .43], [.2, 0, 1.3], 1, f => f.lathe([[0, -.09], [.045, -.055], [.062, 0], [.04, .05], [.012, .07], [.012, .11], [0, .115]], (x, y) => y > .0 ? 0xf6efe0 : RED, 'skin', { sides: 14 }));
    s.tube(smooth([[.54, .06, .46], [.46, .04, .50], [.38, .03, .49], [.35, .05, .44], [.39, .07, .42]], 9), .012, 0xb7c3cb, 'iron', { sides: 5, steps: 14 });
}

function rope(s) {
    for (let k = 0; k < 4; k++) s.at([0, .055 + k * .088, 0], [0, k * 1.9, 0], 1, r => r.tube(Array.from({ length: 13 }, (_, i) => { const a = i / 12 * TAU * .98, q = .46 - .025 * (k % 2) + .012 * sin(a * 3 + k); return [q * sin(a), .012 * sin(a * 2 + k), q * cos(a)]; }), .055, k % 2 ? 0xd3a566 : 0xdfb97e, 'straw', { sides: 8, steps: 32, bump: (t, a) => 1 + .10 * sin(a * 3 - t * 150) }));
    for (let k = 0; k < 2; k++) s.at([0, .055 + k * .10, 0], [0, k + 1, 0], 1, r => r.tube(Array.from({ length: 13 }, (_, i) => { const a = i / 12 * TAU; return [.35 * sin(a), 0, .35 * cos(a)]; }), .05, 0xc99a5a, 'straw', { sides: 7, steps: 28 }));
    s.tube(smooth([[.10, .10, .42], [.34, .06, .52], [.62, .055, .40], [.84, .055, .48]], 12), .052, 0xdfb97e, 'straw', { sides: 9, steps: 22, bump: (t, a) => 1 + .10 * sin(a * 3 - t * 60) });
    for (let i = 0; i < 6; i++) s.tube([[.84, .055, .48], [.95, .05 + .03 * sin(i * 3), .48 + .06 * cos(i * 2)]], [.016, .008], 0xe9cb95, 'straw', { sides: 4, steps: 1 });
    for (const a of [.6, 2.7, 4.8]) s.at([.44 * sin(a), .20, .44 * cos(a)], [0, a, 0], 1, t => t.tube(smooth([[0, .21, 0], [0, .02, .10], [0, -.18, 0], [0, .02, -.12]], 12, true), .022, LEATHER, 'leather', { sides: 6, steps: 20, closed: true }));
}

const keg = (s, colour, r = .40, h = 1.0, hoop = 'iron') => {
    const wide = y => r * (.80 + .20 * sin(PI * (y / h * .86 + .07)));
    s.lathe([[0, .02], [wide(0) - .05, .02], [wide(0) - .04, 0], ...Array.from({ length: 11 }, (_, i) => [wide(h * i / 10), h * i / 10]), [wide(h) - .05, h], [wide(h) - .06, h - .045]],
        (x, y, z) => { const a = Math.atan2(x, z) / TAU * 14; return mix(tone(colour, .62), colour, abs((a % 1 + 1) % 1 - .5) < .43 ? .75 + .25 * sin(Math.floor(a) * 5) : 0); }, 'wood', { sides: 42 });
    s.lathe([[wide(h) - .05, h - .045], [0, h - .045]], (x, y, z) => mix(tone(PALE, .72), PALE, .5 + .5 * sin(x * 36)), 'wood', { sides: 24 });
    for (const y of [.09, .27, .73, .91]) { const q = wide(y * h); s.lathe([[q, (y - .035) * h], [q + .022, (y - .03) * h], [q + .022, (y + .03) * h], [q, (y + .035) * h]], hoop === 'iron' ? DARKIRON : BRASS, hoop, { sides: 30 }); }
};
function powder(s) {
    keg(s, 0xa8653a);
    // A stamped black powder keg with a spill beside it.
    for (const [a, w] of [[0, .20]]) s.at([0, .5, 0], [0, a + .45, 0], 1, p => p.sheet((u, v) => { const q = (u - .5) * .95; return [.418 * sin(q), (v - .5) * .30, .418 * cos(q)]; }, 10, 1, 0xf0e2c2, 'cloth'));
    s.at([0, .5, 0], [0, .45, 0], 1, p => { for (const a of [.75, -.75]) p.at([0, 0, .428], [0, 0, a], 1, b => b.box([0, 0, 0], [.21, .045, .012], 0x2a211d, 'cloth')); p.ball([0, .035, .43], [.072, .070, .018], 0x2a211d, 'cloth', { nu: 12, nv: 8 }); });
    s.lathe([[.045, .95], [.05, 1.0], [.035, 1.03], [0, 1.03]], DARKWOOD, 'wood', { sides: 12 });
    s.at([.42, 0, .34], null, 1, p => p.lathe([[.22, 0], [.13, .06], [.04, .115], [0, .12]], 0x26242a, 'stone', { sides: 18, bump: (a) => 1 + .10 * sin(a * 3) }));
}

export function lantern(s, glass = (x, y) => mix(0xffd36a, 0xfff3c4, 1 - abs(y - .36) * 4)) {
    s.lathe([[0, 0], [.30, 0], [.32, .04], [.28, .10], [.22, .13], [.22, .16]], 0x4a555f, 'iron', { sides: 20 });
    s.lathe([[.20, .15], [.245, .30], [.25, .45], [.21, .60], [.17, .64]], glass, 'glass', { sides: 22 });
    ring(6, a => s.tube([.16, .32, .48, .63].map((y, i) => [[.235, .275, .272, .195][i] * sin(a), y, [.235, .275, .272, .195][i] * cos(a)]), .015, DARKIRON, 'iron', { sides: 5, steps: 8 }));
    for (const y of [.24, .50]) s.at([0, y, 0], null, 1, h => h.lathe([[.255, -.012], [.285, 0], [.255, .012]], DARKIRON, 'iron', { sides: 24 }));
    s.lathe([[.29, .62], [.30, .65], [.22, .74], [.12, .80], [.11, .86], [.15, .89], [.10, .94], [0, .96]], (x, y) => y > .85 ? BRASS : 0x5c6975, 'iron', { sides: 22 });
    s.tube(smooth([[-.27, .66, 0], [-.31, .90, 0], [-.16, 1.18, 0], [0, 1.24, 0], [.16, 1.18, 0], [.31, .90, 0], [.27, .66, 0]], 15), .020, DARKIRON, 'iron', { sides: 6, steps: 28 });
    s.tube([[-.10, 1.235, 0], [.10, 1.235, 0]], .038, WOOD, 'wood', { sides: 9, steps: 2 });
}

function lens(s) {
    // Brass signal lens on a tripod.
    ring(3, a => s.tube([[.07 * sin(a), .84, .07 * cos(a)], [.52 * sin(a), 0, .52 * cos(a)]], [.040, .050], WOOD, 'wood', { sides: 9, steps: 3 }), .35);
    ring(3, a => s.ball([.50 * sin(a), .035, .50 * cos(a)], [.062, .05, .062], DARKIRON, 'iron', { nu: 9, nv: 6 }), .35);
    s.lathe([[0, .78], [.11, .78], [.14, .83], [.11, .88], [.06, .92], [.06, .98]], BRASS, 'brass', { sides: 18 });
    s.tube(smooth([[-.43, 1.36, 0], [-.42, 1.14, 0], [0, .95, 0], [.42, 1.14, 0], [.43, 1.36, 0]], 11), .035, BRASS, 'brass', { sides: 8, steps: 20 });
    s.at([0, 1.38, 0], [PI / 2 - .28, 0, 0], 1, l => {
        l.lathe([[.34, -.07], [.405, -.075], [.42, 0], [.405, .075], [.34, .07]], BRASS, 'brass', { sides: 34 });
        l.lathe([[0, -.12], [.18, -.095], [.35, -.02], [.35, .02], [.29, .055], [.285, .04], [.20, .09], [.195, .072], [.10, .115], [0, .125]], (x, y, z) => mix(0x9fdde6, 0xf4ffff, .5 + .5 * sin(Math.hypot(x, z) * 40)), 'glass', { sides: 34 });
        ring(8, a => rivet(l, [.40 * sin(a), .07, .40 * cos(a)], .022, 0xf2c45a));
    });
    for (const x of [-1, 1]) s.ball([x * .46, 1.38, 0], .055, 0xf2c45a, 'brass', { nu: 10, nv: 7 });
}

function repairKit(s) {
    // An unrolled tool pouch.
    s.sheet((u, v) => [(u - .5) * 1.24, .035 + .012 * sin(u * 17) + .12 * max(0, .10 - v) * 8 * (1 - 0 * u), (v - .5) * .86], 22, 10, (x, y, z, u, v) => mix(0xa7683a, 0x7f4826, .5 + .5 * sin(v * 5)), 'leather', { flip: true });
    s.sheet((u, v) => [(u - .5) * 1.24, .045 + .034 * abs(sin(u * PI * 5)), .06 + v * .38], 30, 5, (x, y, z, u, v) => v < .06 ? 0xe6c79a : mix(0xc07c46, 0x8f5530, v), 'leather', { flip: true });
    const at = i => -.50 + i * .25;
    const stem = (i, r, c, k) => s.tube([[at(i), .075, .12], [at(i), .085, -.12]], r, c, k, { sides: 9, steps: 2 });
    stem(0, .046, PALE, 'wood'); s.at([at(0), .09, -.22], [PI / 2, 0, PI / 2], 1, h => h.lathe([[0, -.15], [.055, -.15], [.055, .06], [.03, .15], [0, .16]], 0x7d8b95, 'iron', { sides: 12 }));
    stem(1, .040, RED, 'wood'); s.tube([[at(1), .085, -.12], [at(1), .085, -.40]], .018, 0xb7c3cb, 'iron', { sides: 7, steps: 2 });
    stem(2, .040, WOOD, 'wood'); s.at([at(2), .085, -.12], [-PI / 2, 0, 0], 1, b => b.plate([[-.055, 0], [.055, 0], [.075, .24], [-.075, .24]], .022, 0xb7c3cb, 'iron'));
    for (const x of [-.035, .035]) s.tube(smooth([[at(3) + x, .075, .12], [at(3) + x * 1.6, .085, -.10], [at(3) + x * .4, .085, -.24], [at(3) + x * 1.4, .085, -.33], [at(3) + x * .3, .085, -.42]], 11), .022, 0x6b7a86, 'iron', { sides: 6, steps: 12 });
    s.at([at(4), .11, -.16], [PI / 2, 0, 0], 1, r => { r.coil(.078, .020, 5, ROPE); r.lathe([[0, -.02], [.06, -.02], [.06, .20], [0, .20]], PALE, 'wood', { sides: 10 }); });
    s.tube(smooth([[.62, .05, .30], [.78, .03, .36], [.86, .03, .20], [.74, .03, .08]], 9), .020, 0x6a3f26, 'leather', { sides: 6, steps: 14, flat: .4 });
}

function waterskin(s) {
    s.at([0, .02, 0], [0, 0, -.10], 1, w => {
        w.sheet((u, v) => { const a = u % 1 * TAU, y = v, r = .40 * sin(PI * min(1, v * .80 + .0)) ** .62 * (1 - .42 * v); const k = v === 0 ? 0 : max(r, v > .8 ? .075 : 0); return [k * sin(a) * 1.05, y * .98, k * cos(a) * .66]; },
            22, 18, (x, y, z, u, v) => mix(0x7f4826, 0xb87442, .4 + .5 * v + .12 * sin(u * 25)), 'leather');
        w.tube([[0, .94, 0], [0, 1.06, 0]], .070, PALE, 'wood', { sides: 12, steps: 2 });
        w.at([0, .84, 0], null, 1, r => r.coil(.092, .017, 3, ROPE));
        w.ball([0, 1.10, 0], [.060, .05, .060], DARKWOOD, 'wood', { nu: 10, nv: 6 });
        for (const x of [-1, 1]) for (let i = 0; i < 6; i++) { const v = .16 + i * .11, r = .40 * sin(PI * v * .8) ** .62 * (1 - .42 * v) * 1.05; w.tube([[x * r * .93, v * .98, .06], [x * (r + .028), v * .98 + .02, 0], [x * r * .93, v * .98 + .035, -.06]], .010, 0xf0dcb4, 'straw', { sides: 4, steps: 4 }); }
        w.tube(smooth([[-.10, .84, .02], [-.40, .86, .06], [-.52, .50, .14], [-.46, .12, .24], [-.16, .02, .36], [.18, .02, .34]], 18), .028, 0x5e3720, 'leather', { sides: 7, steps: 34, flat: .42 });
    });
}

function navKit(s) {
    s.at([0, 0, 0], null, 1, q => map(q));
    s.at([-.26, .05, .10], [0, .4, 0], .44, q => compass(q));
    s.at([.24, .10, .34], [0, .5, 0], 1, t => t.at([0, 0, 0], [0, 0, PI / 2], 1, q => q.lathe([[0, -.30], [.048, -.30], [.048, -.10], [.062, -.09], [.062, .10], [.078, .11], [.078, .30], [.06, .30], [.05, .28], [0, .28]], (x, y) => y > .1 || abs(y + .1) < .02 || y < -.28 ? 0xf2c45a : LEATHER, 'brass', { sides: 16 })));
}

function signalPart(s) {
    // The lamp of the signal light: reflector, burner and crate.
    s.box([0, .11, 0], [.96, .22, .72], WOOD, 'wood', { worn: .14 });
    for (const x of [-.33, .33]) s.box([x, .115, 0], [.09, .245, .745], DARKIRON, 'iron', { worn: .1 });
    s.at([0, .60, -.10], [PI / 2 - .30, 0, 0], 1, r => {
        r.lathe([[0, -.20], [.10, -.19], [.26, -.11], [.38, .03], [.43, .17], [.455, .17], [.45, .20], [.42, .19], [.36, .05], [.24, -.08], [.09, -.15], [0, -.16]], (x, y, z) => mix(BRASS, 0xffe9a8, .5 + .5 * sin(Math.atan2(x, z) * 16)), 'brass', { sides: 48 });
        r.lathe([[.045, -.14], [.05, -.02], [.075, .04], [.06, .12], [0, .16]], (x, y) => y > 0 ? 0xfff0b8 : 0xc98f2c, 'glass', { sides: 14 });
    });
    for (const x of [-1, 1]) { s.tube(smooth([[x * .40, .20, -.05], [x * .48, .42, -.08], [x * .45, .62, -.10]], 7), .034, DARKIRON, 'iron', { sides: 8, steps: 10 }); s.ball([x * .47, .62, -.10], .055, BRASS, 'brass', { nu: 10, nv: 7 }); }
    s.at([.24, .25, .24], [0, .5, 0], 1, g => { g.plate(Array.from({ length: 40 }, (_, i) => { const a = i / 40 * TAU, q = i % 4 < 2 ? .15 : .115; return [q * cos(a), q * sin(a)]; }), .05, 0xf2c45a, 'brass', { bevel: .15 }); });
}

function expeditionPack(s) {
    const canvas = (x, y, z) => mix(0x7f6b3c, 0xb39a5c, .3 + .7 * y);
    s.sheet((u, v) => { const a = u % 1 * TAU, w = v === 0 || v === 1 ? 0 : sin(PI * min(1, .12 + v * .84)) ** .35, c = cos(a), d = sin(a), k = (abs(c) ** 3 + abs(d) ** 3) ** (-1 / 3); return [.42 * w * d * k, .06 + v * .84, .27 * w * c * k]; }, 32, 14, canvas, 'cloth');
    s.sheet((u, v) => { const t = v * 1.25; return [(u - .5) * .86 * (1 - .06 * v), .93 + .03 * sin(v * 3) - .42 * max(0, v - .42) ** 1.2 * 1.55, -.22 + .53 * sin(min(1.45, t))]; }, 12, 12, (x, y, z, u, v) => v > .94 ? 0x5e3720 : 0x9a7f46, 'cloth', { flip: true });
    s.sheet((u, v) => [(u - .5) * .52, .16 + v * .28, .285 + .085 * sin(PI * u) ** .5 * sin(PI * min(1, v * .9 + .1)) ** .5], 12, 8, (x, y, z, u, v) => v > .9 ? 0x5e3720 : 0xa88c50, 'cloth');
    for (const x of [-.20, .20]) { s.tube(smooth([[x, .95, -.06], [x, .90, .28], [x, .66, .375], [x, .44, .385]], 9), .030, LEATHER, 'leather', { sides: 6, steps: 14, flat: .35 }); s.box([x, .56, .395], [.085, .075, .022], BRASS, 'brass', { worn: .3 }); }
    s.at([0, 1.05, -.04], [0, 0, PI / 2], 1, r => { r.lathe([[0, -.52], [.05, -.52], [.085, -.515], [.125, -.51], [.135, -.49], [.135, .49], [.125, .51], [.085, .515], [.05, .52], [0, .52]], (x, y, z) => abs(y) > .505 ? mix(0x8f3a2e, 0xe9d9b6, .5 + .5 * sin(Math.hypot(x, z) * 110)) : abs(abs(y) - .37) < .05 ? 0xe9d9b6 : 0xb2473a, 'cloth', { sides: 20 }); for (const y of [-.20, .20]) r.lathe([[.137, y - .025], [.150, y], [.137, y + .025]], LEATHER, 'leather', { sides: 20 }); });
    s.at([.47, .30, .06], null, 1, c => { c.lathe([[0, -.16], [.10, -.16], [.115, -.12], [.115, .10], [.06, .16], [.05, .21], [0, .21]], (x, y) => y > .15 ? 0x3a2418 : 0x6f8a94, 'iron', { sides: 16 }); });
    s.at([-.47, .34, .04], [PI / 2, .0, 0], 1, r => r.coil(.13, .026, 4, ROPE));
}

export const tools = {
    hatchet, southHatchet: hatchet, knife, machete, hammer, saw, nails, needle, plane, shears, anchor, compass, sextant, map, bow, quiver, net, pole, rope,
    powder, lantern, lens, repairKit, waterskin, navKit, signalPart, expeditionPack,
};
