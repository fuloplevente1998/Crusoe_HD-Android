import * as T from 'three';
import { Shape, V, addTrees, pick, radial, rng } from './plant-shapes.js';
import { sheetUV } from './leaf-paint.js';

// Trees of the wild corners, after the user's Muse pictures: mangroves on arching roots and bearded giants in the swamp,
// thirsty twisted ones on the rocky north-east, a wind-bent one on the shore of the small islands and a mossy, crooked
// one in the forest of Fog Island. `far` as in trees.js: everything stays in its place on fewer triangles.
const TAU = Math.PI * 2, GOLDEN = 2.39996, UP = V(0, 1, 0);
const { clamp, lerp } = T.MathUtils;

// A flat or round cloud of small leaves: cupped cards, light on top.
function clump(out, random, at, size, colours, { cards = 6, lift = .4, round = .75, from = at } = {}) {
    const outward = q => q.clone().sub(at).multiplyScalar(1.1 / size).setY(round + .6 * (q.y - at.y) / size).add(V().subVectors(q, from).setY(0).normalize().multiplyScalar(.3)).normalize();
    for (let i = 0; i < cards; i++) {
        const d = radial(i * GOLDEN + size * 7).multiplyScalar(size * .46 * Math.sqrt((i + .2) / cards));
        const high = lift * size * (.5 - (i + .3) / cards), facing = V(d.x * 1.3 + .4 * (random() - .5), size * .8, d.z * 1.3 + .4 * (random() - .5));
        out.patch('spray', at.clone().add(d).setY(at.y + high), facing, random() * TAU, size * (.92 + .3 * random()), outward, pick(colours, random()),
            q => clamp(1.05 + .55 * (q.y - at.y) / size, .62, 1.45));
    }
}
// Moss on the upper side of what is drawn from vertex `from` on, with ragged edges.
const greens = [new T.Color(0x6a9434), new T.Color(0x86a848), new T.Color(0xaebf94)];
function mossy(out, from, least = .1) {
    const c = new T.Color();
    for (let i = from; i < out.position.length / 3; i++) {
        const [x, y, z] = out.position.slice(3 * i, 3 * i + 3), much = out.normal[3 * i + 1] + .55 * Math.sin(x * 9 + y * 6) * Math.cos(z * 8 - y * 5);
        if (much > least) c.fromArray(out.color, 3 * i).lerp(greens[Math.floor(Math.abs(Math.sin(i * 7.3)) * 2.99)], clamp((much - least) * 4, .3, .95)).toArray(out.color, 3 * i);
    }
}
const groove = (n, k = 0) => (t, a) => .80 + .20 * Math.sin(a * n + t * 5 + k) * Math.sin(a * (n + 3) - t * 3);

// Swamp: the trunk stands above the water on a dome of red-brown roots.
function mangrove(far) {
    const out = new Shape(), random = rng(3021), wood = [0x8a4d30, 0x743c26, 0x9c6040], hub = V(.05, 1.25, 0), leaves = [0x58a63a, 0x469238, 0x72bb42, 0x3a8240];
    for (let i = 0; i < 9; i++) {
        const d = radial(i * GOLDEN + .5 * random()), wide = .78 + .42 * random(), high = 1.02 + .30 * random(), p = t => d.clone().multiplyScalar(wide * t);
        out.tube([hub.clone().setY(high + .1).addScaledVector(d, .04), p(.42).setY(high + .02), p(.84).setY(high * .55), p(1).setY(-.55)], t => .078 - .034 * t, wood[i % 3],
            { sides: far ? 3 : 6, steps: far ? 3 : 7, tone: t => 1.12 - .5 * t });
        // Some of them part above the water.
        if (!far && i % 2) out.tube([p(.80).setY(high * .62), p(.90).addScaledVector(radial(i * GOLDEN + 1.4), .16).setY(high * .30), p(.92).addScaledVector(radial(i * GOLDEN + 1.4), .26).setY(-.5)], t => .040 - .012 * t, wood[i % 3], { sides: 4, steps: 3, tone: t => .95 - .4 * t });
    }
    const crotch = V(-.06, 2.0, .05);
    out.tube([V(.02, .95, 0), V(.07, 1.5, -.02), crotch], t => .19 - .05 * t, wood[0], { sides: far ? 5 : 9, steps: far ? 2 : 5, tone: groove(4) });
    for (let i = 0; i < 6; i++) {
        const a = i * TAU / 6 + .5 * random(), d = radial(a), reach = (i % 2 ? .82 : 1.28) * (.9 + .2 * random()), high = i % 2 ? 1.35 : .78, at = t => crotch.clone().addScaledVector(d, reach * t).setY(crotch.y + high * Math.sin(t * 1.8));
        out.tube([crotch.clone().setY(1.85), at(.35), at(.7), at(1)], t => .085 * (1 - t) + .02, wood[1], { sides: far ? 3 : 6, steps: far ? 2 : 4 });
        clump(out, random, at(1).add(V(0, .08, 0)), 1.12, leaves, { cards: 8, lift: .62, from: crotch });
        clump(out, random, at(.82).addScaledVector(radial(a + 1.5 * (i % 2 ? 1 : -1)), .55).add(V(0, .05, 0)), .92, leaves, { cards: 6, lift: .55, from: crotch });
    }
    clump(out, random, crotch.clone().setY(3.42), 1.25, leaves, { cards: 9, lift: .6, from: crotch });
    return out;
}

// Swamp: a tall trunk that flares into folds at the foot, flat boughs and beards of grey moss.
function cypress(far) {
    const out = new Shape(), random = rng(880), wood = 0x8a5736, top = 4.7;
    const spine = t => V(.16 * Math.sin(t * 3.1), -.5 + (top + .5) * t, .10 * Math.sin(t * 5));
    const fold = a => .5 + .5 * Math.sin(a * 6 + .8 * Math.sin(a * 2));
    out.tube([0, .1, .2, .35, .6, 1].map(spine), (t, a) => .21 - .13 * t + .66 * (1 - t) ** 6 * (far ? .8 : .40 + .95 * fold(a)), wood,
        { sides: far ? 6 : 18, steps: far ? 6 : 15, tone: (t, a) => (far ? .95 : .62 + .48 * lerp(1, fold(a), (1 - t) ** 4)) * (.8 + .35 * t) });
    mossy(out, 0, .32);
    // Knees of the roots stand around it.
    for (let i = 0; i < 5; i++) { const d = radial(i * 1.4 + .4).multiplyScalar(.85 + .15 * random()); if (!far) out.tube([d.clone().setY(-.5), d.clone().setY(.05), d.clone().multiplyScalar(1.03).setY(.30 + .16 * random())], t => .085 * (1.1 - .8 * t), wood, { sides: 5, steps: 2, tone: t => .7 + .4 * t }); }
    const boughs = [0x55983f, 0x438a45, 0x6cab45, 0x377a42];
    for (let i = 0; i < 9; i++) {
        const t = .62 + .042 * i, hub = spine(t), a = i * GOLDEN + .4, d = radial(a), reach = lerp(1.75, .75, i / 8) * (.9 + .2 * random());
        const at = u => hub.clone().addScaledVector(d, reach * u).setY(hub.y + reach * (.34 * u - .16 * u * u));
        out.tube([at(0), at(.5), at(1)], u => .075 * (1 - u) + .018, wood, { sides: far ? 3 : 5, steps: far ? 2 : 4 });
        clump(out, random, at(.95), 1.02, boughs, { cards: 5, lift: .30, from: hub });
        if (i < 7) clump(out, random, at(.5).addScaledVector(radial(a + 1.57), .38), .84, boughs, { cards: 4, lift: .30, from: hub });
        // Beards hang from the bough.
        for (let k = 0; k < (i < 7 ? 3 : 1); k++) {
            const p = at(.42 + .27 * k).addScaledVector(radial(a + 1.57), .34 * (random() - .5)), x = radial(a + 2.6 * random()), long = .85 + .75 * random(), wide = .20 + .12 * random(), n = d.clone().setY(.5).normalize();
            const [q, r, s, u] = [[0, 0], [1, 0], [0, 1], [1, 1]].map(([m, v]) => out.vertex(p.clone().addScaledVector(x, (m - .5) * 2 * wide).add(V(0, .04 - long * v, 0)), n, 0xa9b080, 1.12 - .3 * v, sheetUV('grass', m, v)));
            out.index.push(q, r, s, s, r, u);
        }
    }
    clump(out, random, spine(1).add(V(0, .1, 0)), 1.05, boughs, { cards: 6, lift: .3 });
    return out;
}

// The rocky north-east: a twisted trunk that holds the stones with its roots, and small flat pads of olive leaves.
function thirsty(far) {
    const out = new Shape(), random = rng(5150), wood = 0x7d4a30, olive = [0x7f8a3c, 0x6d7d36, 0x969546, 0x5f7033];
    const bole = [V(-.10, -.25, 0), V(.10, .45, .06), V(-.16, 1.05, -.05), V(.06, 1.65, .05)];
    out.tube(bole, (t, a) => .155 - .035 * t + .17 * (1 - t) ** 5 + (far ? 0 : .028 * Math.sin(a * 3 + t * 9)), wood, { sides: far ? 5 : 11, steps: far ? 4 : 11, tone: groove(3) });
    for (let i = 0; i < 5; i++) {
        const d = radial(i * 1.3 + .3), long = .42 + .2 * random();
        out.tube([V(0, .24, 0).addScaledVector(d, .08), d.clone().multiplyScalar(long * .6).setY(.10), d.clone().multiplyScalar(long).setY(-.12)], t => .075 * (1.1 - .75 * t), wood, { sides: far ? 3 : 5, steps: far ? 1 : 3, tone: t => .95 - .25 * t });
    }
    const crook = [[.2, 1.45, 1.55, 1], [2.3, 1.25, 1.15, 0], [3.5, 1.10, 1.75, 1], [5.0, 1.35, .95, 0], [1.2, .55, 2.0, 1]];
    for (const [a, reach, rise, twig] of crook) {
        const d = radial(a), side = radial(a + 1.57), from = V(.05, 1.52, .04), at = (t, bend = 0) => from.clone().addScaledVector(d, reach * t).addScaledVector(side, bend).setY(from.y + rise * t ** 1.3);
        out.tube([from, at(.33, .16), at(.66, -.08), at(1)], t => .085 * (1 - t) + .022, wood, { sides: far ? 3 : 7, steps: far ? 3 : 7, tone: groove(3, a) });
        clump(out, random, at(1).add(V(0, .06, 0)), .86, olive, { cards: 5, lift: .12, from: V(0, 2, 0) });
        const tip = at(.62).addScaledVector(side, twig ? .52 : -.50).add(V(0, .30, 0));
        out.tube([at(.45, .04), at(.55).addScaledVector(side, twig ? .2 : -.2).add(V(0, .12, 0)), tip], t => .038 - .024 * t, wood, { sides: far ? 3 : 5, steps: far ? 1 : 3 });
        clump(out, random, tip, .64, olive, { cards: 4, lift: .12, from: V(0, 2, 0) });
        // A dead branch now and then.
        if (!far && twig) out.tube([at(.78), at(.9).addScaledVector(side, -.22).add(V(0, .04, 0)), at(.92).addScaledVector(side, -.34).add(V(0, .02, 0))], t => .026 * (1.15 - t), 0x9a836c, { sides: 3, steps: 2 });
    }
    return out;
}

// The shore of the small islands: the sea wind has laid the crown down to one side. It grows beside a palm, away from its crown (-x).
function windswept(far) {
    const out = new Shape(), random = rng(63), wood = 0x7a5138, tufts = [0x5a9440, 0x47863e, 0x73a848, 0x397338];
    const line = [V(-.14, -.25, .10), V(-.20, .45, .12), V(-.52, 1.0, .02), V(-1.05, 1.36, -.06), V(-1.55, 1.62, .04)], curve = new T.CatmullRomCurve3(line);
    out.tube(line, (t, a) => .125 - .07 * t + .10 * (1 - t) ** 6 + (far ? 0 : .012 * Math.sin(a * 4 + t * 11)), wood, { sides: far ? 4 : 10, steps: far ? 4 : 12, tone: groove(4) });
    for (const [t, side, long, rise, size] of [[.42, 1, .55, .55, .82], [.55, -1, .62, .62, .92], [.70, 1, .70, .42, .90], [.80, -1, .60, .40, .86], [.55, 0, .30, .95, .95], [1, 0, .35, .35, .98], [.82, 0, .15, .74, 1.0]]) {
        const from = curve.getPoint(t), tip = from.clone().add(V(-.52 * long - .15, rise, side * long));
        out.tube([from, from.clone().lerp(tip, .5).add(V(.05, .10, 0)), tip], u => .045 * (1.1 - .7 * u), wood, { sides: far ? 3 : 5, steps: far ? 1 : 3 });
        // Each cloud is drawn out with the wind.
        clump(out, random, tip, size, tufts, { cards: 5, lift: .20, from: V(-.6, 1.4, 0) });
        clump(out, random, tip.clone().add(V(-.42, .13, .04 * side)), size * .66, tufts, { cards: 3, lift: .15, from: V(-.6, 1.4, 0) });
    }
    return out;
}

// Fog Island: an old crooked tree with moss and pale lichen on its bark, round dark crowns. Beside a palm too.
function gnarled(far) {
    const out = new Shape(), random = rng(417), wood = 0x80583a, tufts = [0x3c7a40, 0x2f6a3c, 0x4f8d44, 0x28583a];
    const line = [V(-.12, -.25, -.08), V(-.12, .35, -.10), V(-.42, .85, .04), V(-.40, 1.35, .10), V(-.85, 1.80, -.02)], curve = new T.CatmullRomCurve3(line);
    out.tube(line, (t, a) => .165 - .055 * t + .13 * (1 - t) ** 5 + (far ? 0 : .020 * Math.sin(a * 4 + t * 9)), wood, { sides: far ? 5 : 11, steps: far ? 5 : 12, tone: groove(3) });
    mossy(out, 0, -.05);
    for (const [t, dx, dy, dz, size] of [[.62, .42, .92, .62, .98], [.70, .10, 1.10, -.60, 1.02], [1, -.45, .62, .35, 1.02], [1, -.35, .30, -.72, .86], [.84, -.10, 1.05, .08, .94]]) {
        const from = curve.getPoint(t), tip = from.clone().add(V(dx, dy, dz));
        out.tube([from, from.clone().add(V(dx * .6, dy * .35, dz * .5)), tip], u => .070 * (1.1 - .7 * u), wood, { sides: far ? 3 : 6, steps: far ? 2 : 4, tone: groove(3, dx) });
        clump(out, random, tip, size, tufts, { cards: 8, lift: .62, round: .5, from: V(-.6, 2.3, 0) });
    }
    return out;
}

// The last two share the tile of a palm. They are trees too (`isTree`), but not for the way around the trunk (bulk.js, gaps.js).
addTrees({ treeMangrove: mangrove, treeCypress: cypress, treeThirsty: thirsty, windTree: windswept, mossTree: gnarled });
