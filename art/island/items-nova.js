import * as T from 'three';
import { both, cord, lash, row } from './carpentry.js';
import { mix, smooth, tone } from './sculpt.js';
import { quality } from './quality.js';

// The things of the second wave (ExpansionCatalog.java, 161-177): what he fishes, salts, gathers,
// carves and cooks. Animals and carvings look toward +x, bowls and jars turn their best side to +z.
const TAU = Math.PI * 2, { sin, cos, abs, max, min, hypot, PI } = Math;
const CLAY = 0xa84a22, BOWL = 0xa9743f, CARVED = 0x98561f, AMBER = 0xe08a12, CORD = 0xb58a4c, PARSLEY = 0x4c8a2c, SALT = 0xf6f7fa;
const wave = (x, y, z) => .5 + .5 * sin(x * 9 + 2 * sin(z * 7)) * sin(y * 11 + z * 8 + 1);

/** What is heaped up in a bowl: `up(x, z)` is its height, the rim is `r` wide. */
const heap = (s, r, up, colour, kind, nu = 26, nv = 8) => s.sheet((u, v) => {
    const a = u % 1 * TAU, q = r * (1 - v), x = q * sin(a), z = q * cos(a);
    return [x, up(x, z), z];
}, nu, nv, colour, kind);
/** `n` places spread evenly over a round of the radius `r`. */
const spread = (n, r, draw) => row(n, i => { const a = i * 2.39996, q = r * Math.sqrt((i + .5) / n); draw(q * sin(a), q * cos(a), i, a); });
/** So many grains and crumbs: a third from afar, half of them on the low tier. */
const many = (s, n) => Math.round(n * (s.rough ? 1 / 3 : quality.name === 'low' ? .5 : 1));
const grain = (s, at, k, colour) => s.at(at, [at[0] * 40, at[2] * 50, at[1] * 60], 1, g => g.ball([0, 0, 0], [k * 1.15, k, k * .85], colour, 'glass', { nu: 4, nv: 3 }));
const bits = (s, places, k, up) => { for (const [x, z, a = x * 9] of places) s.leaf([x, up, z], [sin(a), .12, cos(a)], k, k * .42, PARSLEY, { droop: .1, steps: 2 }); };
const fired = clay => (x, y, z) => mix(tone(clay, .66).getHex(), mix(clay, 0xd8814e, .35 * wave(x * .5, y * .4, z * .5)), .30 + 1.5 * y);

/** The cells of a comb on a plane that faces +z: raised walls around dark honey. */
function cells(s, places, r, wall, deep) {
    for (const [x, y] of places) s.at([x, y, 0], null, 1, c => c.sheet((u, v) => {
        const a = u * TAU, [q, z] = [[1.02, -.004], [.92, .028], [.78, .026], [.70, .008], [0, .006]][Math.round(v * 4)];
        return [r * q * sin(a), r * q * cos(a), z];
    }, 6, 4, (x, y, z, u, v) => v < .4 ? wall : v > .6 ? deep : tone(wall, .80), 'skin', { flip: true }));
}
const hexes = (rows, r, inside) => {
    const made = [], w = r * 1.732;
    for (let j = 0; j < rows; j++) for (let i = -4; i <= 4; i++) {
        const x = (i + (j % 2) / 2) * w, y = (j - (rows - 1) / 2) * r * 1.5;
        if (inside(x, y)) made.push([x, y]);
    }
    return made;
};
/** The honey spoon: a ribbed wooden head, wet with honey, and its handle. It points along +y. */
function dipper(s, at, turn, size, long = .52) {
    s.at(at, turn, size, d => {
        const profile = [[0, -.17], [.055, -.165]];
        row(5, i => { const y = -.145 + i * .062, r = .100 - .013 * abs(i - 1.8); profile.push([r * .72, y - .008], [r, y + .010], [r, y + .034], [r * .72, y + .050]); });
        d.lathe([...profile, [.035, .172], [.028, .20]], (x, y, z) => mix(0xa85a16, AMBER, (hypot(x, z) - .055) * 24), 'glass', { sides: 14 });
        d.tube([[0, .17, 0], [0, .17 + long * .5, 0], [0, .17 + long, 0]], t => .030 + .014 * t, (t, u) => mix(0xb06c30, 0x8a4f22, .5 + .5 * sin(u * 12 + t * 9)), 'wood', { sides: 8, steps: 4 });
        d.ball([0, .18 + long, 0], [.048, .040, .048], 0xb06c30, 'wood', { nu: 8, nv: 5 });
    });
}

function blindFish(s) {
    const high = t => .215 * (.30 + t) ** .35 * sin(PI * min(1, .13 + .80 * t)) ** .72, wide = t => .235 * sin(PI * min(1, .16 + .84 * t ** .74)) ** .85 + .006;
    const spine = t => [.66 - 1.12 * t, .17 + .15 * sin(PI * min(1, t * 1.08)) + .17 * t ** 3, 0];
    const paint = (x, y, z, u, v) => mix(mix(0xefe2cd, 0x9fb6c6, max(0, cos(u * TAU)) * (.15 + 1.0 * v)), 0xf6d9cf, .5 * max(0, 1 - v * 7) + .25 * max(0, -cos(u * TAU)));
    s.sheet((u, v) => {
        // Close rows round off his nose. He is flat below, and the head is broad.
        const t = v ** 1.9, a = u % 1 * TAU, c = cos(a), [x, y] = spine(t), k = Math.sqrt(min(1, t / .085) * (2 - min(1, t / .085)));
        return [x, y + k * high(t) * (c < 0 ? .78 : 1) * c, k * wide(t) * sin(a)];
    }, 20, 20, paint, 'skin', { flip: true });
    const web = (f, line, root) => f.plate(line, .020, (x, y) => mix(0x9fb6c6, 0xe9d9d2, hypot(x - root[0], y - root[1]) * 3.4 + .30 * sin(Math.atan2(y - root[1], x - root[0]) * 44)), 'leaf', { bevel: .3 });
    // Fins on his back, under his tail, and the broad fan of the tail.
    web(s, smooth([[.22, .46], [.10, .62], [-.04, .62], [-.20, .56], [-.29, .51], [-.24, .41], [0, .42]], 18), [0, .40]);
    web(s, smooth([[-.10, .20], [-.20, .13], [-.32, .20], [-.34, .31], [-.2, .30]], 12), [-.2, .29]);
    web(s, smooth([[-.40, .40], [-.56, .55], [-.74, .67], [-.735, .54], [-.72, .43], [-.76, .30], [-.73, .19], [-.56, .27], [-.40, .32]], 22), [-.42, .36]);
    both(e => {
        s.at([.20, .13, e * .19], [e * 1.22, 0, 0], 1, f => web(f, smooth([[.07, 0], [.04, e * .19], [-.05, e * .34], [-.19, e * .32], [-.23, e * .17], [-.09, 0]], 14), [0, 0]));
        // The edge of the gill cover, and the feelers he finds his way with.
        s.tube(row2(6, i => { const a = .5 + 1.9 * i, t = .34, [x, y] = spine(t); return [x + .05 - .05 * sin(a), y + high(t) * cos(a) * 1.0, e * wide(t) * sin(a) * 1.01]; }), .009, 0xc4bdb4, 'shell', { sides: 4, steps: 6 });
        s.tube([[.63, .12, e * .10], [.70, .13, e * .20], [.66, .06, e * .33], [.56, .015, e * .42]], t => .014 * (1 - .75 * t), 0xe3a79c, 'skin', { sides: 5, steps: 8 });
        s.tube([[.65, .19, e * .06], [.72, .27, e * .10], [.71, .36, e * .15]], t => .011 * (1 - .75 * t), 0xe3a79c, 'skin', { sides: 4, steps: 5 });
    });
    s.tube(row2(7, i => { const a = (i - .5) * 2.2; return [.520 + .128 * cos(a), .118 + .022 * cos(a), .150 * sin(a)]; }), .012, 0xc9958c, 'skin', { sides: 5, steps: 8 });
}
const row2 = (n, at) => Array.from({ length: n }, (_, i) => at(i / (n - 1)));

function bowlOf(s, r, high, foot, colour, kind = 'wood') {
    s.lathe([[0, 0], [foot, 0], [foot * 1.02, .05], [foot * .98, .075], [r * .80, high * .42], [r * .95, high * .76], [r, high * .97], [r * .985, high], [r * .925, high], [r * .90, high * .90], [r * .80, high * .72]], colour, kind, { sides: 28, bump: (a, y) => 1 + .006 * sin(a * 3 + y * 9) });
}

function saltBowl(s) {
    bowlOf(s, .56, .34, .34, (x, y, z) => mix(tone(BOWL, .62), mix(BOWL, 0xc7925a, wave(x * .3, y * 2, z * .3)), .25 + 2.2 * y));
    const up = (x, z) => { const q = hypot(x, z) / .50; return .285 + .315 * max(0, 1 - q ** 1.45) + .012 * sin(x * 33 + 2 * sin(z * 19)) * sin(z * 31); };
    heap(s, .505, up, (x, y, z) => mix(0xc6cad4, 0xffffff, .55 + .5 * sin(x * 37 + z * 11) * sin(z * 41 - x * 9)), 'stone', 26, 8);
    if (s.rough > 1) return;
    spread(many(s, 150), .495, (x, z, i) => grain(s, [x, up(x, z) + .004, z], .028 + .020 * s.random(), i % 4 ? SALT : 0xd3d9e6));
}

function saltedFish(s) {
    s.at([0, .13, 0], [-.95, 0, .05], 1, f => {
        const high = t => .150 * sin(PI * min(1, .10 + .86 * t ** .8)) ** .8, wide = t => .092 * sin(PI * min(1, .12 + .85 * t ** .75)) ** .8, bend = t => .075 * sin(PI * t) - .03 * t;
        f.sheet((u, v) => {
            const t = v ** 1.25, a = u % 1 * TAU, k = v ? 1 : 0;
            return [.62 - 1.12 * t, bend(t) + k * high(t) * cos(a), k * wide(t) * sin(a)];
        }, 16, 18, (x, y, z, u, v) => { const q = cos(u * TAU); return q > .15 ? mix(0x93a4af, 0x2f3947, (q - .15) * 2.0) : mix(0xa9b5bb, 0xe2d9c6, -q); }, 'skin', { flip: true });
        const web = (line, root) => f.plate(line, .018, (x, y) => mix(0x6d665a, 0xb9ab90, hypot(x - root[0], y - root[1]) * 3 + .25 * sin((x + y) * 70)), 'leaf', { bevel: .3 });
        web([[-.44, .035], [-.60, .10], [-.76, .19], [-.86, .20], [-.76, .08], [-.68, -.02], [-.74, -.12], [-.82, -.23], [-.70, -.19], [-.58, -.10], [-.44, -.07]], [-.46, 0]);
        web(smooth([[.16, .20], [.06, .275], [-.12, .235], [-.14, .19], [0, .19]], 12), [0, .19]);
        web(smooth([[-.12, -.09], [-.22, -.125], [-.33, -.10], [-.30, -.06]], 9), [-.2, -.06]);
        both(e => {
            f.at([.30, -.02, e * .082], [0, e * .5, 0], 1, p => p.leaf([0, 0, 0], [-1, -.42, e * .4], .20, .045, 0x9a8d74, { droop: .1, steps: 3, twist: PI / 2 }));
            f.ball([.475, .048, e * .061], [.040, .040, .022], 0xd9d3bf, 'glass', { nu: 9, nv: 6 });
            f.ball([.480, .048, e * .073], [.026, .026, .016], 0x15161a, 'glass', { nu: 8, nv: 5 });
            f.tube(row2(6, i => { const a = .45 + 2.1 * i; return [.375 - .045 * sin(a), .035 + .128 * cos(a), e * .087 * sin(a)]; }), .009, 0x5c6670, 'scales', { sides: 4, steps: 5 });
            f.tube([[.610, -.004, e * .012], [.545, -.036, e * .050]], .008, 0x4a4a4a, 'scales', { sides: 4, steps: 2 });
        });
        // The crust of salt, thick on his back and along his belly.
        if (s.rough < 2) row(many(s, 130), i => {
            const t = .16 + .74 * s.random(), patch = sin(t * 26) > -.35, a = (i % 3 ? patch ? 1.3 : .8 : 2.5) * (s.random() - (i % 3 ? .5 : .1)) * 2, x = .62 - 1.12 * t;
            grain(f, [x, bend(t) + high(t) * cos(a) * 1.01, wide(t) * sin(a) * 1.02], .013 + .011 * s.random(), i % 5 ? SALT : 0xd9dde4);
        });
        // The cord he hung by.
        lash(f, [-.455, -.02, 0], [1, .1, 0], .050, 3, .017, CORD);
        cord(f, smooth([[-.45, .05, .01], [-.47, .13, .03], [-.40, .21, .05], [-.33, .24, .03]], 7), .014, CORD);
    });
}

function saltedMeat(s) {
    s.at([-.06, .185, 0], [.35, 0, .05], 1, m => {
        // A squared strip, thin where it hangs from the cord.
        const thick = t => .055 + .175 * sin(PI * min(1, .06 + .84 * t ** .62)) ** .62;
        const at = (t, a) => {
            const c = cos(a), q = sin(a), k = (abs(c) ** 3.2 + abs(q) ** 3.2) ** (-1 / 3.2), r = thick(t) * (1 + .07 * sin(a * 3 + t * 9) + .05 * sin(t * 23 + a * 2));
            return [.56 - 1.12 * t, r * .78 * k * c, r * k * q];
        };
        const fat = (t, a) => max(0, sin(a * 4 + t * 7 + 1.5 * sin(t * 11))) ** 6;
        m.sheet((u, v) => { const [x, y, z] = at(v, u % 1 * TAU); return v === 0 || v === 1 ? [x + (v ? -.02 : .01), 0, 0] : [x, y, z]; }, 24, 18,
            (x, y, z, u, v) => mix(mix(0x541312, 0xa8382a, wave(x * 1.2, y * 2, z * 3 + x)), 0xe9c3b8, .9 * fat(v, u * TAU)), 'leather', { flip: true });
        if (s.rough < 2) row(many(s, 150), i => {
            const t = .10 + .84 * s.random(), a = Math.round(s.random() * 4) * PI / 2 + PI / 4 + (s.random() - .5) * (i % 3 ? .5 : 1.5), [x, y, z] = at(t, a);
            grain(m, [x, y * 1.01, z * 1.01], .010 + .011 * s.random(), i % 4 ? 0xfaf3ee : 0xe6cfc6);
        });
        lash(m, [.565, 0, 0], [1, 0, 0], .062, 4, .020, CORD);
        m.tube(row2(9, i => { const a = -.9 + i * (TAU - .5); return [.73 - .085 * cos(a), .062 * sin(a), .012 * sin(a * 2)]; }), .019, 0xa5743c, 'straw', { sides: 6, steps: 14 });
    });
}

function honey(s) {
    s.lathe([[0, 0], [.27, 0], [.31, .03], [.41, .17], [.455, .33], [.43, .47], [.36, .56], [.335, .60], [.35, .635], [.395, .655], [.40, .685], [.375, .71], [.335, .705], [.315, .67], [.31, .62]], fired(CLAY), 'skin', { sides: 28 });
    s.lathe([[.322, .655], [.22, .662], [.10, .668], [0, .670]], (x, y, z) => mix(0xd9850f, 0xf7bf3e, .5 + .5 * sin(hypot(x - .1, z + .05) * 22)), 'glass', { sides: 22 });
    // The cord around its neck, tied in a bow.
    s.at([0, .565, 0], null, 1, c => c.coil(.372, .017, 2, CORD, 'straw', { wobble: 0 }));
    s.at([-.17, .585, .345], [0, -.45, 0], 1, b => {
        b.ball([0, 0, .010], [.034, .030, .026], CORD, 'straw', { nu: 7, nv: 5 });
        both(e => cord(b, [[0, 0, .01], [e * .055, -.07, .045], [e * .04 + .01, -.16, .070]], .014, CORD));
    });
    // Honey runs over the rim.
    s.tube([[.10, .672, .26], [.125, .700, .345], [.135, .675, .405], [.138, .60, .410], [.142, .50, .438], [.144, .40, .462]], t => .062 - .046 * sin(PI * min(1, .02 + t * .80)) + .004 * t, (t) => mix(0xf4ac22, 0xe08a12, t), 'glass', { sides: 8, steps: 14, flat: 1.3 });
    s.ball([.144, .390, .464], [.036, .046, .030], 0xe08a12, 'glass', { nu: 8, nv: 6 });
    dipper(s, [.06, .735, -.02], [.18, 0, -.95], 1.05, .40);
    // A piece of the comb leans against it.
    s.at([.40, .155, .33], [-.24, .55, .10], 1, c => {
        const line = [[-.15, -.15], [.12, -.16], [.175, .02], [.12, .165], [-.08, .155], [-.17, .02]];
        c.plate(line, .11, (x, y, z) => mix(0xc97a14, 0xf0ab2e, .5 + 3 * z), 'skin', { bevel: .15 });
        if (s.rough < 2) c.at([0, 0, .056], null, 1, q => cells(q, hexes(5, .046, (x, y) => abs(x + .02 * sin(y * 9)) < .125 && abs(y) < .13), .046, 0xf4b942, 0xb5690e));
    });
}

function wax(s) {
    const WAX = 0xe08e12, shape = (x, y, z) => {
        // Broad below, and its front leans back; torn edges.
        const k = 1 - .26 * (y + .5), rough = 1 + .06 * sin(y * 13 + z * 5) + .03 * sin(z * 17 + y * 6);
        return [x * .92 * k * rough + .05 * y, .335 + y * .66 * (1 + .10 * sin(x * 6 + 1) - .16 * x), z * .56 * (1 - .40 * (y + .5)) * (z > 0 ? 1 : 1 + .06 * sin(x * 9 + y * 7)) - .10 * (y + .5)];
    };
    const block = (u, v) => {
        const a = u % 1 * TAU, b = v * PI, d = [sin(b) * sin(a), cos(b), sin(b) * cos(a)], n = (abs(d[0]) ** 9 + abs(d[1]) ** 9 + abs(d[2]) ** 9) ** (-1 / 9) * .5;
        return shape(...(v === 0 || v === 1 ? [0, d[1] * n, 0] : d.map(q => q * n)));
    };
    s.sheet(block, 32, 18, (x, y, z) => mix(mix(0xb96a08, WAX, .2 + .9 * wave(x * .7, y * .6, z)), 0xf4b436, max(0, y - .42) * 1.6), 'skin', { flip: true });
    if (s.rough > 1) return;
    // The comb shows where it broke.
    const foot = shape(0, -.30, .5), top = shape(0, .34, .5), lean = Math.atan2(top[2] - foot[2], top[1] - foot[1]);
    s.at([.03, (foot[1] + top[1]) / 2, (foot[2] + top[2]) / 2 + .004], [lean, 0, 0], 1, c => cells(c, hexes(4, .087, (x, y) => abs(x + y * .15) < .285), .087, 0xf0ab2c, 0x9a5206));
}

function honeyTea(s) {
    s.lathe([[0, 0], [.235, 0], [.245, .035], [.225, .065], [.30, .15], [.345, .26], [.365, .42], [.372, .535], [.355, .555], [.330, .545], [.322, .48]], fired(CLAY), 'skin', { sides: 28 });
    // The pattern pressed into its belly.
    for (const [y, r] of [[.185, .318], [.262, .350]]) s.lathe([[r - .008, y - .008], [r + .006, y], [r - .004, y + .008]], tone(CLAY, .62), 'skin', { sides: 28 });
    if (s.rough < 2) s.tube(row2(49, i => { const a = i * TAU, r = .340 + .012 * cos(i * 36 * PI); return [r * sin(a), .224 + .022 * sin(a * 12), r * cos(a)]; }).slice(0, -1), .009, tone(CLAY, .58), 'skin', { sides: 4, steps: 60, closed: true });
    s.tube([[.34, .46, 0], [.46, .47, 0], [.525, .38, 0], [.49, .25, 0], [.40, .18, 0], [.31, .185, 0]], t => .046 - .010 * sin(PI * t), (t) => mix(CLAY, tone(CLAY, .74), t), 'skin', { sides: 9, steps: 14, flat: 1.25 });
    s.lathe([[.330, .485], [.20, .490], [0, .492]], (x, y, z) => mix(0xb1550c, 0xe8972a, .45 + .5 * sin(hypot(x + .1, z - .1) * 17)), 'glass', { sides: 24 });
    dipper(s, [.10, .565, -.04], [.22, 0, -.98], 1.0, .42);
    s.at([-.13, .500, -.06], [.10, 0, .06], 1, f => {
        row(9, i => { const a = i / 9 * TAU; f.leaf([.02 * sin(a), 0, .02 * cos(a)], [sin(a), .10, cos(a)], .078, .022, 0xfff8ea, { droop: .1, steps: 2, kind: 'skin' }); });
        f.ball([0, .012, 0], [.032, .024, .032], 0xf2b01c, 'skin', { nu: 8, nv: 5 });
    });
    for (const [a, k] of [[.3, .15], [-.5, .13], [1.3, .13], [2.3, .11], [-1.5, .11]]) s.leaf([-.13, .497, .12], [sin(a), .08, cos(a)], k, k * .32, a > 1 ? 0x6b8f33 : 0x4f7d2a, { droop: .05, steps: 3 });
}

function goatCheese(s) {
    const from = .50, to = from + TAU - .72, r = .50, h = .40, RIND = 0xf1e4c2, PASTE = 0xf7e6a8;
    const line = [[0, .004], [r - .03, .004], [r, .04], [r + .008, h * .5], [r - .002, h - .05], [r - .045, h - .004], [r * .6, h + .004], [0, h + .006]];
    const wheel = (a, i) => { const [q, y] = line[i], k = q * (1 + .010 * sin(a * 5)); return [k * sin(a), y, k * cos(a)]; };
    s.sheet((u, v) => wheel(from + u * (to - from), Math.round(v * 7)), 30, 7, (x, y, z) => mix(mix(0xdcc9a0, RIND, .3 + 1.8 * y), 0xfff8ea, .7 * wave(x * .6, y, z * .6)), 'skin');
    // Where the wedge was cut out one sees the paste, a little yellower, inside the pale rind.
    for (const [a, way] of [[from, 1], [to, -1]]) s.at([0, 0, 0], [0, a - PI / 2, 0], 1, c => {
        c.sheet((u, v) => [u * (r - .012 * abs(2 * v - 1) ** 4), .006 + v * (h - .004), 0], 6, 6, (x, y, z, u, v) => u > .93 || v < .10 || v > .90 ? 0xfffaf0 : mix(PASTE, 0xeedc9c, .6 * wave(u, v, 1)), 'skin', { flip: way > 0 });
    });
}

function guano(s) {
    // A shallow basket, woven over and under.
    const strands = 26;
    s.sheet((u, v) => {
        const a = u % 1 * TAU, y = v * .30, over = sin(a * strands / 2) * (Math.floor(v * 5.99) % 2 ? 1 : -1), r = .42 + .115 * v ** .8 + .014 * over;
        return [r * sin(a), y, r * cos(a)];
    }, strands * 2, 6, (x, y, z, u, v) => mix(0x7d5423, 0xc7964e, .52 + .5 * sin(u * TAU * strands / 2) * (Math.round(v * 6) % 2 ? 1 : -1)), 'straw');
    s.lathe([[0, .006], [.42, .004]].reverse(), 0x7d5423, 'straw', { sides: 18 });
    // The plaited rim.
    row(2, i => s.tube(row2(41, t => { const a = t * TAU, w = t * 20 * TAU + i * PI; return [(.545 + .018 * cos(w)) * sin(a), .315 + .016 * sin(w), (.545 + .018 * cos(w)) * cos(a)]; }).slice(0, -1), .027, i ? 0xc08d45 : 0xa87634, 'straw', { sides: 5, steps: 60, closed: true }));
    const up = (x, z) => { const q = hypot(x, z) / .52; return .285 + .25 * max(0, 1 - q ** 1.7) + .012 * sin(x * 29 + sin(z * 17)) * sin(z * 33); };
    heap(s, .525, up, (x, y, z) => mix(0x2a1710, 0x553122, wave(x * 3, y * 4, z * 3)), 'stone', 26, 8);
    if (s.rough > 1) return;
    spread(many(s, 150), .50, (x, z, i) => { const k = .022 + .030 * s.random(); s.at([x, up(x, z), z], [i, i * 2, 0], 1, q => q.ball([0, 0, 0], [k * 1.3, k, k * .9], [0x3a2016, 0x4a2a1c, 0x2f1a12, 0x5a3626][i % 4], 'stone', { nu: 4, nv: 3 })); });
}

// Every stroke of the knife left a lighter or a darker face.
const cut = (x, y, z) => mix(mix(0x52270d, CARVED, .10 + 1.5 * wave(x * 1.3, y * 1.2, z * 1.6)), 0xc8853e, max(0, 1.6 * sin(x * 23 + y * 17) * sin(y * 21 - z * 19) - .5));
const hewn = (k = .05) => (x, y, z) => 1 + k * sin(x * 7 + y * 3) * sin(y * 6 - z * 5 + 1);

function carvedBird(s) {
    const eye = 0x1d0f08;
    // The stump he sits on.
    s.at([.06, 0, 0], null, 1, r => r.lathe([[0, 0], [.27, 0], [.29, .05], [.255, .12], [.265, .17], [.20, .225], [.10, .24], [0, .24]], (x, y, z) => mix(0x5a2f13, 0xb97838, wave(x * 2, y * 1.5, z * 2)), 'skin', { sides: 15, bump: (a, y) => 1 + .13 * sin(a * 3 + 1 + y * 5) + .08 * sin(a * 7 - y * 9) }));
    s.at([.02, .46, 0], [0, 0, .82], 1, b => b.ball([0, 0, 0], [.305, .205, .205], cut, 'skin', { nu: 18, nv: 13, bump: (x, y, z) => 1 + .10 * x - .05 * y + .04 * sin(z * 9 + x * 11) }));
    s.ball([.185, .735, 0], [.170, .150, .148], cut, 'skin', { nu: 16, nv: 11, bump: hewn(.03) });
    s.tube([[.27, .755, 0], [.15, .815, 0], [.05, .850, 0], [-.015, .890, 0]], t => (.135 - .100 * t) * Math.sqrt(min(1, .12 + 2.6 * t)), (t) => mix(CARVED, 0x74401a, t), 'skin', { sides: 9, steps: 5 });
    s.at([.325, .725, 0], [0, 0, -PI / 2 - .16], [1, 1, .85], k => k.lathe([[.062, -.03], [.052, .03], [.028, .10], [0, .165]], (x, y) => mix(0x7a451d, 0x4c290f, y * 6), 'skin', { sides: 9 }));
    row(3, i => s.at([-.13, .27, 0], [0, (i - 1) * .16, .66], 1, f => f.box([-.21, 0, (i - 1) * .040], [.34, .038, .085], i === 1 ? CARVED : 0x8a4f22, 'skin', { worn: .3 })));
    both(e => {
        s.ball([.255, .765, e * .118], [.033, .033, .020], 0xc98a48, 'skin', { nu: 9, nv: 6 });
        s.ball([.260, .765, e * .130], [.024, .024, .014], eye, 'glass', { nu: 8, nv: 5 });
        // Two rows of feathers on each wing.
        s.at([-.045, .455, e * .175], [e * .10, -e * .12, .80], 1, w => {
            w.ball([.04, 0, 0], [.225, .135, .052], (x, y, z) => mix(cut(x * .3, y * .3, z), 0x6a3a17, .55 * max(0, sin((x * 1.2 - y * .8) * 12))), 'skin', { nu: 14, nv: 10 });
            row(4, i => w.at([-.10 - .012 * i, .075 - .050 * i, e * .012], [0, 0, .05 - .10 * i], 1, q => q.box([-.13, 0, 0], [.30 - .035 * i, .052, .040], i % 2 ? 0x945524 : 0xb2703a, 'skin', { worn: .32 })));
        });
        row(3, i => s.tube([[.07, .265, e * .075], [.125, .262, e * (.05 + .032 * i)], [.165, .225, e * (.04 + .038 * i)]], .017, 0x6d3b17, 'skin', { sides: 5, steps: 4 }));
    });
}

function carvedGoat(s) {
    s.ball([-.04, .445, 0], [.345, .205, .190], cut, 'skin', { nu: 18, nv: 12, bump: (x, y, z) => 1 + .10 * max(0, abs(x) - .3) + .05 * sin(x * 9) * sin(y * 5 + z * 4) });
    s.tube([[.13, .46, 0], [.25, .59, 0], [.33, .75, 0]], [.190, .125], (t, u) => cut(t * .4, u, t), 'skin', { sides: 11, steps: 5, bump: (t, a) => 1 + .04 * cos(a * 5) });
    // Head and beard, looking a little down.
    s.at([.40, .785, 0], [0, 0, -.52], 1.22, h => {
        h.ball([0, 0, 0], [.185, .105, .095], cut, 'skin', { nu: 14, nv: 10, bump: (x, y) => 1 + (x > 0 ? -.13 * x : .10 * -x) + .05 * y });
        h.ball([.150, -.012, 0], [.062, .058, .060], (x, y) => mix(0x8a4f22, CARVED, .5 + y), 'skin', { nu: 10, nv: 7 });
        h.tube([[.175, -.032, .050], [.205, -.036, 0], [.175, -.032, -.050]], .007, 0x46240d, 'skin', { sides: 4, steps: 5 });
        both(e => {
            h.ball([.045, .042, e * .078], [.024, .018, .014], 0x2a150a, 'glass', { nu: 8, nv: 5 });
            h.ball([.205, .012, e * .024], [.010, .008, .008], 0x3a1d0b, 'skin', { nu: 5, nv: 4 });
        });
    });
    both(e => {
        s.at([.305, .840, e * .092], [e * .30, -e * .45, 0], 1.25, q => q.ball([-.02, 0, e * .080], [.045, .028, .100], (x, y) => mix(0x7a431b, CARVED, .5 + y), 'skin', { nu: 9, nv: 7 }));
        s.tube([[.345, .865, e * .055], [.320, .995, e * .085], [.225, 1.055, e * .115], [.115, 1.030, e * .145], [.075, .970, e * .160]], t => .056 * (1 - .72 * t), t => mix(0xc98a48, 0x7c481f, .5 + .5 * sin(t * 48)), 'skin', { sides: 8, steps: 22, bump: t => 1 + .10 * sin(t * 48) });
        for (const [x, k] of [[.155, 1], [-.235, 1.06]]) {
            s.tube([[x + (x > 0 ? -.02 : .03), .46, e * .085], [x + (x > 0 ? 0 : -.035), .27, e * .098], [x, .10, e * .098]], t => k * (.100 - .030 * sin(PI * min(1, t * 1.15)) - .006 * t), (t, u) => cut(x + t * .3, t * .5, u), 'skin', { sides: 9, steps: 7, bump: (t, a) => 1 + .05 * cos(a * 4) });
            s.at([x + .010, .050, e * .098], null, 1, f => both(c => f.box([.008, 0, c * .037], [.185, .100, .070], 0x7a451d, 'skin', { worn: .30 })));
        }
    });
    s.tube([[-.33, .50, 0], [-.42, .585, 0], [-.455, .69, 0]], t => .055 * (1 - .75 * t) + .012 * sin(PI * t), (t) => mix(CARVED, 0x74401a, t), 'skin', { sides: 7, steps: 5 });
}

function carvedShip(s) {
    const beam = t => t < .55 ? .215 + .055 * sin(PI * t / 1.1) : .258 * max(0, 1 - ((t - .55) / .45) ** 1.9), sheer = t => .40 + .10 * max(0, .28 - t) * 2 + .30 * max(0, t - .45) ** 1.5 * 2.2, keel = t => .09 + .10 * max(0, t - .72) * 2.4;
    const along = t => -.53 + 1.10 * t + .10 * max(0, t - .7) * 1.0;
    // `q` from one rim over the keel to the other, `k` a little within for the inside.
    const hull = (q, t, k = 1) => {
        const a = (q - .5) * PI, side = Math.sign(a) * abs(sin(a)) ** .72, down = cos(a) ** .85, top = sheer(t);
        return [along(t) + .24 * (1 - down) * max(0, t - .5) ** 1.5 * 2, top - (top - keel(t)) * down * k, beam(t) * side * (k < 1 ? .90 : 1)];
    };
    const planks = (x, y, z, u) => { const q = abs(u - .5) * 2, at = q * 5 % 1; return mix(at < .14 ? 0x5c3114 : tone(CARVED, .82 + .25 * wave(x, q * 4, 1)).getHex(), 0xd6984f, q > .93 ? .5 : 0); };
    s.sheet((u, v) => hull(u, v), 22, 14, planks, 'wood', { flip: true });
    s.sheet((u, v) => hull(u, v, .62), 10, 10, (x, y, z, u) => mix(0x7b451d, 0xb5753a, .5 + .5 * sin(z * 60)), 'wood');
    // The flat stern, the rims and the stem.
    s.at([-.53, 0, 0], [0, -PI / 2, 0], 1, b => b.plate(row2(13, i => { const p = hull(i, 0); return [p[2], p[1]]; }), .035, (x, y) => tone(CARVED, .75 + .2 * sin(y * 60)), 'wood'));
    const stem = [];
    for (const e of [0, 1]) s.tube(row2(9, t => { const p = hull(e, t); return [p[0], p[1] + .008, p[2]]; }), .020, 0xbd7d3e, 'wood', { sides: 6, steps: 12 });
    s.tube([[-.53, .468, -.20], [-.53, .468, .20]], .020, 0xbd7d3e, 'wood', { sides: 6, steps: 2 });
    for (let i = 0; i < 6; i++) { const p = hull(.5 + .1 * i, 1); stem.push([p[0] - .01, p[1] + (i === 5 ? .05 : 0), 0]); }
    s.tube([[.36, .10, 0], ...stem], .026, 0x8a5022, 'wood', { sides: 7, steps: 9 });
    s.box([-.36, .375, 0], [.16, .08, .30], 0x8f5526, 'wood');
    // Waves cut from the same piece carry it.
    const crest = a => .165 + .042 * sin(a * 9);
    s.at([0, 0, 0], null, [1, 1, .58], b => b.sheet((u, v) => {
        const a = u % 1 * TAU, [r, y] = [[0, 0], [.47, 0], [.555, .035], [.585, crest(a) * .75], [.560, crest(a)], [.44, .115], [0, .13]][Math.round(v * 6)];
        return [r * sin(a), y, r * cos(a)];
    }, 54, 6, (x, y, z) => mix(0x7a441b, 0xc98843, y * 7 + .25 * sin(Math.atan2(x, z) * 18)), 'wood'));
    s.box([.02, .27, 0], [.12, .08, .12], 0x8a5022, 'wood');
    s.tube([[.02, .22, 0], [.02, 1.16, 0]], [.034, .026], 0x9a5c28, 'wood', { sides: 8, steps: 3 });
    s.ball([.02, 1.19, 0], .048, 0xb5733a, 'wood', { nu: 10, nv: 7 });
    // The yard is braced round: so the sail is seen from the side too.
    const brace = -.72, braced = (x, y, z) => [.02 + x * cos(brace) + z * sin(brace), y, z * cos(brace) - x * sin(brace)];
    s.tube([braced(.030, 1.02, -.34), braced(.030, 1.02, .34)], .024, 0xa2642e, 'wood', { sides: 7, steps: 3 });
    lash(s, [.03, 1.02, 0], [0, 0, 1], .036, 3, .012, CORD);
    // The sail is full of wind.
    const cloth = back => (u, v) => { const y = 1.0 - .52 * v, full = sin(PI * min(1, .08 + v * .92)) * (1 - .55 * (2 * u - 1) ** 2); return braced(.055 + .17 * full - back + .010 * sin(u * 20) * v, y - .035 * sin(PI * u) * v, (u - .5) * (.55 + .05 * v)); };
    const linen = (x, y, z, u, v) => mix(0xdcb872, 0xffe3a6, .55 + .4 * sin(u * 17 + v * 3) * sin(v * 9));
    s.sheet(cloth(0), 10, 9, linen, 'cloth', { flip: true });
    s.sheet(cloth(.014), 10, 9, linen, 'cloth');
    both(e => {
        const rim = t => { const p = hull(e > 0 ? 1 : 0, t); return [p[0], p[1] + .02, p[2]]; };
        const end = braced(.030, 1.02, e * .30);
        for (const [a, b] of [[end, rim(e > 0 ? .06 : .36)], [end, rim(e > 0 ? .42 : .86)], [[.02, 1.12, 0], end]]) s.tube([a, b], .010, 0xa9793f, 'straw', { sides: 5, steps: 1 });
        lash(s, end, [sin(brace), 0, cos(brace)], .026, 2, .010, CORD);
    });
}

function starChart(s) {
    // Rolled up a little at its corners, scorched along its torn edge.
    const roll = .052, start = .755, place = q => .5 * sin((q - .5) * PI * .90) / sin(PI * .45);
    const lie = (x, z) => {
        const torn = 1 - .020 * (.5 + .5 * sin((x + z) * 31)) * (max(abs(x), abs(z)) > .47 ? 1 : 0), over = max(0, (abs(x) + abs(z) - start) / Math.SQRT2);
        const a = min(4.2, over / roll), off = over - roll * sin(a), k = off / Math.SQRT2, up = .022 + .030 * (x * x + z * z) + .010 * sin(x * 5 + 1) * sin(z * 6);
        return [(x - Math.sign(x) * k) * torn, up + roll * (1 - cos(a)), (z - Math.sign(z) * k) * torn];
    };
    const paper = (x, z, dark) => { const e = max(abs(x), abs(z)) * 2, c = max(0, abs(x) + abs(z) - .62) * 1.6; return mix(mix(0xf1d9a0, 0xdcb774, wave(x * .9, z * .8, x + z) * .8 + dark), 0x8a4a18, max(0, e - .86 + .04 * sin((x - z) * 27)) * 6 + c * c * 1.5); };
    s.sheet((u, v) => lie(place(u), place(v)), 24, 24, (x, y, z, u, v) => paper(place(u), place(v), 0), 'cloth', { flip: true });
    s.sheet((u, v) => { const p = lie(place(u), place(v)); return [p[0], p[1] - .010, p[2]]; }, 16, 16, (x, y, z, u, v) => paper(place(u), place(v), .5), 'cloth');
    if (s.rough > 1) return;
    // Six pictures of the sky: the stars, and the lines he drew between them.
    const ink = 0x4a2810, at = ([x, z]) => { const p = lie(x, z); return [p[0], p[1] + .006, p[2]]; };
    for (const [line, big = .030] of [
        [[[-.12, .06], [-.03, 0], [.06, -.10], [.13, -.01], [.20, -.03]], .040], [[[.14, .30], [.22, .24], [.33, .26], [.30, .36], [.18, .38], [.14, .30]]],
        [[[.24, -.33], [.30, -.24], [.38, -.33], [.24, -.33]]], [[[-.38, -.22], [-.33, -.31], [-.22, -.35], [-.21, -.28], [-.33, -.24]]],
        [[[-.26, -.12], [-.20, -.08], [-.16, -.16], [-.26, -.12]]], [[[-.36, .20], [-.28, .26], [-.22, .20], [-.13, .27]]],
    ]) {
        line.forEach((p, i) => { if (i) s.tube([at(line[i - 1]), at(p)], .0065, ink, 'cloth', { sides: 4, steps: 1, cap: false }); });
        for (const p of line) s.at(at(p), [-PI / 2, 0, p[0] * 9], 1, q => q.plate(row2(9, t => { const a = t * TAU, r = Math.round(t * 8) % 2 ? big * .36 : big; return [r * sin(a), r * cos(a)]; }).slice(0, -1), .008, 0x7a3f10, 'cloth'));
    }
    for (const [x, z] of [[-.04, -.32], [.03, -.36], [.07, -.29], [-.02, -.25], [-.34, .04], [-.30, .08], [.02, .22], [.28, .08], [.36, -.10], [-.08, .38]]) s.ball(at([x, z]), [.011, .004, .011], ink, 'cloth', { nu: 5, nv: 3 });
}

/** The surface of a stew, thick and shining, with darker pools in it. */
const stew = (s, r, y, dark, light) => heap(s, r, (x, z) => y + .012 * sin(x * 23 + 1) * sin(z * 21) + .018 * (1 - (hypot(x, z) / r) ** 2), (x, y, z) => mix(dark, light, wave(x * 2.4, 1, z * 2.4)), 'skin', 24, 7);

function seafoodPot(s) {
    s.lathe([[0, 0], [.30, 0], [.37, .03], [.475, .14], [.51, .27], [.485, .38], [.435, .445], [.425, .475], [.455, .505], [.475, .53], [.465, .56], [.435, .57], [.405, .555], [.395, .51], [.39, .46]], fired(CLAY), 'skin', { sides: 30 });
    both(e => s.tube([[e * .43, .47, -.10], [e * .56, .475, -.085], [e * .605, .465, 0], [e * .56, .475, .085], [e * .43, .47, .10]], .037, mix(CLAY, 0xd8814e, .2), 'skin', { sides: 8, steps: 12 }));
    stew(s, .405, .500, 0x9c2408, 0xe2571a);
    // A crab's claw over the rim.
    s.at([.10, .585, -.10], [.15, .38, .14], 1, c => {
        const shell = (x, y, z) => mix(0xcf3d12, 0xf07a34, .5 + .5 * y + .2 * sin(x * 14 + z * 9));
        c.ball([-.12, -.012, 0], [.105, .068, .075], shell, 'shell', { nu: 11, nv: 8 });
        c.ball([.055, .010, 0], [.135, .080, .100], shell, 'shell', { nu: 13, nv: 9 });
        for (const [z, bend, r] of [[-.045, -.045, .050], [.050, .055, .038]]) c.tube([[.12, .015, z], [.24, .030, z + bend], [.34, .025, z + bend * .9], [.42, .012, z * .35]], t => r * (1 - .80 * t), t => t > .68 ? 0xf6e2c4 : mix(0xe4581f, 0xc93b12, t), 'shell', { sides: 8, steps: 8 });
    });
    const clam = (at, turn) => s.at(at, turn, 1, c => {
        const bands = (x, y, z) => mix(0xcdb797, 0x7d6448, .5 + .5 * sin(hypot(x + .5, z) * 24));
        c.ball([0, .010, 0], [.105, .040, .080], bands, 'shell', { nu: 12, nv: 7 });
        c.at([-.015, .055, -.055], [-.80, 0, 0], 1, q => { q.ball([0, .010, 0], [.105, .030, .080], bands, 'shell', { nu: 12, nv: 7 }); q.ball([0, -.010, .006], [.090, .024, .066], 0xf3e6d0, 'shell', { nu: 11, nv: 6 }); });
        c.ball([0, .046, .008], [.055, .022, .038], 0xe3a24f, 'skin', { nu: 8, nv: 5 });
    });
    clam([-.24, .535, -.08], [.10, .5, 0]);
    clam([-.21, .530, .16], [.18, -.4, .05]);
    s.at([.055, .545, .19], [.10, .65, .08], 1, m => {
        m.ball([0, 0, 0], [.105, .036, .055], (x, y, z) => abs(y) < .14 ? 0xb7a68e : mix(0x20242e, 0x4a5566, .4 + .3 * sin(x * 16)), 'shell', { nu: 13, nv: 8, bump: (x) => 1 - .14 * x });
    });
    s.ball([.255, .530, .11], [.072, .058, .066], 0xe6b04e, 'skin', { nu: 10, nv: 7 });
    for (const [x, z, a] of [[-.02, .31, .3], [-.05, -.30, 1.4]]) s.at([x, .528, z], [0, a, PI / 2], 1, c => c.tube([[0, -.045, 0], [0, .045, 0]], .032, 0xe8701c, 'skin', { sides: 8, steps: 1 }));
    for (const [x, z] of [[.20, .24], [-.10, .06], [-.13, -.24]]) s.ball([x, .522, z], [.045, .028, .038], 0xb81f0e, 'glass', { nu: 7, nv: 5 });
    bits(s, [[-.06, .16, .4], [-.03, .13, 2.4], [.14, .30, 1], [.17, .06, 4], [-.30, .05, 5], [.02, -.25, 3], [.19, .28, 5.5]], .075, .545);
}

function mushroomOmelette(s) {
    const PLATE = 0x8a4220;
    s.lathe([[0, 0], [.34, 0], [.46, .035], [.555, .095], [.570, .125], [.555, .145], [.525, .138], [.46, .090], [.36, .068], [0, .062]], (x, y, z) => mix(tone(PLATE, .62), mix(PLATE, 0xb7653a, wave(x * .4, y, z * .4)), .3 + 5 * y), 'wood', { sides: 30 });
    // Folded over, pointed at both ends, browned on top.
    const top = (x, z) => .30 * Math.sqrt(max(0, 1 - (x / .50) ** 2 - (z / .27) ** 2));
    s.at([0, .072, 0], [0, .45, 0], 1, o => {
        o.sheet((u, v) => {
            const a = u % 1 * TAU, b = v * PI / 2, q = sin(b), x = .50 * q * sin(a), z = .275 * q * cos(a) * (1 - .22 * sin(a) ** 4);
            return v === 0 ? [0, .245, 0] : [x, .245 * cos(b) ** .8 + .010 * sin(x * 21 + z * 9) * q + (z > 0 && v > .9 ? .012 : 0), z + .012 * sin(x * 14)];
        }, 30, 9, (x, y, z) => mix(mix(0xf3a01c, 0xffc849, .5 + .5 * sin(x * 13 + 2 * sin(z * 15))), 0xc05f12, .75 * max(0, sin(x * 9 + 1) * sin(z * 17 + x * 6 + 2)) + max(0, .06 - y) * 5), 'skin', { flip: true });
        o.tube(row2(9, t => { const x = .43 * (2 * t - 1); return [x, .045, .262 * Math.sqrt(1 - (x / .50) ** 2) + .006]; }), t => .034 * sin(PI * min(1, .12 + t * .8)) + .006, 0xe8941a, 'skin', { sides: 6, steps: 12 });
        // Slices of mushroom, cut through cap and stem.
        for (const [x, z, a, k] of [[-.055, .055, .35, 1], [.095, -.035, -.35, .88]]) o.at([x, .262 - (x > 0 ? .008 : 0), z], [-PI / 2 + .30, 0, a], k, m => {
            const line = smooth([[-.135, .015], [-.115, .085], [-.045, .135], [.045, .135], [.115, .085], [.135, .015], [.100, -.020], [.048, .008], [.040, -.050], [.050, -.120], [-.050, -.120], [-.040, -.050], [-.048, .008], [-.100, -.020]], 28, true);
            m.plate(line, .045, 0xa5713f, 'skin', { bevel: .1 });
            m.at([0, .002, .010], null, [.86, .88, 1], q => q.plate(line, .034, (x, y) => mix(0xf7e8c6, 0xd9b98a, max(0, 1 - hypot(x, y - .02) * 14) + (abs(y - .008) < .03 && abs(x) > .05 ? .8 : 0)), 'skin', { bevel: .1 }));
        });
        for (const [x, z] of [[-.23, .06], [-.19, .11], [-.21, -.02], [.05, .14], [.12, .10], [.20, .05], [.24, -.02], [-.02, -.11], [.17, -.10], [-.10, -.09], [.02, .17]]) bits(o, [[x, z, x * 31 + z * 17]], .056, .83 * top(x, z) + .006);
    });
    bits(s, [[.33, .27, 1], [.28, .33, 3], [.39, .20, 5], [.40, .10, 2]], .05, .085);
}

function snakeStew(s) {
    s.lathe([[0, 0], [.27, 0], [.285, .035], [.30, .055], [.42, .17], [.495, .31], [.525, .44], [.520, .47], [.490, .478], [.462, .465], [.450, .42]], fired(0x9c4119), 'skin', { sides: 30 });
    stew(s, .462, .425, 0x5a1c0c, 0xa8431a);
    for (const [x, z, k, a] of [[-.22, -.13, 1, 0], [.19, -.20, 1.02, 1], [-.24, .15, 1.05, 2], [-.03, .28, 1, 3]]) s.at([x, .445, z], [.1, a, .1], k, p => p.ball([0, 0, 0], [.118, .082, .100], (x, y, z) => mix(0xf2be55, 0xc37a22, .55 * wave(x * 1.4, y, z * 1.6) + max(0, -.1 - y)), 'skin', { nu: 12, nv: 8, bump: (x, y, z) => 1 + .06 * sin(x * 5 + a) * cos(z * 6) }));
    // A bend of the snake in its skin, the cut end pale.
    const path = [[.10, .47, -.20], [.02, .515, -.10], [.005, .53, .04], [.09, .53, .155], [.22, .515, .165], [.32, .47, .08]];
    s.tube(path, t => .020 + .062 * sin(PI * min(1, t * .80)), (t, u) => mix(mix(0x9a7844, 0xd9bf88, max(0, cos(u * TAU + 2) * 2 - 1)), 0x4a3014, max(0, 1.2 * sin(t * 40 + 2.2 * cos(u * TAU * 2)) - .2)), 'shell', { sides: 14, steps: 30 });
    for (const [x, z, c] of [[.10, -.31, 0], [-.08, -.27, 0], [.33, -.10, 0], [-.33, .02, 0], [.22, .27, 0], [-.08, .06, 0], [.33, .16, 1], [-.12, -.02, 1], [.05, -.25, 1], [.10, .26, 1], [-.36, -.09, 1]]) {
        const k = c ? .026 : .058; s.ball([x, .443, z], [k * 1.25, k * .62, k], c ? 0xc8200f : 0x7b3516, c ? 'glass' : 'stone', { nu: 7, nv: 5, bump: (x, y, z) => 1 + .12 * sin(x * 6 + z * 7) });
    }
    bits(s, [[-.10, .16, 1], [.10, -.12, 2], [.24, .22, 4], [-.28, -.01, 5], [.0, -.33, .5], [-.16, .30, 3]], .062, .458);
}

export const nova = { blindFish, saltBowl, saltedFish, saltedMeat, honey, wax, honeyTea, goatCheese, guano, carvedBird, carvedGoat, carvedShip, starChart, seafoodPot, mushroomOmelette, snakeStew };

/**
 * The kit has no such models: a plain box of the size of each, for its size on the ground (items.js) and for the
 * finger that touches it (live.js).
 */
export const room = {
    blindFish: [.90, .40, .57], saltBowl: [.80, .47, .80], saltedFish: [.89, .25, .27], saltedMeat: [.85, .29, .32],
    honey: [.79, .85, .72], wax: [.67, .51, .40], honeyTea: [.80, .74, .59], goatCheese: [.78, .31, .77],
    guano: [.88, .44, .88], carvedBird: [.74, .74, .48], carvedGoat: [.81, .80, .40], carvedShip: [1.05, .95, .52],
    starChart: [.85, .12, .85], seafoodPot: [.95, .53, .75], mushroomOmelette: [.87, .31, .88], snakeStew: [.85, .50, .85],
};
export const novaModels = () => Object.entries(room).map(([name, [x, y, z]]) => {
    const mesh = new T.Mesh(new T.BoxGeometry(x, y, z).translate(0, y / 2, 0));
    mesh.name = name;
    return mesh;
});
