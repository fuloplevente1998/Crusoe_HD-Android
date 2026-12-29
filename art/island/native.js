import * as T from 'three';
import { firePower } from './fire.js';
import { putLand, standing } from './native-land.js';
import { roomBits, roomWriter, skySeen, trimmed } from './native-room.js';

// What is blended over the island, by the name of its material: its kind in veil.mat, and the numbers it needs.
const of = (...names) => o => names.map(name => o.material.uniforms[name].value);
const veils = {
    warm: [1, of('power')], halo: [2, of('power')], smoke: [15, of('seconds', 'night')], bank: [16, of('seconds', 'night')],
    sole: [3, (o, k) => [o.material.uniforms.night.value, o.geometry.attributes.faint.getX(k)]],
    blob: [4, () => []], star: [5, of('seconds', 'night')], hollow: [6, () => []], tile: [7, of('seconds', 'chosen')],
    nest: [8, o => [...of('night', 'dug')(o), o.material.userData.long]],
    'room shade': [9, () => []], dusk: [10, o => [...of('night')(o), ...o.material.uniforms.there.value.toArray()]],
    ghost: [11, o => o.material.userData.tint.value.toArray()],
    flat: [12, ({ material }) => [material.opacity, material.polygonOffset ? 1 : 0]], fading: [13, ({ material }) => [0, 0, 0, material.opacity]],
    swimmer: [14, (o, k) => [...[0, 1, 2, 3].map(e => o.geometry.attributes.pose.getComponent(k, e)), ...o.material.userData.of.map(({ value }) => value)]],
};
const veilOf = o => veils[o.material.name];
// Many small ones in one go, twelve numbers each: strand.mat, sign.mat, spray.mat.
const crowds = {
    strand: ({ count, instanceMatrix: { array: m }, instanceColor: { array: c } }) => many(count, k => {
        const e = 16 * k, r = Math.hypot(m[e], m[e + 1], m[e + 2]);
        return [m[e + 12], m[e + 13], m[e + 14], r, m[e + 12] + m[e + 4], m[e + 13] + m[e + 5], m[e + 14] + m[e + 6], 0, c[3 * k], c[3 * k + 1], c[3 * k + 2], 0];
    }),
    sign: ({ geometry: { instanceCount, attributes: { spot, tint, kind } } }) => many(instanceCount, k => [...four(spot, k), ...four(tint, k), kind.getX(k), kind.getY(k), 0, 0]),
    spray: ({ geometry: { instanceCount, attributes: { origin, way } }, material: { uniforms: { seconds, night } } }) =>
        many(instanceCount, k => seconds.value - way.getW(k) < 2 && [...four(origin, k), ...four(way, k), seconds.value, night.value, 0, 0]),
};
const four = (a, k) => [a.getX(k), a.getY(k), a.getZ(k), a.getW(k)];
const many = (n, of) => Float32Array.from(Array.from({ length: n }, (_, k) => of(k)).filter(Boolean).flat());

// What the native renderer (native/proba) needs of the running scene. The page works out where
// everything is, as always, but draws nothing. After each step it answers with what has changed,
// little endian, in the order Live.cpp reads it.
const SHADE = 8192, FREE = 16384, NEARER = 32768;  // of a model: only for the sun, no shadow falls on it, drawn as if it were closer
// The largest model that goes over, in corners: the rock of a cave with four chambers takes 120060 at its finest.
export const MOST = 150000;
const clamp8 = v => Math.max(0, Math.min(255, Math.round(255 * v)));

export function packet(size = 1 << 16) {
    let bytes = new Uint8Array(size), at = 0;
    const one = new Float32Array(1), whole = new Int32Array(1);
    const put = array => {
        const raw = new Uint8Array(array.buffer, array.byteOffset, array.byteLength);
        if (at + raw.length + 4 > bytes.length) {
            const more = new Uint8Array(2 * bytes.length + raw.length);
            more.set(bytes.subarray(0, at));
            bytes = more;
        }
        bytes.set(raw, at);
        at += raw.length;
        while (at % 4) bytes[at++] = 0;
    };
    return {
        put,
        int(...n) { for (const v of n) { whole[0] = v; put(whole); } },
        real(...n) { for (const v of n) { one[0] = v; put(one); } },
        word(text) { const raw = new TextEncoder().encode(text); whole[0] = raw.length; put(whole); put(raw); },
        clear() { at = 0; },
        get length() { return at; },
        text(from = 0, to = at) {
            let text = '';
            const part = bytes.subarray(from, Math.min(at, to));
            for (let i = 0; i < part.length; i += 30000) text += String.fromCharCode.apply(null, part.subarray(i, i + 30000));
            return btoa(text);
        },
    };
}

/** Position, normal (4 bytes), colour (4), card (3 floats), foliage (4 bytes), index. */
export function shape(geometry, tint = [1, 1, 1], matrix, rough = 0, veil = false) {
    const { position, normal, color, card, foliage, motion, uv } = geometry.attributes, n = position.count;
    const p = new Float32Array(3 * n), q = new Int8Array(4 * n), c = new Uint8Array(4 * n), k = new Float32Array(3 * n), f = new Uint8Array(4 * n);
    const v = new T.Vector3(), w = new T.Vector3(), turn = matrix && new T.Matrix3().getNormalMatrix(matrix), rest = clamp8(rough);
    for (let i = 0; i < n; i++) {
        v.fromBufferAttribute(position, i);
        if (normal) w.fromBufferAttribute(normal, i); else w.set(0, 1, 0);
        if (matrix) { v.applyMatrix4(matrix); w.applyMatrix3(turn).normalize(); }
        p[3 * i] = v.x; p[3 * i + 1] = v.y; p[3 * i + 2] = v.z;
        q[4 * i] = Math.round(127 * w.x); q[4 * i + 1] = Math.round(127 * w.y); q[4 * i + 2] = Math.round(127 * w.z);
        // Square root: eight bits are enough for the dark paints.
        for (let e = 0; e < 3; e++) c[4 * i + e] = clamp8(Math.sqrt((color ? color.getComponent(i, e) : 1) * tint[e] / 1.5));
        c[4 * i + 3] = rest;
        if (card) { k[3 * i] = card.getX(i); k[3 * i + 1] = card.getY(i); k[3 * i + 2] = card.getZ(i); }
        // What shines by itself (flame.mat): the fire, or one flat colour.
        // Of a veil, where on it a point is.
        else if (veil) { if (uv) { k[3 * i] = uv.getX(i) / 16 + .5; k[3 * i + 1] = uv.getY(i) / 16 + .5; } }
        else if (motion) { const t = motion.getX(i); k[3 * i] = Math.max(0, t); k[3 * i + 1] = motion.getY(i) / 8; k[3 * i + 2] = Math.max(0, -t) / 4; }
        else if (!normal || rough === -1) k[3 * i + 2] = .75;
        if (veil && color?.itemSize === 4) c[4 * i + 3] = clamp8(color.getW(i));
        if (foliage) for (let e = 0; e < 4; e++) f[4 * i + e] = clamp8(foliage.getComponent(i, e));
    }
    const { index } = geometry, from = geometry.drawRange.start, count = Math.min(geometry.drawRange.count, (index ?? position).count - from);
    const corners = new Uint32Array(count);
    for (let i = 0; i < count; i++) corners[i] = index ? index.getX(from + i) : from + i;
    return { p, q, c, k, f, index: corners, n };
}
export function putShape(out, { p, q, c, k, f, index, n }) {
    out.int(n, index.length);
    for (const part of [p, q, c, k, f, index]) out.put(part);
}

/** Where on its part each point is and what it is made of, for the painted patterns (paint.glsl): 32 times the
 *  group of the material (`userData.paint`: 1 made or found, 2 Robinson, 3 Friday, 4 stone, 5 bark, 8 and on the animals of coat.js) and the kind. */
export function partOf({ attributes: { position, grain } }, group = 0) {
    const n = position.count, part = new Float32Array(4 * n), whole = group > 3 && group < 16;
    for (let i = 0; i < n; i++) {
        const from = grain && !whole ? grain : position;
        part[4 * i] = from.getX(i); part[4 * i + 1] = from.getY(i); part[4 * i + 2] = from.getZ(i);
        part[4 * i + 3] = 32 * group + (grain ? Math.round(grain.getW(i)) : 1);
        if (!grain && !whole) part.fill(0, 4 * i, 4 * i + 3);
    }
    return part;
}

/** His body as it is dressed now: the pieces in sight, and every bone and rigid piece with a number. */
export function bodyOf(hero) {
    const meshes = [], bones = [], known = new Map();
    const visit = o => {
        if (!o.visible) return;
        if (o.isMesh && !o.isInstancedMesh && o.geometry.attributes.normal && !o.material.transparent) meshes.push(o);
        o.children.forEach(visit);
    };
    visit(hero);
    const number = (mesh, i) => {
        const { skeleton } = mesh, key = skeleton ? skeleton.bones[i].uuid + skeleton.boneInverses[i].elements.join() : mesh.uuid;
        if (!known.has(key)) known.set(key, bones.push({ mesh, i }) - 1);
        return known.get(key);
    };
    // Number them all now, so that the pose can be asked for before the shapes are.
    const pieces = meshes.map(mesh => {
        const { skinIndex, skinWeight, position } = mesh.geometry.attributes, n = position.count;
        const which = new Uint16Array(4 * n), much = new Uint8Array(4 * n);
        for (let i = 0; i < n; i++) {
            if (!mesh.isSkinnedMesh) { which[4 * i] = number(mesh, 0); much[4 * i] = 255; continue; }
            let left = 255;
            for (let e = 3; e >= 0; e--) {
                const w = e ? clamp8(skinWeight.getComponent(i, e)) : left;
                if (e) left -= w;
                which[4 * i + e] = w ? number(mesh, skinIndex.getComponent(i, e)) : 0;
                much[4 * i + e] = w;
            }
        }
        return { mesh, which, much };
    });
    const m = new T.Matrix4(), pose = new Float32Array(12 * bones.length + 3);
    return {
        parts: meshes.length, bones: bones.length,
        /** Three columns and the place of each bone, then his own place. The matrices of the scene have to be fresh. */
        pose() {
            bones.forEach(({ mesh, i }, b) => {
                if (mesh.isSkinnedMesh) m.multiplyMatrices(mesh.skeleton.bones[i].matrixWorld, mesh.skeleton.boneInverses[i]);
                else m.copy(mesh.matrixWorld);
                for (let e = 0; e < 12; e++) pose[12 * b + e] = m.elements[e + (e / 3 | 0)];
            });
            hero.position.toArray(pose, 12 * bones.length);
            return pose;
        },
        write(out) {
            out.int(pieces.length);
            for (const { mesh, which, much } of pieces) {
                // In a room the light there is on it (hut-room.js): the engine does that by itself.
                const { r, g, b } = mesh.material.userData.bare ?? mesh.material.color, made = shape(mesh.geometry, [r, g, b], mesh.isSkinnedMesh ? mesh.bindMatrix : undefined, mesh.material.roughness ?? 1);
                // His hair (kind 12 of sculpt.js) takes less of the rim light: marked by a full roughness.
                const { grain } = mesh.geometry.attributes;
                for (let i = 0; i < made.n; i++) made.c[4 * i + 3] = grain?.getW(i) === 12 ? 255 : Math.min(made.c[4 * i + 3], 250);
                putShape(out, made);
                out.put(which);
                out.put(much);
                out.put(partOf(mesh.geometry, mesh.material.userData.paint));
            }
        },
    };
}
const wornBy = hero => {
    let worn = '';
    const visit = o => {
        if (!o.visible) return;
        if (o.isMesh && !o.isInstancedMesh && !o.material.transparent) worn += `${o.id}:${o.geometry.id}:${o.material.id}:${o.geometry.drawRange.start}:${o.geometry.drawRange.count},`;
        o.children.forEach(visit);
    };
    visit(hero);
    return worn;
};

// Others with bones: Friday, goats, the tame parrot, the turtle.
const bonesOf = ({ attributes: { skinIndex, skinWeight, position } }) => {
    const n = position.count, which = new Uint16Array(4 * n), much = new Uint8Array(4 * n);
    for (let i = 0; i < n; i++) {
        let left = 255;
        for (let e = 3; e >= 0; e--) {
            const w = e ? clamp8(skinWeight.getComponent(i, e)) : left;
            if (e) left -= w;
            which[4 * i + e] = w ? skinIndex.getComponent(i, e) : 0;
            much[4 * i + e] = w;
        }
    }
    return [which, much];
};
const one = new T.Matrix4(), white = new T.Color(1, 1, 1);
const poseOf = (id, { skeleton: { bones, boneInverses } }) => {
    const matrices = new Float32Array(12 * bones.length);
    bones.forEach((bone, b) => rows(one.multiplyMatrices(bone.matrixWorld, boneInverses[b]).elements, matrices, 12 * b));
    return { id, matrices };
};
// The rim of sky, the light of his fire, whether the fire on the ground lights it, and where his fire is.
const skinLight = ({ material }, world) => {
    const { fire } = material.userData;
    return fire?.at ? [.38, fire.glow.value, 0, ...fire.at.value.toArray()] : [0, 0, material === world.weathered ? 1 : 0];
};
const rows = (e, to, at) => { for (let i = 0; i < 12; i++) to[at + i] = e[(i >> 2) + 4 * (i & 3)]; };
export const lightOf = ({ light, sun, fill, scene }) => [...light.direction.value.toArray(), ...sun.color.toArray(), sun.intensity,
    ...fill.color.toArray(), ...fill.groundColor.toArray(), fill.intensity, ...scene.fog.color.toArray(), scene.fog.density, ...light.phase.value.toArray(), light.veil.value];

/** One link to the native side. `stage` holds what stays: scene, camera, hero, sun, fill, light, and
 *  in `own` what the native engine draws by itself: the sky, rain and pollen. */
export function nativeLink(stage) {
    const { scene, camera, hero } = stage, out = packet(), known = new Map(), things = new Map(), present = new Set(), m = new T.Matrix4();
    const now = new Float32Array(23);
    const putRoom = roomWriter();
    let lamp, marks, contact, flat, body, worn, clearings, land, still, actors = 0, turn = 0, started = false;
    hero.traverse(o => { if (o.isMesh && o.material.isMeshBasicMaterial && o.material.map) contact = o; });

    // What the native engine cannot draw yet. While any of it is in sight, the page draws the picture.
    const view = new T.Frustum(), ball = new T.Sphere();
    const shines = o => o.geometry.attributes.motion || o.name === 'Selection';
    const strange = world => {
        view.setFromProjectionMatrix(m.multiplyMatrices(camera.projectionMatrix, camera.matrixWorldInverse));
        let found;
        const look = o => {
            if (found || !o.visible || o === world.ground || stage.own.includes(o) || crowds[o.material?.name]) return;
            const { material, geometry } = o;
            if (o === hero) lamp = undefined;
            if (o.isSprite) { if (o.parent.parent === hero) lamp = o; else found = o.name || 'fény'; }
            else if (o.isMesh && o.count !== 0 && o !== contact && !world.plants.has(o) && o.renderOrder !== 4
                && !(geometry.attributes.born || o.isInstancedMesh && geometry.attributes.spot)) {
                const solid = geometry.attributes.normal && (material.isMeshLambertMaterial || material.isMeshStandardMaterial) && !material.transparent && !material.map || shines(o) || veilOf(o);
                if (!solid) {
                    if (!geometry.boundingSphere) geometry.computeBoundingSphere();
                    if (o.isInstancedMesh || view.intersectsSphere(ball.copy(geometry.boundingSphere).applyMatrix4(o.matrixWorld))) found = o.name || material.name || material.type;
                }
            }
            for (const child of o.children) look(child);
        };
        look(scene);
        return found;
    };
    const fresh = [], lit = new Set([11, 13, 14]);  // veils with light on them
    const flagsOf = (o, { weathered, lying, standing, deck }) => (o.castShadow ? 1 : 0) + (o.isSkinnedMesh ? 2 : 0)
        + (o.material === standing ? 4 : o.material === deck ? 8 : 0) + ([weathered, lying, standing, deck].includes(o.material) ? 16 : 0)
        + (o.material.userData.breathes ? 32 : 0) + (o.material.userData.paint || o.material.userData.inside || o.material.userData.cave ? 64 : 0) + (o.material.userData.free ? FREE : 0) + (o.material.userData.nearer ? NEARER : 0) + roomBits(o.material);
    // What belongs to a room is drawn in front of all the island (hut-hide.js).
    const nearOf = o => o.onBeforeRender.room ? 128 : 0;
    // Made while nobody waits for them (`prepare`): one goes with each picture that needs no other.
    const stock = new Map();
    const shapeOf = (o, world, only = 0, early = false) => {
        const { polygonOffset, polygonOffsetUnits, userData: { inside, bare, cave } } = o.material, color = bare ?? o.material.color ?? white, veil = veilOf(o), bright = !veil && shines(o);
        const flags = (veil || bright ? 0 : only ? 1 + SHADE : flagsOf(o, world)) + nearOf(o), { geometry } = o, { spot, wall } = geometry.attributes, roughness = bright ? -1 : o.material.roughness ?? 0;
        const key = `${geometry.id},${geometry.drawRange.start},${inside ? geometry.drawRange.count : 0},${o.geometry.attributes.position.version},${color.r},${color.g},${color.b},${flags},${o.material.userData.paint},${roughness}`;
        let number = known.get(key);
        if (number !== undefined) return number;
        const kept = stock.get(key);
        if (kept && !early) {
            stock.delete(key);
            fresh.push(kept);
            known.set(key, number = known.size);
        }
        if (kept) return number;
        const source = inside && geometry.index ? trimmed(geometry) : geometry, made = shape(source, color.toArray(), o.isSkinnedMesh ? o.bindMatrix : undefined, roughness, veil && !lit.has(veil[0])), morphs = o.geometry.morphAttributes.position;
        let deltas;
        if (morphs?.length) {
            deltas = new Float32Array(4 * made.n * morphs.length);
            morphs.forEach((a, t) => { for (let i = 0; i < made.n; i++) for (let e = 0; e < 3; e++) deltas[4 * (t * made.n + i) + e] = a.getComponent(i, e); });
        }
        if (inside) for (let i = 0; i < made.n; i++) made.k[3 * i] = skySeen(inside.plan, ...[made.p, made.q].flatMap((a, k) => [0, 1, 2].map(e => k ? a[4 * i + e] / 127 : a[3 * i + e]))) / 8;
        if (cave) { const { light } = geometry.attributes; for (let i = 0; i < 3 * made.n; i++) made.k[i] = light.array[i] / 8; }
        // Where in the dark spot below a thing a point is and how large that is; which wall a sheet of dusk hangs at.
        if (veil?.[0] === 9) for (let i = 0; i < made.n; i++) {
            made.k[3 * i] = spot.getX(i) / 16 + .5; made.k[3 * i + 1] = spot.getY(i) / 16 + .5;
            made.c[4 * i] = clamp8(spot.getZ(i) / 2); made.c[4 * i + 1] = clamp8(spot.getW(i) / 2);
        }
        if (veil?.[0] === 10) for (let i = 0; i < made.n; i++) made.k[3 * i] = wall.getX(i) / 16 + .5;
        const model = { made, deltas, morphs: morphs?.length ?? 0, above: veil ? -1 - veil[0] : bright ? -1 : polygonOffset ? -polygonOffsetUnits : 0, casts: flags, skin: o.isSkinnedMesh && bonesOf(o.geometry), part: flags & 64 && partOf(source, o.material.userData.paint) };
        if (early) { stock.set(key, model); return number; }
        fresh.push(model);
        known.set(key, number = known.size);
        return number;
    };
    return {
        strange,
        /** A model that will be seen soon: its shapes are made now. */
        prepare(model, world) {
            model.traverse(o => { if (o.isMesh && (shines(o) || o.geometry.attributes.normal && o.material.isMeshLambertMaterial && !veilOf(o))) shapeOf(o, world, 0, true); });
        },
        /** What there is to draw after this step, as base64. */
        step(world, { area, terrain }, seconds, wet, room) {
            turn++;
            scene.updateMatrixWorld();
            camera.updateMatrixWorld();
            const changes = [], rings = [], prints = [], poses = [], flocks = {}, skip = world.ground;
            const visit = o => {
                if (o === hero && o.visible) hero.traverseVisible(part => { if (part.isMesh && shines(part)) note(part); });
                if (!o.visible || o === hero || o === skip || o.isInstancedMesh && o.geometry.attributes.foliage) return;
                for (const child of o.children) visit(child);
                // Left out while he is in his hut (hut-hide.js).
                if (!o.isMesh || !o.layers.mask) return;
                if (crowds[o.material.name]) { flocks[o.material.name] = crowds[o.material.name](o); return; }
                const { spot, born, normal, position } = o.geometry.attributes;
                if (born) marks = o;
                if (o.isInstancedMesh && spot) {
                    const warning = o.material.depthTest ? 0 : 1;
                    for (let k = 0; k < o.count; k++) {
                        const ring = new Float32Array(16);
                        o.getMatrixAt(k, m);
                        rows(m.premultiply(o.matrixWorld).elements, ring, 0);
                        ring[12] = spot.getX(k); ring[13] = spot.getY(k); ring[14] = spot.getZ(k); ring[15] = warning;
                        rings.push(ring);
                    }
                }
                if (!shines(o) && !veilOf(o) && (!normal || !o.material.isMeshLambertMaterial && !o.material.isMeshStandardMaterial)) return;
                if (world.plants.has(o) || Math.min(o.geometry.drawRange.count, (o.geometry.index ?? position).count) > MOST) return;
                note(o);
                // The sun sees a simpler room behind the full one (hut-room.js).
                if (o.material.userData.inside && o.castShadow && o.geometry.userData.shade) { o.onBeforeShadow(); note(o, o, undefined, o.userData); o.onAfterShadow(); }
            };
            // `place`: something that stands by itself, shown with this model (native-land.js).
            // `shade`: only its shadow, kept under a name of its own.
            const note = (o, model = o, place, shade) => {
                let copies = things.get(shade ?? o);
                const veil = !place && veilOf(o);
                if (!copies) things.set(shade ?? o, copies = []);
                for (let k = 0, n = o.isInstancedMesh ? o.count : 1; k < n; k++) {
                    const thing = copies[k] ??= { id: actors++, last: new Float32Array(23), shown: false, seen: 0 };
                    if (place) m.copy(place);
                    else if (o.isInstancedMesh) { o.getMatrixAt(k, m); m.premultiply(o.matrixWorld); } else m.copy(o.matrixWorld);
                    now[0] = shapeOf(model, world, !!shade);
                    // Bones carry it to its place by themselves.
                    if (o.isSkinnedMesh) { poses.push(poseOf(thing.id, o)); m.identity(); }
                    rows(m.elements, now, 1);
                    const grow = veil ? veil[1](o, k) : o.isSkinnedMesh ? skinLight(o, world) : model.material.userData.nearer ? [model.material.userData.nearer.value] : o.morphTargetInfluences;
                    for (let i = 0; i < 10; i++) now[13 + i] = grow?.[i] ?? 0;
                    thing.seen = turn;
                    let same = thing.shown;
                    for (let i = 0; same && i < 23; i++) same = Math.abs(now[i] - thing.last[i]) < 1e-4;
                    if (same) continue;
                    thing.last.set(now);
                    thing.shown = true;
                    present.add(thing);
                    changes.push(thing);
                }
            };
            visit(scene);
            if (land !== world) still = standing(world);
            still(camera, hero.position, note, room?.hide.room);
            // Of an island he has left nothing is kept.
            if (land !== world) for (const [o, copies] of things) if (!copies.some(copy => copy.seen === turn)) things.delete(o);
            for (const thing of present) if (thing.seen !== turn) {
                present.delete(thing);
                thing.shown = false;
                changes.push(thing);
            }
            if (marks) {
                const { array } = marks.geometry.attributes.born;
                flat ??= new Float32Array(array.length).fill(-1e3);
                for (let k = 0; k < array.length; k++) if (array[k] !== flat[k]) {
                    const print = new Float32Array(14);
                    print[0] = flat[k] = array[k];
                    print[1] = k;
                    marks.getMatrixAt(k, m);
                    rows(m.elements, print, 2);
                    prints.push(print);
                }
            }

            out.clear();
            out.int(started ? 0 : 1);
            started = true;
            // The land itself, once for every one that is built.
            out.int(land === world ? 0 : 1);
            if (land !== world) putLand(out, world, area, terrain);
            land = world;
            const { position: at, quaternion: q, projectionMatrix: { elements: e } } = camera;
            out.real(seconds, at.x, at.y, at.z, q.x, q.y, q.z, q.w, e[5], e[9]);
            out.real(wet, e[8], ...lightOf(stage));
            out.real(world.hearth.x, world.hearth.y, firePower.value, world.clearing.value, ...world.sight.value.toArray());
            if (lamp && lamp.parent.visible && hero.visible) {
                m.copy(lamp.matrixWorld);
                out.real(m.elements[12], m.elements[13], m.elements[14], lamp.scale.x, lamp.material.opacity);
            } else out.real(0, 0, 0, 0, 0);
            putRoom(out, room, world);
            out.int(hero.visible ? 1 : 0);
            const wears = hero.visible ? wornBy(hero) : worn;
            out.int(wears === worn ? 0 : 1);
            if (wears !== worn) {
                worn = wears;
                body = bodyOf(hero);
                body.write(out);
            }
            out.int(body?.bones ?? 0);
            out.put(body?.pose() ?? new Float32Array(3));
            if (!fresh.length && stock.size) {
                const [[key, model]] = stock;
                stock.delete(key);
                fresh.push(model);
                known.set(key, known.size);
            }
            out.int(fresh.length);
            for (const { made, deltas, morphs, above, casts, skin, part } of fresh) {
                putShape(out, made);
                out.int(morphs, above, casts);
                if (deltas) out.put(deltas);
                if (skin) skin.forEach(out.put);
                if (part) out.put(part);
            }
            fresh.length = 0;
            out.int(actors, changes.length);
            for (const thing of changes) {
                out.real(0, thing.id);
                if (thing.shown) out.put(thing.last);
                else { now.fill(0); now[0] = -1; out.put(now); }
            }
            out.int(rings.length);
            rings.forEach(out.put);
            out.int(prints.length);
            prints.forEach(out.put);
            rows(contact.matrixWorld.elements, now, 0);
            out.put(now.subarray(0, 12));
            // Tiles without plants, where he has built. Sent again only when they change.
            const tiles = [...world.cleared().keys()], key = tiles.join();
            out.int(key === clearings ? -1 : tiles.length);
            if (key !== clearings) out.put(Int32Array.from(tiles));
            out.int(poses.length);
            for (const { id, matrices } of poses) { out.int(id, matrices.length / 12); out.put(matrices); }
            clearings = key;
            for (const name in crowds) { const list = flocks[name] ?? new Float32Array(0); out.int(list.length / 12); out.put(list); }
            return out.text();
        },
    };
}
