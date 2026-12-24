import * as T from 'three';
import { collector } from './flora.js';

// Extra ground cover of the ultra tier. Everything here is scenery on top of
// the shared map: low, soft or tucked against an existing obstacle, so paths,
// items and the walkable tiles read the same as in the other tiers.
const radial = a => new T.Vector3(Math.cos(a), 0, Math.sin(a));
const rng = seed => () => (seed = Math.imul(1664525, seed) + 1013904223 >>> 0) / 4294967296;

// Short lawn. A single triangle per blade: out.blade() needs two segments.
function turf(out, random) {
    for (let i = 0; i < 34; i++) {
        const a = random() * 6.283, r = .92 * Math.sqrt(random());
        const base = radial(a).multiplyScalar(r).setY(-.02);
        const lean = radial(random() * 6.283).multiplyScalar(.3 + .5 * random()).setY(1);
        const side = radial(random() * 6.283).multiplyScalar(.024 + .014 * random());
        const colour = [0x4f8a2a, 0x6fa833, 0x3c7a30, 0x94b843][i % 4], tone = .8 + .35 * random();
        const first = out.vertex(base.clone().sub(side), lean, colour, tone * .62);
        out.vertex(base.clone().add(side), lean, colour, tone * .62);
        out.vertex(base.clone().addScaledVector(lean, .13 + .17 * random()), lean, colour, tone * 1.15);
        out.index.push(first, first + 1, first + 2);
    }
}

// Split leaves on arching stalks. The gaps between the lobes make the holes.
function monstera(out, random) {
    for (let i = 0; i < 8; i++) {
        const a = i * 2.4, age = i / 7, out2 = radial(a), side = radial(a + Math.PI / 2);
        const foot = out2.clone().multiplyScalar(.05);
        const reach = .42 + .62 * age, lift = 1.28 - .82 * age;
        const neck = foot.clone().addScaledVector(out2, reach).setY(lift);
        const middle = foot.clone().addScaledVector(out2, reach * .38).setY(lift * .72);
        for (const [p, q] of [[foot, middle], [middle, neck]]) {
            const d = q.clone().sub(p);
            out.blade(p, d, d.length() * 1.06, .024, 0, 0x6d8f3c, { segments: 2, fold: .1 });
        }
        const spine = out2.clone().setY(-.36 - .5 * age).normalize();
        const length = .74 + .22 * random();
        const colour = [0x2f8f4a, 0x1f7a45, 0x176a4a, 0x45a04a][i % 4], tone = .82 + .3 * random();
        out.blade(neck, spine, length, .085, .16, colour, { segments: 3, fold: .5, tone: tone * 1.12 });
        for (let j = 0; j < 5; j++) {
            const t = .02 + j * .2;
            const root = neck.clone().addScaledVector(spine, length * t);
            const span = length * (.70 * Math.sin(Math.PI * (.24 + .66 * t)) + .06);
            for (const sign of [-1, 1]) {
                const dir = side.clone().multiplyScalar(sign).addScaledVector(spine, .12 + .85 * t);
                dir.y -= .12;
                out.blade(root, dir, span, .106 - .04 * t, .30, colour,
                    { segments: 2, fold: .32, twist: sign * .22, tone: tone * (.92 + .16 * random()) });
            }
        }
    }
}

// Beach morning glory: runners flat on the sand, round leaves, violet cups.
function creeper(out, random) {
    for (let i = 0; i < 5; i++) {
        let heading = i * 1.257 + 1.1 * random();
        const p = radial(heading).multiplyScalar(.06).setY(.025);
        const steps = 7 + Math.floor(5 * random());
        for (let j = 0; j < steps; j++) {
            heading += 1.5 * (random() - .5);
            const d = radial(heading);
            out.blade(p, d, .19, .009, 0, 0x7a8f45, { segments: 2, fold: 0 });
            p.addScaledVector(d, .17);
            for (const sign of [-1, 1]) {
                const leaf = radial(heading + sign * 1.25).setY(.34 + .3 * random());
                out.blade(p, leaf, .20 + .10 * random(), .092, .5, [0x62ad46, 0x86c652, 0x4b9a48][(i + j) % 3],
                    { segments: 2, fold: .3, tone: .85 + .3 * random() });
            }
            if (j % 4 === 2) {
                const cup = p.clone().setY(.10);
                for (let k = 0; k < 5; k++) out.blade(cup, radial(k * 1.257 + i).setY(.62), .10, .042, .35,
                    k % 2 ? 0xc77ae0 : 0xa95ad0, { segments: 2, fold: .1 });
            }
        }
    }
}

// Fallen leaves and twigs of the forest floor, a finger above the soil.
function strew(out, random) {
    for (let i = 0; i < 15; i++) {
        const p = radial(random() * 6.283).multiplyScalar(1.05 * Math.sqrt(random())).setY(.022 + .02 * random());
        out.blade(p, radial(random() * 6.283).setY(.16 * random()), .15 + .13 * random(), .046 + .02 * random(), .12,
            [0xb0652a, 0x8f4a22, 0xc98a38, 0x9c7a35, 0x6f3b1f][i % 5],
            { segments: 3, fold: .5 * random(), twist: .5 * (random() - .5), tone: .75 + .4 * random() });
    }
    for (let i = 0; i < 4; i++) {
        const p = radial(i * 1.7 + random()).multiplyScalar(.7 * random()).setY(.03);
        out.blade(p, radial(random() * 6.283).setY(.04), .34 + .25 * random(), .013, 0, 0x6b4a30, { segments: 2, fold: .8 });
    }
}

const makers = { turf, monstera, creeper, strew };
export const lushNames = Object.keys(makers);
const built = new Map();
export function lushPlant(name) {
    if (built.has(name)) return built.get(name);
    const random = rng(name.length * 977), out = collector(random);
    makers[name](out, random);
    const geometry = new T.BufferGeometry();
    for (const key of ['position', 'normal', 'color']) {
        geometry.setAttribute(key, new T.Float32BufferAttribute(out[key], 3));
    }
    built.set(name, geometry.setIndex(out.index));
    return geometry;
}

// `tile` carries the facts world.js already worked out for its own planting.
export function plantLush(place, random, { x, z, a, r, meadow, forest, sand, open, base, rock, bare }) {
    if (meadow && !rock) {
        for (let i = 0; i < 4; i++) {
            const b = a + i * 1.571 + .5 * random(x + i, z);
            const d = .24 + .18 * random(z, x - i);
            place('turf', x + d * Math.cos(b), z + d * Math.sin(b), .82 + .5 * random(x - i, z + i), b);
        }
    }
    if (forest && !rock) place('strew', x + .2 * Math.cos(a), z + .2 * Math.sin(a), .85 + .4 * r, a);
    if ((base === 'canopy' || base === 'palm') && r > .34) {
        place('monstera', x + .36 * Math.cos(a + 2.2), z + .36 * Math.sin(a + 2.2), .78 + .42 * r, a + 2.2);
    } else if (rock && r > .58) {
        place('monstera', x + .36 * Math.cos(a), z + .36 * Math.sin(a), .6 + .35 * r, a);
    }
    if (sand && open && bare && r > .945) place('creeper', x + .3 * Math.cos(a), z + .3 * Math.sin(a), .8 + 8 * (r - .945), a);
}
