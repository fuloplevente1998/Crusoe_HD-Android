// Where Robinson fits between two things that block their whole tile for the game: a trunk, a
// boulder, a palm. The game (Gaps.java) lets him through along the line where the two tiles meet;
// which of these lines are wide enough is measured here on the models as they stand on the island.
// Only tools/gaps.mjs and the test use this file, never the page.
import * as T from 'three';
import { scenery, createMap } from './world.js';
import { TILE } from './landscape.js';

const WIDE = 180, water = new Set([5, 6, 12, 13, 14]);
// Half of his width with hanging arms, in world units.
export const body = .5;
// A slit: the corner where four tiles meet, or the side of a tile to the east or to the south.
export const CORNER = 0, EAST = 1, SOUTH = 2;
const hard = name => /^tree|^southPalm$|^bamboo$|^rock$|^log$|^giantLog$|^southChest$/.test(name);

/** `cells` of layout.csv ({ ground, plant, rock, object, bridge, walk }) of a square island. */
export function measure(area, cells, kit) {
    const size = Math.sqrt(cells.length);
    const world = scenery(createMap(area, cells.map(c => [c.ground, c.plant, c.rock, c.object, c.bridge])), kit, { value: 0 }, { value: null });
    // What is solid between his shins and his shoulders, by tile. Leaves (card) give way.
    const solid = Array.from(cells, () => []), v = new T.Vector3();
    for (const [name, { mesh }] of world.meshes) {
        if (!hard(name)) continue;
        const { position, card } = mesh.geometry.attributes;
        for (const { matrix, x, z } of world.instances.get(name)) {
            const foot = world.height(x, z), list = solid[Math.round(z) * size + Math.round(x)];
            for (let i = 0; i < position.count; i++) {
                if (card?.getZ(i) > .5) continue;
                v.fromBufferAttribute(position, i).applyMatrix4(matrix);
                if (v.y - foot > .15 && v.y - foot < 1.9) list.push(v.x / TILE, v.z / TILE);
            }
        }
    }

    const inside = (x, z) => x >= 0 && z >= 0 && x < size && z < size, at = (x, z) => inside(x, z) ? cells[z * size + x] : undefined;
    const free = (x, z) => !!at(x, z)?.walk;
    const drawn = (x, z) => { const c = at(x, z); return !!c && !c.walk && !water.has(c.ground) && c.object < 0 && !!(c.plant || c.rock); };
    // The room beside a line from one corner to another, in world units.
    const room = (x0, z0, x1, z1) => {
        let least = 9;
        for (let tz = Math.min(z0, z1) - 1; tz <= Math.max(z0, z1) + 2; tz++) for (let tx = Math.min(x0, x1) - 1; tx <= Math.max(x0, x1) + 2; tx++) {
            const list = inside(tx, tz) ? solid[tz * size + tx] : [];
            for (let i = 0; i < list.length; i += 2) {
                const dx = list[i] - x0 - .5, dz = list[i + 1] - z0 - .5, along = Math.max(0, Math.min(1, dx * (x1 - x0) + dz * (z1 - z0)));
                least = Math.min(least, Math.hypot(dx - along * (x1 - x0), dz - along * (z1 - z0)) * TILE);
            }
        }
        return least;
    };
    // Every slit between two things, one tile deep, with free ground at both ends.
    const around = (x, z) => [[x, z], [x + 1, z], [x, z + 1], [x + 1, z + 1]].filter(([a, b]) => free(a, b)).map(([a, b]) => b * size + a);
    const slits = [];
    for (let z = 0; z < size - 1; z++) for (let x = 0; x < size - 1; x++) {
        if (free(x, z) && free(x + 1, z + 1) && drawn(x + 1, z) && drawn(x, z + 1)
            || free(x + 1, z) && free(x, z + 1) && drawn(x, z) && drawn(x + 1, z + 1)) slits.push({ x, z, kind: CORNER, ends: [[x, z]] });
        // The corner (x, z) lies between the tiles x and x + 1, z and z + 1.
        if (z && drawn(x, z) && drawn(x + 1, z) && around(x, z - 1).length && around(x, z).length) slits.push({ x, z, kind: EAST, ends: [[x, z - 1], [x, z]] });
        if (x && drawn(x, z) && drawn(x, z + 1) && around(x - 1, z).length && around(x, z).length) slits.push({ x, z, kind: SOUTH, ends: [[x - 1, z], [x, z]] });
    }
    // An end is only free ground that was not one of the two walls: both ends have some, see above.
    for (const slit of slits) {
        const [[a, b], [c, d] = [a, b]] = slit.ends;
        slit.room = room(a, b, c, d);
        // Not up a cliff either: no steeper than the hills he walks (relief.test.mjs).
        const line = slit.ends.map(([x, z]) => [x + .5, z + .5]), rise = ([x, z], [u, v]) => Math.abs(world.height(x, z) - world.height(u, v)) / Math.hypot(x - u, z - v);
        slit.steep = line[1] ? rise(line[0], line[1]) : 0;
        slit.ends.forEach(([x, z], i) => { for (const t of around(x, z)) slit.steep = Math.max(slit.steep, rise(line[i], [t % size, Math.floor(t / size)])); });
        slit.fits = slit.room >= body && slit.steep < .8;
    }
    world.dispose();

    // What the game keeps apart stays apart: boulders to blast, logs to saw, water to cross. A slit
    // opens within one region, or into a small pocket of ground with nothing to find in it.
    const parent = new Map(), root = n => { while (parent.has(n) && parent.get(n) !== n) n = parent.get(n); return n; };
    const region = new Map(), lattice = (x, z) => 1e6 + z * size + x;
    for (let i = 0; i < cells.length; i++) if (cells[i].walk && !region.has(i)) {
        const stack = [i], facts = { size: 0, thing: false };
        region.set(i, i);
        while (stack.length) {
            const t = stack.pop(), x = t % size, z = Math.floor(t / size);
            facts.size++;
            for (const [dx, dz] of [[1, 0], [-1, 0], [0, 1], [0, -1]]) {
                const c = at(x + dx, z + dz), n = t + dz * size + dx;
                if (c?.object >= 0) facts.thing = true;
                if (c?.walk && !region.has(n)) { region.set(n, i); stack.push(n); }
            }
        }
        parent.set(i, i);
        region.set('facts' + i, facts);
    }
    const facts = r => region.get('facts' + r) ?? { size: 0, thing: false };
    for (const slit of slits.filter(s => s.fits)) {
        const sides = new Set(slit.ends.flatMap(([x, z]) => [...around(x, z).map(t => root(region.get(t))), ...parent.has(lattice(x, z)) ? [root(lattice(x, z))] : []]));
        const large = [...sides].filter(r => facts(r).size >= 40 || facts(r).thing);
        slit.open = large.length < 2;
        if (!slit.open) continue;
        const [first, ...rest] = large.length ? [large[0], ...[...sides].filter(r => r !== large[0])] : sides;
        for (const r of rest) { facts(first).size += facts(r).size; parent.set(r, first); }
        for (const [x, z] of slit.ends) if (!parent.has(lattice(x, z))) parent.set(lattice(x, z), first);
    }
    return slits;
}
export const codeOf = ({ x, z, kind }) => (z * WIDE + x) * 4 + kind;

/** The islands of layout.csv. */
export function layouts(text) {
    const areas = {};
    for (const line of text.trim().split(/\r?\n/).slice(1)) {
        const [area, x, z, ground, plant, rock, object, bridge, walk] = line.split(',');
        const cells = areas[area] ??= [];
        if (area === 'island' ? cells.length !== +z * 180 + +x : 0) throw Error('Invalid map order');
        cells.push({ ground: +ground, plant: +plant, rock: +rock, object: +object, bridge: +bridge, walk: +walk });
    }
    return areas;
}
