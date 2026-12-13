import * as T from 'three';
import { animals, createMap, detailModels, finds, isWeathered, itemScale } from './world.js';
import { flames } from './fire.js';
import { TILE } from './landscape.js';

// Native indices use a 180-wide stride on every island. The wire format is compact.
export function decodeMap(encoded, area = 'island') {
    const bytes = atob(encoded);
    const cells = [];
    for (let i = 0; i < bytes.length; i += 3) {
        const flags = bytes.charCodeAt(i + 2);
        cells.push([bytes.charCodeAt(i), bytes.charCodeAt(i + 1), flags & 1, -1, flags >> 1]);
    }
    return createMap(area, cells);
}

// The kit contains a single vertex-painted mesh per item. Only the fire needs
// a second, animated material, shared by every live campfire.
const flame = flames();

// Picking keeps the original geometry, even across gaps in the new tent and raft.
function keepPickSurface(model, geometry, fixed = false) {
    const target = new T.Mesh(geometry, model.material);
    if (fixed) {
        model.updateMatrix();
        target.matrix.copy(model.matrix);
    }
    model.raycast = (ray, hits) => {
        if (fixed) target.matrixWorld.multiplyMatrices(model.parent.matrixWorld, target.matrix);
        else target.matrixWorld.copy(model.matrixWorld);
        const start = hits.length;
        target.raycast(ray, hits);
        for (let i = start; i < hits.length; i++) hits[i].object = model;
    };
}

export function makeObject(id, kit, world) {
    const name = finds[id];
    const variant = detailModels[id];
    const source = kit.getObjectByName(variant || name);
    if (!source?.geometry) throw Error('Hiányzó tárgymodell: ' + id);
    const timber = id === 11 || id === 93;
    const material = animals.has(name) ? world.breathing : timber ? world.bark
        : id === 21 ? world.stone : isWeathered(variant ?? name) ? world.weathered : world.stillMat;
    const model = new T.Mesh(source.geometry, material);
    if (variant) keepPickSurface(model, kit.getObjectByName(name).geometry);
    model.scale.setScalar(itemScale(id));
    if (id === 16) model.add(flame.clone());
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
    // Keep a small, area-local fringe for backtracking and camera reversals.
    // Key by tile so the reef bridge and its pick geometry never move elsewhere.
    const fringe = new Map();
    function remember(index,model) {
        fringe.set(index,model);
        if (fringe.size > 192) fringe.delete(fringe.keys().next().value);
    }
    function prepare(index,tx,tz,id) {
        const model = makeObject(id, kit, world);
        model.position.set(tx * TILE, Math.max(0.025, world.height(tx, tz)), tz * TILE);
        model.rotation.y = id === 18 || id === 19 ? 0.18 : Math.sin(index) * 0.64;
        // Keep one cut face readable when the follow camera looks north.
        if (id === 11 || id === 93) {
            const turn = model.rotation.y;
            model.rotation.y = Math.sign(turn || 1) * (.44 + Math.abs(turn) * .55);
        }
        if (id === 11 && map.area === 'reef' && map.cells[index][4]) {
            // Align the opened log with the two banks. Keep its native tile and pick surface.
            keepPickSurface(model, model.geometry, true);
            model.rotation.y = Math.PI / 2;
            model.scale.set(2.42, .78, 1.65);
        }
        model.traverse((o) => {
            o.castShadow = o.receiveShadow = o.name !== 'Flames';
        });
        model.userData = { tx, tz, id };
        return model;
    }
    const raft = makeObject(94, kit, world);
    buoy.visible = map.area !== 'reef';
    world.root.add(raft, buoy, selection);
    let lastCenter, lastRadius, lastSector;
    // QA measurement facts (only filled when state.qa is present, which
    // only the .qatest package sends during a PerfProbe recording).
    const stats = { decodeCount: 0, decodeMs: 0, decodeMaxMs: 0,
                    animateCount: 0, animateMs: 0, animateMaxMs: 0 };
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
    function qaAnimate(state) {
        if (!state.qa) { animate(state); return; }
        const start = performance.now();
        animate(state);
        const ms = performance.now() - start;
        stats.animateCount++; stats.animateMs += ms;
        stats.animateMaxMs = Math.max(stats.animateMaxMs, ms);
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
        // Keep the original all-round range. Preload a broad sector beyond it
        // so turns and taps are ready before the player reaches a new tile.
        const near = portrait ? 34 : 29;
        const radius = portrait ? 48 : 40;
        const sector = Math.round((state.yaw ?? 0) * 8 / Math.PI);
        if (objects) {
            const qaStart = state.qa ? performance.now() : 0;
            const raw = atob(objects);
            for (let i = 0; i < map.cells.length; i++) map.cells[i][3] = raw.charCodeAt(i) - 1;
            if (state.qa) {
                const ms = performance.now() - qaStart;
                stats.decodeCount++; stats.decodeMs += ms;
                stats.decodeMaxMs = Math.max(stats.decodeMaxMs, ms);
            }
        } else if (center === lastCenter && radius === lastRadius && sector === lastSector) {
            if (glide || walking.size) qaAnimate(state);
            return;
        }
        lastCenter = center;
        lastRadius = radius;
        lastSector = sector;
        const forwardX = -Math.sin(sector * Math.PI / 8), forwardZ = -Math.cos(sector * Math.PI / 8);
        function withinRange(dx, dz) {
            const d2 = dx*dx + dz*dz;
            return d2 <= near*near || (d2 <= radius*radius && dx*forwardX + dz*forwardZ > .35*Math.sqrt(d2));
        }
        for (const [index, model] of visible) {
            const { tx, tz, id } = model.userData;
            if (map.cells[index][3] !== id || !withinRange(tx - col, tz - row)) {
                world.root.remove(model);
                visible.delete(index);
                if (map.cells[index][3] === id && !animals.has(finds[id])) {
                    remember(index,model);
                }
            }
        }
        for (let tz = Math.max(0, row - radius); tz <= Math.min(map.size - 1, row + radius); tz++) {
            for (let tx = Math.max(0, col - radius); tx <= Math.min(map.size - 1, col + radius); tx++) {
                const index = tz * map.size + tx;
                const id = map.cells[index][3];
                if (id < 0 || id === 95 || visible.has(index) || !withinRange(tx - col, tz - row)) continue;
                const cached = fringe.get(index);
                if (cached) {
                    fringe.delete(index);
                    if (cached.userData.id === id) {
                        world.root.add(cached);
                        visible.set(index, cached);
                        continue;
                    }
                }
                const model = prepare(index,tx,tz,id);
                world.root.add(model);
                visible.set(index, model);
            }
        }
        // Warm four extra rows straight ahead. Never draw or pick this fringe.
        // Cap work on a turn so dense tiles cannot cause an allocation burst.
        let budget = 6;
        for (let d = radius + 1; d <= radius + 4 && budget; d++) {
            for (let side = -8; side <= 8 && budget; side++) {
                const tx = col + Math.round(forwardX*d - forwardZ*side);
                const tz = row + Math.round(forwardZ*d + forwardX*side);
                if (tx < 0 || tz < 0 || tx >= map.size || tz >= map.size) continue;
                const index = tz*map.size + tx, id = map.cells[index][3];
                if (id < 0 || id === 95 || animals.has(finds[id]) || fringe.has(index) || visible.has(index)) continue;
                remember(index,prepare(index,tx,tz,id));
                budget--;
            }
        }
        let closest = 16, fire;
        for (const model of visible.values()) {
            if (model.userData.id !== 16) continue;
            const distance = (model.userData.tx - x) ** 2 + (model.userData.tz - z) ** 2;
            if (distance < closest) {
                closest = distance;
                fire = model;
            }
        }
        // Warm the sand around the nearest real fire without lighting every mesh.
        if (fire) world.hearth?.set(fire.position.x, fire.position.z);
        else world.hearth?.set(-100, -100);
        qaAnimate(state);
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
    return { update, pick, stats };
}
