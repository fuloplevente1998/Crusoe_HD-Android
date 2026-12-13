import test from 'node:test';
import assert from 'node:assert/strict';
import * as T from 'three';
import { daylight } from './daylight.js';
import { fireClock, firePower, updateFirelight } from './fire.js';
import { finishCastaway } from './castaway.js';

test('clock drives one continuous light cycle across midnight, including after a jump', () => {
    const light = daylight();
    const sun = new T.DirectionalLight();
    const fill = new T.HemisphereLight();
    const fog = new T.FogExp2();
    function sample(hour) {
        light.update(hour, sun, fill, fog);
        const dir = light.direction.value;
        assert.ok(Math.abs(dir.length() - 1) < 1e-6 && dir.y > .38);
        return { x: dir.x, power: sun.intensity + fill.intensity, tone: light.tone.value.clone() };
    }
    const dawn = sample(7);
    const noon = sample(12.5);
    const dusk = sample(18);
    const night = sample(0);
    assert.ok(dawn.x > 0 && dusk.x < 0 && Math.abs(noon.x) < 1e-6);
    assert.ok(noon.power > dusk.power && dusk.power > night.power);
    assert.ok(dusk.tone.r > dusk.tone.b && night.tone.b > night.tone.r);
    assert.deepEqual(sample(7), dawn);
    const end = sample(24);
    assert.ok(Math.abs(end.x - night.x) < 1e-6);
    assert.deepEqual(end.tone, night.tone);
});

test('firelight flickers, brightens at night and fades before leaving camp', () => {
    const light = daylight(), sun = new T.DirectionalLight(), fill = new T.HemisphereLight();
    const fog = new T.FogExp2();
    function sample(hour, seconds, tiles) {
        light.update(hour, sun, fill, fog);
        fireClock.value = seconds;
        updateFirelight(light.tone.value.r, tiles ** 2);
        return firePower.value;
    }
    const noon = sample(12, 0, 1), night = sample(21, 0, 1);
    assert.ok(noon > 0 && night > noon);
    assert.notEqual(sample(21, .2, 1), night);
    const edge = sample(21, 0, 3);
    assert.ok(edge > 0 && edge < night);
    assert.equal(sample(21, 0, 4), 0);
    assert.equal(sample(21, 0, 1), night);
});

test('head details rotate with a rigged head and hiding the hat preserves the hair', () => {
    const hero = new T.Group();
    const head = new T.Bone();
    head.name = 'Head';
    head.position.y = 1.627;
    head.rotation.y = Math.PI;
    hero.add(head);
    const hat = finishCastaway(hero);
    const hair = hat.parent.children.find(child => child !== hat);
    hat.visible = false;
    assert.ok(hair.visible);
    for (const mesh of [hair, hat]) {
        assert.equal(mesh.geometry.attributes.position.count, mesh.geometry.attributes.color.count);
        assert.ok(mesh.castShadow && mesh.receiveShadow);
    }
    const bounds = new T.Box3().setFromObject(hair);
    assert.ok(bounds.max.z < .1 && bounds.min.z < -.35);
    head.rotation.y += Math.PI;
    hero.updateMatrixWorld(true);
    assert.ok(new T.Box3().setFromObject(hair).max.z > .35);
    assert.ok(new T.Box3().setFromObject(hat).max.y > 2.4);
});

test('moving animals keep the selectable mesh and gold ring together throughout a step', async () => {
    const { readFile } = await import('node:fs/promises');
    const { GLTFLoader } = await import('three/addons/loaders/GLTFLoader.js');
    const { liveObjects } = await import('./live.js');
    const { TILE } = await import('./landscape.js');
    const bytes = await readFile(new URL('./Crusoe.glb', import.meta.url));
    const { scene } = await new GLTFLoader().parseAsync(
        bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength), '');
    const size = 8, dest = 3 * 180 + 4;
    const map = { size, cells: Array.from({length: size ** 2}, () => [0, 0, 0, -1]), cell: () => true };
    const camera = new T.PerspectiveCamera(47, 1, .04, 100);
    const world = { root: new T.Group(), ground: new T.Group(), height: () => 0,
        breathing: new T.MeshLambertMaterial({side: T.DoubleSide}) };
    const items = liveObjects(map, world, scene);
    const marker = world.root.children.find(o => o.geometry?.type === 'RingGeometry');
    for (const id of [4,41,42,43,44,46,47,48,49,51,52,53,61,62,63]) {
        const objects = new Uint8Array(size ** 2);
        objects[3 * size + 4] = id + 1;
        const state = { x: 4, z: 5, selected: dest, objects: btoa(String.fromCharCode(...objects)) };
        for (const left of [1, .5, 0]) {
            items.update(left ? {...state, glide: [[dest, dest-1]], glideLeft: left} : state, true);
            world.root.updateMatrixWorld(true);
            const animal = world.root.children.find(o => o.userData.id === id);
            assert.equal(marker.position.x, (4-left)*TILE);
            assert.equal(animal.position.x, marker.position.x);
            assert.equal(animal.position.z, marker.position.z);
            const center = new T.Box3().setFromObject(animal).getCenter(new T.Vector3());
            camera.position.copy(center).add(new T.Vector3(0, 3, 5));
            camera.lookAt(center);
            camera.updateMatrixWorld();
            assert.equal(items.pick(camera, .5, .5), dest, 'animal ' + id + ', remaining ' + left);
        }
    }
});
