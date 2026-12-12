import * as T from 'three';
import { createMap, finds } from './world.js';
import { TILE } from './landscape.js';

// Native cells use a 180-wide stride even in the 24-wide cove. The wire format is compact.
export function decodeMap(encoded) {
    const bytes = atob(encoded);
    const cells = [];
    for (let i = 0; i < bytes.length; i += 3) {
        const flags = bytes.charCodeAt(i + 2);
        cells.push([bytes.charCodeAt(i), bytes.charCodeAt(i + 1), flags & 1, -1, flags >> 1]);
    }
    return createMap(cells.length === 180 * 180 ? 'island' : 'cove', cells);
}

function structure(id) {
    const group = new T.Group();
    function part(color, x, y, z, w, h, d, tilt = 0) {
        const mesh = new T.Mesh(new T.BoxGeometry(w, h, d), new T.MeshLambertMaterial({ color }));
        mesh.position.set(x, y, z);
        mesh.rotation.z = tilt;
        group.add(mesh);
        return mesh;
    }
    const timber = 0x8e502d,
        oak = 0xd6944f,
        linen = 0xf2da98;
    if (id === 9 || id === 10) {
        const base = id === 10 ? 1.23 : 0;
        if (base) {
            part(timber, 0, 0.62, 0, 2.1, 1.26, 1.95);
            part(0x48291f, 0, 0.53, 0.99, 0.69, 1.1, 0.05);
            part(oak, 0.68, 0.75, 1, 0.43, 0.45, 0.04);
        }
        for (const s of [-1, 1]) {
            part(id === 9 ? linen : oak, 0.57 * s, base + 0.735, 0, 1.98, 0.097, 2.3, -s * 0.938);
            part(timber, 0, base + 0.73, s * 0.96, 0.083, 1.68, 0.083);
        }
        part(timber, 0, base + 1.53, 0, 0.11, 0.11, 2.55);
    } else if (id === 16) {
        for (let i = 0; i < 8; i++) {
            part(0x645f56, 0.54 * Math.cos(i * 0.785), 0.12, 0.54 * Math.sin(i * 0.785), 0.28, 0.25, 0.28);
        }
        for (let i = -1; i <= 1; i++)
            part(
                i === 0 ? 0xffc247 : 0xf06423,
                i * 0.166,
                0.33,
                0,
                0.18,
                i === 0 ? 0.8 : 0.55,
                0.21,
                -i * 0.34,
            );
    } else if (id === 94) {
        // Keep the mast to starboard to leave a clear view in first person.
        part(timber, 0.75, 1.66, -0.74, 0.092, 2.77, 0.092);
        part(oak, 0.32, 2.81, -0.74, 1.62, 0.077, 0.077);
        for (let i = 0; i < 8; i++) {
            const t = i / 7;
            part(
                i === 6 ? 0xb64531 : linen,
                0.33,
                2.67 - t * 1.14,
                -0.74 - 0.19 * Math.sin(Math.PI * t),
                1.26 + t * 0.28,
                0.172,
                0.07,
            );
        }
    } else if (id === 60) {
        part(0xb64932, 0, 0.04, 0, 1.89, 0.06, 1.32);
        for (const x of [-0.7, 0.7]) part(linen, x, 0.081, 0, 0.09, 0.033, 1.32);
    } else {
        const bed = id === 117;
        for (const x of [-0.66, 0.66])
            for (const z of [-0.4, 0.4]) part(timber, x, 0.38, z, 0.14, 0.76, 0.14);
        part(bed ? linen : oak, 0, 0.76, 0, 1.7, 0.17, 1.12);
        if (bed) part(0xffedcd, 0.59, 0.92, 0, 0.44, 0.17, 0.81);
        else if (id === 82 || id === 85) {
            for (const x of [-0.65, 0.65]) part(timber, x, 1.21, 0, 0.092, 0.91, 0.09);
            part(linen, 0, 1.36, 0, 1.29, 0.52, 0.085);
        } else part(0x684433, 0, 0.939, 0, 0.71, 0.22, 0.52);
    }
    return group;
}

const buildings = new Map();
function makeObject(id, kit, world) {
    const name = { 19: 'wreck', 94: 'raft' }[id] || finds[id];
    if (!name) {
        if (!buildings.has(id)) buildings.set(id, structure(id));
        return buildings.get(id).clone();
    }
    const source = kit.getObjectByName(name);
    const animal = id === 4 || (id >= 41 && id <= 63);
    const model = new T.Mesh(source.geometry, animal ? world.breathing : world.stillMat);
    model.scale.setScalar({ 3: 0.28, 21: 1.71, 38: 0.5, 93: 2, 94: 1 }[id] ?? 1.18);
    if (id === 94) {
        if (!buildings.has(id)) buildings.set(id, structure(id));
        model.add(buildings.get(id).clone());
    }
    return model;
}

// Share marker geometry across area and tide changes.
const buoy = new T.Group();
for (const [bottom, top, y, height, color] of [
    [0.46, 0.33, 0.23, 0.47, 0xf77728],
    [0.22, 0.18, 0.58, 0.24, 0xffedc2],
    [0.18, 0.12, 0.87, 0.34, 0xf77728],
    [0.13, 0.09, 1.16, 0.24, 0xffdc69],
]) {
    const band = new T.Mesh(
        new T.CylinderGeometry(top, bottom, height, 12),
        new T.MeshLambertMaterial({ color }),
    );
    band.position.y = y;
    buoy.add(band);
}
const selection = new T.Mesh(
    new T.RingGeometry(0.87, 1, 32),
    new T.MeshBasicMaterial({ color: 0xffda73, side: T.DoubleSide }),
);
selection.rotation.x = -Math.PI / 2;

export function liveObjects(map, world, kit) {
    const visible = new Map();
    const raft = makeObject(94, kit, world);
    world.root.add(raft, buoy, selection);
    function withinRange(dx, dz, radius) {
        return radius === 14 ? Math.max(Math.abs(dx), Math.abs(dz)) <= radius
                             : dx * dx + dz * dz <= radius * radius;
    }
    let lastCenter, lastRadius;
    function update(state, portrait) {
        const { x, z, objects, afloat, face } = state;
        if (state.passage !== undefined) {
            buoy.position.set((state.passage % 180) * TILE, 0.02, Math.floor(state.passage / 180) * TILE);
        }
        selection.visible = state.selected >= 0 && !afloat;
        if (selection.visible) {
            const sx = state.selected % 180,
                sz = Math.floor(state.selected / 180);
            selection.position.set(sx * TILE, Math.max(0, world.height(sx, sz)) + 0.1, sz * TILE);
        }
        raft.visible = afloat;
        if (afloat) {
            raft.position.set(x * TILE, 0.021, z * TILE);
            raft.rotation.y = face;
        }
        const col = Math.round(x),
            row = Math.round(z),
            center = row * map.size + col;
        // The portrait view reaches almost 19 tiles forward. Trim the corners
        // of the extra area and refresh even on device rotation without a change of tile.
        const radius = portrait ? 20 : 14;
        if (objects) {
            const raw = atob(objects);
            for (let i = 0; i < map.cells.length; i++) map.cells[i][3] = raw.charCodeAt(i) - 1;
        } else if (center === lastCenter && radius === lastRadius) return;
        lastCenter = center;
        lastRadius = radius;
        for (const [index, model] of visible) {
            const { tx, tz, id } = model.userData;
            if (map.cells[index][3] !== id || !withinRange(tx - col, tz - row, radius)) {
                world.root.remove(model);
                visible.delete(index);
            }
        }
        for (let tz = Math.max(0, row - radius); tz <= Math.min(map.size - 1, row + radius); tz++) {
            for (let tx = Math.max(0, col - radius); tx <= Math.min(map.size - 1, col + radius); tx++) {
                const index = tz * map.size + tx;
                const id = map.cells[index][3];
                if (id < 0 || id === 95 || visible.has(index) || !withinRange(tx - col, tz - row, radius)) continue;
                const model = makeObject(id, kit, world);
                model.position.set(tx * TILE, Math.max(0.025, world.height(tx, tz)), tz * TILE);
                model.rotation.y = id === 18 || id === 19 ? 0.18 : Math.sin(index) * 0.64;
                model.traverse((o) => {
                    o.castShadow = o.receiveShadow = true;
                });
                model.userData = { tx, tz, id };
                world.root.add(model);
                visible.set(index, model);
            }
        }
    }

    const ray = new T.Raycaster();
    function pick(camera, x, y) {
        ray.setFromCamera(new T.Vector2(x * 2 - 1, 1 - y * 2), camera);
        const hit = ray.intersectObjects([world.ground, ...visible.values()], true)[0];
        if (!hit) return -1;
        let item = hit.object;
        while (item && item.userData.tx === undefined) item = item.parent;
        const tx = item?.userData.tx ?? Math.round(hit.point.x / TILE);
        const tz = item?.userData.tz ?? Math.round(hit.point.z / TILE);
        return map.cell(tx, tz) ? tz * 180 + tx : -1;
    }
    return { update, pick };
}
