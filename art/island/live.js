import * as T from 'three';
import { createMap, finds } from './world.js';
import { flames } from './fire.js';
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
    function tube(color, x, y, z, r, h, rx = 0, rz = 0) {
        const mesh = new T.Mesh(new T.CylinderGeometry(r, r, h, 12),
            new T.MeshLambertMaterial({ color }));
        mesh.position.set(x, y, z);
        mesh.rotation.set(rx, 0, rz);
        group.add(mesh);
        return mesh;
    }
    const timber = 0x8e502d,
        oak = 0xd6944f,
        linen = 0xf2da98;
    if (id === 9 || id === 10) {
        const base = id === 10 ? 1.23 : 0;
        if (base) {
            part(timber, 0, 0.63, 0, 2.1, 1.26, 1.95);
            part(0x48291f, 0, 0.55, 0.99, 0.69, 1.1, 0.05);
            part(oak, 0.68, 0.75, 1, 0.43, 0.45, 0.04);
        }
        for (const s of [-1, 1]) {
            part(id === 9 ? linen : oak, 0.57 * s, base + 0.86, 0, 1.86, 0.097, 2.3, -s * 0.938);
            part(timber, 0, base + 0.82, s * 0.96, 0.083, 1.64, 0.083);
        }
        part(timber, 0, base + 1.62, 0, 0.11, 0.11, 2.55);
    } else if (id === 16) {
        const stoneShape = new T.DodecahedronGeometry(1);
        for (let i = 0; i < 10; i++) {
            const a = i * Math.PI / 5, r = .56 + .04 * Math.sin(i * 2.3);
            const stone = new T.Mesh(stoneShape, new T.MeshLambertMaterial({
                color: [0x807667, 0x645c53, 0x9e8d75][i % 3],
            }));
            stone.position.set(r * Math.cos(a), .115, r * Math.sin(a));
            stone.rotation.y = -a;
            stone.scale.set(.16 + .023 * Math.sin(i), .125, .205);
            group.add(stone);
        }
        tube(0x3a2417, 0, 0.05, 0, 0.42, 0.1);
        tube(0xd94f16, 0, 0.11, 0, 0.3, 0.06);
        for (const a of [0.4, 1.9, 3.5]) {
            const log = tube(0x6e4525, 0, 0.16, 0, 0.07, 0.85, Math.PI / 2, 0);
            log.rotation.y = a;
        }
        group.add(flames());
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
    } else if (id === 15 || id === 85) {
        // Egyszemélyes / kétszemélyes ágy: frame, mattress, blanket, pillow.
        const w = id === 85 ? 1.9 : 1.15;
        for (const x of [-w / 2 + 0.08, w / 2 - 0.08])
            for (const z of [-0.72, 0.72]) part(timber, x, 0.2, z, 0.13, 0.4, 0.13);
        part(timber, 0, 0.42, 0, w, 0.14, 1.6);
        part(linen, 0, 0.56, 0, w - 0.1, 0.16, 1.5);
        part(0x9c4a2f, 0, 0.62, 0.34, w - 0.14, 0.1, 0.85);
        part(0xffedcd, 0, 0.68, -0.55, w * 0.55, 0.14, 0.38);
        part(timber, 0, 0.72, -0.82, w, 0.72, 0.1);
    } else if (id === 82) {
        // Nyárs: two posts, a horizontal spit and meat over the fire line.
        for (const x of [-0.72, 0.72]) {
            part(timber, x, 0.45, 0, 0.11, 0.9, 0.11);
            part(timber, x, 0.86, 0, 0.2, 0.08, 0.2);
        }
        tube(0x8a8f94, 0, 0.92, 0, 0.035, 1.8, 0, Math.PI / 2);
        tube(0xa8522f, 0, 0.92, 0, 0.21, 0.62, 0, Math.PI / 2);
        tube(0x3a2417, 0, 0.05, 0, 0.4, 0.1);
        tube(0xd94f16, 0, 0.11, 0, 0.27, 0.06);
    } else if (id === 87) {
        // Fazék: rounded body, rim and handles.
        tube(0x4c4f52, 0, 0.31, 0, 0.42, 0.62);
        tube(0x35383b, 0, 0.68, 0, 0.46, 0.09);
        tube(0x2c2e30, 0, 0.72, 0, 0.38, 0.05);
        for (const x of [-0.5, 0.5]) part(0x35383b, x, 0.55, 0, 0.16, 0.07, 0.07);
    } else if (id === 88) {
        // Fazekaskorong: low wheel, clay lump and seat.
        tube(timber, 0, 0.3, 0, 0.16, 0.6);
        tube(0x9a7a54, 0, 0.64, 0, 0.52, 0.09);
        tube(0xb06a45, 0, 0.82, 0, 0.24, 0.28);
        part(oak, 0.78, 0.3, 0, 0.5, 0.1, 0.5);
        for (const x of [0.6, 0.96]) for (const z of [-0.18, 0.18])
            part(timber, x, 0.13, z, 0.09, 0.26, 0.09);
    } else if (id === 50) {
        // Hordó: staved barrel with two hoops.
        tube(0x8e5a33, 0, 0.5, 0, 0.46, 1.0);
        tube(0xa06a3c, 0, 0.5, 0, 0.5, 0.55);
        for (const y of [0.18, 0.82]) tube(0x3f3a36, 0, y, 0, 0.48, 0.07);
        tube(0xb98a58, 0, 1.02, 0, 0.42, 0.05);
    } else if (id === 34 || id === 117) {
        // Szövőkeret / szövőszék: upright frame with warp threads and cloth.
        const w = id === 117 ? 1.7 : 1.25, h = id === 117 ? 1.55 : 1.3;
        for (const x of [-w / 2, w / 2]) part(timber, x, h / 2, 0, 0.12, h, 0.12);
        part(timber, 0, h - 0.06, 0, w + 0.15, 0.11, 0.11);
        part(timber, 0, 0.18, 0, w + 0.15, 0.11, 0.11);
        for (let i = 0; i < 9; i++)
            part(0xe8dcc0, -w / 2 + 0.12 + i * (w - 0.24) / 8, h / 2, 0, 0.025, h - 0.3, 0.025);
        part(0xb64932, 0, 0.42, 0.03, w - 0.2, 0.42, 0.05);
        if (id === 117) {
            part(oak, 0, 0.34, 0.55, w * 0.8, 0.09, 0.4);
            for (const x of [-w / 3, w / 3]) part(timber, x, 0.15, 0.55, 0.1, 0.3, 0.34);
        }
    } else {
        // Műhelyasztal a többi elhelyezett műhelyhez.
        for (const x of [-0.66, 0.66])
            for (const z of [-0.4, 0.4]) part(timber, x, 0.38, z, 0.14, 0.76, 0.14);
        part(oak, 0, 0.76, 0, 1.7, 0.17, 1.12);
        part(0x684433, 0, 0.939, 0, 0.71, 0.22, 0.52);
    }
    return group;
}

export { structure };
const buildings = new Map();
function makeObject(id, kit, world) {
    const name = { 19: 'wreck', 94: 'raft' }[id] || finds[id];
    if (!name) {
        if (!buildings.has(id)) buildings.set(id, structure(id));
        return buildings.get(id).clone();
    }
    const source = kit.getObjectByName(name);
    const animal = id === 4 || (id >= 41 && id <= 63);
    const timber = id === 11 || id === 93;
    const material = animal ? world.breathing : timber ? world.bark : world.stillMat;
    const model = new T.Mesh(source.geometry, material);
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
        return dx * dx + dz * dz <= radius * radius;
    }
    let lastCenter, lastRadius;
    const walking = new Set();
    function animate({ glide, glideLeft, selected }) {
        // Settle exactly at the logical tile even if the last fraction was skipped.
        for (const model of walking) {
            const { tx, tz } = model.userData;
            model.position.set(tx*TILE, Math.max(.025, world.height(tx, tz)), tz*TILE);
            model.rotation.z = 0;
            model.material = world.breathing;
        }
        walking.clear();
        if (!glide) return;
        const left = T.MathUtils.clamp(glideLeft ?? 0, 0, 1);
        const stride = Math.sin((1-left)*Math.PI*4);
        if (world.stride) world.stride.value = stride;
        for (const [dest, origin] of glide) {
            const dx = dest % 180, dz = Math.floor(dest / 180);
            const ox = origin % 180, oz = Math.floor(origin / 180);
            const model = visible.get(dz * map.size + dx);
            if (!model || (dx === ox && dz === oz)) continue;
            const id = model.userData.id;
            const snake = id === 48 || id === 49;
            const gx = dx + (ox - dx) * left, gz = dz + (oz - dz) * left;
            const lift = snake ? 0 : .053 * Math.abs(stride);
            const ground = world.height(gx, gz);
            model.position.set(gx*TILE, Math.max(.025,ground) + lift, gz*TILE);
            if (dest === selected) selection.position.set(gx*TILE, Math.max(0,ground) + .1, gz*TILE);
            model.rotation.y = Math.atan2(dx - ox, dz - oz) + (snake ? stride*.28 : 0);
            model.rotation.z = .048 * stride;
            if (world.walking && [4,43,44,46].includes(id)) model.material = world.walking;
            walking.add(model);
        }
    }
    function update(state, portrait) {
        const { x, z, objects, afloat, face, glide } = state;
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
        // Cull beyond the new camera's fog band. Trim the corners
        // of the extra area and refresh even on device rotation without a change of tile.
        const radius = portrait ? 34 : 29;
        if (objects) {
            const raw = atob(objects);
            for (let i = 0; i < map.cells.length; i++) map.cells[i][3] = raw.charCodeAt(i) - 1;
        } else if (center === lastCenter && radius === lastRadius) {
            if (glide || walking.size) animate(state);
            return;
        }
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
                // Keep one cut face readable when the follow camera looks north.
                if (id === 11 || id === 93) {
                    const turn = model.rotation.y;
                    model.rotation.y = Math.sign(turn || 1) * (.44 + Math.abs(turn) * .55);
                }
                model.traverse((o) => {
                    o.castShadow = o.receiveShadow = o.name !== 'Flames';
                });
                model.userData = { tx, tz, id };
                world.root.add(model);
                visible.set(index, model);
            }
        }
        animate(state);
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
