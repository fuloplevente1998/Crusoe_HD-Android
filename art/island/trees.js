import * as T from 'three';
import { Shape, V, addTrees, pick, radial, rng } from './plant-shapes.js';

// The broadleaf trees of the island (biomes.js decides where each one grows).
// Two families: plants with large leaves you can count, and airy crowns on
// visible limbs. `far` keeps every leaf, limb and card in its place and only
// drops the vertices along them, so a tree never changes shape as you walk up.
const TAU = Math.PI * 2, GOLDEN = 2.39996;
const { clamp, lerp } = T.MathUtils;
const byAge = (list, age) => list[Math.floor(age * (list.length - .01))];

// A ring of broad leaves round a twig, with a bright young tuft in its heart.
function whorl(out, tip, heading, size, random, far, count = 7) {
    const light = .92 + .22 * clamp((tip.y - 2) / 2.6, 0, 1);
    for (let i = 0; i < count; i++) {
        const d = radial(heading + i * TAU / count + .35 * (random() - .5)), ripe = random() > .985;
        out.leaf('almond', tip.clone().addScaledVector(d, .03), d.setY(.42 + .25 * random()), size * (.9 + .3 * random()), size * .33, {
            droop: .42 + .12 * random(), fold: .32, steps: far ? 1 : 2, flat: far, twist: .5 * (random() - .5), tone: light,
            colour: ripe ? 0xd9572b : pick([0x3f9a44, 0x2f8a48, 0x55ab42, 0x25784a], random()) });
    }
    for (let i = 0; i < 3; i++) {
        out.leaf('almond', tip, radial(heading + .4 + i * TAU / 3).setY(1.5), size * .62, size * .2,
            { droop: .3, fold: .4, steps: 1, flat: far, colour: pick([0x94cc4c, 0x7cc046], random()), tone: 1.12 });
    }
}

// The broad jungle tree: rising limbs round one stem on spreading roots carry a full round crown.
const almond = (seed, tiers) => far => {
    const out = new Shape(), random = rng(seed), top = tiers.at(-1)[0], wood = 0x94613c;
    const spine = t => V(.1 * Math.sin(t * 4 + seed) * t, -.2 + (top + .2) * t, .09 * Math.cos(t * 3 + seed) * t);
    out.tube([0, .25, .5, .75, 1].map(spine), (t, a) => (.075 + .13 * (1 - t) + .22 * (1 - t) ** 7 * (far ? 1 : 1 + .32 * Math.sin(a * 5))) * (far ? 1 : 1 + .08 * Math.sin(a * 5)),
        wood, { sides: far ? 5 : 12, steps: far ? 5 : 12, tone: (t, a) => .84 + .16 * Math.sin(a * 3 + t * 7) });
    tiers.forEach(([y, reach, count, twigs = 2], tier) => {
        const hub = spine((y + .2) / (top + .2));
        for (let i = 0; i < count; i++) {
            const a = tier * .7 + seed + i * TAU / count + .3 * (random() - .5), length = reach * (.88 + .24 * random());
            const rise = .22 + .15 * random() + .13 * (i % 2), d = radial(a);
            const at = t => hub.clone().addScaledVector(d, length * t).setY(hub.y + length * rise * Math.sin(t * 1.9));
            out.tube([at(0), at(.35), at(.7), at(1)], t => .055 * (1 - t) + .02, wood, { sides: far ? 3 : 5, steps: far ? 2 : 4 });
            whorl(out, at(1), a, .87, random, far);
            for (const side of [[], [i % 2 ? 1 : -1], [-1, 1]][twigs]) {
                const fork = at(.5 + .12 * random()), twig = fork.clone().addScaledVector(radial(a + side * 1.05), length * .42).setY(fork.y + .12);
                out.tube([fork, fork.clone().lerp(twig, .5).setY(fork.y + .09), twig], () => .018, wood, { sides: 3, steps: far ? 1 : 3 });
                whorl(out, twig, a + side, .76, random, far, 6);
            }
        }
    });
    whorl(out, spine(1), 0, .74, random, far);
    return out;
};

function treeFern(far) {
    const out = new Shape(), random = rng(5), top = V(.22, 2.75, .05);
    out.tube([V(0, -.2, 0), V(-.05, .8, 0), V(.06, 1.8, .03), top], (t, a) => (.13 + .13 * (1 - t) ** 3) * (far ? 1 : 1 + .1 * Math.sin(a * 7 + t * 40)),
        0x7a4e32, { sides: far ? 5 : 9, steps: far ? 4 : 26, tone: (t, a) => far ? .9 : .7 + .35 * Math.abs(Math.sin(t * 34 + a)) });
    // A skirt of last year's fronds hangs under the crown.
    for (let i = 0; i < 5; i++) {
        out.leaf('fern', V(.22, 2.6, .05), radial(i * 1.3 + .5).setY(-.25), 1, .2, { droop: .9, steps: far ? 2 : 4, flat: far, colour: 0x9a6a3a, tone: .8 });
    }
    for (let i = 0; i < 19; i++) {
        const age = i / 18;
        out.leaf('fern', top, radial(i * GOLDEN).setY(lerp(1.5, .18, age ** .8)), lerp(1.7, 2.35, Math.sin(age * 2.4)), .52, {
            droop: lerp(.35, .5, age), fold: .35, steps: far ? 3 : 8, flat: far, twist: .3 * (random() - .5), tone: 1.08,
            colour: byAge([0x9ed052, 0x6cb944, 0x46a348, 0x2f8c4b], age) });
    }
    return out;
}

function banana(far) {
    const out = new Shape(), random = rng(8);
    for (const [reach, a, height, count] of [[0, 0, 2, 8], [.55, 2.1, 1.45, 6], [.5, 4.4, 1.1, 6]]) {
        const foot = radial(a).multiplyScalar(reach), top = foot.clone().multiplyScalar(1.35).setY(height);
        out.tube([foot.clone().setY(-.15), foot.clone().multiplyScalar(1.1).setY(height * .5), top], t => .16 * (1 - .45 * t), 0xa9b45a,
            { sides: far ? 5 : 9, steps: far ? 2 : 6, tone: t => .75 + .35 * t });
        for (let i = 0; i < count; i++) {
            const age = i / (count - 1), d = radial(i * GOLDEN + height).setY(lerp(2.6, .35, age));
            const length = lerp(1.7, 2, random()) * (reach ? .82 : 1), neck = top.clone().addScaledVector(d.clone().normalize(), .28);
            out.tube([top, neck], t => .05 - .02 * t, 0x9cc050, { sides: far ? 3 : 5, steps: 1 });
            out.leaf('banana', neck, d, length, length * .24, { droop: lerp(.30, .68, age), fold: .35, steps: far ? 3 : 8, flat: far,
                twist: .5 * (random() - .5), tone: 1.1, colour: byAge([0xa8d957, 0x74c24a, 0x4cae4d, 0x379c50], age) });
        }
    }
    // Dry sheaths round the oldest foot.
    out.tube([V(0, -.15, 0), V(0, .2, 0), V(0, .62, 0)], (t, a) => .235 - .055 * t + (far ? 0 : .02 * Math.sin(a * 3 + t * 9)), 0xa87c4c, { sides: far ? 5 : 9, steps: far ? 1 : 3, tone: t => .75 + .4 * t });
    // One hanging bunch of fruit, with the violet bud below it.
    const bend = V(.5, 2.12, .28), bud = V(.62, 1.35, .35);
    if (!far) out.tube([V(.1, 2, .05), bend, bud], () => .03, 0x8f9a45, { sides: 5, steps: 6 });
    for (let i = 0; i < 16; i++) {
        const p = bend.clone().lerp(bud, .25 + .04 * i), d = radial(i * GOLDEN);
        out.tube([p, p.clone().addScaledVector(d, .1), p.clone().addScaledVector(d, .13).setY(p.y + .12)], t => .032 * Math.sin(.4 + t * 2.4),
            0xe9c23c, { sides: far ? 3 : 5, steps: far ? 1 : 3 });
    }
    out.leaf('leaflet', bud, V(.1, -1, 0), .3, .09, { droop: 0, steps: 2, colour: 0x8c2f4a });
    return out;
}

// Traveller's palm: one flat fan of paddles on long stalks.
function ravenala(far) {
    const out = new Shape(), random = rng(3), hub = V(0, 1.55, 0), count = 15;
    out.tube([V(0, -.2, 0), V(.02, .8, 0), hub], t => .17 * (1 - .25 * t), 0x9b7a55,
        { sides: far ? 5 : 10, steps: far ? 2 : 22, tone: t => far ? .95 : .72 + .35 * Math.abs(Math.sin(t * 36)) });
    for (let i = 0; i < count; i++) {
        const a = lerp(-1.36, 1.36, i / (count - 1)), d = V(Math.sin(a), Math.cos(a) + .02, i % 2 ? .035 : -.035);
        const foot = hub.clone().setX(.13 * Math.sin(a)), neck = foot.clone().addScaledVector(d, 1.25 + .12 * random());
        out.tube([foot, foot.clone().lerp(neck, .5), neck], t => .05 - .025 * t, 0xb3c062, { sides: far ? 3 : 6, steps: 2, tone: t => .85 + .3 * t });
        out.leaf('banana', neck, d, 1.6 + .2 * random(), .31, { droop: .08 + .12 * Math.abs(Math.sin(a)), fold: .22, steps: far ? 2 : 6, flat: far,
            twist: Math.abs(d.x) < .02 ? 0 : Math.PI / 2 + .35 * (random() - .5), tone: 1.08, colour: pick([0x66b84a, 0x4fa94b, 0x83c74f], random()) });
    }
    return out;
}

// Screw pine: stands on stilts, a spiral of straps at the end of each arm.
function pandanus(far) {
    const out = new Shape(), random = rng(12), fork = V(0, 1.7, 0), wood = 0xad8154;
    const rings = t => far ? .95 : .8 + .25 * Math.abs(Math.sin(t * 22));
    for (let i = 0; i < 8; i++) {
        const d = radial(i * TAU / 8 + .2);
        out.tube([V(0, 1 + .12 * (i % 3), 0), d.clone().multiplyScalar(.3).setY(.62), d.clone().multiplyScalar(.62).setY(-.15)],
            t => .05 - .012 * t, wood, { sides: far ? 3 : 6, steps: far ? 2 : 5, tone: t => 1 - .25 * t });
    }
    out.tube([V(0, .55, 0), V(.03, 1.1, 0), fork], t => .13 - .02 * t, wood, { sides: far ? 4 : 9, steps: far ? 2 : 12, tone: rings });
    for (let k = 0; k < 4; k++) {
        const d = radial(k * TAU / 4 + .5), tip = d.clone().multiplyScalar(k ? .85 : .25).setY(2.65 + .35 * random() + (k ? 0 : .45));
        out.tube([fork, fork.clone().lerp(tip, .5).addScaledVector(d, .13), tip], t => .09 - .02 * t, wood,
            { sides: far ? 3 : 7, steps: far ? 2 : 10, tone: rings });
        for (let i = 0; i < 30; i++) {
            const age = i / 29;
            out.leaf('strap', tip.clone().setY(tip.y + .22 * (1 - age)), radial(i * 2.05).setY(lerp(2.4, .12, age)), lerp(.85, 1.3, Math.sin(age * 2.3)),
                .085, { droop: lerp(.25, .65, age), fold: .55, steps: far ? 2 : 3, flat: far, tone: 1.05, colour: byAge([0xa9d45a, 0x78bb4c, 0x4f9f4c, 0x3b8a50], age) });
        }
        if (k % 2) out.heart(tip.clone().addScaledVector(d, .2).setY(tip.y - .3), .17, 1.15, k, far ? 0 : 1, 0xe07a2c);
    }
    return out;
}

// Rain tree family: limbs fork, and flat clouds of small leaves float on them.
const LEAVES = [0x86b84a, 0x9cc552, 0x6fa648, 0xb2d05c];
const airy = ({ seed, limbs, reach, fork, height, spread, size, bloom = 0 }) => far => {
    const out = new Shape(), random = rng(seed), crotch = V(.06, fork, 0), wood = 0x8a5c3a;
    const groove = (t, a) => .8 + .2 * Math.sin(a * 4 + t * 5) * Math.sin(a * 7);
    out.tube([V(0, -.2, 0), V(-.05, fork * .5, .03), crotch], (t, a) => (.17 + .05 * (1 - t) + .26 * (1 - t) ** 5) * (far ? 1 : 1 + .1 * Math.sin(a * 5 + t * 2)),
        wood, { sides: far ? 6 : 14, steps: far ? 3 : 8, tone: groove });
    function cloud(p, turn) {
        const away = V(), flowering = random() < bloom;
        const outward = q => q.clone().sub(p).multiplyScalar(.7).setY(.75).add(away.subVectors(q, crotch).normalize().multiplyScalar(.4)).normalize();
        for (let i = 0; i < 6; i++) {
            const d = radial(i * GOLDEN + turn * 9).multiplyScalar(size * .42 * Math.sqrt((i + .3) / 6));
            const facing = V(d.x * .9 + .5 * (random() - .5), 1, d.z * .9 + .5 * (random() - .5));
            const red = flowering && i > 1;
            out.patch('spray', p.clone().add(d).setY(p.y + (red ? .08 : 0) + .12 * (random() - .3)), facing, random() * TAU, size * (.95 + .3 * random()),
                outward, pick(red ? [0xf2502c, 0xff7434, 0xe23a2a] : LEAVES, random()), q => clamp(1.12 + .6 * (q.y - p.y), .8, 1.5));
        }
    }
    for (let i = 0; i < limbs; i++) {
        const a = i * TAU / limbs + .5 * random() + seed, length = reach * (.8 + .35 * random()), top = height * (.86 + .24 * random());
        const tip = radial(a).multiplyScalar(length).setY(top);
        const at = t => crotch.clone().lerp(tip, t).setY(lerp(fork, top, Math.sin(t * Math.PI / 2) ** spread));
        out.tube([crotch.clone().setY(fork - .3), at(.25), at(.6), at(1)], t => .12 * (1 - t) + .025, wood,
            { sides: far ? 4 : 8, steps: far ? 3 : 7, tone: groove });
        cloud(at(1).setY(at(1).y + .1), random());
        for (let j = 0; j < 4; j++) {
            const p = at(.4 + .15 * j), side = j % 2 ? 1 : -1;
            const twig = p.clone().addScaledVector(radial(a + side * (1.1 + .3 * random())), length * (.36 + .12 * random())).setY(p.y + .3 + .25 * random());
            out.tube([p, p.clone().lerp(twig, .5).setY(p.y + .1), twig], t => .035 - .02 * t, wood, { sides: far ? 3 : 4, steps: far ? 1 : 4 });
            cloud(twig.setY(twig.y + .06), random());
        }
    }
    for (let i = 0; i < 3; i++) cloud(radial(i * 2.1).multiplyScalar(.45).setY(height * 1.08), random());
    return out;
};

export const isTree = name => name.startsWith('tree');
addTrees({
    treeAlmond: almond(3, [[2.00, 1.50, 5, 2], [2.58, 1.66, 5, 1], [3.10, 1.20, 5, 0], [3.52, .62, 3, 0], [3.84]]),
    treeTall: almond(9, [[3.10, 1.40, 5, 2], [3.70, 1.58, 5, 1], [4.24, 1.16, 5, 0], [4.68, .62, 3, 0], [5.02]]),
    treeFern, treeBanana: banana, treeRavenala: ravenala, treePandanus: pandanus,
    treeRain: airy({ seed: 2, limbs: 6, reach: 2.1, fork: 1.35, height: 3.5, spread: .75, size: 1 }),
    treeSlim: airy({ seed: 5, limbs: 5, reach: 1.15, fork: 2.5, height: 4.8, spread: 1, size: .85 }),
    treeFlame: airy({ seed: 7, limbs: 6, reach: 1.95, fork: 1.2, height: 3, spread: .7, size: .95, bloom: .72 }),
});
