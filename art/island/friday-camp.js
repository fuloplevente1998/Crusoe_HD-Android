import { aim, cord, cushion, embers, lash, ROPE, row, stone } from './carpentry.js';
import { quality } from './quality.js';
import { mix, smooth, tone } from './sculpt.js';

// What Friday builds: his hearth, his hut of bamboo and leaves, and the great fire
// on the shore. In world units; the hearth is the middle, +z is south.
const TAU = Math.PI * 2, { sin, cos, abs, max, min, sqrt, PI } = Math;
const few = quality.name === 'low';
const BAMBOO = 0xd6b45c, NODE = 0x8f7432, CHAR = 0x100d0e, SOOT = 0x55504e, ASH = 0xcfcac4, BARK = 0x8a5f3c, WASHED = 0xb9a078;
const CLOTH = 0xd9b076, INK = 0x3a2013, RUST = 0xa0401e, OCHRE = 0xe0a437;

// Bamboo: smooth, with a ring at every joint.
function bamboo(s, path, r, { steps = few ? 5 : 8, joint = 3.1, colour = BAMBOO, sides = 7, top = .86 } = {}) {
    const long = path.slice(1).reduce((sum, p, i) => sum + Math.hypot(...p.map((v, k) => v - path[i][k])), 0), shift = s.random();
    s.tube(path, t => r * (1 - (1 - top) * t), (t, u) => { const near = abs((t * long * joint + shift) % 1 - .5); return mix(tone(colour, .88 + .16 * sin(u * TAU + 1)), NODE, near > .40 ? .75 : 0); }, 'shell', { sides, steps: max(steps, Math.round(long * (few ? 3 : 5))) });
}
const tie = (s, at, dir, r, turns = 2.4) => lash(s, at, dir, r, turns, .013, ROPE);
// A burnt log: black at one end, brown or washed grey at the other.
function burnt(s, from, to, r, i, { colour = BARK, black = .45, top = .85, bow = .03 } = {}) {
    const middle = from.map((v, k) => (v + to[k]) / 2 + bow * sin(i * 2.7 + k * 2.1));
    s.tube([from, middle, to], t => r * (1 - (1 - top) * t) * (1 + .08 * sin(t * 17 + i)), (t, u) => t < black ? mix(CHAR, ASH, max(0, .16 * sin(u * 31 + t * 40 + i))) : mix(mix(CHAR, colour, min(1, (t - black) * 6)), tone(colour, .72), .4 + .4 * sin(u * 19 + i)), 'wood',
        { sides: 7, steps: few ? 4 : 6, bump: (t, a) => 1 + .06 * sin(a * 3 + t * 8 + i) });
}

// A ring of stones, black on the side of the fire.
function ring(s, r, n, size) {
    row(n, i => {
        const a = i / n * TAU + .06 * sin(i * 7), q = r + .03 * sin(i * 5), k = size * (.88 + .22 * abs(sin(i * 3.7)));
        const seed = i * 1.7, place = [q * sin(a), k * .55, q * cos(a)], base = [0x9b8f82, 0x857c74, 0xab9a86, 0x77706a][i % 4];
        s.ball(place, [k, k * .80, k * .90], (x, y, z) => mix(mix(tone(base, .74), tone(base, 1.12), .55 + .45 * y), CHAR, .8 * max(0, -(x * sin(a) + z * cos(a)) - .05)), 'stone',
            { nu: 13, nv: 8, bump: (x, y, z) => 1 + .11 * sin(x * 3.1 + seed) * sin(z * 2.7 + seed * 2) + .06 * sin(y * 5 + x * 4 + seed) });
    });
    for (let i = 0; i < 7; i++) { const a = i * 2.4 + .5, q = r + .17 + .10 * abs(sin(i * 5)); s.ball([q * sin(a), .02, q * cos(a)], [.05, .035, .045], 0x8d8379, 'stone', { nu: 6, nv: 4 }); }
}
function ashes(s, r, high) {
    s.lathe([[r * 1.12, .004], [r, high * .55], [r * .6, high], [0, high * 1.1]], (x, y, z) => mix(mix(SOOT, ASH, .5 + .5 * sin(x * 13 + 2 * sin(z * 9))), CHAR, max(0, sin(x * 21 + z * 5) * sin(z * 19) - .3)), 'stone', { sides: 22, bump: a => 1 + .07 * sin(a * 5 + 1) + .04 * sin(a * 9) });
}

// The gift: fruit on a broad leaf, laid down beside the stones.
function gift(s) {
    s.at([.06, 0, 1.16], [0, .10, 0], 1, g => {
        g.leaf([-.62, .020, .02], [1, .03, 0], 1.24, .30, (x, y, z, u, v) => mix(tone(0x4f9a33, .72 + .3 * v), 0xa8cf62, abs(u - .5) < .08 ? .6 : .12 * (sin(v * 60 + abs(u - .5) * 30) > .4)), { droop: .015, fold: -.13, steps: 10 });
        const mango = (at, turn, r) => g.at(at, turn, 1, m => m.ball([0, 0, 0], [r * 1.24, r * .96, r], (x, y, z) => mix(mix(0xf2a62c, 0xd8431f, .5 + .7 * y + .2 * x), 0x7fa63a, max(0, -x - .2) * 1.4), 'skin', { nu: 16, nv: 11 }));
        mango([-.20, .125, -.05], [0, .4, .15], .100); mango([-.03, .115, .09], [0, -.7, -.1], .094);
        g.ball([.30, .145, -.07], .130, (x, y, z) => mix(0x7a4a26, 0x4a2a16, .5 + .5 * sin(x * 11 + z * 17 + y * 5)), 'fur', { nu: 14, nv: 9 });
        // A small hand of bananas.
        row(4, i => { const a = -.35 + i * .23; g.tube(smooth([[.02 + .02 * i, .155, -.10], [.02 + .10 * sin(a) + .03, .085, .02 + .02 * i], [.05 + .22 * sin(a), .070, .15 + .015 * i], [.08 + .27 * sin(a), .110, .24]], 7), t => .042 * sin(PI * (.10 + .82 * t)) ** .7 + .004, t => t > .95 ? 0x8a7430 : mix(0xf8d548, 0xa5b840, max(0, .30 - t) * 2.4), 'skin', { sides: 7, steps: 8 }); });
        for (const [x, z] of [[-.38, .06], [-.42, -.03], [-.33, -.05], [.44, .06], [.40, .11]]) g.ball([x, .055, z], .034, x < 0 ? 0xc22a44 : 0x8e2a5c, 'glass', { nu: 8, nv: 6 });
        // One red flower, so that nobody takes it for something forgotten.
        g.at([-.46, .075, .16], [-.5, .3, 0], 1.45, f => { row(5, i => { const a = i / 5 * TAU; f.leaf([0, 0, 0], [sin(a), .30, cos(a)], .10, .036, (x, y, z, u, v) => mix(0xffd9a0, 0xe23a2c, v * 1.6), { droop: .3, steps: 3, kind: 'skin' }); }); f.ball([0, .02, 0], .016, 0xf5c53a, 'skin', { nu: 6, nv: 4 }); });
    });
}

// Plaited pandanus: bands across, a dark border.
function mat(s, at, turn, w, l) {
    const across = few ? 10 : 16, along = few ? 24 : 40;
    s.at(at, turn, 1, m => {
        m.sheet((u, v) => [(u - .5) * w, .030 + .006 * sin(u * 9 + v * 13), (v - .5) * l], across, along, (x, y, z, u, v) => {
            const i = Math.round(u * across), j = Math.round(v * along), rim = min(i, across - i, j, along - j);
            return rim < 1 ? RUST : rim < 2 ? INK : j % 8 === 4 ? RUST : j % 8 === 3 || j % 8 === 5 ? OCHRE : mix(CLOTH, 0xb08548, (i + j) % 2 * .9);
        }, 'straw', { flip: true });
        m.sheet((u, v) => { const a = u * TAU, side = max(abs(cos(a)), abs(sin(a))); return [cos(a) / side * w / 2, .030 * (1 - v), sin(a) / side * l / 2]; }, 32, 1, RUST, 'straw', { flip: false });
    });
}
const bowl = (s, at, r, inside) => s.at(at, null, 1, b => b.lathe([[0, .004], [r * .55, .01], [r * .95, r * .55], [r, r * .95], [r * .9, r * .97], [r * .8, r * .55], [r * .74, r * .50], [0, r * .46]], (x, y, z) => { const q = Math.hypot(x, z); return y > r * .4 && y < r * .52 && q < r * .76 ? inside : mix(0x5a3520, 0x8a5a34, .5 + .5 * sin(x * 40 + z * 25)); }, 'wood', { sides: 14 }));
// A bottle gourd with a stopper and a net of cord.
function gourd(s, at) {
    s.at(at, [0, .4, .06], 1, g => {
        g.lathe([[0, 0], [.09, .008], [.145, .08], [.150, .15], [.105, .235], [.052, .285], [.050, .35], [.060, .39], [.034, .395], [.030, .43], [0, .435]], (x, y, z) => y > .385 ? 0x7a5230 : mix(0xc98a3a, 0xe8bd6a, .5 + .5 * sin(Math.atan2(x, z) * 3 + y * 20)), 'glass', { sides: 18 });
        g.at([0, .285, 0], null, 1, c => c.coil(.056, .010, 2, ROPE));
        row(6, i => { const a = i / 6 * TAU; cord(g, [[.060 * sin(a), .28, .060 * cos(a)], [.152 * sin(a + .3), .15, .152 * cos(a + .3)], [.10 * sin(a + .6), .02, .10 * cos(a + .6)]], .005); });
    });
}
function basket(s, at) {
    s.at(at, [0, .5, 0], 1, b => {
        b.lathe([[0, .01], [.17, .012], [.215, .10], [.225, .22], [.205, .255], [.185, .22], [.170, .12], [0, .10]], (x, y, z) => { const a = Math.atan2(x, z) / TAU * 22, k = Math.floor(a) + Math.floor(y / .032); return y > .225 ? RUST : mix(k % 2 ? OCHRE : 0xa9743a, CHAR, max(0, .11 - y) * (Math.hypot(x, z) < .175) * 3); }, 'straw', { sides: 24 });
        b.tube(smooth([[-.21, .23, 0], [-.17, .42, 0], [0, .49, 0], [.17, .42, 0], [.21, .23, 0]], 9), .014, 0xa9743a, 'straw', { sides: 5, steps: 12 });
        for (const [x, z, r, c] of [[-.06, .05, .075, 0xf2a62c], [.08, -.02, .080, 0xd8431f], [0, -.09, .070, 0x8fae3c]]) b.ball([x, .19, z], r, c, 'glass', { nu: 9, nv: 7 });
    });
}
// A smoked fish, hanging by its tail from the point 0.
function driedFish(s, i) {
    const long = .50 + .05 * sin(i * 4), back = [0x7a4c2a, 0x5f4630, 0x86582e][i % 3];
    s.at([0, 0, 0], [0, .35 * sin(i * 3.1), .05 * sin(i * 5)], 1, f => {
        const half = q => .092 * sin(PI * min(1, .05 + .93 * q ** 1.35)) ** .75;
        for (const e of [-1, 1]) f.sheet((u, v) => { const k = 2 * u - 1; return [half(v) * k, -.115 - long * v, e * .034 * (1 - k * k) * sin(PI * min(1, .08 + v)) ** .6]; }, 6, 9,
            (x, y, z, u, v) => v > .74 && v < .82 ? 0x5a3a24 : v > .82 ? mix(back, 0xc98a4c, u) : mix(mix(back, 0xf3d9a4, smoothing(u)), 0xc97a42, .30 * (sin(v * 50) > .3)), 'leather', { flip: e > 0 });
        for (const e of [-1, 1]) f.leaf([0, -.130, 0], [e * .62, 1, 0], .20, .050, back, { droop: 0, fold: .1, steps: 2, kind: 'leather', shape: t => .35 + .9 * t });
        f.leaf([-.065, -.115 - long * .60, 0], [-.7, 1, 0], .16, .045, back, { droop: 0, steps: 2, kind: 'leather', shape: t => 1 - .7 * t });
        for (const e of [-1, 1]) f.ball([-.018, -.115 - long * .915, e * .026], .011, 0x140d0a, 'glass', { nu: 6, nv: 4 });
        cord(f, [[0, .03, 0], [0, -.13, .008]], .007);
    });
}
const smoothing = u => { const t = max(0, min(1, (u - .15) / .6)); return t * t * (3 - 2 * t); };
// Fish on sticks that lean over the embers.
function roast(s, a, r) {
    s.at([0, 0, 0], [0, a, 0], 1, q => {
        q.tube([[0, -.05, r + .12], [0, .42, r - .10], [0, .74, r - .30]], .014, 0x8a5f3c, 'wood', { sides: 5, steps: 4 });
        q.at([0, .56, r - .175], [-.55, 0, 0], 1, f => { f.ball([0, 0, 0], [.050, .150, .032], (x, y, z) => mix(0xb0713a, 0x5a3218, .5 + .5 * sin(y * 11)), 'scales', { nu: 10, nv: 8 }); f.leaf([0, -.13, 0], [0, -1, .02], .10, .050, 0x7a4a26, { droop: 0, steps: 2, kind: 'leather', shape: t => .25 + t }); });
    });
}

// stage 0: a cold hearth, 1: a gift beside it, 2: he lives here, 3: his hut stands behind it.
export function hearthPlace(s, stage) {
    ring(s, .66, 11, .165);
    if (stage < 2) {
        ashes(s, .50, .065);
        row(5, i => { const a = i / 5 * TAU + .5, d = [sin(a), cos(a)]; burnt(s, [d[0] * .06, .105 + .03 * (i % 2), d[1] * .06], [d[0] * (.45 + .05 * sin(i * 3)), .15, d[1] * (.45 + .05 * sin(i * 3))], .054, i, { black: .74 }); });
        for (let i = 0; i < 9; i++) { const a = i * 2.4, q = .36 * sqrt((i + .5) / 9); s.ball([q * sin(a), .075, q * cos(a)], [.034, .024, .030], CHAR, 'stone', { nu: 6, nv: 4 }); }
        // The bones of a small meal, and a stick he turned the fire with.
        s.tube([[.86, .02, .30], [1.02, .05, -.10], [1.04, .03, -.42]], .020, t => t < .25 ? CHAR : BARK, 'wood', { sides: 5, steps: 5 });
        if (stage) gift(s);
        return;
    }
    embers(s, .48, 18, .085);
    // Long logs like the rays of a star: they are pushed in as they burn.
    row(5, i => { const a = i / 5 * TAU + .35, d = [sin(a), cos(a)], far = i === 1 || i === 4 ? .74 : .98; burnt(s, [d[0] * .06, .24, d[1] * .06], [d[0] * far, .165, d[1] * far], .062, i, { black: .34, top: 1.05 }); });
    row(4, i => { const a = i / 4 * TAU + .9, d = [sin(a), cos(a)]; burnt(s, [d[0] * .04, .62, d[1] * .04], [d[0] * .36, .10, d[1] * .36], .042, i + 5, { black: .5 }); });
    for (const a of [2.55, 3.65]) roast(s, a, .62);
    // West of the fire: a log to sit on, bowls and water. The east is kept free, Friday stands there.
    if (stage === 2) { mat(s, [-1.86, 0, -.04], [0, .10, 0], .86, 1.72); cushion(s, [-1.94, .085, -.76], [.50, .13, .20], (x, y, z) => mix(CLOTH, RUST, abs(sin(x * 24)) > .8 ? .8 : 0), 'cloth', { nu: 16, nv: 7 }); }
    else {
        s.tube([[-1.66, .150, -.62], [-1.74, .155, 0], [-1.68, .145, .66]], t => .155 + .008 * sin(t * 19), (t, u) => mix(0x7d5636, 0xa87b4c, .5 + .5 * sin(u * 31 + 2 * sin(t * 9))), 'wood', { sides: 12, steps: 8 });
        for (const e of [-1, 1]) s.at([-1.67 - .005 * e, .148, e * .655 - .005], [e * PI / 2, 0, 0], 1, c => c.lathe([[.150, 0], [.110, .008], [.06, .004], [0, .008]], (x, y, z, u, v) => Math.round(v * 3) % 2 ? 0xc99a62 : 0xe6c08a, 'skin', { sides: 12 }));
        basket(s, [-1.34, 0, 1.10]);
        s.at([0, 0, -2.56], null, 1, around);
    }
    gourd(s, [-1.02, 0, .92]);
    bowl(s, [-.72, 0, 1.04], .115, 0xf3efe2); bowl(s, [-.50, 0, 1.18], .095, 0x8fc6cf);
}

// ---- the hut --------------------------------------------------------------
// A pointed arch like a boat turned over: bent bamboo, broad leaves in courses, the
// ridge rising to the open south front. The floor stands on short stilts.
const HALF = 1.40, BACK = -1.08, OPEN = .98, FLOOR = .30;
const ridge = z => 2.28 + .34 * max(0, (z - BACK) / (OPEN - BACK)) ** 2.2;
const arch = (t, z, off = 0) => { const k = 1 - t; return [(HALF + off) * (1 - t ** 2.15) + .015, .16 + (ridge(z) - .16 + off) * (1 - k ** 1.55), z]; };
export function hutPlace(s) {
    for (const x of [-1.02, 1.02]) for (const z of [BACK + .12, -.03, OPEN - .14]) bamboo(s, [[x, -.55, z], [x, FLOOR - .02, z]], .062, { steps: 3 });
    for (const z of [BACK + .10, -.03, OPEN - .12]) bamboo(s, [[-1.24, FLOOR - .055, z], [1.24, FLOOR - .050, z]], .048);
    row(few ? 15 : 21, (i, t) => bamboo(s, [[-1.10 + 2.20 * t, FLOOR + .008 * sin(i * 5), BACK + .02], [-1.10 + 2.20 * t, FLOOR + .008 * sin(i * 3), OPEN + .04 * sin(i * 7)]], few ? .070 : .050, { sides: 6, colour: [BAMBOO, 0xc7a24c, 0xe0c270][i % 3] }));
    // Bent ribs that cross over the ridge, doubled in front.
    const rib = (z, r, over) => { for (const e of [-1, 1]) {
        const path = Array.from({ length: 9 }, (_, i) => { const [x, y] = arch(i / 8, z); return [e * x, i ? y : -.45, z + e * .03]; });
        path.push([-e * .14 * over, ridge(z) + .20 * over, z + e * .035], [-e * .30 * over, ridge(z) + .50 * over, z + e * .04]);
        bamboo(s, path, r, { steps: few ? 14 : 22, top: .7 });
    } };
    rib(BACK, .040, .5); rib(-.05, .036, .35); rib(OPEN, .052, 1);
    tie(s, [0, ridge(OPEN) + .02, OPEN], [0, 1, 0], .085, 3.4);
    tie(s, [0, ridge(BACK) + .02, BACK], [0, 1, 0], .070, 2.4);
    for (const e of [-1, 1]) for (const t of [.22, .45, .68]) { const [x, y] = arch(t, 0, -.035); bamboo(s, [[e * x, y, BACK - .06], [e * x, y + .10 * t, OPEN + .10]], .026, { sides: 6 }); }
    s.tube(Array.from({ length: 8 }, (_, i) => { const z = BACK - .18 + i / 7 * (OPEN - BACK + .52); return [0, ridge(min(OPEN + .2, z)) + .055, z]; }), t => .070 + .01 * sin(t * 60), (t, u) => mix(0x9a8a3c, 0x6d6a2c, .5 + .5 * sin(u * 40 + t * 30)), 'straw', { sides: 9, steps: 14 });
    for (const z of [-.75, -.30, .15, .60]) s.at([0, ridge(z) + .055, z], [PI / 2, 0, 0], 1, c => c.coil(.082, .013, 2, ROPE));

    // Under the leaves lies a tight layer that keeps the rain out.
    for (const e of [-1, 1]) {
        s.sheet((u, v) => { const z = BACK - .04 + (OPEN - BACK + .06) * u, [x, y] = arch(max(0, v * 1.0), z, .02); return [e * x, max(FLOOR - .10, y), z]; }, 10, few ? 9 : 14, (x, y, z, u, v) => mix(0x8a7434, 0x5f5426, .5 + .5 * sin(v * 70 + sin(u * 30))), 'straw', { flip: e > 0 });
        const courses = few ? 5 : 6, across = few ? 6 : 8;
        row(courses, (r, q) => row(across + r % 2, (j, p) => {
            const t = .27 + .73 * q, z = BACK + .02 + (OPEN - BACK - .02) * p, k = sin(j * 7 + r * 11 + e * 2), [x, y] = arch(t, z, .06 + .012 * (r % 2)), [x2, y2] = arch(max(.02, t - .24), z, .07);
            const green = [0x7a9c3c, 0x9ab24a, 0xbcb052, 0xd8bc58, 0x64893a, 0xb09a48][(j * 5 + r * 3 + (e > 0 ? 2 : 0)) % 6];
            s.leaf([e * x, y, z], [e * (x2 - x), y2 - y, .10 * k], .62 + .08 * k, few ? .245 : .200, (a, b, c, u, v) => mix(mix(tone(green, .70), tone(green, 1.22), .2 + .8 * v), 0xe2cf7e, abs(u - .5) < .1 ? .35 : v > .9 ? .5 : 0),
                { droop: .02, fold: .18, steps: few ? 3 : 4, shape: v => min(1, .55 + 1.6 * v) * (1 - v ** 5) ** .5 * (1 + .05 * sin(v * 23 + j)) });
        }));
    }
    // The back wall is plaited, and so is the low rail on the west side of the front.
    s.sheet((u, v) => { const [x, y] = arch(v, BACK, -.01); return [(2 * u - 1) * x, v ? y : FLOOR - .08, BACK + .03 + .015 * sin(u * 30) * (1 - v)]; }, few ? 12 : 20, few ? 10 : 16, (x, y, z, u, v) => (Math.floor(x * 9 + 40) + Math.floor(y * 9)) % 2 ? 0xa07c3e : 0x7a5c2c, 'straw');
    // Short fronds hang from the front arch and frame the way in.
    for (const e of [-1, 1]) row(few ? 6 : 9, (i, q) => { const [x, y] = arch(.42 + .56 * q, OPEN + .05, -.01), k = sin(i * 5 + e); s.leaf([e * x, y + .02, OPEN + .07], [-e * .16 + .10 * k, -1, .10], .26 + .05 * k, .055, [0xa9a24a, 0x7f9440, 0xc9b257][i % 3], { droop: .05, fold: .3, steps: 3 }); });
    // Inside: his mat with a folded cloth, and shells on a string that turn in the wind.
    mat(s, [-.10, FLOOR + .045, -.06], [0, 0, 0], 1.02, 1.72);
    cushion(s, [-.10, FLOOR + .135, -.72], [.74, .15, .26], (x, y, z) => abs(sin(x * 17)) > .86 ? RUST : abs(z) > .10 ? INK : CLOTH, 'cloth', { nu: few ? 14 : 24, nv: 8 });
    s.at([.74, FLOOR + .05, -.55], null, 1, b => b.box([0, .07, 0], [.34, .14, .44], (x, y, z) => abs(y) < .02 ? INK : mix(CLOTH, RUST, abs(sin(z * 20)) > .7 ? .8 : 0), 'cloth', { worn: .4 }));
    gourd(s, [.80, FLOOR + .05, .10]);
    for (const [x, long] of [[-.10, .40], [.02, .54], [.13, .34]]) {
        const top = ridge(OPEN) - .10;
        cord(s, [[x, top, OPEN + .16], [x, top - long, OPEN + .16]], .006);
        for (let k = 1; k <= 3; k++) s.ball([x, top - long * k / 3, OPEN + .16], [.034, .030, .014], [0xfff3e2, 0xf0c4ae, 0xe9dcc0][k % 3], 'shell', { nu: 8, nv: 5 });
    }
}

// What stands around the hut follows the ground, not its level floor.
function around(s) {
    // One step up.
    s.tube([[-.52, .085, OPEN + .30], [0, .095, OPEN + .33], [.52, .085, OPEN + .30]], .105, (t, u) => mix(0x7d5636, 0xa87b4c, .5 + .5 * sin(u * 25 + t * 9)), 'wood', { sides: 9, steps: 5 });
    // A paddle he is carving, leaning at the front, and his fish spear.
    const from = [1.62, 0, OPEN + .20], to = [1.24, 1.86, OPEN + .10], { turn, length } = aim(from, to);
    s.at(from, turn, 1, p => {
        p.tube([[0, .02, 0], [0, length * .62, 0]], .026, 0xb07a45, 'wood', { sides: 7, steps: 3 });
        p.ball([0, .03, 0], [.060, .030, .034], 0x8a5a34, 'wood', { nu: 9, nv: 5 });
        p.plate(smooth([[-.028, length * .58], [.028, length * .58], [.115, length * .74], [.105, length * .90], [0, length * 1.02], [-.105, length * .90], [-.115, length * .74]], few ? 16 : 26, true), .034, (x, y) => { const v = (y / length - .58) / .44; return v > .42 && v < .72 ? (abs((v * 22) % 2 - 1) > abs(x) * 9 ? INK : 0xd9a05c) : v > .36 && v < .78 ? RUST : 0xc98f50; }, 'wood', { bevel: .5 });
    });
    bamboo(s, [[-1.62, -.06, OPEN + .16], [-1.22, 1.98, OPEN + .08]], .020, { sides: 5 });
    row(3, i => s.tube([[-1.225 + (i - 1) * .012, 1.95, OPEN + .08], [-1.165 + (i - 1) * .045, 2.24 + .03 * (i === 1), OPEN + .07]], [.010, .003], 0x3a2418, 'wood', { sides: 4, steps: 1 }));

    // West of it: a line of fish in the smoke of the fire.
    const west = -3.36, east = -1.76, z = OPEN - .16;
    for (const x of [west, east]) for (const d of [-1, 1]) bamboo(s, [[x, -.12, z + d * .34], [x + .01, 1.72, z - d * .10]], .032, { sides: 6 });
    bamboo(s, [[west - .22, 1.545, z], [east + .20, 1.565, z]], .028, { sides: 6 });
    for (const x of [west, east]) tie(s, [x + .01, 1.50, z], [0, 1, 0], .062);
    row(5, (i, t) => s.at([west + .24 + (east - west - .48) * t, 1.52, z], null, 1, f => driedFish(f, i)));
}

// ---- the great fire on the shore --------------------------------------------
export function bonfirePlace(s, burning) {
    if (burning) {
        // Driftwood stood up against itself, dark where the flames are.
        const n = few ? 15 : 21;
        for (let i = 0; i < n; i++) {
            const a = i * 2.39996, r = .92 + .22 * sin(i * 3.3), high = 1.75 + .62 * abs(sin(i * 5.1)), over = .16 + .12 * sin(i * 2.2), d = [sin(a), cos(a)];
            burnt(s, [-d[0] * over, high, -d[1] * over], [d[0] * r, -.10, d[1] * r], .062 + .022 * abs(sin(i * 1.7)), i, { colour: i % 3 ? WASHED : BARK, black: .40 + .2 * abs(sin(i * 7)), top: 1.35, bow: .07 });
        }
        for (const e of [-1, 1]) for (const [y, z] of [[.12, .62], [.14, -.62]]) burnt(s, [e * .10, y, z], [e * 1.28, y - .02, z + e * .16], .100, y * 50 + e, { colour: WASHED, black: .30, top: .9 });
        embers(s, .92, 26, .16);
        ring(s, 1.34, 15, .17);
        return;
    }
    // By day a black heap is left, and a wide ring of ash.
    ashes(s, 1.12, .20);
    ring(s, 1.34, 15, .17);
    for (let i = 0; i < 13; i++) {
        const a = i * 2.39996, d = [sin(a), cos(a)], r = .62 + .42 * abs(sin(i * 2.9)), high = i < 5 ? .82 + .25 * abs(sin(i * 4)) : .30 + .16 * abs(sin(i * 3)), over = i < 5 ? .12 : -.12;
        burnt(s, [-d[0] * over, high, -d[1] * over], [d[0] * r, .06, d[1] * r], .074 + .020 * sin(i * 1.9), i, { colour: i % 3 ? WASHED : BARK, black: .66 + .24 * abs(sin(i * 5)), top: 1.15, bow: .05 });
    }
    for (let i = 0; i < 16; i++) { const a = i * 2.4, q = 1.0 * sqrt((i + .5) / 16); s.ball([q * sin(a), .16 * (1 - q * .6), q * cos(a)], [.06, .04, .05], i % 4 ? CHAR : ASH, 'stone', { nu: 6, nv: 4 }); }
}
