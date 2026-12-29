import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';
import * as T from 'three';
import { roughAt } from './detail.js';
import { castFirst, nearOrder, lightTravel, shadowZone, withShade } from './draw-order.js';
import { camp, items, itemShape } from './items.js';
import { beastShape } from './beasts.js';
import { animals, finds } from './world.js';
import { novaModels } from './items-nova.js';
import { boulder } from './boulder.js';
import { decodeMap, liveObjects } from './live.js';
import { landscape, TILE } from './landscape.js';
import { followCamera } from './follow.js';
import { terrainWindow } from './terrain-window.js';

const bytes = await readFile(new URL('./Crusoe.glb', import.meta.url));
const { scene: kit } = await new GLTFLoader().parseAsync(bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength), '');

kit.add(...novaModels());

test('a model near a detail limit keeps its shape', () => {
    assert.deepEqual([200, 33, 31, 15, 13, 1].map(p => roughAt(p)), [0, 0, 1, 1, 2, 2]);
    assert.equal(roughAt(34, 1), 1);
    assert.equal(roughAt(37, 1), 0);
    assert.equal(roughAt(15, 2), 2);
    assert.equal(roughAt(17, 2), 1);
});

test('far models fill the same space with fewer triangles', () => {
    const size = [0, 0, 0], full = new T.Vector3(), a = new T.Box3(), b = new T.Box3();
    const make = [...new Set([...Object.keys(items), ...Object.keys(camp)])].filter(name => kit.getObjectByName(name))
        .map(name => [name, level => itemShape(name, kit.getObjectByName(name).geometry, level)]);
    for (const name of animals) make.push([name, level => beastShape(name, level)]);
    for (const [name, shape] of make) {
        const near = shape(0);
        if (!near) continue;
        size[0] += near.index.count;
        a.setFromBufferAttribute(near.attributes.position);
        for (const level of [1, 2]) {
            const far = shape(level);
            assert.deepEqual(Object.keys(far.attributes).sort(), Object.keys(near.attributes).sort(), name);
            assert.ok(far.attributes.position.array.every(Number.isFinite), name);
            assert.ok(far.index.count <= near.index.count, name);
            size[level] += far.index.count;
            // A pixel is 1/32 or 1/14 of a unit where the shape comes in. Only the
            // tapering tip of a tail may come out shorter, by a few of them.
            b.setFromBufferAttribute(far.attributes.position);
            const off = Math.max(...['min', 'max'].flatMap(k => ['x', 'y', 'z'].map(i => Math.abs(a[k][i] - b[k][i]))));
            assert.ok(off < (animals.has(name) ? [.15, .27] : [.06, .12])[level - 1], `${name} ${level}: ${off}`);
            assert.ok(Math.abs(a.min.y - b.min.y) < .07, `${name} stands on the ground`);
        }
    }
    assert.ok(size[1] < .5 * size[0] && size[2] < .35 * size[0], String(size));
});

test('only plants that can reach the shadow map cast into it', () => {
    const zone = shadowZone(), centre = new T.Vector3();
    const sun = { position: new T.Vector3(12, 15, 9), target: { position: new T.Vector3() }, shadow: { camera: { right: 14 } } };
    assert.ok(zone.used(sun) >= 1);
    zone.aim(sun);
    assert.ok(zone.used(sun) < 1);
    // Everything the light's own square view would show has to stay, also at
    // the largest movement that does not select the casters again.
    const camera = new T.OrthographicCamera(-14, 14, 14, -14, 1, 80), frustum = new T.Frustum(), ball = new T.Sphere();
    let held = 0, all = 0;
    for (const shift of [0, .99 * lightTravel]) {
        sun.target.position.set(shift, 0, 0);
        sun.position.set(12 + shift, 15, 9);
        assert.ok(zone.used(sun) < 1);
        camera.position.set(12 + shift, 15, 9).normalize().multiplyScalar(40).add(sun.target.position);
        camera.lookAt(sun.target.position);
        camera.updateMatrixWorld();
        frustum.setFromProjectionMatrix(new T.Matrix4().multiplyMatrices(camera.projectionMatrix, camera.matrixWorldInverse));
        for (let x = -60; x <= 60; x += 3) for (let z = -60; z <= 60; z += 3) {
            const keeps = zone.holds(centre.set(x, 1.5, z), 1);
            if (frustum.intersectsSphere(ball.set(centre, 1))) assert.ok(keeps, `${x},${z}`);
            held += keeps;
            all++;
        }
    }
    assert.ok(held < .3 * all);
    sun.target.position.x = 1.2;
    sun.position.x = 13.2;
    assert.ok(zone.used(sun) >= 1);
});

test('the shadow pass draws the casters with the simple stone and restores the rest', () => {
    const stone = kit.getObjectByName('rock').geometry, full = boulder(stone, 6), simple = boulder(stone, 3);
    const mesh = new T.InstancedMesh(withShade(full, simple), new T.Material(), 5), { geometry } = mesh;
    assert.equal(geometry.drawRange.count, full.index.count);
    castFirst(mesh);
    mesh.userData.casters = 2;
    mesh.onBeforeShadow();
    assert.deepEqual([mesh.count, geometry.drawRange.start, geometry.drawRange.count], [2, full.index.count, simple.index.count]);
    mesh.onAfterShadow();
    assert.deepEqual([mesh.count, geometry.drawRange.start, geometry.drawRange.count], [5, 0, full.index.count]);
    const list = [{ casts: false, depth: 1 }, { casts: true, depth: 9 }, { casts: true, depth: 2 }];
    nearOrder(list);
    assert.deepEqual(list.map(v => v.depth), [2, 9, 1]);
});

test('coarse ground in the haze joins the fine ground without a gap', () => {
    for (const size of [47, 48]) {
        const map = decodeMap(btoa(String.fromCharCode(11, 0, 0).repeat(size * size)));
        const { ground } = landscape(map, { value: 0 }, { value: new T.Vector3(1, 1, 1) });
        const grid = ground.geometry, stride = size * 3, update = terrainWindow(grid, stride), side = stride - 1;
        const camera = new T.PerspectiveCamera(33, 2.2, .04, 320), all = new T.Frustum();
        // Six planes that hold everything: the whole map is in the picture.
        for (const plane of all.planes) plane.set(new T.Vector3(0, 1, 0), 1e6);
        for (const clear of [0, 6, 22, 40, 500]) {
            followCamera(camera, new T.Vector3(20 * TILE, 0, 26 * TILE), .7, 1, 15);
            update(0, side, camera, all, clear);
            const edges = new Map(), index = grid.index.array, count = grid.drawRange.count;
            let area = 0;
            for (let i = 0; i < count; i += 3) {
                const t = [index[i], index[i + 1], index[i + 2]], [p, q, r] = t.map(k => [k % stride, Math.floor(k / stride)]);
                const twice = (r[0] - p[0]) * (q[1] - p[1]) - (q[0] - p[0]) * (r[1] - p[1]);
                assert.ok(twice >= 0, 'faces up');
                if (!twice) continue;
                area += twice / 2;
                for (let e = 0; e < 3; e++) {
                    const key = t[e] * 1e6 + t[(e + 1) % 3];
                    assert.ok(!edges.has(key));
                    edges.set(key, true);
                }
            }
            assert.equal(area, side * side);
            for (const key of edges.keys()) {
                const u = Math.floor(key / 1e6), v = key % 1e6;
                const rim = (k) => [k % stride === 0, k % stride === side, k < stride, k >= side * stride];
                if (rim(u).some((on, i) => on && rim(v)[i])) continue;
                assert.ok(edges.has(v * 1e6 + u), 'every inner edge has two sides');
            }
            assert.ok(clear === 500 ? count === side * side * 6 : count < side * side * 6);
        }
    }
});

test('unseen kinds are built while the camera rests, nearest first', () => {
    const size = 90, count = size * size;
    const map = decodeMap(btoa('\0'.repeat(count * 3)));
    const objects = new Uint8Array(count), put = (id, x, z) => { objects[z * size + x] = id + 1; };
    // Bow, axe and pot, all out of sight and none of them built in this file before.
    put(83, 88, 2); put(6, 2, 70); put(87, 88, 88);
    const asked = [], spy = { getObjectByName: name => { asked.push(name); return kit.getObjectByName(name); } };
    const world = { root: new T.Group(), ground: new T.Mesh(), height: () => 0, clearing: { value: 0 } };
    const things = liveObjects(map, world, spy);
    things.update({ x: 2, z: 2, yaw: 0, selected: -1, objects: btoa(String.fromCharCode(...objects)) }, true);
    assert.equal(world.root.children.filter(o => o.userData.tx !== undefined).length, 0);
    asked.length = 0;
    const camera = new T.PerspectiveCamera();
    const now = performance.now, clock = { at: 1e6 };
    performance.now = () => clock.at;
    try {
        for (let i = 0; i < 9; i++) {
            clock.at += 100;
            camera.position.x += 1;
            camera.updateMatrixWorld();
            things.detail(camera, 800);
        }
        assert.deepEqual(asked, [], 'nothing is built while walking');
        const order = [];
        for (let i = 0; i < 9; i++) {
            clock.at += 100;
            asked.length = 0;
            things.detail(camera, 800);
            if (asked.length) order.push(asked[0]);
        }
        assert.equal(order.length, 3);
        assert.equal(new Set(order).size, 3);
        assert.equal(order[0], finds[6]);
        assert.equal(order[2], finds[87]);
    } finally { performance.now = now; }
});
