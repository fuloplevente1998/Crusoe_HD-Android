import * as T from 'three';
import { cooked, rawOf, STAND_IN } from './cooked.js';
import { animals, campIds, createMap, detailModels, finds, growing, HUT, hutTurn, isLandmark, isWeathered, itemScale, seenAfar } from './world.js';
import { faceTravel, poseAnimal, startAnimal, watchHim, wildlifeGeometry } from './wildlife.js';
import { flames } from './fire.js';
import { smoke } from './smoke.js';
import { TILE } from './landscape.js';
import { quality } from './quality.js';
import { crafted } from './craft.js';
import { itemShape } from './items.js';
import { beastShape } from './beasts.js';
import { roughAt, unitPixels } from './detail.js';
import { castSimple } from './draw-order.js';
import { falls } from './falling.js';
import { restPose } from './rest-pose.js';
import { placing } from './placing.js';
import { groundLights } from './pickups.js';
import { layOn, slopeAt } from './relief.js';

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

// Even at full extension the gap between two bends should accept a tap
// in the middle of the ring. This small target is never added to the scene.
const coil = new T.SphereGeometry(.21, 8, 6).translate(0, .23, 0);

// A growing plant is full of gaps: a tap anywhere among its leaves will do.
const thickets = new Map();
function thicket(geometry) {
    if (!thickets.has(geometry)) {
        if (!geometry.boundingBox) geometry.computeBoundingBox();
        const { min, max } = geometry.boundingBox, wide = Math.min(max.x - min.x, max.z - min.z) * .4;
        thickets.set(geometry, new T.CylinderGeometry(wide, wide, max.y, 8).translate(0, max.y / 2, 0));
    }
    return thickets.get(geometry);
}

// Picking keeps the original geometry, even across gaps in the new tent and raft.
function keepPickSurface(model, geometry, fixed = false) {
    const target = new T.Mesh(geometry, model.material);
    if (fixed) {
        model.updateMatrix();
        target.matrix.copy(model.matrix);
    }
    model.raycast = (ray, hits) => {
        const start = hits.length;
        if (geometry === coil) {
            T.Mesh.prototype.raycast.call(model, ray, hits);
            if (hits.length > start) return;
        }
        if (fixed) target.matrixWorld.multiplyMatrices(model.parent.matrixWorld, target.matrix);
        else target.matrixWorld.copy(model.matrixWorld);
        target.raycast(ray, hits);
        for (let i = start; i < hits.length; i++) hits[i].object = model;
    };
}

// Kinds of things whose model has been built. The shapes are shared from then on.
const built = new Set(), shapers = new Map();

export function makeObject(id, kit, world) {
    if (id in STAND_IN) return makeObject(STAND_IN[id], kit, world);
    if (rawOf(id) !== id) {
        const model = makeObject(rawOf(id), kit, world);
        model.geometry = cooked(model.geometry, id);
        return model;
    }
    built.add(id);
    const name = finds[id];
    const variant = detailModels[id];
    const source = kit.getObjectByName(variant || name);
    if (!source?.geometry) throw Error('Hiányzó tárgymodell: ' + id);
    const timber = id === 11 || id === 93;
    const animal = animals.has(name);
    const creature = world.prowling ?? world.stillMat;
    const find = growing.has(id) || isLandmark(id) ? world.standing : world.lying;
    const material = animal ? world.coat?.get(creature, name) ?? creature : timber ? world.bark
        : id === 21 ? world.stone : isWeathered(variant ?? name) ? find || world.weathered : world.stillMat;
    const made = !animal && itemShape(name, source.geometry);
    const model = new T.Mesh(animal ? wildlifeGeometry(name, beastShape(name) ?? source.geometry) : made || source.geometry, material);
    const worn = material && (material === world.weathered || material === find);
    if (worn) crafted(model.geometry, name);
    if (growing.has(id)) keepPickSurface(model, thicket(made));
    else if (variant || made) keepPickSurface(model, kit.getObjectByName(name).geometry);
    if (name === 'snake' || name === 'boa') keepPickSurface(model, coil);
    model.scale.setScalar(itemScale(id));
    // `shape` makes the far models of the same thing (see detail below).
    const near = model.geometry;
    if (animal ? beastShape(name) : made) {
        if (!Object.hasOwn(model, 'raycast')) keepPickSurface(model, near);
        model.userData.near = near;
        model.userData.shape = level => {
            const far = animal ? wildlifeGeometry(name, beastShape(name, level)) : itemShape(name, source.geometry, level);
            return worn ? crafted(far, name) : far;
        };
        shapers.set(id, model.userData.shape);
    }
    if (id === 16) model.add(flame.clone(), smoke());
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
    new T.RingGeometry(0.93, 1, 40),
    new T.MeshBasicMaterial({ color: 0xf6dfae, side: T.DoubleSide, transparent: true, opacity: .8, depthWrite: false }),
);
selection.geometry.rotateX(-Math.PI / 2);
selection.name = 'Selection';

// Every item of a kind shares its far shapes, on every island.
const farShapes = new Map(), shapeKey = (id, level) => id * 4 + level;

// `ready` hears of every model that was built before it was needed.
export function liveObjects(map, world, kit, ready) {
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
        // What lies loose points anywhere, and is a little sunk into the sand or the shallow water.
        const lies = !!restPose[finds[id]];
        if (lies) model.position.y -= world.height(tx, tz) < .025 ? .16 : .035;
        model.rotation.y = id === 18 || id === 19 ? 0.18 : lies ? (index * 2.399) % (2 * Math.PI) : id === HUT ? hutTurn(tx, tz) : Math.sin(index) * 0.64;
        // As in the 2D pictures the hollow end comes forward while the follow camera looks north: of a log on the left, of a giant one on the right.
        if (id === 11 || id === 93) model.rotation.y = (id === 11 ? .7 : Math.PI - .7) + (id === 11 ? -1 : 1) * Math.abs(model.rotation.y) * .3;
        if (id === 11 && map.area === 'reef' && map.cells[index][4]) {
            // Align the opened log with the two banks. Keep its native tile and pick surface.
            keepPickSurface(model, kit.getObjectByName(finds[id]).geometry, true);
            model.rotation.y = Math.PI / 2;
            model.scale.set(2.42, 1.02, 2.1);
        } else layOn(model, slopeAt(world.height, tx, tz, TILE));
        model.traverse((o) => {
            o.castShadow = o.receiveShadow = o.name !== 'Flames';
        });
        Object.assign(model.userData, { tx, tz, id, full: model.scale.clone(), share: 1 });
        if (animals.has(finds[id])) startAnimal(model, finds[id]);
        return model;
    }
    // Only the engine moves an animal. Re-key the existing mesh before
    // normal object reconciliation so its previous heading survives.
    function moveAnimals(glide) {
        for (let i=0; i<glide.length; i++) {
            const dest = glide[i][0], origin = glide[i][1];
            const from = Math.floor(origin/180)*map.size + origin%180;
            const tx = dest%180, tz = Math.floor(dest/180), to = tz*map.size + tx;
            const model = visible.get(from);
            if (!model?.userData.motion || visible.has(to) || map.cells[to]?.[3] !== model.userData.id
                || map.cells[from][3] === model.userData.id) continue;
            visible.delete(from);
            model.userData.tx = tx;
            model.userData.tz = tz;
            visible.set(to, model);
        }
    }
    const raft = makeObject(94, kit, world);
    if (world.deck) raft.material = world.deck;
    const plainDeck = raft.geometry, sailModel = kit.getObjectByName(finds[138])?.geometry;
    const sailDeck = sailModel && itemShape(finds[138], sailModel);
    buoy.visible = map.area !== 'reef' && map.area !== 'fog';
    world.root.add(raft, buoy, selection);
    const sites = placing(world, map, id => makeObject(id, kit, world));
    const lights = groundLights(world), lit = id => !isLandmark(id) && !animals.has(finds[id]);
    let lastCenter, lastRadius, lastSector, waiting;
    const walking = new Set(), fall = falls(), dropped = new Set();
    let poseFrame = 0, posed = 0;
    // The lights on the ground breathe slowly and follow whatever moves.
    function glow({ x, z, hour }) {
        fall.step();
        lights.update(visible.values(), x, z, lit);
        lights.shine(performance.now() * .001 % 6283.2, hour < 6 || hour > 19 ? 1 : 0);
    }
    function animate({ x, z, glide, glideLeft, selected, watch }) {
        const seconds = performance.now() * .001, dt = Math.min(.1, seconds - posed);
        posed = seconds;
        poseFrame++;
        // Who has noticed him (Wary.java).
        for (const model of walking) model.userData.motion.want = 0;
        if (watch) for (let i=0; i<watch.length; i++) {
            const model = visible.get(Math.floor(watch[i][0]/180)*map.size + watch[i][0]%180);
            if (!model?.userData.motion) continue;
            model.userData.motion.want = watch[i][1];
            walking.add(model);
        }
        for (const model of walking) watchHim(model, x*TILE, z*TILE, dt);
        if (glide) for (let i=0; i<glide.length; i++) {
            const dest = glide[i][0], origin = glide[i][1];
            const dx = dest % 180, dz = Math.floor(dest / 180);
            const ox = origin % 180, oz = Math.floor(origin / 180);
            const model = visible.get(dz * map.size + dx);
            const motion = model?.userData.motion;
            if (!motion || dest === origin) continue;
            // Each has a step of its own: how much of it is ahead, and how it goes (IslandFrame.java).
            const how = glide[i][3] ?? 0;
            const left = T.MathUtils.clamp(glide[i][2] ?? glideLeft ?? 0, 0, 1);
            const gx = dx + (ox - dx) * left, gz = dz + (oz - dz) * left;
            const ground = world.height(gx, gz);
            model.position.set(gx*TILE, Math.max(.025,ground), gz*TILE);
            if (dest === selected) selection.position.set(gx*TILE, Math.max(0,ground) + .1, gz*TILE);
            motion.runs = (how & 4) > 0;
            faceTravel(model, origin, dx-ox, dz-oz, motion.frame >= 0, (how & 1) > 0);
            walking.add(model);
            motion.frame = poseFrame;
            poseAnimal(model, seconds, 1-left, how & 3);
            layOn(model, slopeAt(world.height, gx, gz, TILE));
        }
        // A dropped end frame, a new turn or a paused view must settle at
        // the logical tile, never at the last interpolated point.
        for (const model of walking) {
            const {tx,tz,motion} = model.userData;
            if (motion.frame === poseFrame) continue;
            if (motion.from !== -1) {
                model.position.set(tx*TILE, Math.max(.025,world.height(tx,tz)), tz*TILE);
            }
            motion.frame = poseFrame;
            poseAnimal(model, seconds);
            layOn(model, slopeAt(world.height, tx, tz, TILE));
        }
    }
    function update(state, portrait) {
        const { x, z, objects, afloat, face, glide } = state;
        sites.update(state.place);
        if (state.passage !== undefined) {
            buoy.position.set((state.passage % 180) * TILE, 0.02, Math.floor(state.passage / 180) * TILE);
        }
        selection.visible = state.selected >= 0 && !afloat;
        if (selection.visible) {
            const sx = state.selected % 180,
                sz = Math.floor(state.selected / 180);
            selection.position.set(sx * TILE, Math.max(0, world.height(sx, sz)) + 0.1, sz * TILE);
            layOn(selection, slopeAt(world.height, sx, sz, TILE));
        }
        raft.visible = afloat;
        if (afloat) {
            raft.geometry = state.raftArt === 138 && sailDeck ? sailDeck : plainDeck;
            raft.position.set(x * TILE, 0.021, z * TILE);
            raft.rotation.y = face;
        }
        const col = Math.round(x),
            row = Math.round(z),
            center = row * map.size + col;
        // Keep the original all-round range. Preload a broad sector beyond it
        // so turns and taps are ready before the player reaches a new tile.
        const near = Math.round((portrait ? 34 : 29) * quality.objects);
        const small = Math.round((portrait ? 48 : 40) * quality.objects);
        const radius = Math.round((portrait ? 70 : 64) * quality.objects);
        const sector = Math.round((state.yaw ?? 0) * 8 / Math.PI);
        const rests = center === lastCenter && radius === lastRadius && sector === lastSector;
        let settled = !objects;
        if (objects) {
            if (!state.objectDelta) waiting = null;
            const raw = atob(objects);
            if (state.objectDelta) {
                // IslandFrame sends big-endian compact indices and id+1 (zero clears).
                for (let i = 0; i < raw.length; i += 3) {
                    const index = raw.charCodeAt(i)*256 + raw.charCodeAt(i+1);
                    const id = map.cells[index][3] = raw.charCodeAt(i+2) - 1;
                    if (id >= 0 && id !== 95 && !built.has(id)) waiting?.push(id);
                    // It appeared beside him: he put it down.
                    if (id >= 0 && !animals.has(finds[id]) && !growing.has(id) && !isLandmark(id) && !campIds.has(id)
                        && Math.hypot(index % map.size - x, Math.floor(index / map.size) - z) < 2.5) dropped.add(index);
                }
                // At almost any time some animal sets out. Its mesh goes along, and nothing else has changed.
                if (rests && glide) {
                    moveAnimals(glide);
                    settled = true;
                    for (let i = 0; i < raw.length && settled; i += 3) {
                        const index = raw.charCodeAt(i)*256 + raw.charCodeAt(i+1), id = map.cells[index][3];
                        settled = (visible.get(index)?.userData.id ?? -1) === id;
                    }
                }
            } else {
                for (let i = 0; i < map.cells.length; i++) map.cells[i][3] = raw.charCodeAt(i) - 1;
            }
        }
        if (rests && settled) {
            if (glide || state.watch || walking.size) animate(state);
            glow(state);
            return;
        }
        lastCenter = center;
        lastRadius = radius;
        lastSector = sector;
        const forwardX = -Math.sin(sector * Math.PI / 8), forwardZ = -Math.cos(sector * Math.PI / 8);
        function withinRange(dx, dz, id) {
            const d2 = dx*dx + dz*dz;
            if (d2 <= near*near) return true;
            if (d2 > radius*radius || (d2 > small*small && !seenAfar(id))) return false;
            return dx*forwardX + dz*forwardZ > .35*Math.sqrt(d2);
        }
        if (glide && objects) moveAnimals(glide);
        for (const [index, model] of visible) {
            const { tx, tz, id } = model.userData;
            if (map.cells[index][3] !== id || !withinRange(tx - col, tz - row, id)) {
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
                if (id < 0 || id === 95 || visible.has(index) || !withinRange(tx - col, tz - row, id)) continue;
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
                if (dropped.has(index)) fall.drop(model);
            }
        }
        dropped.clear();
        // A thing at the edge of the range starts from nothing and grows with
        // every step toward it, as the plants do, so none pops up at full size.
        for (const model of visible.values()) {
            const data = model.userData, limit = seenAfar(data.id) ? radius : small;
            const share = Math.max(.05, 1 - T.MathUtils.smoothstep(Math.hypot(data.tx - x, data.tz - z), .8 * limit, limit));
            if (share !== data.share) model.scale.copy(data.full).multiplyScalar(data.share = share);
        }
        // Warm eight extra rows straight ahead. Never draw or pick this fringe.
        // Cap work on a turn so dense tiles cannot cause an allocation burst.
        let budget = 6;
        for (let d = small + 1; d <= radius + 8 && budget; d++) {
            for (let side = -8; side <= 8 && budget; side++) {
                const tx = col + Math.round(forwardX*d - forwardZ*side);
                const tz = row + Math.round(forwardZ*d + forwardX*side);
                if (tx < 0 || tz < 0 || tx >= map.size || tz >= map.size) continue;
                const index = tz*map.size + tx, id = map.cells[index][3];
                if (id < 0 || id === 95 || animals.has(finds[id]) || fringe.has(index) || visible.has(index)) continue;
                if (d > small + 8 && !seenAfar(id)) continue;
                remember(index,prepare(index,tx,tz,id));
                budget--;
            }
        }
        // Native wildlife moves within eight cells. Limit resting poses to
        // nearby animals and retain unfinished glides until they have settled.
        walking.clear();
        let closest = 16, fire;
        for (const model of visible.values()) {
            const {tx,tz,motion} = model.userData;
            if (motion && (motion.from !== -1 || Math.max(Math.abs(tx-col),Math.abs(tz-row)) <= 12))
                walking.add(model);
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
        animate(state);
        glow(state);
    }

    // The first thing of its kind takes up to a tenth of a second to build. Do
    // that ahead, nearest kind first, so it does not interrupt a walk.
    function buildAhead() {
        if (!waiting) {
            const near = new Map(), x = lastCenter % map.size, z = Math.floor(lastCenter / map.size);
            map.cells.forEach(([,,, id], i) => {
                if (id < 0 || id === 95 || built.has(id)) return;
                const far = Math.hypot(i % map.size - x, Math.floor(i / map.size) - z);
                if (!(near.get(id) <= far)) near.set(id, far);
            });
            waiting = [...near.keys()].sort((a, b) => near.get(b) - near.get(a));
        }
        while (waiting.length) {
            const id = waiting.pop();
            if (built.has(id)) continue;
            const model = makeObject(id, kit, world);
            ready?.(model);
            return model;
        }
        // Then their rougher models, so that a walk does not have to wait for them.
        for (const level of [1, 2]) for (const [id, shape] of shapers) if (!farShapes.has(shapeKey(id, level))) {
            farShapes.set(shapeKey(id, level), shape(level));
            return true;
        }
    }
    // Swap in the rougher model where the difference is below a pixel. A new
    // shape takes a few milliseconds to build, so that waits for a moment when
    // the camera rests. Until then the finer model stays.
    const seenFrom = new T.Matrix4(), looking = new T.Matrix4(), view = new T.Frustum(), ball = new T.Sphere();
    let nextBuild = 0;
    function detail(camera, height) {
        const pixels = unitPixels(camera, height), now = performance.now();
        const rests = seenFrom.equals(camera.matrixWorld);
        seenFrom.copy(camera.matrixWorld);
        let missing;
        view.setFromProjectionMatrix(looking.multiplyMatrices(camera.projectionMatrix, camera.matrixWorldInverse));
        for (const model of visible.values()) {
            const data = model.userData;
            if (!data.shape) continue;
            data.rough = roughAt(pixels * model.scale.y / camera.position.distanceTo(model.position), data.rough);
            // Out of the picture only its shadow can show, and the rougher model casts the same.
            ball.center.copy(model.position);
            ball.radius = (data.near.boundingSphere ?? (data.near.computeBoundingSphere(), data.near.boundingSphere)).radius * model.scale.y * 2 + 1;
            if (!data.rough && !view.intersectsSphere(ball)) data.rough = 1;
            let level = data.rough;
            while (level && !farShapes.has(shapeKey(data.id, level))) level--;
            const wanted = data.rough || Number(!data.shaded);
            if (level < wanted && !farShapes.has(shapeKey(data.id, wanted))) missing ??= { data, wanted };
            // Near ones cast the shadow of the rougher model too, once it is there.
            const simple = !level && !data.shaded && farShapes.get(shapeKey(data.id, 1));
            if (simple) { data.shaded = true; data.near = castSimple(model, data.near, simple); }
            const shape = level ? farShapes.get(shapeKey(data.id, level)) : data.near;
            if (model.geometry !== shape) model.geometry = shape;
        }
        if (!rests || now < nextBuild) return;
        if (missing) farShapes.set(shapeKey(missing.data.id, missing.wanted), missing.data.shape(missing.wanted));
        else if (!buildAhead()) return;
        nextBuild = performance.now() + 50 + 4 * (performance.now() - now);
    }
    // For the moments when nothing is drawn: builds the next kind, or says there is none left.
    const prepareNext = () => !!buildAhead();

    const ray = new T.Raycaster();
    function pick(camera, x, y) {
        ray.setFromCamera(new T.Vector2(x * 2 - 1, 1 - y * 2), camera);
        // While a spot is being chosen a tap means the ground, never what stands in front of it.
        const hit = ray.intersectObjects(sites.open ? [world.ground] : [world.ground, ...visible.values()], true)[0];
        if (!hit) return -1;
        let item = hit.object;
        while (item && item.userData.tx === undefined) item = item.parent;
        const tx = item?.userData.tx ?? Math.round(hit.point.x / TILE);
        const tz = item?.userData.tz ?? Math.round(hit.point.z / TILE);
        return map.cell(tx, tz) ? tz * 180 + tx : -1;
    }
    return { update, detail, prepareNext, pick };
}
