import * as T from 'three';
import { palette, crag, sandOf, TILE } from './landscape.js';
import { roughAt } from './detail.js';
import { shape, putShape } from './native.js';
import { quality } from './quality.js';
import { wilds } from './wilds.js';

// What stands still on an island: ground, water, plants and stones, for the native engine
// (native/proba, Island.cpp). The main island as it is at the start of a game lies ready in
// that engine; of it only the reach of the plants is told, which depends on the graphics
// tier. An island that has changed since, or another one, is handed over whole.

// The models the native engine has from the main island (export.cjs compares).
export const baked = new Set(['rock', 'turf', 'strew', 'meadow', 'tuft', 'fern', 'strandGrass', 'treeFern', 'groundcover', 'monstera', 'treeSlim',
    'flower', 'southPalm', 'treeAlmond', 'treeRain', 'bamboo', 'fronds', 'wrack', 'creeper', 'treeBanana', 'treeTall', 'treeRavenala',
    'treePandanus', 'treeFlame', ...wilds]);

// A short sign of the shared map (IslandFrame.java): FNV-1a.
export function digest(text) {
    let sum = 0x811c9dc5;
    for (let i = 0; i < text.length; i++) sum = Math.imul(sum ^ text.charCodeAt(i), 0x01000193);
    return sum >>> 0;
}
// The sign of the island that lies ready comes with the address of the page: ?native=...
const ready = Number(new URLSearchParams(globalThis.location?.search).get('native'));

// Bridges, chests and logs are few and painted: they go with the things that come and go (native.js).
const grows = ({ mesh }) => !mesh.material.userData.paint || mesh.name === 'rock';
/** Each of them with the model that shows from here, or none. */
export function standing(world) {
    const all = [...world.meshes].filter(([, kind]) => !grows(kind)).flatMap(([name, { mesh, far }]) =>
        world.instances.get(name).map(({ matrix, x, z }) => ({ name, mesh, far, matrix, x, z, range: world.rangeOf(name), size: matrix.elements[5] })));
    const at = new T.Vector3();
    return (camera, focus, show, room) => {
        for (const one of all) {
            const dx = one.x - focus.x / TILE, dz = one.z - focus.z / TILE;
            if (dx * dx + dz * dz > one.range ** 2 || room?.blocked(one.name, one, one.size)) continue;
            const seen = world.unit.value * one.size / at.setFromMatrixPosition(one.matrix).distanceTo(camera.position);
            show(one, one.far && roughAt(seen) ? one.far : one.mesh, one.matrix);
        }
    };
}
const clamp8 = v => Math.max(0, Math.min(255, Math.round(255 * v)));
function putGround(out, world, area, size) {
    const { position, color, shade, roots, shelter, bed: bedding, normal } = world.ground.geometry.attributes, n = position.count;
    out.int(Math.round(Math.sqrt(n)));
    const p = new Float32Array(n), c = new Uint8Array(4 * n), q = new Int8Array(4 * n), s = new Uint8Array(4 * n);
    for (let i = 0; i < n; i++) {
        p[i] = position.array[3 * i + 1];
        for (let e = 0; e < 3; e++) {
            c[4 * i + e] = clamp8(Math.sqrt(color.array[3 * i + e] / 1.5));
            q[4 * i + e] = Math.round(127 * normal.array[3 * i + e]);
        }
        s[4 * i] = shade.array[i]; s[4 * i + 1] = roots.array[i]; s[4 * i + 2] = shelter.array[i]; s[4 * i + 3] = bedding.array[i];
    }
    out.real(position.getX(0), position.getZ(0), position.getX(1) - position.getX(0));
    for (const part of [p, c, q, s]) out.put(part);
    // How far the waterline is, how deep the bed lies for the eye, and what kind of water it is.
    const { data } = world.surf.image, bed = world.field.image.data, bog = world.bogs.image.data, water = new Uint8Array(4 * n);
    for (let i = 0; i < n; i++) { water[4 * i] = data[i]; water[4 * i + 1] = bed[i]; water[4 * i + 2] = bog[2 * i]; water[4 * i + 3] = bog[2 * i + 1]; }
    out.put(water);
    const { shallows, lagoon, deep, stone } = palette(area);
    out.real(...shallows, ...lagoon, ...deep, size * TILE, world.sea.position.y, stone, ...crag(area).toArray(), ...sandOf(area).toArray());
}

/** `whole`: with every model too, for the file of the native engine. */
export function putLand(out, world, area, terrain, whole = false) {
    const same = !whole && area === 'island' && digest(terrain) === ready;
    const { shadowMap, casterTiles, shades, mirrors = true, glow = true, shadowReach, shadowEvery = 2, pixelRatio, pixels } = quality;
    out.int(shadowMap, casterTiles, +shades, +mirrors);
    out.real(shadowReach, pixelRatio, pixels, shadowEvery, +glow);
    out.int(same ? 0 : 1);
    if (!same) putGround(out, world, area, world.size);
    const kinds = [...world.meshes].filter(([, kind]) => grows(kind));
    out.int(kinds.length);
    for (const [name, { mesh, far, speck }] of kinds) {
        const [first = 0, second = 0] = world.limitsOf(name);
        out.word(name);
        out.int(world.rangeOf(name));
        out.real(first, second);
        const known = !whole && baked.has(name), foliage = !!mesh.geometry.attributes.foliage;
        const levels = known ? [] : [mesh, far, speck].filter(Boolean);
        out.int(levels.length);
        if (levels.length) {
            // 0 plant, 1 broadleaf, 2 stone, 3 what is no plant.
            out.int(name === 'rock' ? 2 : !foliage ? 3 : mesh.material.defines?.BROADLEAF ? 1 : 0,
                foliage ? mesh.geometry.attributes.species.getX(0) : 0, +mesh.castShadow);
            for (const level of levels) putShape(out, shape(level.geometry));
        }
        const list = world.instances.get(name);
        out.int(same ? -1 : list.length);
        if (same) continue;
        const spots = new Float32Array(12 * list.length);
        for (let i = 0; i < list.length; i++) {
            const m = list[i].matrix.elements;
            for (let e = 0; e < 12; e++) spots[12 * i + e] = m[e + (e / 3 | 0)];
        }
        out.put(spots);
    }
}
