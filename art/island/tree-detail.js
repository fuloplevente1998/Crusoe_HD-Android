import * as T from 'three';
import { collector, eachFork } from './flora.js';
import { quality } from './quality.js';
import { crownNormals, prepareFoliage } from './foliage.js';

// Two instanced layers on top of the original tree. The base alone casts
// shadows and supplies the distant mesh, regardless of the number of leaflets.
const trees = new Map();
const up = new T.Vector3(0, 1, 0);
const radial = a => new T.Vector3(Math.cos(a), 0, Math.sin(a));

// Include one unit of camera travel between visibility updates. The shader
// fades out each layer before the CPU stops submitting its instances.
export const { middleLimit, nearLimit } = quality;
export const portraitFactor = .83, budScale = 2048;
// Group each spray with its supporting twig so a LOD change folds it back
// to the same attachment point. Fine palm leaflets fold to their own rib.
function attach(out, origin) {
    out.buds ??= [];
    while (out.buds.length < out.position.length) out.buds.push(origin.x, origin.y, origin.z);
}

function geometry(out, name, limit) {
    const g = new T.BufferGeometry();
    for (const k of ['position','normal','color']) {
        g.setAttribute(k, new T.Float32BufferAttribute(out[k], 3));
    }
    g.setIndex(out.index);
    const buds = new Int16Array(g.attributes.position.count * 4);
    for (let i = 0; i < g.attributes.position.count; i++) {
        for (let j = 0; j < 3; j++) buds[4*i+j] = Math.round(out.buds[3*i+j] * budScale);
        buds[4*i+3] = limit;
    }
    g.setAttribute('bud', new T.BufferAttribute(buds, 4));
    prepareFoliage(g, name);
    crownNormals(g, name);
    g.computeBoundingSphere();
    return g;
}

// Taper the cross-section down the spine, including through the bend.
function stem(out, path, width, colour, sides = 4) {
    const tangent = new T.Vector3(), across = new T.Vector3(), normal = new T.Vector3();
    const p = new T.Vector3(), end = path.length - 1;
    let previous;
    for (let i = 0; i <= end; i++) {
        tangent.subVectors(path[Math.min(end, i+1)], path[Math.max(0, i-1)]).normalize();
        if (!i) across.set(1,0,0);
        if (!i && Math.abs(tangent.x) > .9) across.set(0,0,1);
        across.addScaledVector(tangent, -across.dot(tangent)).normalize();
        const start = out.position.length / 3;
        for (let j = 0; j < sides; j++) {
            normal.copy(across).applyAxisAngle(tangent, j * 2 * Math.PI / sides);
            p.copy(path[i]).addScaledVector(normal, width[i]);
            out.vertex(p, normal, colour, .79 + .18 * (j % 3));
            if (i) {
                const k = (j+1) % sides;
                out.index.push(previous+j, previous+k, start+j, previous+k, start+k, start+j);
            }
        }
        previous = start;
    }
}

// Bromeliads grow in a rosette from the junction between a root and trunk.
// The orange flower stays inside the silhouette of the obstacle.
function rosette(out, origin, angle) {
    for (let i=0; i<14; i++) {
        const a = angle + 2.4*i, t = i/13;
        const axis = radial(a).setY(2.2-1.66*t);
        out.blade(origin, axis, .55+.32*t, .093+.062*t, .22+.31*t,
            [0x9cc842,0x3caa5d,0x248250,0x146e52][Math.floor(t*3.99)],
            {segments:4, fold:.72, twist:.42*Math.sin(3*a)});
    }
    const stalk = radial(angle).multiplyScalar(.24).setY(.9);
    out.blade(origin,stalk,.95,.031,0,0x8eaa40);
    for (let j=0; j<12; j++) {
        const bud = origin.clone().addScaledVector(stalk,.53+.037*j);
        const dir = radial(angle+j*2.4).setY(.82+.07*j);
        out.blade(bud,dir,.32-.013*j,.083-.003*j,.16,
            [0xb81f19,0xf53c0c,0xff7611,0xffc936][Math.floor(j/3)],
            {segments:3,fold:.65,twist:.6});
    }
    attach(out,origin);
}

// Follow the exported trunk bends (flora.py) so the ridges meet the old forks.
// Each ridge folds back to the trunk before the near layer disappears.
function trunk(out, coconut) {
    const centre = t => coconut
        ? new T.Vector3(1.48*t*t - .28*Math.sin(t*Math.PI), 5.25*t, -.22*Math.sin(4*t))
        : new T.Vector3(-.08 + .22*t, .56 + 1.24*t, -.06*t);
    if (coconut) {
        // Raised collars where the old fronds broke off.
        for (let i = 1; i < 21; i++) {
            const t = (i+.35)/22, p = centre(t);
            const radius = .14 + .11*(1-t)**2;
            const tangent = centre(t+.02).sub(centre(t-.02)).normalize();
            stem(out, [p.clone().addScaledVector(tangent,-.053), p,
                p.clone().addScaledVector(tangent,.023)], [radius-.017,radius+.013,radius-.006],
                i%2 ? 0xb58352 : 0x976138, 10);
            attach(out,p);
        }
        return;
    }
    for (let i = 0; i < 11; i++) {
        const path = [];
        for (let j = 0; j <= 6; j++) {
            const t = j/6, a = i*2*Math.PI/11 + .16*Math.sin(i+3*t);
            path.push(centre(t).addScaledVector(radial(a), .29-.09*t));
        }
        stem(out, path, [.06,.044,.059,.047,.048,.036,.022],
            [0x73432a,0x956441,0x613720][i%3], 5);
        attach(out,centre(.5));
    }
    rosette(out,centre(.25).addScaledVector(radial(1.7),.29),1.7);
    rosette(out,centre(.81).addScaledVector(radial(4.5),.26),4.5);
    // A climbing pepper vine wraps around the bark, with paired heart leaves.
    const vine = [];
    for (let j = 0; j <= 24; j++) {
        const t = j/24, a = 1.5 + t*8.6;
        const p = centre(t).addScaledVector(radial(a), .36-.09*t);
        vine.push(p);
        if (j%2) {
            const side = j%4 === 1 ? 1 : -1;
            out.blade(p, radial(a+side*.85).setY(.19), .29+.04*Math.sin(j), .126,
                .52, side>0 ? 0x54a447 : 0x2d8442, {segments:4, fold:.45, twist:.56*side});
        }
    }
    stem(out, vine, vine.map(()=>.019), 0x635128);
    attach(out,centre(.52));
}

function broadleaf(middle, near, random) {
    // Layer secondary branches below each fork. Silhouettes alternate between
    // hanging dark leaves, mature jade sprays and lighter new growth.
    eachFork((centre, angle, layer, size) => {
        const fork = centre.clone().multiplyScalar(.75).setY(2.19 + layer * .62);
        for (let j = 0; j < 19; j++) {
            const a = angle + j * 2.39996;
            const axis = radial(a), side = radial(a + Math.PI/2);
            const level = ((j * 7) % 19) / 18;
            const reach = (.88 + .25 * random() - .46 * level**3) * size;
            const base = centre.clone().addScaledVector(axis, .52 * reach);
            base.y += size * (level - .52);
            const tip = centre.clone().addScaledVector(axis, reach);
            tip.y += size * (level * 1.26 - .55);
            const elbow = base.clone().lerp(tip, .54).addScaledVector(side, .09);
            elbow.y += .08;
            const main = j % 3 === 0;
            const out = main ? middle : near;
            if (main) {
                stem(out, [fork, base, elbow, tip], [.065,.042,.024,.009], 0x835336);
            } else {
                stem(out, [base, elbow, tip], [.026,.019,.006], 0x73532b);
            }
            const tone = .77 + .26 * random() + .2 * level;
            const count = main ? 5 : 8;
            for (let k = 0; k < count; k++) {
                const t = k / (count - 1);
                const origin = t < .5 ? base.clone().lerp(elbow, t*2) : elbow.clone().lerp(tip, t*2-1);
                const turn = (k % 2 ? -1 : 1) * (1.34 - t) + .32 * (random() - .5);
                const blade = radial(a + turn);
                blade.y = .57 * level + .36 * random() - .39;
                const paint = level < .32 ? [0x17765a,0x358e4e] :
                    level < .76 ? [0x33964a,0x63ad3d] : [0x66af40,0x91c64b];
                const length = (.42 + .23 * random()) * size;
                out.blade(origin, blade, length, length * (.19 + .1 * random()),
                    .21 + .27 * random(), paint[k%2], {
                        segments: main ? 2 : 3, twist: turn * .51, tone, fold: .46
                    });
            }
            attach(out, main ? fork : base);
        }
    });
    // Fluted roots extend the trunk ridges into the soil. Every root follows
    // the same local flare as the trunk during profile variation.
    for (let i = 0; i < 9; i++) {
        const a = i * 2.4;
        const path = [new T.Vector3(.08,1.58,-.04), radial(a).multiplyScalar(.24).setY(.81),
            radial(a+.14).multiplyScalar(.41).setY(.26), radial(a-.08).multiplyScalar(.68).setY(.09),
            radial(a+.18).multiplyScalar(.99).setY(-.1)];
        stem(near, path, [.063,.103,.119,.078,.025], i%2 ? 0x966343 : 0x81573b, 7);
        attach(near, path[0]);
    }
}

function palm(middle, near, random) {
    // Arching fronds share their spine with two rows of folded, hanging pinnae.
    const top = new T.Vector3(1.48,5.25,.166);
    for (let i = 0; i < 15; i++) {
        const a = i * 2.4 + .32, axis = radial(a), across = radial(a+Math.PI/2);
        const age = i / 14, reach = 2.12 + 1.19 * Math.sin(age*2.7);
        const rise = 1.54 - age * 3.06, arch = .77 + .43 * random();
        const colour = [0x8db340,0x5ca33c,0x3c913e,0x298349,0x1d6540][Math.floor(i/3)];
        const path = [];
        for (let j = 0; j <= 10; j++) {
            const t = j / 10;
            const p = top.clone().addScaledVector(axis, reach*t);
            p.y += t * rise + arch * Math.sin(t*Math.PI);
            path.push(p);
        }
        stem(middle, path, path.map((_,j) => .042 - .0036*j), 0x94b537, 3);
        for (let j = 1; j < 32; j++) {
            const t = j / 32, k = Math.floor(t*10);
            const root = path[k].clone().lerp(path[k+1], t*10-k);
            for (const sign of [-1,1]) {
                const length = (.32 + .69*Math.sin(Math.PI*t)**.66) * (.8 + .26*random());
                const direction = across.clone().multiplyScalar(sign).addScaledVector(axis, .41 + t*.94);
                direction.y = .14 - age*.42 - t*.51 + .19 * random();
                const coarse = j%4 === 1;
                const out = coarse ? middle : near;
                out.blade(root, direction, length, ((coarse ? .079 : .04) + .032*random()) * (1-.32*t),
                    .44 + .24*random(), colour, {segments: coarse ? 2 : 4,
                        twist: sign * (.27 + .48*t), fold: .65, tone: .83 + .36*random()});
                if (!coarse) attach(near, root);
            }
        }
        attach(middle, top);
    }
}

export function treeDetail(name) {
    if (trees.has(name)) return trees.get(name);
    // Keep tree variation independent of the order in which islands are loaded.
    let seed = 552;
    const random = () => (seed = Math.imul(1664525, seed) + 1013904223 >>> 0) / 4294967296;
    const middle = collector(random), near = collector(random);
    if (name === 'canopy') broadleaf(middle, near, random);
    else if (name === 'southPalm') palm(middle, near, random);
    else throw new Error('Unknown tree: ' + name);
    trunk(near, name === 'southPalm');
    const detail = {
        middle: geometry(middle, name, middleLimit),
        near: geometry(near, name, nearLimit),
    };
    trees.set(name, detail);
    return detail;
}
