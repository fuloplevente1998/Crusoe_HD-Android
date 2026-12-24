import * as T from 'three';

// Load-time growth for the exported plants (flora.py), in Three's axes.
// Extra leaves join the existing geometry, so the instanced draw calls stay the
// same and prepareFoliage/crownNormals treat them like the exported blades.

let seed = 91;
const random = () => (seed = Math.imul(1664525, seed) + 1013904223 >>> 0) / 4294967296;
const between = (a, b) => a + (b - a) * random();

export function collector(rng = random) {
    const position = [], normal = [], color = [], index = [];
    const shade = new T.Color();
    const n = new T.Vector3();
    function vertex(p, up, hex, tone) {
        position.push(p.x, p.y, p.z);
        n.copy(up).normalize();
        normal.push(n.x, n.y, n.z);
        shade.setHex(hex).multiplyScalar(tone);
        color.push(shade.r, shade.g, shade.b);
        return position.length / 3 - 1;
    }
    // A folded blade: a drooping midrib with the two halves dipping below it.
    // Two segments make four triangles; more segments add a rounder curve.
    function blade(base, direction, length, width, droop, hex, { segments = 2, fold = .3, twist = 0, tone = 1, ragged = 0 } = {}) {
        const along = direction.clone().normalize();
        const side = new T.Vector3(-along.z, 0, along.x);
        if (side.lengthSq() < 1e-6) side.set(1, 0, 0);
        side.normalize().applyAxisAngle(along, twist);
        const up = new T.Vector3().crossVectors(side, along).normalize();
        if (up.y < 0) up.negate();
        let previous;
        for (let i = 0; i <= segments; i++) {
            const t = i / segments;
            const rib = base.clone().addScaledVector(along, length * t).addScaledVector(T.Object3D.DEFAULT_UP, -droop * length * t * t);
            const span = width * Math.sin(Math.PI * Math.min(1, t * 1.08)) ** .8 * (1 - ragged * rng());
            const dip = up.clone().multiplyScalar(-fold * span);
            const light = tone * (.8 + .3 * t);
            const r = vertex(rib, up, hex, light);
            const l = span > 1e-4 ? vertex(rib.clone().addScaledVector(side, -span).add(dip), up, hex, light * .9) : r;
            const e = span > 1e-4 ? vertex(rib.clone().addScaledVector(side, span).add(dip), up, hex, light * 1.04) : r;
            if (previous) {
                const [pr, pl, pe] = previous;
                if (pl !== pr) index.push(pr, pl, r);
                if (l !== r) index.push(pl, l, r);
                if (pe !== pr) index.push(pr, r, pe);
                if (e !== r) index.push(pe, r, e);
            }
            previous = [r, l, e];
        }
    }
    return { blade, vertex, position, normal, color, index };
}

export function merge(geometry, extra) {
    const count = geometry.attributes.position.count;
    const result = new T.BufferGeometry();
    for (const name of ['position', 'normal', 'color']) {
        const source = geometry.attributes[name];
        const array = new Float32Array((count + extra.position.length / 3) * 3);
        for (let i = 0; i < count; i++) {
            array[3 * i] = source.getX(i);
            array[3 * i + 1] = source.getY(i);
            array[3 * i + 2] = source.getZ(i);
        }
        array.set(extra[name], 3 * count);
        result.setAttribute(name, new T.BufferAttribute(array, 3));
    }
    const old = geometry.index ? Array.from(geometry.index.array) : Array.from({ length: count }, (_, i) => i);
    result.setIndex([...old, ...extra.index.map(i => i + count)]);
    return result;
}

// Bamboo culms arch outward near the top like a real clump, and each top
// carries drooping fans of narrow leaves instead of a bare pole.
function bendBamboo(p) {
    const r = Math.hypot(p.x, p.z);
    if (r < 1e-4) return p;
    const t = T.MathUtils.smoothstep(p.y, 1.05, 2.6);
    p.x += p.x / r * .34 * t * t;
    p.z += p.z / r * .34 * t * t;
    p.y -= .1 * t * t;
    return p;
}

function bamboo(geometry) {
    const { position } = geometry.attributes;
    const p = new T.Vector3();
    for (let i = 0; i < position.count; i++) {
        bendBamboo(p.fromBufferAttribute(position, i));
        position.setXYZ(i, p.x, p.y, p.z);
    }
    const out = collector();
    const greens = [0x6fae3a, 0x83c043, 0x5a9a33, 0x9ccc4c];
    for (let i = 0; i < 5; i++) {
        const a = i * 2.4;
        const foot = new T.Vector3(Math.cos(a) * .26, 0, -Math.sin(a) * .26);
        const axis = new T.Vector3(foot.x * .62, 1, foot.z * .62);
        for (let k = 0; k < 3; k++) {
            const q = bendBamboo(foot.clone().addScaledVector(axis, 1.62 + k * .33));
            const twig = new T.Vector3(Math.cos(a + 1.7 * k + between(-.5, .5)), between(.1, .45), -Math.sin(a + 1.7 * k + between(-.5, .5)));
            const end = q.clone().addScaledVector(twig, .14);
            const leaves = 5;
            for (let j = 0; j < leaves; j++) {
                const fan = (j / (leaves - 1) - .5) * 2.1;
                const d = twig.clone().applyAxisAngle(T.Object3D.DEFAULT_UP, fan);
                d.y = between(-.05, .3);
                out.blade(end, d, between(.3, .42), between(.042, .056), between(.45, .8),
                    greens[(i + j + k) % 4], { tone: between(.85, 1.12), twist: between(-.4, .4) });
            }
        }
    }
    return merge(geometry, out);
}

// Fluted kapok roots. Each fin has two differently lit faces tapering
// into the trunk and a twisted ridge that sinks into the soil at its tip.
function buttresses(out) {
    for (let i = 0; i < 7; i++) {
        const a = i * 2.4, reach = .82 + .28 * Math.sin(i * 8);
        const radial = new T.Vector3(Math.cos(a), 0, Math.sin(a));
        const side = new T.Vector3(-radial.z, 0, radial.x);
        let last;
        for (const t of [0, .23, .62, 1]) {
            const p = radial.clone().multiplyScalar(.12 + reach * t)
                .addScaledVector(side, .13 * Math.sin(t * 5 + a));
            const width = .20 - .16 * t;
            const ridge = p.clone().setY((1.6 + .46 * Math.cos(a)) * (1 - t) ** 3 - .04);
            p.y = -.16;
            const row = [
                out.vertex(p.clone().addScaledVector(side, width), side, 0x502f20, .84),
                out.vertex(ridge, radial, 0xa47444, 1),
                out.vertex(p.clone().addScaledVector(side, -width), side.clone().negate(), 0x69492d, .7),
            ];
            if (last) for (let k = 0; k < 2; k++) {
                out.index.push(last[k], row[k], row[k+1], last[k], row[k+1], last[k+1]);
            }
            last = row;
        }
    }
}

// Banana fans and alternating scarlet heliconia bracts share the existing
// understory batch. The central spear stands above older, drooping leaves.
function understory(geometry) {
    const out = collector();
    const foot = new T.Vector3(0, .08, 0);
    for (let i = 0; i < 8; i++) {
        const a = 2.4 * i, age = i / 7;
        const axis = new T.Vector3(Math.cos(a), 2.7 - 1.8 * age, Math.sin(a));
        out.blade(foot, axis, 2.24 - .68 * age, .175 + .11 * age, .16 + .48 * age,
            [0x93d742, 0x36af52, 0x15955e, 0x67b030][i%4],
            { segments: 5, fold: .54, twist: .48 * Math.sin(a), ragged: .21 });
    }
    const stalk = new T.Vector3(.26, 1, .24);
    out.blade(foot, stalk, 1.48, .036, 0, 0x869638);
    for (let i = 0; i < 7; i++) {
        const offset = foot.clone().addScaledVector(stalk, .72 + .1 * i);
        out.blade(offset, new T.Vector3(i%2 ? 1 : -1, .52 + .16*i, .4),
            .43 - .032*i, .092, -.24, i > 4 ? 0xffb20a : i%2 ? 0xff4116 : 0xe71522);
    }
    return merge(geometry, out);
}

// Young lime-green fronds rise through an outer skirt of older dark pinnae.
// Only existing land fern instances use this geometry, never the tidal fringe.
function fern(geometry) {
    const out = collector();
    const foot = new T.Vector3(0,.034,0);
    for (let i = 0; i < 7; i++) {
        const a = i*2.39996, age = i/6;
        const direction = new T.Vector3(Math.cos(a),0,Math.sin(a));
        const side = new T.Vector3(-direction.z,0,direction.x);
        const length = .53 + .49*age, lift = 1.54 - .61*age, sag = .48 + .37*age;
        const hue = [0x95c943,0x63b445,0x339957,0x197e53][Math.floor(i/2)];
        const axis = direction.clone().setY(lift);
        out.blade(foot,axis,length*axis.length(),.028,sag/axis.length(),0x83a135,{segments:5});
        for (let j = 1; j <= 8; j++) {
            const t = j/9;
            const p = foot.clone().addScaledVector(direction,t*length);
            p.y += t*length*(lift-sag*t);
            for (const sign of [-1,1]) {
                const d = direction.clone().multiplyScalar(.34+.6*t).addScaledVector(side,sign);
                d.y = .3 + .24*lift - .57*t;
                out.blade(p,d,.13+.23*Math.sin(t*Math.PI),.054,.4,hue,
                    {twist:.45*sign, fold:.54, tone:.75+.42*t});
            }
        }
    }
    return merge(geometry,out);
}

// The exported canopy contains only bark and green blades (flora.py).
// Keep the forks exactly in place, replacing the large pointed leaf fans.
// Compact the vertices too: the distance mesh clusters every source vertex.
function branches(geometry) {
    const { color } = geometry.attributes;
    const remap = new Int32Array(color.count).fill(-1);
    const wood = [];
    for (let i = 0; i < color.count; i++) {
        if (color.getY(i) > color.getX(i)) continue;
        remap[i] = wood.length;
        wood.push(i);
    }
    const result = new T.BufferGeometry();
    for (const name of ['position', 'normal', 'color']) {
        const attr = geometry.attributes[name];
        const values = wood.flatMap(i => [attr.getX(i), attr.getY(i), attr.getZ(i)]);
        result.setAttribute(name, new T.Float32BufferAttribute(values, 3));
    }
    const index = [];
    const faces = geometry.index.array;
    for (let i = 0; i < faces.length; i += 3) {
        const a = remap[faces[i]], b = remap[faces[i+1]], c = remap[faces[i+2]];
        if (a >= 0 && b >= 0 && c >= 0) index.push(a, b, c);
    }
    return result.setIndex(index);
}

// Three staggered rings form a shaded, scalloped core at each fork. Small
// hanging pairs break up the rim without transparent cards or a second pass.
function leafCluster(out, centre, angle, size, palette) {
    const count = 10;
    const point = new T.Vector3(), axis = new T.Vector3();
    const pole = sign => out.vertex(point.copy(centre).setY(centre.y + sign * .72 * size),
        axis.set(0, sign, 0), palette[sign > 0 ? 2 : 0], 1);
    const top = pole(1), bottom = pole(-1);
    const rings = [];
    for (const [layer, radius, height] of [[2,.65,.55], [1,1,.09], [0,.78,-.42]]) {
        const ring = [];
        for (let j = 0; j < count; j++) {
            const a = angle + (j + layer * .39) * 2 * Math.PI / count;
            const variation = Math.sin(3 * a + angle);
            axis.set(Math.cos(a), 0, Math.sin(a));
            point.copy(centre).addScaledVector(axis, radius * size * (1 + .11 * variation));
            point.y += size * (height + .1 * Math.cos(5 * a + angle));
            ring.push(out.vertex(point, axis.setY(height * 2), palette[layer], .92 + .16 * variation));
            if (layer !== 1) continue;
            for (const side of [-1, 1]) {
                const b = a + side * .56;
                const end = point.clone().add(new T.Vector3(Math.cos(b), -1.32 + .4 * variation, Math.sin(b))
                    .multiplyScalar(.34 * size));
                const mid = point.clone().lerp(end, .5);
                mid.y += .08;
                const wing = new T.Vector3(-Math.sin(b), -.28 * side, Math.cos(b)).multiplyScalar(.145 * size);
                const start = out.vertex(point, axis, palette[1], .94);
                const left = out.vertex(mid.clone().sub(wing), axis, palette[1], 1.17);
                const tip = out.vertex(end, axis, palette[0], 1.32);
                const right = out.vertex(mid.add(wing), axis, palette[1], .88);
                out.index.push(start, left, tip, start, tip, right);
            }
        }
        rings.push(ring);
    }
    const [upper, middle, lower] = rings;
    for (let i = 0; i < count; i++) {
        const j = (i + 1) % count;
        out.index.push(top, upper[j], upper[i], bottom, lower[i], lower[j]);
        for (const [a,b] of [[upper,middle], [middle,lower]]) {
            out.index.push(a[i], a[j], b[j], a[i], b[j], b[i]);
        }
    }
}

// The silhouette, fine branches and outer sprays share the same fork ends.
export function eachFork(visit) {
    const centre = new T.Vector3();
    // Fork ends in Three's axes, following shade_tree in flora.py.
    for (let i = 0; i < 9; i++) {
        const a = i * 2.4;
        const layer = i < 5 ? 0 : i < 8 ? 1 : 2;
        const distance = [1.13, .94, .23][layer];
        centre.set(Math.cos(a) * distance, 2.89 + .59 * layer + .26 * Math.sin(a), -Math.sin(a) * distance);
        const size = .95 + .09 * Math.sin(i * 5);
        visit(centre, a, layer, size, i);
    }
}

function canopy(geometry) {
    const out = collector();
    buttresses(out);
    const palettes = [[0x166051, 0x288550, 0x62a644], [0x156958, 0x328c4c, 0x77ae42],
        [0x24784b, 0x529e42, 0x8dbd4a]];
    const base = new T.Vector3(), direction = new T.Vector3();
    eachFork((centre, a, layer, size, i) => {
        const palette = palettes[layer];
        leafCluster(out, centre, a, size, palette);
        // Arch three-leaf sprays out of the lit cap, keeping a cool lower fringe.
        for (let j = 0; j < 21; j++) {
            const group = Math.floor(j / 3), side = j % 3 - 1;
            const b = group * 2.39996 + i;
            const radius = group < 3 ? .31 : .72;
            base.set(Math.cos(b) * radius, group < 3 ? .65 : .41, Math.sin(b) * radius)
                .multiplyScalar(size).add(centre);
            const c = b + .71 * side;
            direction.set(Math.cos(c), group < 3 ? .38 : .08, Math.sin(c));
            out.blade(base, direction, between(.48, .69) * size, between(.11, .18), between(.32, .59),
                palette[side ? 1 : 2], { tone: between(.89, 1.15), twist: between(-.5, .5) });
        }
    });
    return merge(branches(geometry), out);
}

// A skirt of dry fronds hangs below the coastal palm's crown.
function palm(geometry) {
    const out = collector();
    const top = new T.Vector3(1.48, 5.12, .166);
    // Pinnate arching fronds. Each leaflet starts on the same curved rib.
    for (let i = 0; i < 9; i++) {
        const a = i * 2.4 + .7;
        const axis = new T.Vector3(Math.cos(a), 0, Math.sin(a));
        const side = new T.Vector3(-axis.z, 0, axis.x);
        const length = 2.35 + .52 * Math.cos(i * 5);
        const lift = .68 + .26 * Math.sin(i * 2);
        const sag = .67 + .21 * Math.cos(i * 3);
        const tangent = axis.clone().setY(lift);
        out.blade(top, tangent, length*tangent.length(), .055, sag/tangent.length(), 0x9abb36, {segments: 5});
        for (let j = 1; j <= 10; j++) {
            const t = j / 11;
            const p = top.clone().addScaledVector(axis, length*t);
            p.y += length*t*(lift-sag*t);
            for (const sign of [-1, 1]) {
                const d = axis.clone().multiplyScalar(.48+t*.62).addScaledVector(side, sign);
                d.y = .14 - .49*t;
                out.blade(p, d, .86-.55*t*t, .158-.057*t, .51,
                    i%2 ? 0x70b529 : 0x379630, { twist: .24*sign, tone: 1.17-.31*t });
            }
        }
    }
    const browns = [0x9a7444, 0x8a6236, 0xb08a52, 0x7a5530];
    for (let i = 0; i < 9; i++) {
        const a = i * 2.4 + .4;
        const d = new T.Vector3(Math.cos(a) * .62, -1, -Math.sin(a) * .62);
        out.blade(top.clone().addScaledVector(d, .1), d, between(1.35, 1.9), between(.19, .27), between(-.1, .12),
            browns[i % 4], { segments: 4, fold: .45, twist: between(-.8, .8), ragged: .45 });
    }
    return merge(geometry, out);
}

export function growFlora(kit) {
    seed = 91;
    for (const [name, grow] of [['bamboo', bamboo], ['canopy', canopy], ['southPalm', palm], ['fronds', understory], ['fern', fern]]) {
        const mesh = kit.getObjectByName(name);
        if (!mesh?.geometry) continue;
        const old = mesh.geometry;
        mesh.geometry = grow(old);
        mesh.geometry.computeBoundingSphere();
        old.dispose();
    }
}
