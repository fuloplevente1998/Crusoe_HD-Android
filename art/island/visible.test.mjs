import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';
import * as T from 'three';
import { daylight } from './daylight.js';
import { landscape, sky, TILE } from './landscape.js';
import { mistHides, mistStart } from './mist.js';
import { findScale, groundLights, threats } from './pickups.js';
import { animals, finds, growing, isLandmark } from './world.js';
import { novaModels } from './items-nova.js';
import { decodeMap, liveObjects, makeObject } from './live.js';

const bytes = await readFile(new URL('./Crusoe.glb', import.meta.url));
const { scene: kit } = await new GLTFLoader().parseAsync(bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength), '');
kit.add(...novaModels());
const java = await readFile(new URL('../../native/app/src/main/java/hu/crusoe/standalone/GameEngine.java', import.meta.url), 'utf8');
const lit = id => !isLandmark(id) && !animals.has(finds[id]) && id !== 95;

test('thick fog starts behind Robinson, fair weather keeps the plain haze', () => {
    for (const density of [0, .009, .012, .0148]) assert.equal(mistStart(density), 0);
    // Portrait fog: the camera stands about 24 units from him.
    assert.ok(mistStart(.0286) > 14 && mistStart(.0286) < 24);
    assert.ok(Math.abs(mistHides(.012) - 1.377 / .012) < .1);
    assert.ok(mistHides(.0286) < mistHides(.012));
    assert.equal(mistHides(0), undefined);
    assert.ok(T.ShaderChunk.fog_fragment.includes('max(0.,vFogDepth-'), 'every material uses it');
});

test('fog and rain are dark at night and lie over the sea and the sky too', () => {
    const light = daylight(), sun = new T.DirectionalLight(), fill = new T.HemisphereLight(), fog = new T.FogExp2();
    const brightness = (hour, weather) => {
        light.update(hour, sun, fill, fog, weather);
        return fog.color.r + fog.color.g + fog.color.b;
    };
    for (const weather of [2, 3, 4]) {
        assert.ok(brightness(22, weather) < .35 * brightness(12, weather), `weather ${weather}`);
        assert.ok(light.veil.value >= .8);
    }
    for (const weather of [0, 1, 5]) {
        brightness(12, weather);
        assert.equal(light.veil.value, 0);
    }
    const tiles = Array.from({ length: 25 }, () => [4, 0, 0, -1]);
    const { sea } = landscape({ size: 5, cells: tiles }, { value: 0 }, { value: null }, undefined, undefined, light);
    for (const { material } of [sea, sky({ value: 0 }, light)]) {
        assert.equal(material.fog, true);
        assert.equal(material.uniforms.veil, light.veil);
        assert.match(material.fragmentShader, /mix\(gl_FragColor\.rgb,fogColor,veil/);
    }
});

test('small finds can be seen but stay small next to Robinson', () => {
    const material = new T.MeshBasicMaterial(), world = { stillMat: material, weathered: material, bark: material, stone: material };
    const box = new T.Box3(), size = new T.Vector3(), body = new T.Box3();
    kit.updateMatrixWorld(true);
    kit.traverse(o => { if (o.isSkinnedMesh) body.expandByObject(o, true); });
    const tall = body.max.y - body.min.y;
    assert.ok(tall > 2 && tall < 3);
    for (const id of Object.keys(finds).map(Number).filter(id => lit(id) && !growing.has(id) || id === 48 || id === 49)) {
        const model = makeObject(id, kit, world);
        box.setFromObject(model, true).getSize(size);
        const share = Math.max(size.x, size.y, size.z) / tall;
        // The box around a thing that lies askew is a little shorter than the thing.
        assert.ok(share > .26, `${finds[id]} ${share}`);
        // Tools and timber are as long as they were, a berry or a shell never comes near them.
        assert.ok(share < (findScale(id) > 1 && id !== 48 && id !== 49 ? .33 : .7), `${finds[id]} ${share}`);
        assert.ok(Math.max(size.x, size.z) < .95 * TILE, finds[id]);
    }
    for (const id of [9, 16, 18, 50, 143]) assert.equal(findScale(id), 1);
});

test('growing plants keep the proportions of the 2D view and can be tapped among their leaves', () => {
    const material = new T.MeshBasicMaterial(), world = { stillMat: material, weathered: material, bark: material, stone: material };
    const size = new T.Vector3(), body = new T.Box3();
    kit.traverse(o => { if (o.isSkinnedMesh) body.expandByObject(o, true); });
    const tall = body.max.y - body.min.y;
    for (const [id, least, most] of [[6, 1.1, 1.35], [38, 1.35, 1.6], [7, .45, .8]]) {
        const model = makeObject(id, kit, world);
        const share = new T.Box3().setFromObject(model, true).getSize(size).y / tall;
        assert.ok(share > least && share < most, `${finds[id]} ${share}`);
        assert.ok(Math.max(size.x, size.z) < 1.1 * TILE, `${finds[id]} ${size.x} ${size.z}`);
        model.updateMatrixWorld();
        const tap = new T.Raycaster(new T.Vector3(.2, .4 * size.y, 6), new T.Vector3(0, 0, -1));
        assert.equal(tap.intersectObject(model).length > 0, true, finds[id]);
    }
});

test('gold light under finds, red under the animals that attack', () => {
    const listed = [...java.matchAll(/^\s+[A-Z_]+\((\d+), [A-Z]+, \d+\)[,;]/gm)].map(m => +m[1]);
    assert.deepEqual([...threats].sort(), listed.sort());
    const world = { root: new T.Group() }, lights = groundLights(world);
    const thing = (id, tx, tz) => {
        const model = new T.Object3D();
        model.position.set(tx * TILE, .2, tz * TILE);
        return Object.assign(model, { userData: { id, tx, tz } });
    };
    // Berry, snake, tent, goat, and a berry beyond the lit range.
    lights.update([thing(28, 5, 5), thing(48, 6, 5), thing(9, 7, 5), thing(4, 8, 5), thing(28, 60, 5)], 5, 6, lit);
    assert.equal(lights.mesh.count, 2);
    const { spot } = lights.mesh.geometry.attributes;
    assert.deepEqual([spot.getY(0), spot.getY(1)], [0, 1]);
    const at = new T.Matrix4(), where = new T.Vector3();
    lights.mesh.getMatrixAt(1, at);
    where.setFromMatrixPosition(at);
    assert.ok(Math.abs(where.x - 6 * TILE) < 1e-5 && where.y > .2);
    // The ring follows the outline of a thing whose model is off its origin.
    const shell = new T.Mesh(new T.BoxGeometry(.8, .5, .6).translate(.3, .25, 0));
    shell.position.set(5 * TILE, .2, 5 * TILE);
    shell.rotation.y = Math.PI / 2;
    Object.assign(shell.userData, { id: 65, tx: 5, tz: 5 });
    lights.update([shell], 5, 6, lit);
    lights.mesh.getMatrixAt(0, at);
    where.setFromMatrixPosition(at);
    assert.ok(Math.abs(where.x - 5 * TILE) < 1e-5 && Math.abs(where.z - 5 * TILE + .3) < 1e-5);
    assert.ok(at.elements[0] > .8 && at.elements[0] < .7 * TILE);
    lights.update([], 5, 6, lit);
    assert.equal(lights.mesh.count, 0);
});

test('finds and wildlife are drawn over the grass, camps and boulders are not', () => {
    const material = () => new T.MeshBasicMaterial();
    const world = { root: new T.Group(), ground: new T.Mesh(), height: () => 0, stillMat: material(), weathered: material(),
        lying: material(), prowling: material(), bark: material(), stone: material() };
    const uses = id => makeObject(id, kit, world).material;
    assert.equal(uses(28), world.lying);
    assert.equal(uses(5), world.lying);
    assert.equal(uses(48), world.prowling);
    for (const id of [9, 16, 50, 143]) assert.equal(uses(id), world.weathered, finds[id]);
    assert.equal(uses(21), world.stone);
    // The lights appear with the things themselves.
    const size = 9, tiles = new Uint8Array(size * size);
    tiles[4 * size + 5] = 28 + 1;
    const things = liveObjects(decodeMap(btoa('\0'.repeat(3 * size * size))), world, kit);
    things.update({ x: 4, z: 4, hour: 22, selected: -1, objects: btoa(String.fromCharCode(...tiles)) }, true);
    const lights = world.root.children.find(o => o.isInstancedMesh);
    assert.equal(lights.count, 1);
    assert.equal(lights.material.uniforms.night.value, 1);
});
