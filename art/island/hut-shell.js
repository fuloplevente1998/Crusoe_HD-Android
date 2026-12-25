import { board, both, cord, DARK, IRON, lash, log, OAK, PALE, ROPE, row, stone, TEAL, WOOD } from './carpentry.js';
import { crafted } from './craft.js';
import { withShade } from './draw-order.js';
import { FALL, HALF_X, HALF_Z, middle, openings, outward, RIDGE, roofAt, ROW, WALL } from './hut-plan.js';
import { Sculpt, mix, smooth, tone } from './sculpt.js';

// The bare room: walls of logs, a floor of boards, the thatch seen from below, the door and
// the windows with their shutters set open. It is only ever seen from the inside.
const { sin, cos, PI, abs, min, max, ceil, sign } = Math;
const LOGS = [0xcb9a68, 0xb98757, 0xd6a878, 0xc29060], CLAY = 0x5b4330, STRAW = 0xc79a52, SHADE = 0x6e4c26;

// The free stretches of a wall of half length `long` between heights `from` and `to`.
function free(wall, long, from, to) {
    let spans = [[-long, long]];
    for (const o of openings) if (o.wall === wall && o.low < to - .01 && o.high > from + .01)
        spans = spans.flatMap(([a, b]) => o.along + o.half <= a || o.along - o.half >= b ? [[a, b]] : [[a, o.along - o.half], [o.along + o.half, b]]);
    return spans.filter(([a, b]) => b - a > .05);
}
// Each wall in its own frame: along x, the room toward +z.
const frames = [0, 1, 2, 3].map(wall => {
    const [x, z] = outward(wall), long = z ? HALF_X : HALF_Z;
    return { wall, long, at: [x * HALF_X, 0, z * HALF_Z], turn: [0, [0, -PI / 2, PI, PI / 2][wall], 0], way: [1, 1, -1, -1][wall] };
});

function walls(s) {
    for (const { wall, long, at, turn, way } of frames) s.at(at, turn, 1, w => {
        const rows = Math.round(WALL / ROW), spans = (a, b) => free(wall, long + .14, a, b).map(([p, q]) => way > 0 ? [p, q] : [-q, -p]);
        row(rows, i => {
            const y = ROW * (i + .5), r = .158 + .008 * sin(i * 5 + wall * 3), seed = s.random() * 20, colour = LOGS[(i * 3 + wall) % 4];
            for (const [a, b] of spans(ROW * i, ROW * (i + 1))) {
                const n = max(1, ceil((b - a) / .75));
                w.sheet((u, v) => { const x = a + (b - a) * u, t = (v - .5) * 2.5, q = r * (1 + .035 * sin(x * 2.1 + seed) + .03 * sin(x * 5 + t * 2 + seed)); return [x, y + q * sin(t), -.045 + q * cos(t)]; }, n, 6,
                    (x, h, z) => mix(colour, tone(colour, .62), .38 + .30 * sin(x * 1.7 + seed + 4 * z) + .22 * sin((h - y) * 30 + seed)), 'wood');
            }
            // Clay between the logs.
            if (i) for (const [a, b] of spans(ROW * (i - .5), ROW * (i + .5))) w.sheet((u, v) => [a + (b - a) * u, ROW * i + (v - .5) * .13, .042], max(1, ceil((b - a) / 1.5)), 1, (x, h) => mix(CLAY, 0x7d6244, .5 + .5 * sin(x * 7 + h * 60)), 'stone');
        });
        for (const o of openings) if (o.wall === wall) opening(w, o, o.along * way);
    });
    // Corner posts, and the plates that carry the roof.
    both(e => both(d => {
        log(s, [e * (HALF_X - .02), 0, d * (HALF_Z - .02)], [e * (HALF_X - .02), WALL, d * (HALF_Z - .02)], .135, 0x8f5a34, { sides: 10, steps: 5, ends: false });
        for (const y of [.55, 2.5]) lash(s, [e * (HALF_X - .02), y, d * (HALF_Z - .02)], [0, 1, 0], .138, 3, .020);
    }));
    both(d => log(s, [-HALF_X - .3, WALL + .02, d * HALF_Z], [HALF_X + .3, WALL + .02, d * HALF_Z], .125, 0x8f5a34, { sides: 9, steps: 12, ends: false }));
    both(e => log(s, [e * HALF_X, WALL + .02, -HALF_Z], [e * HALF_X, WALL + .02, HALF_Z], .115, 0x9a6238, { sides: 9, steps: 8, ends: false }));
}
// The frame of a door or a window, with shutters or a door leaf standing open outside.
function opening(w, { half, low, high }, x) {
    const door = low === 0, deep = .44, z = -.10;
    both(e => {
        w.box([x + e * (half + .015), (low + high) / 2, z], [.10, high - low + .06, deep], tone(OAK, .92), 'wood', { worn: .12 });
        lash(w, [x + e * (half + .05), high + .035, .115], [0, 1, 0], .048, 3, .016);
    });
    w.box([x, high + .045, z], [2 * half + .42, .115, deep + .02], tone(OAK, .84), 'wood', { worn: .14 });
    if (door) {
        w.box([x, .012, z], [2 * half + .1, .05, deep], tone(WOOD, .9), 'wood');
        // The leaf hangs outside on the left, open wide.
        w.at([x + half + .04, 0, z - .24], [0, -1.72, 0], 1, l => {
            row(5, i => board(l, [-.115 - i * .215, (low + high) / 2, 0], [.205, high - .10, .055], 0x7a4a2a, [0, 0, 0]));
            for (const y of [.42, 1.86]) l.box([-.52, y, .036], [1.02, .07, .02], IRON, 'iron');
        });
        // A flat stone before the door, and one more down to the ground.
        stone(w, [x, -.13, z - .62], [.86, .11, .42], 0x9a938a, [18, 7]);
        stone(w, [x + .12, -.42, z - 1.12], [.80, .16, .40], 0x8d867d, [16, 6]);
        return;
    }
    w.box([x, low - .035, z + .02], [2 * half + .40, .085, deep + .10], OAK, 'wood', { worn: .16 });
    both(e => w.at([x + e * (half + .05), 0, z - .23], [0, -e * 1.86, 0], 1, l => {
        row(3, i => board(l, [-e * (.085 + i * .165), (low + high) / 2, 0], [.155, high - low - .04, .035], TEAL, [0, 0, 0]));
        for (const y of [low + .22, high - .22]) l.box([-e * .25, y, .028], [.48, .06, .022], tone(TEAL, .7), 'wood');
    }));
}
function floor(s) {
    const boards = 15, wide = 2 * (HALF_Z + .1) / boards, L = HALF_X + .14;
    s.sheet((u, v) => [(2 * u - 1) * L, -.030, (1 - 2 * v) * (HALF_Z + .14)], 1, 1, 0x2a1a10, 'stone');
    row(boards, i => {
        const z = -HALF_Z - .1 + wide * (i + .5), cut = -L + 2 * L * (.24 + .52 * ((i * .618) % 1)), seed = s.random() * 9;
        for (const [a, b] of [[-L, cut - .006], [cut + .006, L]]) {
            const colour = tone(mix(0xc79a68, 0xdcb482, s.random()), .90 + .16 * s.random()), n = max(2, ceil((b - a) / .8)), lift = .006 * s.random();
            const edge = [[-.485, -.030], [-.455, 0], [.455, 0], [.485, -.030]];
            s.sheet((u, v) => { const [q, y] = edge[Math.round(v * 3)]; return [a + (b - a) * u, y + lift, z - q * wide]; }, n, 3, (x, y) => tone(colour, y < -.01 ? .45 : 1 - .10 * max(0, sin(x * 1.3 + seed))), 'wood');
            // Pegs at the ends.
            for (const x of [a + .09, b - .09]) if (abs(x) < HALF_X) both(d => s.sheet((u, v) => [x + (u - .5) * .034, lift + .004, z + d * wide * .27 + (.5 - v) * .034], 1, 1, 0x4a2e1a, 'wood'));
        }
    });
    // The wall below the floor, down to the ground outside.
    for (const { long, at: [x, , z], turn } of frames) s.at([x * 1.045, 0, z * 1.06], turn, 1, w => w.sheet((u, v) => [(2 * u - 1) * (long + .3), .02 - 2.4 * v, 0], 6, 3, (a, y) => mix(0x7d756b, 0x57493c, .5 + .5 * sin(a * 6 + y * 9)), 'stone'));
}
function roof(s) {
    const L = HALF_X + .34, out = HALF_Z + .34;
    both(e => {
        // Thatch in courses, each one hanging a little over the next.
        const courses = 7;
        row(courses, c => s.sheet((u, v) => {
            const x = (2 * u - 1) * L, z = min(out, (c + 1.12 - 1.18 * v) / courses * out), t = 1 - v;
            return [x, roofAt(z) + .155 - .085 * t + .012 * sin(x * 9 + c * 2) + .010 * sin(x * 23 + c), e * z];
        }, 22, 2, (x, y, z, u, v) => mix(mix(STRAW, 0xe3bd74, .5 + .5 * sin(x * 13 + c * 5)), SHADE, .25 + .62 * v + .12 * sin(x * 31 + c)), 'straw', { flip: e < 0, grain: (u, v, p) => [p[2] * 1.1, p[0], 0] }));
        // Rafters, and split bamboo across them.
        row(8, i => { const x = -HALF_X + .02 + (2 * HALF_X - .04) * i / 7; log(s, [x, roofAt(0) + .02, 0], [x, roofAt(out) + .02, e * out], .062, [0x9a6238, 0x8a5631][i % 2], { sides: 7, steps: 4, ends: false }); });
        row(5, i => { const z = .55 + i * .62; s.tube([[-L, roofAt(z) + .085, e * z], [L, roofAt(z) + .085, e * z]], .030, (t, u) => mix(0xd9b35e, 0xa98438, .5 + .5 * sin(t * 90) ** 9 + .2 * sin(u * 9)), 'skin', { sides: 5, steps: 12, cap: false }); });
        // The gable, closed with bamboo.
        const canes = 34;
        row(canes, i => {
            const z = -HALF_Z + 2 * HALF_Z * (i + .5) / canes, top = roofAt(z) + .24, wide = HALF_Z / canes * 1.06;
            if (top - WALL > .06) s.sheet((u, v) => { const t = (u - .5) * PI; return [e * (HALF_X + .05 - .07 * cos(t)), WALL + (top - WALL) * v, z + wide * sin(t)]; }, 3, 2, (x, y) => tone(mix(0xd2ab5c, 0xb48b42, (i * .618) % 1), abs((y * 2.1 + i * .37) % 1 - .5) < .04 ? .6 : 1), 'skin', { flip: e > 0 });
        });
        s.tube([[e * (HALF_X - .05), WALL + .62, -HALF_Z + 1.1], [e * (HALF_X - .05), WALL + .62, HALF_Z - 1.1]], .035, 0xa9783f, 'wood', { sides: 5, steps: 6 });
    });
    log(s, [-L, RIDGE + .02, 0], [L, RIDGE + .02, 0], .095, 0x8a5631, { sides: 8, steps: 10, ends: false });
    // Collar beams over the columns of the floor: the lantern hangs from one of them.
    row(7, i => {
        const [x] = middle(i, 0), z = (RIDGE - 3.27) / FALL + .05;
        log(s, [x, 3.27, -z], [x, 3.27, z], .058, 0xa9713f, { sides: 7, steps: 6, ends: false });
        if (i % 2) both(e => lash(s, [x, 3.27, e * (z - .22)], [0, 0, 1], .060, 3, .017));
    });
    // Herbs drying near the walls, over his head.
    for (const [col, z, c] of [[1, -2.1, 0x7d8a3c], [1, -1.75, 0xb0763a], [5, 2.15, 0x6d7f35], [5, 1.80, 0xc9a24a]]) {
        const [x] = middle(col, 0);
        cord(s, [[x, 3.24, z], [x, 3.02, z]], .009);
        row(9, i => { const a = i * 2.4, q = .15 + .06 * sin(i * 3); s.leaf([x, 3.03, z], [q * sin(a), -1, q * cos(a)], .40 + .08 * sin(i * 5), .036, tone(c, .85 + .3 * ((i * .618) % 1)), { droop: .05, steps: 3 }); });
        lash(s, [x, 2.99, z], [0, 1, 0], .022, 3, .010);
    }
}
function sills(s) {
    // An aloe in a pot and a shell: small enough to look past.
    const [north, east] = [openings[1], openings[2]];
    s.at([north.along + .36, north.low + .01, -HALF_Z + .02], null, 1, p => {
        p.lathe([[0, 0], [.062, .002], [.086, .10], [.096, .13], [.088, .14], [.074, .12], [0, .115]], (x, y) => y > .09 ? 0xb65f38 : 0xcf7a4a, 'shell', { sides: 12 });
        row(8, i => { const a = i * 2.4; p.leaf([.02 * sin(a), .11, .02 * cos(a)], [sin(a) * .55, 1, cos(a) * .55], .25 - .015 * i, .026, [0x5f9a5a, 0x78ad66][i % 2], { droop: -.02, fold: .5, steps: 3 }); });
    });
    s.at([HALF_X + .02, east.low + .055, east.along - .34], [0, .7, .2], 1, p => {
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
let made;
export function shellShape() {
    if (made) return made;
    const s = new Sculpt(43), bare = new Sculpt(1, 1);
    walls(s); floor(s); sills(s);
    const below = s.index.length;
    roof(s);
    proxy(bare);
    made = withShade(crafted(s.geometry(), 'hut room'), crafted(bare.geometry(), 'hut room'));
    // Up to here without the roof: the camera is above it on its way to the map view.
    made.userData.open = below;
    made.userData.full = made.drawRange.count;
    return made;
}
