import test from 'node:test';
import assert from 'node:assert/strict';
import * as T from 'three';
import { liveObjects, makeObject } from './live.js';
import { finds } from './world.js';
import { TILE } from './landscape.js';
import { faceTravel, poseAnimal, startAnimal } from './wildlife.js';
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
    const hair = head.getObjectByName('HairAndBeard');
    hat.visible = false;
    assert.ok(hair.visible);
    for (const mesh of [hair, hat]) {
        assert.equal(mesh.geometry.attributes.position.count, mesh.geometry.attributes.color.count);
        assert.ok(mesh.castShadow && mesh.receiveShadow);
    }
    const bounds = new T.Box3().setFromObject(hair);
    // The beard now projects in front of the face in the same mesh as the hair.
    assert.ok(bounds.max.z > .2 && bounds.min.z < -.35);
    head.rotation.y += Math.PI;
    hero.updateMatrixWorld(true);
    const rotated = new T.Box3().setFromObject(hair);
    assert.ok(Math.abs(rotated.max.z + bounds.min.z) < 1e-6);
    assert.ok(Math.abs(rotated.min.z + bounds.max.z) < 1e-6);
    assert.ok(new T.Box3().setFromObject(hat).max.y > 2.25);
});

async function animalKit() {
    const { readFile } = await import('node:fs/promises');
    const { GLTFLoader } = await import('three/addons/loaders/GLTFLoader.js');
    const bytes = await readFile(new URL('./Crusoe.glb', import.meta.url));
    const { scene } = await new GLTFLoader().parseAsync(
        bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength), '');
    return scene;
}

test('each mammal plants a real forefoot through contact, independent of render cadence', async () => {
    const kit = await animalKit();
    const world = { stillMat: new T.MeshLambertMaterial() };
    for (const id of [4,43,44,46]) {
        const animal = makeObject(id, kit, world);
        animal.userData.id = id;
        startAnimal(animal, finds[id]);
        faceTravel(animal, 189, 0, 1, false);
        const {position} = animal.geometry.attributes;
        let toe = -1;
        for (let i=0; i<position.count; i++) {
            if (position.getX(i)<0 && position.getZ(i)>.24 && position.getY(i)<.02) {
                toe = i;
                break;
            }
        }
        assert.ok(toe >= 0);
        const foot = new T.Vector3();
        function contact(p) {
            poseAnimal(animal, 5, p);
            animal.getVertexPosition(toe,foot);
            return foot.z*animal.scale.z+p*TILE;
        }
        const weights = animal.morphTargetInfluences;
        let support = false, lift = false;
        for (let n=10; n<=85; n++) {
            const z = contact(n/100);
            if (weights[1]>0) lift = true;
            if (weights[1] || !weights[3]) continue;
            const end = contact((n+3)/100);
            if (weights[1]) continue;
            assert.ok(Math.abs(end-z)<1e-6, 'planted paw slid on ' + finds[id]);
            support = true;
        }
        assert.ok(support && lift);
        poseAnimal(animal, 6, .76);
        const pose = weights.slice();
        for (let i=1; i<=76; i++) poseAnimal(animal, 5+i/76, i/100);
        assert.deepEqual(weights, pose);
        poseAnimal(animal, 20, .76);
        assert.deepEqual(weights.slice(0,8), pose.slice(0,8));
    }
});

test('sidesteps, wing beats, travelling coils and a stationary shark animate the exported parts', async () => {
    const kit = await animalKit();
    const world = { stillMat: new T.MeshLambertMaterial() };
    for (const id of [41,42,47,48,49,51,52,53,55,61,62,63]) {
        const animal = makeObject(id, kit, world);
        const name = finds[id];
        animal.userData.id = id;
        startAnimal(animal, name);
        if (id !== 55) faceTravel(animal, 243, 1, 0, false);
        const shape = animal.geometry.morphAttributes.position;
        const weights = animal.morphTargetInfluences;
        poseAnimal(animal, 1, id === 55 ? 1 : .35);
        const first = weights.slice();
        poseAnimal(animal, 2, id === 55 ? 1 : .52);
        assert.equal(animal.material, world.stillMat);
        assert.notEqual(animal.geometry, kit.getObjectByName(name).geometry);
        assert.ok(weights.every(Number.isFinite));
        const active = slot => {
            assert.notEqual(first[slot], weights[slot], name);
            assert.ok(shape[slot].array.some(v => Math.abs(v)>.001), name);
        };
        if (id === 41) {
            assert.ok(Math.abs(Math.sin(animal.rotation.y))<1e-6);
            assert.ok(shape[0].array.some((v,i) => i%3 === 0 && v>.5));
            active(4); active(5);
        } else if (id === 55) {
            assert.equal(animal.position.length(),0);
            active(0); active(1);
        } else if (id === 48 || id === 49) {
            active(0); active(1);
            const straight = new T.Box3().setFromObject(animal,true).getSize(new T.Vector3());
            poseAnimal(animal, 2);
            const coiled = new T.Box3().setFromObject(animal,true).getSize(new T.Vector3());
            assert.ok(straight.x > 1.5*coiled.x && straight.y < coiled.y);
            poseAnimal(animal, 2, .52);
            // The body bends both ways at once, rather than rocking as one piece.
            const dx = shape[0].array.map((v,i) => v*weights[0]+shape[1].array[i]*weights[1]);
            assert.ok(dx.some(v => v<-.1) && dx.some(v => v>.1));
        } else if ([42,47,61].includes(id)) {
            active(0); active(8);
        } else {
            active(4); active(5);
        }
    }
});

test('moving animals keep the selectable mesh and gold ring together throughout a step', async () => {
    const scene = await animalKit();
    const size = 8, dest = 3 * 180 + 4;
    const map = { size, cells: Array.from({length: size ** 2}, () => [0, 0, 0, -1]), cell: () => true };
    const camera = new T.PerspectiveCamera(47, 1, .04, 100);
    const world = { root: new T.Group(), ground: new T.Group(), height: () => 0,
        stillMat: new T.MeshLambertMaterial({side: T.DoubleSide}) };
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
            for (let view=0; view<8; view++) {
                const yaw = view*Math.PI/4;
                camera.position.copy(center).add(new T.Vector3(5*Math.sin(yaw), 3, 5*Math.cos(yaw)));
                camera.lookAt(center);
                camera.updateMatrixWorld();
                assert.equal(items.pick(camera, .5, .5), dest, 'animal ' + id + ', remaining ' + left + ', view ' + view);
            }
        }
    }
});

test('what is painted on the ground is as bright as at a clear noon only then, and never glows at night', () => {
    const light = daylight(), sun = new T.DirectionalLight(), fill = new T.HemisphereLight(), fog = new T.FogExp2();
    const at = (hour, weather) => { light.update(hour, sun, fill, fog, weather); return light.ground.value.toArray(); };
    for (const part of at(12, 0)) assert.ok(part > .99 && part <= 1);
    for (const [hour, weather] of [[22, 0], [22, 3], [18.5, 0], [12, 3]]) assert.ok(at(hour, weather)[0] < .62, `${hour} ${weather}`);
    assert.ok(at(22, 3)[0] < .4);
});

test('daylight separates warm sunlight from sky fill and returns to clear light after a storm', () => {
    const light = daylight(), sun = new T.DirectionalLight(), fill = new T.HemisphereLight();
    const fog = new T.FogExp2();
    light.update(12.5,sun,fill,fog);
    assert.ok(sun.color.r > sun.color.b && fill.color.b > fill.color.r);
    const clear = sun.intensity, sky = fill.color.clone(), haze = fog.color.clone();
    const direction = light.direction.value.clone();
    for (const weather of [1,2,3,4]) {
        light.update(12.5,sun,fill,fog,weather);
        assert.ok(sun.intensity < clear);
        assert.ok(light.direction.value.equals(direction));
    }
    light.update(12.5,sun,fill,fog);
    assert.equal(sun.intensity,clear);
    assert.ok(fill.color.equals(sky) && fog.color.equals(haze));
});
