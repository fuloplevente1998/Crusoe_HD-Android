import * as T from 'three';
import { aim, cord, lash, OAK, ROPE, row, stone, WOOD } from './carpentry.js';
import { crafted } from './craft.js';
import { withShade } from './draw-order.js';
import { FRIDAY, fridays } from './friday-place.js';
import { BED, gardenShape } from './homestead-garden.js';
import { herd } from './homestead-goat.js';
import { companion, parrotBird, perching } from './homestead-parrot.js';
import { TILE } from './landscape.js';
import { livingSea, reach } from './living-sea.js';
import { quality } from './quality.js';
import { Sculpt, mix, smooth, tone } from './sculpt.js';

// What Robinson builds up around his camp, and who keeps him company: the perch
// of the wild parrot, the goat pen, the garden, and the tame parrot on his
// shoulder. Where they are and how they do comes from the game.
const PERCH = 1, PEN = 2, BEDS = 3;
// Tiles from Robinson at which a place is built, and at which it goes out of sight.
const SEEN = 44, CLOSE = 15;
const { sin, cos, PI, max, min, abs, hypot, floor } = Math;
const few = quality.name === 'low';
const DRIFT = [0xb79c78, 0x9c7f5e, 0xcbb491, 0x8a6b4c];

// Driftwood: washed pale, never quite straight.
function drift(s, from, to, r, i, { bow = .04, top = .8, colour } = {}) {
    const mid = from.map((v, k) => (v + to[k]) / 2 + bow * sin(i * 2.7 + k * 2.1)), a = DRIFT[i & 3], b = DRIFT[i * 3 + 1 & 3];
    s.tube([from, mid, to], t => r * (1 - (1 - top) * t) * (1 + .09 * sin(t * 21 + i)), t => mix(colour ?? a, colour ? tone(colour, .78) : b, .5 + .5 * sin(t * 9 + i * 2)), 'wood', { sides: 7, steps: few ? 4 : 6 });
}
const tie = (s, at, r, dir = [0, 1, 0]) => s.at(at, aim([0, 0, 0], dir).turn, 1, c => c.at([0, -.030, 0], null, 1, q => q.coil(r + .011, .021, 2.2, ROPE, 'straw', { steps: few ? 6 : 7, wobble: .02 })));

// The pen, from its middle: 3 tiles wide and 2 deep, the gate in the south.
const WEST = -3.62, NORTH = -2.36, SOUTH = 2.26, GATE = .76;
function pen(s) {
    const posts = [];
    const post = (x, z, h = 1.12 + .16 * s.random(), r = .072 + .016 * s.random()) => {
        if (posts.some(p => hypot(p[0] - x, p[1] - z) < .2)) return;
        const i = posts.length, lean = .05 * sin(i * 2.9);
        posts.push([x, z]);
        drift(s, [x, -.22, z], [x + lean, h, z + .04 * cos(i * 4)], r, i, { bow: .025, top: .86 });
    };
    const line = (n, draw) => { for (let i = 0; i <= n; i++) draw(i / n); };
    // From post to post, with the ends crossing over.
    const run = places => {
        places.forEach(([x, z, h]) => post(x, z, h));
        for (let i = 0; i + 1 < places.length; i++) {
            const [ax, az] = places[i], [bx, bz] = places[i + 1], l = hypot(bx - ax, bz - az), dx = (bx - ax) / l, dz = (bz - az) / l;
            for (const [k, y] of [.36, .70, .98].entries()) {
                // The top rail is missing here and there: he used what the sea brought.
                if (k === 2 && (i * 5 + places.length) % 4 === 1) continue;
                const side = (i + k) % 2 ? .065 : -.065, over = .13 + .10 * s.random();
                drift(s, [ax - dx * over - dz * side, y + .05 * sin(i * 3 + k * 5), az - dz * over + dx * side], [bx + dx * over - dz * side, y + .05 * sin(i * 4 + k * 3 + 2), bz + dz * over + dx * side], .050 - .006 * k, i + k * 5 + places.length, { bow: .035 });
                if (k < 2 || !few) tie(s, [bx - dx * .0, y, bz], .092);
            }
        }
    };
    const north = [], west = [], east = [], southWest = [], southEast = [];
    line(6, t => north.push([WEST - 2 * WEST * t, NORTH + .05 * sin(t * 20)]));
    line(4, t => { west.push([WEST + .04 * sin(t * 15), NORTH + (SOUTH - NORTH) * t]); east.push([-WEST + .04 * cos(t * 13), NORTH + (SOUTH - NORTH) * t]); });
    line(2, t => { southWest.push([WEST + (-WEST - GATE) * t, SOUTH, t === 1 ? 1.72 : undefined]); southEast.push([GATE + (-WEST - GATE) * t, SOUTH, t === 0 ? 1.78 : undefined]); });
    [north, west, east, southWest, southEast].forEach(run);
    // The gate hangs on loops of rope; a beam ties its posts together.
    drift(s, [-GATE - .26, 1.60, SOUTH + .04], [GATE + .30, 1.66, SOUTH + .02], .066, 9, { bow: .05 });
    for (const e of [-1, 1]) lash(s, [e * GATE, 1.62, SOUTH + .02], [1, 0, 0], .080, 3, .021);
    s.at([0, 0, SOUTH + .02], null, 1, g => {
        const w = GATE - .13;
        // Palings of split wood on two bars and a brace: warmer than the washed rails.
        for (const [i, y] of [.28, 1.0].entries()) drift(g, [-w - .07, y, 0], [w + .07, y + .02, 0], .042, i + 2, { bow: .015, colour: WOOD });
        drift(g, [-w + .02, .30, .075], [w - .02, .98, .075], .034, 6, { bow: .015, colour: WOOD });
        row(6, (i, t) => g.at([-w + .02 + (2 * w - .04) * t, .10, .040], [0, 0, .03 * sin(i * 4)], 1, b => b.box([0, .53 + .03 * sin(i * 3), 0], [.125, 1.06 + .10 * sin(i * 5), .030], tone(OAK, .86 + .16 * abs(sin(i * 2.3))), 'wood', { worn: .3 })));
        for (const y of [.28, 1.0]) lash(g, [-w - .075, y, 0], [0, 1, 0], .135, 1.6, .019);
        // A noose holds it shut.
        cord(g, smooth([[w, .94, .05], [w + .13, 1.02, .13], [w + .24, .96, .02], [w + .13, .90, -.10], [w, .94, -.04]], 9), .018);
    });
    // A shell and a bit of red cloth on the beam.
    cord(s, [[.30, 1.60, SOUTH + .10], [.31, 1.38, SOUTH + .11]], .009);
    s.at([.31, 1.34, SOUTH + .11], [0, 0, .1], 1, c => c.sheet((u, v) => { const a = (u - .5) * 2.0, q = v * .13 * (1 + .05 * cos(u * 44)); return [q * sin(a), -q * cos(a) + .02, .035 * sin(v * PI * .8)]; }, 14, 5, (x, y, z, u, v) => mix(0xffe9d2, 0xf0a58c, .5 + .5 * sin(v * 22)), 'shell'));
    cord(s, [[-.34, 1.60, SOUTH + .10], [-.34, 1.50, SOUTH + .11]], .009);
    s.sheet((u, v) => [-.44 + .20 * u, 1.52 - .30 * v * (1 - .25 * u), SOUTH + .11 + .03 * sin(u * 6 + v * 3)], 5, 5, 0xc2402f, 'cloth');

    // The trough: half a hollowed trunk on two crossed supports, with water.
    s.at([-1.20, 0, NORTH + .42], [0, .03, 0], 1, t => {
        const long = .86, r = .25, bow = (u, q) => { const a = PI * (1 + u); return [q * cos(a), .46 + q * sin(a) * .92]; };
        t.sheet((u, v) => { const [z, y] = bow(u, r * (1 + .03 * sin(v * 23 + u * 9))); return [(v - .5) * 2 * long, y, z]; }, 12, 10, (x, y, z, u, v) => mix(0x6d4a2e, 0x9a7048, .5 + .5 * sin(u * 25 + 2 * sin(v * 9))), 'wood', { grain: (u, v) => [v * 2 * long, u * .8, 0], flip: true });
        t.sheet((u, v) => { const [z, y] = bow(u, r * .78); return [(v - .5) * 2 * (long - .10), y + .02, z]; }, 10, 4, 0xb98652, 'wood', { grain: (u, v) => [v * 2 * long, u * .6, 0] });
        for (const e of [-1, 1]) {
            t.sheet((u, v) => { const [z, y] = bow(u, r * (1 - v)); return [e * long, v === 1 ? .46 : y, z]; }, 12, 4, (x, y, z, u, v) => mix(0xe0b47c, 0xb07e4c, .5 + .5 * sin(v * 20)), 'skin', { flip: e < 0 });
            t.sheet((u, v) => { const [z, y] = bow(u, r * .78 * (1 - v)); return [e * (long - .10), (v === 1 ? .46 : y) + .02, z]; }, 10, 2, 0xa97848, 'wood', { flip: e > 0 });
            t.box([0, .468, e * r * .89], [2 * long, .022, .055], 0xd2a56c, 'wood');
            t.box([e * (long - .05), .466, 0], [.10, .022, r * 1.6], 0xd2a56c, 'wood');
            for (const d of [-1, 1]) drift(t, [e * .55, -.05, d * .24], [e * .55, .42, -d * .20], .042, 3 + d + e, { bow: .01 });
            tie(t, [e * .55, .19, 0], .060, [1, 0, 0]);
        }
        t.sheet((u, v) => [(u - .5) * 2 * (long - .11), .405, (v - .5) * 2 * r * .74], 10, 4, (x, y, z) => mix(0x3f8f9e, 0xa9dbe2, .5 + .5 * sin(x * 9 + z * 21)), 'glass', { flip: true });
    });

    // Hay: a loose heap in the corner, wisps on the ground.
    const straw = [0xe0b94e, 0xc79a3c, 0xf0d683, 0xb08a3a];
    s.at([2.72, 0, NORTH + .66], null, 1, h => {
        h.ball([0, .10, 0], [.62, .36, .46], (x, y, z) => mix(0x9a7830, 0xe3bf5c, .5 + .4 * y + .3 * sin(x * 15 + z * 9)), 'straw', { nu: 16, nv: 9, bump: (x, y, z) => 1 + .09 * sin(x * 9 + z * 5) * sin(y * 7 + z * 11) });
        for (let i = 0; i < (few ? 60 : 150); i++) {
            const a = i * 2.39996, q = Math.sqrt(((i * .618) % 1)), x = .60 * q * sin(a), z = .45 * q * cos(a), y = .06 + .38 * Math.sqrt(max(0, 1 - q * q)), b = a + 1.7 * sin(i * 1.9);
            h.leaf([x, y, z], [sin(b), .45 * (1 - q) + .15 * sin(i), cos(b)], .26 + .14 * s.random(), .014, straw[i & 3], { droop: .5, fold: .5, steps: 3, kind: 'straw', shape: t => 1 - t ** 3 });
        }
    });
    for (let i = 0; i < (few ? 26 : 64); i++) {
        const a = i * 2.39996, q = 1.5 * ((i * .618) % 1), b = i * 1.7;
        const at = i % 3 ? [2.45 + q * sin(a), NORTH + 1.05 + .7 * q * cos(a)] : [3.0 * sin(i * 3.7), 1.7 * cos(i * 2.3)];
        if (abs(at[0]) < 3.4 && abs(at[1]) < 2.1) s.leaf([at[0], .022, at[1]], [sin(b), .04, cos(b)], .20 + .12 * s.random(), .012, straw[i & 3], { droop: .1, steps: 2, kind: 'straw', shape: t => 1 - t ** 3 });
    }
    for (const [x, z, r] of [[WEST + .22, SOUTH - .20, .13], [-GATE - .24, SOUTH + .16, .10], [-WEST - .2, SOUTH + .1, .12], [WEST + .1, NORTH + .24, .15]]) stone(s, [x, .03, z], r);
}

// The milking pail: staves, two hoops of rope, a bent handle.
function pail(s) {
    const wide = y => .135 + .16 * y;
    s.lathe([[0, .03], [wide(0) - .02, .03], [wide(0) - .012, 0], ...[0, .08, .16, .24, .32].map(y => [wide(y), y]), [wide(.32) - .024, .325], [wide(.08) - .024, .08], [0, .075]],
        (x, y, z) => { const a = Math.atan2(x, z) / (2 * PI) * 12, gap = abs((a % 1 + 1) % 1 - .5) > .42; return mix(tone(OAK, gap ? .5 : .92 + .12 * sin(floor(a) * 5)), 0xf0d2a0, y > .315 ? .5 : 0); }, 'wood', { sides: 36 });
    for (const y of [.055, .235]) s.at([0, y, 0], null, 1, c => c.coil(wide(y) + .008, .012, 2, ROPE, 'straw', { steps: 16, wobble: 0 }));
    for (const e of [-1, 1]) s.box([e * .184, .36, 0], [.026, .13, .07], tone(OAK, .85), 'wood');
    s.tube(smooth([[-.185, .385, 0], [-.150, .50, .06], [0, .56, .09], [.150, .50, .06], [.185, .385, 0]], 9), .014, ROPE, 'straw', { sides: 5, steps: 14 });
}

// An old tree that the storms broke, leaning, with two places for a bird.
const LOW = [-.52, 1.335, .30], HIGH = [.70, 1.985, .10];
function snag(s, fed) {
    const bark = (t, u) => mix(mix(0x8d7a63, 0xc9b697, .5 + .5 * sin(u * 25 + 3 * sin(t * 9))), 0x6f8440, max(0, .30 - t) * 2.2);
    const ridges = (t, a) => 1 + .07 * sin(a * 5 + t * 6) + .05 * sin(a * 9 - t * 11);
    s.tube([[-.32, -.18, .02], [-.20, .45, .0], [.02, 1.05, -.03], [.26, 1.62, -.05], [.40, 2.08, -.06]], t => .205 * (1 - t) ** .8 + .075, bark, 'fur', { sides: 12, steps: 22, bump: ridges });
    // Splinters where the crown broke off.
    row(7, i => { const a = i / 7 * 2 * PI; s.leaf([.40 + .055 * sin(a), 2.03, -.06 + .055 * cos(a)], [.25 + .25 * sin(a), 1.2, .25 * cos(a)], .17 + .13 * abs(sin(i * 2.3)), .036, 0xe3c79b, { droop: 0, fold: .6, steps: 2, kind: 'wood', shape: t => 1 - t }); });
    const branch = (path, r, i) => s.tube(path, t => r * (1 - .55 * t), t => mix(DRIFT[0], DRIFT[2 + i], .5 + .5 * sin(t * 20 + i)), 'wood', { sides: 8, steps: 12, bump: ridges });
    branch([[.02, 1.02, -.02], [-.24, 1.24, .16], [-.52, 1.29, .30], [-.92, 1.36, .40]], .072, 0);
    branch([[.24, 1.58, -.05], [.44, 1.86, .06], [.70, 1.94, .10], [1.04, 2.10, .08]], .062, 1);
    branch([[-.70, 1.31, .35], [-.84, 1.50, .50], [-.86, 1.66, .54]], .030, 0);
    branch([[.30, 1.72, -.05], [.16, 2.00, -.20], [.10, 2.26, -.28]], .036, 1);
    for (const [a, l] of [[.3, .62], [1.6, .50], [2.8, .58], [4.0, .44], [5.2, .60]]) s.tube([[-.30 + .10 * sin(a), .20, .02 + .10 * cos(a)], [-.30 + l * .6 * sin(a), .055, .02 + l * .6 * cos(a)], [-.30 + l * sin(a), -.07, .02 + l * cos(a)]], [.085, .035], bark, 'fur', { sides: 7, steps: 6 });
    // Fungi like little shelves, and a creeper that found the trunk.
    for (const [x, y, z, a, r] of [[-.02, .78, .17, .1, .13], [.06, .92, .16, .3, .10], [-.22, .55, .18, -.3, .11]]) s.at([x, y, z], [.1, a, 0], 1, f => f.ball([0, 0, .03], [r, .030, r * .72], (u, v, w) => mix(0xf6dcae, 0xc97a3c, v > 0 ? .5 + .5 * sin(hypot(u, w) * 14) : 0), 'skin', { nu: 12, nv: 6 }));
    const vine = smooth([[-.40, .02, .20], [-.02, .42, .19], [-.22, .74, -.16], [.16, 1.06, -.16], [.20, 1.26, .13], [.16, 1.60, .08], [.40, 1.80, -.10]], 22);
    s.tube(vine, .015, 0x5f7a35, 'leaf', { sides: 4, steps: few ? 18 : 30 });
    vine.forEach((p, i) => { if (i && (!few || i % 2)) { const a = i * 2.4; s.leaf(p, [sin(a), .1, cos(a)], .15 + .04 * sin(i * 3), .062, [0x4f9a33, 0x86c24a, 0x3c8436][i % 3], { droop: .5, steps: 3 }); } });
    for (let i = 0; i < 11; i++) { const a = i * 2.4; s.leaf([-.30 + .22 * sin(a), 0, .05 + .22 * cos(a)], [sin(a), .9, cos(a)], .32 + .10 * sin(i * 3), .045, [0x5fa038, 0x86c24a][i % 2], { droop: .55, steps: 4 }); }
    for (const [x, z, r] of [[.42, -.30, .14], [-.86, -.16, .11], [.16, .46, .08]]) stone(s, [x, .03, z], r);
    if (!fed) return;
    // What he was fed: slices of papaya on a leaf, a banana skin, stones of mango.
    s.at([.44, .012, .56], [0, .5, 0], 1, f => {
        f.leaf([-.40, .012, 0], [1, .04, 0], .80, .22, 0x4f9a33, { droop: .02, fold: -.10, steps: 6 });
        for (const [x, z, a] of [[-.12, .02, .3], [.14, -.04, 2.2]]) f.at([x, .055, z], [0, a, 0], 1, q => {
            q.tube([[-.13, .045, 0], [0, -.012, 0], [.13, .045, 0]], t => .052 * sin(PI * (.12 + .76 * t)) + .006, 0xf28a35, 'skin', { sides: 9, steps: 9 });
            q.tube([[-.135, .032, 0], [0, -.034, 0], [.135, .032, 0]], t => .046 * sin(PI * (.12 + .76 * t)) + .006, 0xd9a43a, 'skin', { sides: 9, steps: 9 });
            row(5, i => q.ball([-.06 + .03 * i, .038 - .010 * abs(sin(i)), .012 * sin(i * 3)], .012, 0x2a2422, 'glass', { nu: 6, nv: 4 }));
        });
        f.at([.30, .02, .24], [0, .9, 0], 1, q => { for (const a of [-1.2, 0, 1.2, PI]) q.leaf([0, .05, 0], [sin(a), .10, cos(a)], .19, .036, 0xf5cf45, { droop: .55, fold: -.3, steps: 4, kind: 'skin' }); q.tube([[0, .04, 0], [0, .11, .02]], [.020, .010], 0x8a7a34, 'skin', { sides: 5, steps: 1 }); });
        f.ball([-.26, .05, .20], [.070, .040, .045], 0xe8b45a, 'straw', { nu: 9, nv: 6 });
        for (let i = 0; i < 6; i++) f.ball([.02 + .13 * sin(i * 2.4), .034, .20 + .07 * cos(i * 2.4)], .022, i % 2 ? 0xd2324a : 0x9a2140, 'glass', { nu: 7, nv: 5 });
    });
}

// `rough` 1 is the same thing from afar, with fewer triangles (sculpt.js).
const shapes = new Map();
function shape(name, draw, rough = 0) {
    const key = name + rough;
    if (!shapes.has(key)) {
        const model = new Sculpt(name.length * 31 + 7, rough);
        draw(model);
        shapes.set(key, crafted(model.geometry(), name));
    }
    return shapes.get(key);
}

export function homestead(map, world, hero) {
    const root = new T.Group(), shown = new Map();
    world.root.add(root);
    let places = [], tame = null, call = {}, seconds = 0, here = [0, 0];
    const heightAt = (x, z) => max(.025, world.height(x, z));

    // A flat model laid over the ground below it: tiles from its middle, on a net of heights.
    function settled(geometry, tx, tz, wide, deep) {
        const flat = heightAt(tx, tz), nx = wide * 3, nz = deep * 3, net = [];
        for (let j = 0; j <= nz; j++) for (let i = 0; i <= nx; i++) net.push(heightAt(tx + (i / nx - .5) * wide, tz + (j / nz - .5) * deep) - flat);
        const at = (x, z) => {
            const u = min(nx - 1e-6, max(0, (x / TILE / wide + .5) * nx)), v = min(nz - 1e-6, max(0, (z / TILE / deep + .5) * nz)), i = floor(u), j = floor(v), k = j * (nx + 1) + i;
            return (net[k] * (1 - u + i) + net[k + 1] * (u - i)) * (1 - v + j) + (net[k + nx + 1] * (1 - u + i) + net[k + nx + 2] * (u - i)) * (v - j);
        };
        if (net.every(h => abs(h) < .004)) return { geometry, at };
        const own = geometry.clone(), { position } = own.attributes;
        for (let i = 0; i < position.count; i++) position.setY(i, position.getY(i) + at(position.getX(i), position.getZ(i)));
        own.computeBoundingSphere();
        own.userData = { ...geometry.userData, own: true };
        return { geometry: own, at };
    }
    function put(geometry, material = world.weathered) {
        const mesh = new T.Mesh(geometry, material);
        mesh.castShadow = mesh.receiveShadow = true;
        return mesh;
    }

    function perch(tile, trust) {
        const model = new T.Group(), tx = tile % 180, tz = floor(tile / 180), bird = parrotBird(world), act = perching(bird, tile % 7 + 1);
        model.position.set(tx * TILE, heightAt(tx, tz), tz * TILE);
        const spot = trust > 1 ? LOW : HIGH, facing = trust > 1 ? .30 : -.15;
        bird.mesh.position.set(...spot);
        bird.mesh.rotation.y = facing;
        model.add(put(shape('snag' + (trust ? ' fed' : ''), s => snag(s, trust > 0))), bird.mesh);
        // Until he is fed he watches every step, his wings half open.
        const animate = (dt, away) => {
            const dx = here[0] - tx - spot[0] / TILE, dz = here[1] - tz - spot[2] / TILE, watch = Math.atan2(sin(Math.atan2(dx, dz) - facing), cos(Math.atan2(dx, dz) - facing));
            const wary = trust ? 0 : max(0, min(1, (3.4 - away) / 1.8));
            const open = act(dt, seconds, away < 8 && abs(watch) < 2.2 ? watch : null, wary);
            bird.open += (open - bird.open) * (1 - Math.exp(-dt * 10));
            bird.beat = -1.2 + .25 * sin(seconds * 9) * wary;
            bird.glide = 0;
            bird.strength = .8;
            bird.rise = .62 - .22 * wary;
            bird.pose();
        };
        return { model, animate, tx, tz };
    }
    // Two models in one buffer (withShade): near him the full one is drawn, from afar the
    // simple one, and the sun always takes the simple one.
    function levels(mesh) {
        const { geometry } = mesh, { shade } = geometry.userData, full = geometry.userData.full ??= geometry.drawRange.count;
        let far = false;
        const range = simple => simple ? geometry.setDrawRange(full, shade) : geometry.setDrawRange(0, full);
        mesh.onBeforeShadow = () => range(true);
        mesh.onAfterShadow = () => range(far);
        range(false);
        return away => range(far = away > CLOSE);
    }
    function corral(tile, goats, milked) {
        const model = new T.Group(), tx = tile % 180 + 1, tz = floor(tile / 180) + .5, both = withShade(shape('pen', pen), shape('pen', pen, 1));
        const { geometry, at } = settled(both, tx, tz, 3, 2), animals = herd(world, tile, heightAt), hero = { x: 0, z: 0 };
        const fence = put(geometry), bucket = put(shape('pail', pail)), finer = levels(fence);
        fence.position.set(tx * TILE, heightAt(tx, tz), tz * TILE);
        bucket.position.set(1.16, at(1.16, 2.50), 2.50);
        bucket.rotation.y = .7;
        fence.add(bucket);
        model.add(fence, animals.root);
        const set = (count, done) => { animals.set(count); bucket.visible = !done; };
        set(goats, milked);
        const animate = (dt, away) => {
            hero.x = (here[0] - tx) * TILE; hero.z = (here[1] - tz) * TILE;
            finer(away);
            animals.update(dt, seconds, hero, away > CLOSE);
        };
        return { model, animate, set, tx, tz };
    }
    function garden(beds) {
        const [first] = beds, tx = first[1] % 180, tz = floor(first[1] / 180), n = beds.length, middle = tx + (n - 1) / 2;
        const plan = beds.map(([, , crop, state], i) => [i, crop, state & 3, state >> 2 & 1]);
        const flat = withShade(gardenShape(plan), gardenShape(plan, 1)).translate(-(n - 1) / 2 * BED, 0, 0), { geometry } = settled(flat, middle, tz, n, 1);
        geometry.userData.own = true;
        const model = put(geometry), finer = levels(model);
        model.position.set(middle * TILE, heightAt(middle, tz), tz * TILE);
        model.updateMatrix();
        model.matrixAutoUpdate = false;
        const animate = (dt, away) => {
            finer(away);
            // A breath of wind: what stands higher leans further, the earth stays.
            const { elements } = model.matrix;
            elements[4] = .022 * sin(seconds * 1.3) + .012 * sin(seconds * 2.9 + 1);
            elements[6] = .014 * sin(seconds * 1.7 + 2);
            model.matrixWorldNeedsUpdate = true;
        };
        return { model, animate, tx: middle, tz };
    }
    const friday = fridays(world, hero, here, { heightAt, settled, levels, put });
    const sea = livingSea(map, world, hero, { root, heightAt, settled, levels, put });
    // Beds side by side are one garden.
    function rows(list) {
        const beds = list.filter(([kind]) => kind === BEDS).sort((a, b) => a[1] - b[1]), out = [];
        for (const bed of beds) {
            const last = out.at(-1)?.at(-1);
            if (last && bed[1] === last[1] + 1 && bed[1] % 180) out.at(-1).push(bed); else out.push([bed]);
        }
        return out;
    }
    function drop(key) {
        const { model, dispose } = shown.get(key);
        root.remove(model);
        dispose?.();
        model.traverse(o => { if (o.geometry?.userData.own) o.geometry.dispose(); o.skeleton?.dispose(); });
        shown.delete(key);
    }
    const build = {
        [PERCH]: ([, tile, trust]) => perch(tile, trust), [PEN]: ([, tile, goats, milked]) => corral(tile, goats, milked),
        ...friday.build, ...sea.build,
    };
    // What only changes its ways keeps its model.
    const lasting = { [PEN]: 'pen', [FRIDAY]: 'friday' };

    return {
        // What the game says: `home` when something changed, the parrot in every frame.
        update(state) {
            const { home, parrot, alarm, x, z, hour, field, fight, moving, afloat, yaw, room } = state;
            here[0] = x; here[1] = z;
            friday.update({ home, hour, x, z });
            sea.update(state);
            if (home) {
                places = [
                    ...home.filter(([kind]) => kind !== BEDS).map(entry => ({ key: lasting[entry[0]] ? `${lasting[entry[0]]} ${entry[1]}` : String(entry), entry, tx: entry[1] % 180, tz: floor(entry[1] / 180), seen: reach[entry[0]], make: () => build[entry[0]]?.(entry) })),
                    ...rows(home).map(beds => ({ key: String(beds), tx: beds[0][1] % 180, tz: floor(beds[0][1] / 180), make: () => garden(beds) })),
                ];
                const now = new Set(places.map(place => place.key));
                for (const key of [...shown.keys()]) if (!now.has(key)) drop(key);
                for (const { key, entry } of places) shown.get(key)?.set?.(entry[2], entry[3]);
                const bare = new Map();
                for (const [kind, tile, stage, way] of home) if (kind === BEDS) bare.set(tile, 1); else if (kind === PEN) for (let i = 0; i < 6; i++) bare.set(tile + i % 3 + 180 * floor(i / 3), 1);
                else { friday.bare(kind, tile, stage, t => bare.set(t, 1)); sea.bare(kind, tile, stage, way, t => bare.set(t, 1)); }
                world.bare?.(bare);
            }
            // One new thing in a frame: modelling them all at once would be felt.
            let busy = false;
            for (const { key, tx, tz, seen = SEEN, make } of places) {
                const near = hypot(tx - x, tz - z) < seen;
                if (near && !busy && !shown.has(key)) { busy = true; const built = make(); if (built) { shown.set(key, built); root.add(built.model); } }
                if (shown.has(key)) shown.get(key).model.visible = near;
            }
            if (parrot === undefined) { if (tame) { root.remove(tame.mesh); tame.mesh.skeleton.dispose(); tame = null; } }
            else {
                if (!tame) { root.add((tame = companion(world, hero)).mesh); tame.mesh.userData.company = true; }
                call = { alarmed: parrot === 1, angle: alarm ?? 0, yaw: yaw ?? 0, moving, still: !!(field || fight?.draw || room), afloat };
            }
        },
        // After Robinson has been moved and posed.
        animate(dt) {
            seconds += dt;
            tame?.update(dt, call);
            for (const { model, animate, tx, tz } of shown.values()) if (animate && model.visible) animate(dt, hypot(tx - here[0], tz - here[1]));
            friday.animate();
            sea.animate(dt);
        },
    };
}
