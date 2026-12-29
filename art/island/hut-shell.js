import { board, both, branch, cord, IRON, lash, OAK, plain, row, stone, TEAL, WOOD } from './carpentry.js';
import { FALL, hut, outward, RIDGE, roofAt, ROW, WALL } from './hut-plan.js';
import { crafted } from './craft.js';
import { roomShell } from './hut-walls.js';
import { mix, Sculpt, smooth, tone } from './sculpt.js';

// The bare room: walls of logs, a floor of boards, the thatch seen from below, the door and
// the windows with their shutters set open. It is only ever seen from the inside.
const { sin, cos, PI, abs, min, max, ceil } = Math, { halfX: HALF_X, halfZ: HALF_Z, middle, openings } = hut;
export const STRAW = 0xc4924e, rows = Math.round(WALL / ROW);
const LOGS = [0xa27a52, 0x8a6a4a, 0xb3885a, 0x93704a, 0x9c8160], CLAY = 0x6b5640, MOSS = 0x5d6b32, SHADE = 0x6b472a, BEAM = 0x7c5838;

// The free stretches of a wall of half length `long` between heights `from` and `to`.
function free(wall, long, from, to) {
    let spans = [[-long, long]];
    for (const o of openings) if (o.wall === wall && o.low < to - .01 && o.high > from + .01)
        spans = spans.flatMap(([a, b]) => o.along + o.half <= a || o.along - o.half >= b ? [[a, b]] : [[a, o.along - o.half], [o.along + o.half, b]]);
    return spans.filter(([a, b]) => b - a > .05);
}
// Each wall in its own frame: along x, the room toward +z.
export const frames = [0, 1, 2, 3].map(wall => {
    const [x, z] = outward(wall), long = z ? HALF_X : HALF_Z;
    return { wall, long, at: [x * HALF_X, 0, z * HALF_Z], turn: [0, [0, -PI / 2, PI, PI / 2][wall], 0], way: [1, 1, -1, -1][wall] };
});

// One log, and the clay below it. `spans` and `between` are the free stretches of both.
export function logRow(w, i, wall, spans, between, step = .40) {
    const y = ROW * (i + .5), r = .160 + .014 * sin(i * 5 + wall * 3), seed = (i * 7.3 + wall * 2.9) % 20, colour = LOGS[(i * 3 + wall * 2) % 5];
    for (const [a, b] of spans) {
        const n = max(1, ceil((b - a) / step));
        // As they grew: bent, thicker and thinner, with the stumps of branches and flat cuts.
        w.sheet((u, v) => {
            const x = a + (b - a) * u, t = (v - .5) * 2.5, stump = max(0, sin(x * 1.9 + seed * 3)) ** 14 * max(0, cos(t * 1.3 - sin(seed * 7)));
            const q = r * (1 + .055 * sin(x * 1.6 + seed) + .040 * sin(x * 4.3 + t * 2 + seed) + .035 * sin(x * 9.7 - t * 3 + seed * 2) + .17 * stump);
            return [x, y + .016 * sin(x * 1.1 + seed * 2) + q * sin(t), -.045 + .016 * sin(x * 1.4 + seed * 5) + q * cos(t)];
        }, n, 6,
            (x, h, z, u, v) => mix(tone(colour, 1.16 - .84 * abs(2 * v - 1) ** 1.7), tone(colour, .50), .16 + .24 * sin(x * 1.7 + seed + 4 * z) + .12 * sin((h - y) * 30 + seed)), 'bark', { grain: (u, v, p) => [p[0], v * .39, 0] });
    }
    // Clay between the logs.
    if (i) for (const [a, b] of between) w.sheet((u, v) => { const x = a + (b - a) * u, k = 1 - abs(2 * v - 1); return [x, ROW * i + (v - .5) * .17, .030 + k * (.030 + .016 * sin(x * 5.3 + i * 3) + .012 * sin(x * 13 + i))]; }, max(1, ceil((b - a) / step / 1.15)), 2,
        (x, h) => mix(mix(CLAY, 0x8b7354, .5 + .5 * sin(x * 7 + h * 60)), MOSS, 1.5 * sin(x * .9 + i * 2.3 + wall) + .5 * sin(x * 6 + i) - .55), 'stone');
}
function side(s, { wall, long, at, turn, way }) {
    const [ox, oz] = outward(wall);
    s.at(at, turn, 1, w => {
        const spans = (a, b) => free(wall, long + .14, a, b).map(([p, q]) => way > 0 ? [p, q] : [-q, -p]);
        for (let i = 0; i < rows; i++) logRow(w, i, wall, spans(ROW * i, ROW * (i + 1)), spans(ROW * (i - .5), ROW * (i + .5)));
        for (const o of openings) if (o.wall === wall) opening(w, o, o.along * way);
    });
    // The plate that carries the roof.
    if (oz) branch(s, [-HALF_X - .3, WALL + .02, oz * HALF_Z], [HALF_X + .3, WALL + .02, oz * HALF_Z], .135, BEAM, { sides: 7, steps: 14, bend: .02 });
    else {
        branch(s, [ox * HALF_X, WALL + .02, -HALF_Z], [ox * HALF_X, WALL + .02, HALF_Z], .125, BEAM, { sides: 7, steps: 10, bend: .02 });
        gable(s, ox);
    }
    // The wall below the floor, down to the ground outside.
    s.at([at[0] * 1.045, 0, at[2] * 1.06], turn, 1, w => w.sheet((u, v) => [(2 * u - 1) * (long + .3), .02 - 2.4 * v, 0], 6, 3, (a, y) => mix(0x7d756b, 0x57493c, .5 + .5 * sin(a * 6 + y * 9)), 'stone'));
    if (wall < 2) sill(s, wall);
}
// The post between a wall and the next one.
function post(s, wall) {
    const x = (wall < 2 ? 1 : -1) * (HALF_X - .02), z = (wall === 1 || wall === 2 ? 1 : -1) * (HALF_Z - .02);
    branch(s, [x, -.05, z], [x, WALL, z], .145, BEAM, { sides: 8, steps: 8, bend: .02 });
    for (const y of [.55, 2.5]) lash(s, [x, y, z], [0, 1, 0], .138, 3, .020);
}
// Closed with bamboo.
function gable(s, e) {
    const canes = 34;
    row(canes, i => {
        const z = -HALF_Z + 2 * HALF_Z * (i + .5) / canes, top = roofAt(z) + .24, wide = HALF_Z / canes * 1.06;
        if (top - WALL > .06) s.sheet((u, v) => { const t = (u - .5) * PI; return [e * (HALF_X + .05 - .07 * cos(t)), WALL + (top - WALL) * v, z + wide * sin(t)]; }, 3, 2, (x, y) => tone(mix(0xb08c58, 0x86683f, (i * .618) % 1), abs((y * 2.1 + i * .37) % 1 - .5) < .04 ? .6 : 1), 'skin', { flip: e > 0 });
    });
    s.tube([[e * (HALF_X - .05), WALL + .62, -HALF_Z + 1.1], [e * (HALF_X - .05), WALL + .62, HALF_Z - 1.1]], .035, 0xa9783f, 'wood', { sides: 5, steps: 6 });
}
// The frame of a door or a window, that of the door without its leaf (`leafShape`). The two sashes of a window and its shutters stand open outside,
// the sashes only so far that they are seen from the room.
function opening(w, { half, low, high }, x) {
    const door = low === 0, deep = .44, z = -.10, thick = door ? .080 : .062;
    // Split boards line the cut through the logs, branches hold them in the room.
    both(e => {
        w.box([x + e * (half + .015), (low + high) / 2, z - .02], [.075, high - low + .06, deep - .06], tone(OAK, .60), 'wood', { worn: .12 });
        branch(w, [x + e * (half + .045), low - (door ? .02 : .17), .125], [x + e * (half + .035), high + .20, .125], thick, 0x94704a, { sides: 7, steps: 6, bend: .016, ends: true });
        lash(w, [x + e * (half + .038), high + .045, .135], [.35 * e, 1, 0], thick + .012, 3, .018);
        if (!door) lash(w, [x + e * (half + .045), low - .045, .135], [-.35 * e, 1, 0], thick + .012, 2, .018);
    });
    w.box([x, high + .040, z - .02], [2 * half + .30, .085, deep - .06], tone(OAK, .56), 'wood', { worn: .14 });
    branch(w, [x - half - .30, high + .035, .165], [x + half + .28, high + .060, .165], thick * .95, 0x86633f, { sides: 7, steps: 6, bend: .018, ends: true });
    if (door) {
        w.box([x, .012, z], [2 * half + .1, .05, deep], tone(WOOD, .9), 'wood');
        // A flat stone before the door, and one more down to the ground.
        stone(w, [x, -.13, z - .62], [.86, .11, .42], 0x9a938a, [18, 7]);
        stone(w, [x + .12, -.42, z - 1.12], [.80, .16, .40], 0x8d867d, [16, 6]);
        return;
    }
    w.box([x, low - .035, z + .01], [2 * half + .30, .070, deep + .02], tone(OAK, .74), 'wood', { worn: .16 });
    branch(w, [x + half + .27, low - .060, .165], [x - half - .25, low - .045, .165], thick * .9, 0x94704a, { sides: 7, steps: 6, bend: .014, ends: true });
    both(e => w.at([x + e * (half + .05), 0, z - .23], [0, -e * 1.86, 0], 1, l => {
        row(3, i => board(l, [-e * (.085 + i * .165), (low + high) / 2, 0], [.155, high - low - .04, .035], TEAL, [0, 0, 0]));
        plain(l, () => { for (const y of [low + .22, high - .22]) l.box([-e * .25, y, .028], [.48, .06, .022], tone(TEAL, .7), 'wood'); });
    }));
    // The bars of the window he sees from outside, here one half on either side.
    both(e => w.at([x + e * (half - .005), 0, z - .19], [0, -e * 1.24, 0], 1, l => plain(l, () => {
        const wide = half - .02, tall = high - low - .05, y = (low + high) / 2, bar = tone(OAK, .92);
        for (const q of [.024, wide - .024]) l.box([-e * q, y, 0], [.048, tall, .040], bar, 'wood');
        for (const [h, thick] of [[-.5, .056], [0, .034], [.5, .056]]) l.box([-e * wide / 2, y + h * (tall - .05), 0], [wide - .05, thick, .036], bar, 'wood');
    })));
}
function floor(s) {
    // Split and salvaged boards, no two of the same width, laid as they came.
    const boards = 14, L = HALF_X + .14, share = Array.from({ length: boards }, (_, i) => 1 + .30 * sin(i * 2.7 + 1)), unit = 2 * (HALF_Z + .12) / share.reduce((p, q) => p + q);
    const tints = [0xa87f52, 0x8f7150, 0xb98d58, 0x8c8069, 0x9d774c, 0x7f6446, 0xa99170];
    s.sheet((u, v) => [(2 * u - 1) * L, -.050, (1 - 2 * v) * (HALF_Z + .14)], 1, 1, 0x20150d, 'stone');
    let z = -HALF_Z - .12;
    row(boards, i => {
        const wide = share[i] * unit, mid = z + wide / 2, cut = -L + 2 * L * (.22 + .56 * ((i * .618) % 1)), away = 1.2 + .8 * ((i * .37) % 1);
        z += wide;
        const spans = i % 3 === 1 ? [[-L, cut - .010], [cut + .010, min(L - .4, cut + away)], [min(L - .4, cut + away) + .018, L]] : [[-L, cut - .012], [cut + .012, L]];
        spans.forEach(([a, b], k) => {
            const seed = s.random() * 9, colour = tone(tints[(i * 3 + k * 2) % 7], .86 + .22 * s.random()), n = max(2, ceil((b - a) / .45)), lift = .013 * s.random(), lean = .010 * (s.random() - .5);
            const edge = [[-.478, -.050], [-.440, -.001], [0, .004], [.440, -.001], [.478, -.050]];
            s.sheet((u, v) => {
                const x = a + (b - a) * u, j = Math.round(v * 4), [q, y] = edge[j], wavy = (j === 2 ? 0 : .010 * sin(x * 3.1 + seed + j) + .006 * sin(x * 8.3 + seed * 3 + j));
                return [x + (u === 0 || u === 1 ? .008 * sin(j * 2 + seed) : 0), y + (y < -.01 ? 0 : lift + lean * q * 2 + .004 * sin(x * 2.3 + seed)), mid - q * wide + wavy];
            }, n, 4, (x, y) => tone(colour, y < -.02 ? .36 : 1 - .16 * max(0, sin(x * 1.3 + seed))), 'plank');
            // Pegs at the ends, driven in by eye.
            for (const x of [a + .09, b - .09]) if (abs(x) < HALF_X) both(d => {
                const px = x + .03 * (s.random() - .5), pz = mid + d * wide * (.22 + .07 * s.random());
                s.at([px, lift - .004, pz], null, 1, p => p.lathe([[.021, 0], [.019, .012], [0, .014]], 0x5a3c25, 'skin', { sides: 5 }));
            });
        });
    });
    // Where a board had rotted through he nailed another one over it.
    s.at([1.9, .030, 1.55], [0, .10, 0], 1, p => { p.box([0, 0, 0], [.82, .030, .27], 0x9b8d74, 'plank', { worn: .2 }); for (const [x, q] of [[-.34, -.07], [-.35, .08], [.33, -.08], [.35, .06]]) p.at([x, .014, q], null, 1, h => h.lathe([[.014, 0], [.012, .006], [0, .008]], IRON, 'iron', { sides: 6 })); });
}
// Thatch in courses, each one hanging a little over the next.
export const OUT = HALF_Z + .34;
export function thatch(s, from, to) {
    both(e => {
        const courses = 7, out = OUT;
        row(courses, c => s.sheet((u, v) => {
            const x = from + (to - from) * u, t = 1 - v, z = min(out, (c + 1.34 - 1.42 * v) / courses * out + .025 * sin(x * 2.7 + c * 2));
            return [x, roofAt(z) + .155 - .100 * t + .012 * sin(x * 3.7 + c * 2) + .006 * sin(x * 11 + c), e * z];
        }, ceil((to - from) / .24), 2, (x, y, z, u, v) => mix(mix(STRAW, 0xd8b472, .5 + .5 * sin(x * 13 + c * 5)), SHADE, .22 + .62 * v + .16 * sin(x * 31 + c) + .16 * sin(x * 3.1 + c * 4)), 'thatch', { flip: e < 0, grain: (u, v, p) => [p[2] * 1.1, p[0], v] }));
    });
}
function roof(s) {
    const L = HALF_X + .34, out = OUT;
    thatch(s, -L, L);
    both(e => {
        // Straws that have come loose.
        row(34, i => {
            const x = -HALF_X + .2 + (2 * HALF_X - .4) * ((i * .618) % 1), z = .35 + (out - .6) * ((i * .382 + .2) % 1), y = roofAt(z) + .07, q = .10 + .13 * s.random();
            s.tube([[x, y, e * z], [x + .05 * sin(i * 3), y - q * .55, e * (z + .05)], [x + .09 * sin(i * 3), y - q, e * (z + .06)]], .0055, [0xcfa865, 0xa8804a, 0x8a6a40][i % 3], 'straw', { sides: 3, steps: 3, cap: false });
        });
        // Behind the courses, where she looks up between them.
        s.sheet((u, v) => { const z = (out + .02) * (1 - v); return [(2 * u - 1) * L, roofAt(z) + .20, e * z]; }, 6, 2, tone(SHADE, .8), 'straw', { flip: e < 0 });
        // Rafters, and split bamboo across them.
        row(8, i => { const x = -HALF_X + .02 + (2 * HALF_X - .04) * i / 7; branch(s, [x, roofAt(0) + .02, 0], [x + .05 * sin(i * 4 + e), roofAt(out) + .02, e * out], .056 + .012 * ((i * .618) % 1), [0x84603d, 0x735033, 0x8d7150][i % 3], { sides: 6, steps: 7, bend: .035 }); });
        row(5, i => { const z = .55 + i * .62; s.tube(Array.from({ length: 7 }, (_, k) => { const x = -L + 2 * L * k / 6, q = z + .035 * sin(k * 2.3 + i * 4 + e); return [x, roofAt(q) + .085, e * q]; }), .026, (t, u) => mix(0xb39058, 0x7f6038, .5 + .5 * sin(t * 90) ** 9 + .3 * sin(u * 9 + t * 20)), 'bark', { sides: 4, steps: 16, cap: false }); });
    });
    branch(s, [-L, RIDGE + .02, 0], [L, RIDGE + .02, 0], .10, 0x735033, { sides: 8, steps: 18, bend: .025 });
    // Collar beams over the columns of the floor: the lantern hangs from one of them.
    row(7, i => {
        const [x] = middle(i, 0), z = (RIDGE - 3.27) / FALL + .05;
        branch(s, [x, 3.27, -z], [x, 3.27, z], .060 + .008 * sin(i * 3), [0x8f6c46, 0x7b5a3a, 0x967b58][i % 3], { sides: 6, steps: 9, bend: .022, taper: .92 });
        if (i % 2) both(e => lash(s, [x, 3.27, e * (z - .22)], [0, 0, 1], .060, 3, .017));
    });
    // Herbs drying near the walls, over his head.
    for (const [col, z, c] of [[1, -2.1, 0x69713a], [1, -1.75, 0x94683a], [5, 2.15, 0x5f6b36], [5, 1.80, 0xa98a4a]]) {
        const [x] = middle(col, 0);
        cord(s, [[x, 3.24, z], [x, 3.02, z]], .009);
        row(9, i => { const a = i * 2.4, q = .15 + .06 * sin(i * 3); s.leaf([x, 3.03, z], [q * sin(a), -1, q * cos(a)], .40 + .08 * sin(i * 5), .036, tone(c, .85 + .3 * ((i * .618) % 1)), { droop: .05, steps: 3 }); });
        lash(s, [x, 2.99, z], [0, 1, 0], .022, 3, .010);
    }
}
// An aloe in a pot and a shell on the sills: small enough to look past.
function sill(s, wall) {
    const [, north, east] = openings;
    if (!wall) s.at([north.along + .36, north.low + .01, -HALF_Z + .02], null, 1, p => {
        p.lathe([[0, 0], [.062, .002], [.086, .10], [.096, .13], [.088, .14], [.074, .12], [0, .115]], (x, y) => y > .09 ? 0xb65f38 : 0xcf7a4a, 'shell', { sides: 12 });
        row(8, i => { const a = i * 2.4; p.leaf([.02 * sin(a), .11, .02 * cos(a)], [sin(a) * .55, 1, cos(a) * .55], .25 - .015 * i, .026, [0x5f9a5a, 0x78ad66][i % 2], { droop: -.02, fold: .5, steps: 3 }); });
    });
    else s.at([HALF_X + .02, east.low + .055, east.along - .34], [0, .7, .2], 1, p => {
        p.tube(smooth([[0, 0, .10], [.035, .012, .03], [.012, .018, -.03], [0, .02, -.09]], 6), t => .058 * (1 - t) ** .8 + .004, (t, u) => mix(0xf8e2c8, 0xe59a7c, .5 + .5 * sin(t * 40)), 'shell', { sides: 9, steps: 8 });
    });
}
// What the sun sees of it: plain boxes with holes, so nothing shines through a seam.
function proxy(s) {
    for (const { wall, long, at: [x, , z], turn, way } of frames) s.at([x, 0, z], turn, 1, w => {
        const edges = [0, 3 * ROW, 8 * ROW, WALL + .22];
        for (let i = 0; i < 3; i++) for (const [a, b] of free(wall, long + .22, edges[i], edges[i + 1])) w.box([way * (a + b) / 2, (edges[i] + edges[i + 1]) / 2 - (i ? 0 : 1), -.14], [b - a, edges[i + 1] - edges[i] + (i ? 0 : 2), .16], 0, 'wood', { worn: 0 });
    });
    both(e => {
        s.at([0, roofAt(HALF_Z / 2 + .17) + .17, e * (HALF_Z / 2 + .17)], [e * Math.atan(FALL), 0, 0], 1, r => r.box([0, 0, 0], [2 * HALF_X + .7, .06, (HALF_Z + .42) * Math.hypot(1, FALL)], 0, 'wood', { worn: 0 }));
        s.sheet((u, v) => [e * (HALF_X + .14), WALL + v * (RIDGE + .2 - WALL), (2 * u - 1) * (HALF_Z + .3) * (1 - v)], 1, 1, 0, 'wood');
    });
}
// The leaf of the door, in the frame of the room like all the rest, so the light on it is right: as it
// stands open outside, and closed, when nothing is seen past it. Between the two it turns about `HINGE`.
const [DOOR] = openings, AJAR = -1.46;
export const HINGE = [-(DOOR.along + DOOR.half + .04), HALF_Z + .34];
const leaf = angle => {
    const s = new Sculpt(61), wide = 2 * DOOR.half + .08, tall = DOOR.high + .05, planks = 6;
    s.at([HINGE[0], tall / 2 - .02, HINGE[1]], [0, PI + angle, 0], 1, l => {
        row(planks, i => board(l, [-(i + .5) * wide / planks, 0, 0], [wide / planks - .010, tall, .055], 0x7a4a2a, [0, 0, 0]));
        plain(l, () => {
            // Behind the gaps between the planks.
            l.box([-wide / 2, 0, -.034], [wide - .02, tall - .02, .014], tone(0x7a4a2a, .35), 'wood');
            for (const y of [-.92, -.18, .58]) l.box([-wide / 2 + .03, y, .036], [wide - .10, .07, .02], IRON, 'iron');
            l.box([.16 - wide, -.06, .050], [.05, .20, .05], OAK, 'wood');
        });
    });
    return crafted(s.geometry(), 'hut door');
};
let leaves;
export const leafShape = () => leaves ??= { open: leaf(AJAR), closed: leaf(0) };
/** `matrix` for the closed leaf, `k` of the way from open to closed. */
export const swung = (matrix, k) => matrix.makeRotationY(AJAR * (1 - k)).setPosition(...((c, n) => [HINGE[0] - c * HINGE[0] - n * HINGE[1], 0, HINGE[1] + n * HINGE[0] - c * HINGE[1]])(cos(AJAR * (1 - k)), sin(AJAR * (1 - k))));
let made;
export const shellShape = () => made ??= roomShell('hut room', 43, { side: (s, wall) => side(s, frames[wall]), corner: post, floor, roof, proxy });
