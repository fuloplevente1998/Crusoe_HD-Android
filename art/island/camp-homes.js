import { mix, smooth, tone } from './sculpt.js';
import { board, both, BRASS, cord, cushion, DARK, embers, IRON, LINEN, lantern, lash, log, OAK, PALE, plain, RED, ROPE, row, star, stone, TEAL, WOOD } from './carpentry.js';

// Tents, huts, beds and fires, in the true size and place of the camp.
const TAU = Math.PI * 2, { sin, cos, abs, max, min, PI } = Math;

function bedroll(s, at, half, r, colour) {
    s.at(at, null, 1, b => {
        b.tube([[-half, 0, 0], [half, 0, 0]], r, (t, u) => mix(colour, tone(colour, .72), .5 + .5 * sin(u * TAU * 3)), 'cloth', { sides: 14, steps: 4 });
        both(e => {
            b.at([e * (half + .006), 0, 0], [0, 0, -e * PI / 2], 1, c => c.lathe([[r * .96, 0], [r * .70, .014], [r * .50, .002], [r * .28, .014], [0, .006]], (x, y, z, u, v) => Math.round(v * 4) % 2 ? tone(colour, 1.25) : LINEN, 'cloth', { sides: 14 }));
            b.at([e * half * .58, 0, 0], [0, 0, PI / 2], 1, c => { c.lathe([[r, -.030], [r * 1.09, -.022], [r * 1.09, .022], [r, .030]], 0x8a4f2c, 'leather', { sides: 16 }); });
            b.box([e * half * .58, r * .55, r * .94], [.07, .06, .02], BRASS, 'brass');
        });
    });
}

function tent(s) {
    row(8, i => board(s, [-.80 + i * .228, .045, 0], [.215, .07, 1.84 - .05 * (i % 3)], 0xa56a3c));
    // Canvas over the ridge: a hem that scallops between the pegs.
    const point = (u, side, t) => {
        const q = 2 * u - 1, sag = (1 - q * q) * .085, fold = .020 * sin(u * TAU * 5.5) * t * t;
        return [side * (1.09 * t - (.10 + .02 * cos(u * TAU * 4)) * sin(PI * t) + fold), 1.86 - 1.70 * t - sag * (1 - .35 * t) + .035 * t ** 6 * cos(u * TAU * 4), q * 1.03];
    };
    s.sheet((u, v) => point(u, v < .5 ? -1 : 1, abs(2 * v - 1)), 32, 26, (x, y, z, u, v) => {
        const t = abs(2 * v - 1);
        if (t > .90) return TEAL;
        const seam = abs((u * 6) % 1 - .5);
        return mix(mix(0xfff3d4, 0xe6cf9f, t * .8), 0xb98f5a, seam > .46 ? .55 : .10 * (.5 + .5 * sin(u * 23)));
    }, 'cloth');
    s.sheet((u, v) => { const [x, y] = point(.03, 1, 1 - v); return [(2 * u - 1) * x * .98, y, -.985 - .03 * sin(PI * v) * cos((u - .5) * PI)]; }, 8, 8, (x, y) => mix(0x8a6a48, 0xd9bd8c, y * .5), 'cloth');
    both(e => {
        // Entrance flaps gathered at the tie, then falling open.
        s.sheet((u, v) => {
            const [x, y] = point(.985, 1, v), w = v < .62 ? .06 + .42 * sin(PI * (v / .62) ** 1.2) ** .9 * (1 - .2 * v) : .06 + .26 * ((v - .62) / .38) ** .8;
            return [e * max(.012, x - w * min(1, v * 5) * u), y, 1.03 + .06 * u + .032 * sin(u * PI * 5 + v * 2) * min(1, v * 3)];
        }, 15, 16, (x, y, z, u, v) => v > .955 ? TEAL : mix(0xfff0cc, 0xcfa973, .35 * u + .25 * (.5 + .5 * sin(u * PI * 5))), 'cloth', { flip: e < 0 });
        s.at([e * .60, .80, 1.10], [0, 0, e * .32], [1, 1, .8], c => c.coil(.085, .018, 2, ROPE));
        for (const z of [-1.03, 1.03]) {
            log(s, [e * 1.05, .02, z], [-e * .15, 2.09, z + e * .045], .066, WOOD, { top: .046, steps: 4, sides: 9 });
            log(s, [e * 1.16, 0, z], [e * 1.23, .28, z], .040, DARK, { sides: 7, steps: 1 });
            cord(s, [[e * .60, .84, z], [e * 1.20, .20, z]], .016);
            lash(s, [e * 1.195, .19, z], [.2, 1, 0], .040, 2, .014);
        }
        for (const z of [-.35, 0, .35]) {
            log(s, [e * 1.09, .02, z], [e * 1.20, .27, z], .038, DARK, { sides: 7, steps: 1 });
            cord(s, [[e * .86, .47, z], [e * 1.17, .19, z]], .013);
        }
        both(d => stone(s, [e * 1.09, .06, d * .74], [.16, .11, .14], 0x8f8982));
    });
    log(s, [0, 1.87, -1.18], [0, 1.87, 1.18], .058, WOOD, { steps: 4 });
    both(d => lash(s, [0, 1.90, d * 1.04], [0, 0, 1], .088, 4, .020));
    // A sewn patch on the sunny side.
    s.sheet((u, v) => { const [x, y, z] = point(.58 + .15 * u, 1, .42 + .17 * v); return [x + .016, y + .016, z]; }, 5, 5, 0xc98f52, 'cloth', { flip: false });
    row(9, i => { const [x, y, z] = point(.58 + .15 * i / 8, 1, i % 2 ? .42 : .59); s.tube([[x + .024, y + .055, z], [x + .024 + .02, y - .010, z + .012]], .007, LINEN, 'straw', { sides: 4, steps: 1 }); });
    s.box([0, .10, -.10], [1.24, .035, 1.45], (x, y, z) => abs(x) > .56 || abs(z) > .67 ? RED : abs((z * 7 % 1 + 1) % 1 - .5) < .14 ? TEAL : 0xdcbb84, 'cloth');
    bedroll(s, [0, .215, .42], .43, .105, 0x3b8f86);
    cushion(s, [-.02, .20, -.62], [.62, .17, .34], 0xe9d3a4);
    cord(s, [[0, 1.86, 1.16], [0, 1.68, 1.21]], .010);
    lantern(s, [0, 1.42, 1.21]);
}

function shelter(s) {
    both(e => both(d => {
        log(s, [e * .97, 0, d * .80], [e * .88, 1.18, d * .74], .072, WOOD, { top: .055, steps: 3 });
        lash(s, [e * .89, 1.06, d * .745], [0, 1, 0], .060, 3);
        log(s, [e * .92, .62, d * .76], [e * .42, 1.40, d * .78], .036, OAK, { sides: 8, steps: 1 });
    }));
    log(s, [0, 1.84, -.93], [0, 1.84, .93], .060, WOOD, { steps: 4 });
    both(e => {
        log(s, [e * .90, 1.10, -.88], [e * .90, 1.10, .88], .050, DARK, { steps: 3, sides: 8 });
        row(5, i => log(s, [0, 1.86, -.80 + i * .40], [e * 1.13, .98, -.80 + i * .40], .034, OAK, { sides: 7, steps: 1 }));
        // Thatch: a combed layer, then overlapping folded palm leaves.
        s.sheet((u, v) => { const x = v * 1.10, z = (2 * u - 1) * .89, l = .025 * sin(u * 57 + v * 9) + .02 * sin(v * 31); return [e * x, 1.93 - x * .80 + l + (v < .1 ? 0 : .02), z]; }, 34, 8, (x, y, z, u, v) => mix(0xc58d42, 0x8a602a, .5 + .5 * sin(u * 71 + v * 13)), 'straw', { flip: e < 0 });
        row(6, r => row(9 + r % 2, (j, q) => {
            const x = .02 + r * .180, z = -.84 + 1.68 * q, w = sin(j * 17 + r * 5 + e);
            s.leaf([e * x, 1.985 - x * .80, z], [e, -.72 + .06 * w, .10 * w], .47 + .06 * w, .115, [0xe4a44c, 0xb9803a, 0xf0ba62, 0xcd9345, 0xd79b40][(j * 3 + r + (e > 0 ? 2 : 0)) % 5], { droop: .10, fold: .5, steps: 3, kind: 'straw', shape: t => min(1, .55 + 1.4 * t) * (1 - t ** 3) ** .7 });
        }));
        // Canvas side, laced to the frame.
        s.sheet((u, v) => [e * (.93 - .05 * v + .022 * sin(u * 21) * (1 - v * .5)), .06 + 1.02 * v, -.76 + .98 * u], 20, 6, (x, y, z, u, v) => mix(LINEN, 0xc9a870, .3 * (.5 + .5 * sin(u * 21)) + (v < .1 ? .5 : 0)), 'cloth', { flip: e > 0 });
        row(5, i => cord(s, [[e * .885, 1.05, -.72 + i * .22], [e * .955, 1.10, -.70 + i * .22], [e * .90, 1.15, -.68 + i * .22]], .010));
    });
    s.tube([[0, 1.985, -.93], [0, 2.00, 0], [0, 1.985, .93]], t => .075 + .008 * sin(t * 60), (t, u) => mix(0xd99d49, 0x9a6b32, .5 + .5 * sin(u * 40)), 'straw', { sides: 10, steps: 12 });
    for (const z of [-.75, -.25, .25, .75]) lash(s, [0, 1.99, z], [0, 0, 1], .080, 2, .016, 0x9a6a3a);
    s.sheet((u, v) => [(2 * u - 1) * .90 * min(1, (1 - v) * 1.55 + .03), .06 + 1.72 * v, -.80 - .02 * sin(u * 25)], 20, 8, (x, y, z, u) => mix(0xb9834a, 0x7d532a, .5 + .5 * sin(u * 50)), 'straw');
    row(9, i => board(s, [-.68 + i * .17, .10, -.08], [.155, .055, 1.34], 0xb07a45));
    both(d => log(s, [-.78, .045, -.08 + d * .52], [.78, .045, -.08 + d * .52], .045, DARK, { sides: 7, steps: 1 }));
    s.box([.10, .145, -.18], [.98, .035, 1.02], (x, y, z) => abs(z) > .44 ? RED : abs((z * 6 % 1 + 1) % 1 - .5) < .13 ? TEAL : 0xe6cfa0, 'cloth');
    bedroll(s, [.02, .27, .30], .43, .120, 0xa8492f);
    s.at([-.62, .13, .42], null, 1, g => { g.lathe([[0, 0], [.10, .01], [.14, .09], [.11, .18], [.055, .22], [.06, .30], [.045, .32], [0, .32]], 0xc98a3c, 'shell', { sides: 16 }); g.at([0, .22, 0], null, 1, c => c.coil(.056, .010, 2, ROPE)); });
}

// The hut that he goes into: he fits through its door, and its walls stand where the game stops
// him (HutWalls.java). Half the length of its walls, their front face, the eaves' height at the wall.
export const HOUSE = { x: 1.33, z: 1.25, front: 1.38, end: 1.48, door: { half: .46, high: 1.86 } };
function cabin(s) {
    const { x: X, z: Z, end, door } = HOUSE, r = .130, step = .235, top = 3.17, fall = .725, face = Z + .13;
    const tones = [0xb87844, 0xa4683a, 0xc4874f];
    // The lowest logs lie half in the sand, on flat stones, also where the ground falls away.
    row(10, n => {
        const i = n - 1, y = .11 + step * i, c = tones[n % 3], z = Z, open = i >= 0 && i < 8;
        both(e => {
            log(s, [e * X, y, -end + .08], [e * X, y, end - .08], r, tone(c, .90), { sides: 9 });
            if (open) log(s, [e * (door.half + .03), y + step / 2, z], [e * end, y + step / 2, z], r * .95, c, { sides: 9, steps: 1 });
        });
        log(s, [-end, y + step / 2, -z], [end, y + step / 2, -z], r * .95, c, { sides: 9 });
        if (!open) log(s, [-end, y + step / 2, z], [end, y + step / 2, z], r * .95, c, { sides: 9 });
    });
    both(e => both(d => stone(s, [e * X, -.06, d * Z], [.25, .13, .23], 0x9a938a, [12, 6])));
    row(3, i => both(d => { const y = 2.107 + step * (i + 1), w = (top - y - .16) / fall; log(s, [-w, y, d * Z], [w, y, d * Z], .124, 0xa4683a, { sides: 8, steps: 1, ends: false }); }));
    // Split shakes, thicker at the foot, in broken courses.
    const eave = 1.62, over = 1.46;
    both(e => {
        s.sheet((u, v) => [e * eave * v, top - fall * eave * v, (2 * u - 1) * over], 1, 1, DARK, 'wood', { flip: e < 0 });
        row(7, k => row(10 + k % 2, j => {
            const n = 10 + k % 2, w = 2 * (over + .02) / n, wave = sin(j * 7 + k * 11 + e * 3), x = k * .222 + .15;
            s.at([e * x, top + .075 - fall * x + .012 * wave, -over - .02 + w * (j + .5)], [-PI / 2, 0, 0], 1, p => p.at([0, 0, 0], [0, e * .627, 0], 1, t => {
                t.plate([[-.19, -w * .475], [.19 + .02 * wave, -w * .475], [.19 + .02 * wave, w * .475], [-.19, w * .475]], .042, tone([0x9a5630, 0xb57440, 0x87492a, 0xc48a55][(j + k * 3) % 4], .95 + .1 * wave), 'wood', { bevel: .25 });
            }));
        }));
        for (const side of [-1, 1]) log(s, [0, top - .03, e * over], [side * (eave - .03), top - .03 - fall * (eave - .03), e * over], .055, DARK, { sides: 7, steps: 1 });
    });
    log(s, [0, top + .045, -over - .06], [0, top + .045, over + .06], .080, DARK, { steps: 3 });
    // The door, as high as he and a hand more, with iron straps and a ring.
    row(5, i => board(s, [(i - 2) * .184, .06 + door.high / 2, Z - .035], [.176, door.high - .08, .060], 0x7a4a2a, [0, 0, 0]));
    for (const y of [.42, .98, 1.54]) s.box([-.05, y, Z + .004], [.80, .065, .018], IRON, 'iron');
    s.at([.34, .98, Z + .020], [PI / 2, 0, 0], 1, q => q.coil(.046, .011, 1.1, BRASS, 'brass', { rise: 0 }));
    both(e => board(s, [e * (door.half + .065), .96, Z + .070], [.125, 1.94, .12], OAK, [0, 0, 0]));
    board(s, [0, door.high + .085, Z + .078], [1.34, .14, .14], OAK, [0, 0, 0]);
    // Lit windows between open shutters, in the walls where the room has them (hut-plan.js).
    const window = q => {
        q.box([0, 0, 0], [.32, .38, .02], 0xffc968, 'glass');
        for (const [x, y, w, h] of [[0, .205, .40, .045], [0, -.205, .40, .055], [-.18, 0, .045, .44], [.18, 0, .045, .44], [0, 0, .024, .38], [0, 0, .33, .024]]) q.box([x, y, .020], [w, h, .045], OAK, 'wood');
        both(e => board(q, [e * .270, 0, .045], [.15, .42, .03], TEAL, [0, e * .5, 0]));
    };
    for (const [x, z, turn] of [[.95, face - .02, 0], [-.95, face - .02, 0], [-.38, .02 - face, PI], [X + .11, 0, PI / 2], [-X - .11, 0, -PI / 2]].slice(0, s.rough > 1 ? 1 : 5)) s.at([x, 1.20, z], [0, turn, 0], 1.14, q => plain(q, window));
    // Name board with a compass, a lantern, steps and firewood.
    s.at([0, 2.27, face + .015], null, 1.12, b => { b.box([0, 0, 0], [.66, .32, .05], TEAL, 'wood', { worn: .3 }); b.at([0, 0, .034], null, 1, c => star(c, .135)); });
    s.tube([[-.60, 1.95, face - .03], [-.60, 1.98, face + .15]], .013, IRON, 'iron', { sides: 5, steps: 1 });
    lantern(s, [-.60, 1.69, face + .13], .95);
    stone(s, [0, .01, face + .12], [.50, .060, .20], 0x9a938a, [16, 7]);
    row(6, i => { const n = i < 3 ? i : i - 3, y = i < 3 ? .06 : .165, x = -1.32 + n * .125 + (i < 3 ? 0 : .06); log(s, [x, y, face], [x, y, face + .25], .058, 0x8a5a36, { sides: 8, steps: 1 }); });
}

export const bed = width => s => {
    const w = width, double = w > 1.5, m = w - .12;
    both(e => {
        for (const [z, h] of [[-.90, .82], [.90, .56]]) {
            s.at([e * w * .465, 0, z], null, 1, p => p.lathe([[.060, 0], [.072, .04], [.066, .10], [.070, h * .5], [.058, h * .58], [.074, h * .66], [.062, h * .92], [.045, h * .96]], (x, y) => mix(DARK, WOOD, .5 + .5 * sin(y * 13)), 'wood', { sides: 14 }));
            s.ball([e * w * .465, h + .035, z], .074, OAK, 'wood', { nu: 14, nv: 10 });
            lash(s, [e * w * .465, .40, z], [0, 1, 0], .070, 3, .016);
        }
        board(s, [e * w * .465, .42, 0], [.085, .20, 1.72], WOOD, [0, 0, 0]);
    });
    board(s, [0, .42, .90], [w * .88, .19, .08], OAK, [0, 0, 0]);
    // Headboard under a gentle arch.
    s.at([0, 0, -.90], null, 1, h => h.plate([[-w * .44, .42], [w * .44, .42], ...smooth([[w * .44, .70], [w * .22, .82], [0, double ? .98 : .88], [-w * .22, .82], [-w * .44, .70]], 13)], .070, (x, y) => mix(WOOD, OAK, y - .3), 'wood', { bevel: .3 }));
    s.at([0, .72, -.855], null, 1, h => star(h, .085));
    cushion(s, [0, .555, 0], [m, .25, 1.70], (x, y, z) => mix(LINEN, 0xd9c090, .3 + .3 * sin(x * 60)), 'cloth', { power: 9, nu: 36, nv: 9 });
    for (const x of double ? [-.43, .43] : [0]) {
        cushion(s, [x, .745, -.57], [double ? .74 : .80, .21, .42], (a, y, b) => mix(0xfffaf0, 0xbfe0dc, .35 + .25 * sin(a * 11) * sin(b * 13)), 'cloth', { power: 3.4, turn: [-.10, x * .12, 0], bump: (a, b) => -.018 * (a * a * b * b) });
        cord(s, smooth([[x - .33, .705, -.352], [x, .725, -.340], [x + .33, .705, -.352]], 5), .011, 0xd9a24a);
    }
    // Blanket: over the side rails in folds, with woven bands.
    const bands = [LINEN, RED, LINEN, TEAL, LINEN, 0xe0b35a, LINEN, RED, LINEN];
    const reach = m / 2 + .035, drop = .33, whole = 2 * (reach + drop);
    s.sheet((u, v) => {
        const q = (u - .5) * whole, over = abs(q) - reach, z = -.20 + 1.03 * v, fold = sin(v * 26 + (q > 0 ? 1 : 0));
        if (over <= 0) return [q, .700 + .012 * sin(q * 7 + v * 5) + (abs(q) > reach - .06 ? -.010 : 0) + .016 * (v < .08 ? 1 : 0), z];
        return [Math.sign(q) * (reach + .018 + .030 * over / drop + .026 * fold * over / drop), .690 - over, z];
    }, 30, 34, (x, y, z, u, v) => { const k = min(8, Math.floor(v * 9)); return y < .39 ? TEAL : bands[k]; }, 'cloth', { flip: true });
    both(e => row(12, i => { const v = (i + .5) / 12, f = sin(v * 26 + (e > 0 ? 1 : 0)), x = e * (reach + .048 + .026 * f), z = -.20 + 1.03 * v; s.tube([[x, .37, z], [x + e * .008, .29, z]], t => .011 + .010 * t, 0xe0b35a, 'straw', { sides: 5, steps: 2 }); }));
    s.at([0, 0, .60], null, 1, q => bedroll(q, [0, .815, 0], w * .36, .110, 0x2f8c84));
    if (double) cushion(s, [.36, .755, -.02], [.86, .09, .50], (x, y, z) => abs((z * 6 % 1 + 1) % 1 - .5) < .14 ? LINEN : 0xc2583a, 'cloth', { power: 8, turn: [0, .06, 0] });
};

function hammock(s) {
    both(e => {
        log(s, [e * 1.10, 0, 0], [e * 1.13, 1.42, 0], .070, WOOD, { top: .055, steps: 4 });
        both(d => log(s, [e * 1.16, 0, d * .42], [e * 1.10, .86, d * .04], .040, DARK, { sides: 8, steps: 2 }));
        lash(s, [e * 1.10, .84, 0], [0, 1, 0], .070, 3); lash(s, [e * 1.125, 1.27, 0], [0, 1, 0], .062, 5);
        stone(s, [e * 1.10, .03, .16], [.11, .08, .10]);
        row(7, (i, q) => cord(s, [[e * 1.10, 1.27, 0], [e * .80, .99 + .06 * abs(2 * q - 1) ** 2, (q - .5) * .56]], .010));
        log(s, [e * .80, 1.02, -.32], [e * .80, 1.02, .32], .024, OAK, { sides: 7, steps: 1 });
    });
    const cloth = (t, q) => [.80 * t, .645 + .37 * t * t + .20 * q * q * (1 - .75 * t * t), .46 * q * (1 - .32 * t * t)];
    const stripes = [RED, LINEN, 0xe0b35a, LINEN, TEAL, LINEN, 0xe0b35a, LINEN, RED];
    s.sheet((u, v) => { const p = cloth(2 * u - 1, 2 * v - 1); p[1] += .008 * sin(u * 40); return p; }, 28, 18, (x, y, z, u, v) => stripes[min(8, Math.floor(v * 9))], 'cloth', { flip: true });
    both(e => {
        s.tube(Array.from({ length: 13 }, (_, i) => cloth(i / 6 - 1, e)), .022, TEAL, 'cloth', { sides: 7, steps: 24 });
        row(13, i => { const [x, y, z] = cloth((i - 6) / 7, e); cord(s, [[x, y, z], [x, y - .10, z + e * .02]], .010, LINEN); s.tube([[x, y - .09, z + e * .02], [x, y - .17, z + e * .025]], t => .013 + .013 * t, RED, 'straw', { sides: 6, steps: 2 }); });
    });
    cushion(s, [-.52, .845, 0], [.30, .15, .48], (x, y, z) => abs((z * 8 % 1 + 1) % 1 - .5) < .15 ? LINEN : 0xd97a34, 'cloth', { turn: [0, 0, -.42] });
    s.sheet((u, v) => { const t = .20 + .42 * u, q = (2 * v - 1) * .92, p = cloth(t, q); return [p[0], p[1] + .030 + .010 * sin(v * 20), p[2]]; }, 8, 16, (x, y, z, u) => abs(u - .5) > .36 ? LINEN : 0x2f8c84, 'cloth', { flip: true });
}

function hearth(s) {
    embers(s, .47, 20, .09);
    row(12, i => { const a = i / 12 * TAU, k = sin(i * 5); stone(s, [.61 * sin(a), .115, .61 * cos(a)], [.165 + .02 * k, .135 + .02 * sin(i * 3), .150], [0x8d8379, 0xa79684, 0x77716c, 0x9c8a78][i % 4]); });
    row(9, i => { const a = i / 9 * TAU + .3; stone(s, [.72 * sin(a), .025, .72 * cos(a)], [.055, .04, .05], 0x857b72, [7, 5]); });
    row(6, i => {
        const a = i / 6 * TAU + .26, d = [sin(a), cos(a)];
        s.tube([[d[0] * .46, .11, d[1] * .46], [d[0] * .24, .38, d[1] * .24], [d[0] * .04, .65, d[1] * .04]], t => .078 - .022 * t, t => t > .55 ? 0x241c1a : t > .38 ? mix(0x8a3a1c, 0x241c1a, (t - .38) * 6) : 0x7d5232, 'wood', { sides: 9, steps: 8, bump: (t, q) => 1 + .06 * sin(q * 3 + t * 9 + i) });
        s.at([d[0] * .467, .10, d[1] * .467], [0, a, 0], 1, e => e.at([0, 0, 0], [PI / 2 + .87, 0, 0], 1, c => c.lathe([[.072, 0], [.045, .008], [0, .008]], (x, y, z, u, v) => v === .5 ? 0xb98650 : PALE, 'skin', { sides: 9 })));
    });
}

function spit(s) {
    both(e => {
        log(s, [e * .76, 0, 0], [e * .74, 1.02, 0], .062, WOOD, { top: .050, steps: 4 });
        both(d => s.tube(smooth([[e * .74, .82, 0], [e * .74, .95, d * .055], [e * .74, 1.12, d * .10]], 5), t => .042 - .010 * t, WOOD, 'wood', { sides: 8, steps: 5 }));
        lash(s, [e * .745, .80, 0], [0, 1, 0], .055, 4);
        both(d => log(s, [e * (.76 + .10), 0, d * .22], [e * .75, .50, d * .02], .030, DARK, { sides: 7, steps: 1 }));
    });
    s.tube([[-.98, .985, 0], [1.00, .985, 0]], .026, 0x8a99a5, 'iron', { sides: 9, steps: 3 });
    s.tube(smooth([[.98, .985, 0], [1.05, .97, 0], [1.06, .84, 0], [1.06, .82, .05], [1.06, .82, .20]], 12), .022, 0x8a99a5, 'iron', { sides: 7, steps: 14 });
    s.tube([[1.06, .82, .08], [1.06, .82, .21]], .034, RED, 'wood', { sides: 9, steps: 2 });
    // The roast: glazed, tied, with herbs in the scores.
    s.at([0, .955, 0], [0, 0, PI / 2], 1, r => r.lathe([[0, -.40], [.06, -.385], [.115, -.32], [.175, -.18], [.205, 0], [.200, .14], [.150, .28], [.085, .37], [.04, .40], [0, .40]], (x, y, z) => mix(mix(0xb9562a, 0x7a2f18, .5 + .5 * sin(y * 15 + x * 9)), 0xe89a4c, max(0, sin(z * 14 + y * 6)) * .55), 'skin', { sides: 22, bump: (a, y) => 1 + .05 * sin(a * 3 + y * 6) + .03 * sin(a * 5 - y * 11) }));
    for (const x of [-.24, -.08, .08, .24]) s.at([x, .955, 0], [0, 0, PI / 2], 1, c => c.coil(.215 - abs(x) * .30, .009, 1.05, LINEN, 'straw', { rise: 0, wobble: .03, steps: 18 }));
    row(6, i => s.leaf([-.27 + i * .10, 1.135 - abs(i - 2.5) * .015, .06 * sin(i * 4)], [cos(i * 2), .30, sin(i * 3)], .11, .026, 0x4f8a34, { steps: 3 }));
    both(e => { s.tube([[e * .36, .955, 0], [e * .49, .965, .015]], .030, 0xf0dcb4, 'shell', { sides: 8, steps: 2 }); both(d => s.ball([e * .505, .965 + d * .020, .015], .028, 0xf6e6c4, 'shell', { nu: 8, nv: 6 })); });
    embers(s, .33, 16, .07);
    both(d => log(s, [-.30, .10, d * .10], [.28, .12, d * .05], .045, 0x3a2a22, { sides: 8, steps: 1 }));
    row(11, i => { const a = i / 11 * TAU; stone(s, [.50 * sin(a), .06, .36 * cos(a)], [.095, .075, .085], [0x8d8379, 0xa79684, 0x77716c][i % 3], [9, 6]); });
}

function flag(s) {
    log(s, [0, 0, 0], [0, 3.52, 0], .062, WOOD, { top: .034, steps: 9, sides: 10 });
    s.ball([0, 3.57, 0], .060, BRASS, 'brass', { nu: 14, nv: 9 });
    // The cloth flies from two rings, deeper waves toward the free end.
    const wave = (u, v) => [.03 + 1.24 * u, 3.40 - .78 * v - .10 * u * u + .03 * sin(u * 7 + v * 2), .15 * u ** .8 * sin(u * 8.2 + v * .9)];
    s.sheet((u, v) => { const p = wave(u, v); if (u > .8) p[0] -= .20 * (u - .8) / .2 * (1 - abs(2 * v - 1)); return p; }, 26, 14, (x, y, z, u, v) => { return v < .075 || v > .925 ? 0xf0c050 : tone(RED, 1 + .10 * sin(u * 8)); }, 'cloth', { flip: true });
    both(d => s.tube(Array.from({ length: 20 }, (_, i) => { const a = i / 20 * TAU, p = wave(.42 + .165 * sin(a), .5 + .262 * cos(a)); return [p[0], p[1], p[2] + d * .006]; }), .011, 0xf6e3b0, 'cloth', { sides: 5, steps: 30, closed: true }));
    s.at([.55, 2.985, 0], [0, .15, 0], 1, c => both(d => c.at([0, 0, d * .012 + .15 * .45 ** .8 * sin(3.9)], d < 0 ? [0, PI, 0] : null, 1, q => star(q, .15, 0xfff0c8, 0xf0c050))));
    for (const y of [3.36, 2.66]) lash(s, [0, y, 0], [0, 1, 0], .040, 3, .014);
    lash(s, [0, 1.70, 0], [0, 1, 0], .054, 7, .019);
    s.at([0, 1.52, 0], null, 1, b => b.lathe([[.052, -.06], [.066, -.05], [.066, .05], [.052, .06]], TEAL, 'cloth', { sides: 12 }));
    row(3, i => { const a = i / 3 * TAU + 1.0, p = [.80 * sin(a), 0, .55 * cos(a)]; cord(s, [[0, 2.45, 0], [p[0], .10, p[2]]], .013); log(s, [p[0] * 1.03, -.05, p[2] * 1.03], [p[0] * .98, .20, p[2] * .98], .034, DARK, { sides: 7, steps: 1 }); });
    row(8, i => { const a = i / 8 * TAU; stone(s, [.19 * sin(a), .05, .19 * cos(a)], [.115, .085, .10], [0x8d8379, 0xa79684, 0x77716c][i % 3], [10, 7]); });
    // The supply box at its foot.
    s.at([.36, 0, .34], [0, .12, 0], 1, b => {
        row(3, i => board(b, [0, .075 + i * .135, 0], [.54, .128, .40], 0xa86c3c, [0, 0, 0]));
        board(b, [0, .455, 0], [.60, .07, .46], OAK, [0, 0, 0]);
        both(e => { b.box([e * .19, .46, 0], [.055, .085, .475], IRON, 'iron'); b.box([e * .19, .22, .205], [.055, .40, .02], IRON, 'iron'); });
        b.box([0, .39, .215], [.10, .11, .03], BRASS, 'brass');
    });
}

// Eaves stay within the tile.
const narrow = (draw, w) => s => s.at([0, 0, 0], null, [w, 1, 1], draw);
export const homes = { tent, shelter: narrow(shelter, .94), cabin, bed: bed(1.11), doubleBed: bed(1.82), hammock, hearth, spit, flag };
