import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import * as T from 'three';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';
import { gait } from './gait.js';
import { blinkAt, eyes, presence } from './presence.js';
import { refineCastaway } from './refine.js';
import { sculptRobinson } from './robinson.js';

globalThis.self ??= globalThis;
globalThis.ProgressEvent ??= class {};
const EYE = [.093, 1.950, .172];

async function man() {
    const bytes = await readFile(new URL('./Crusoe.glb', import.meta.url));
    const gltf = await new GLTFLoader().parseAsync(bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength), '');
    const hero = gltf.scene.getObjectByName('Robinson');
    refineCastaway(hero);
    sculptRobinson(hero);
    const legs = gait(hero, () => 0), living = presence(hero, legs, () => .2), mixer = new T.AnimationMixer(hero);
    mixer.clipAction(T.AnimationClip.findByName(gltf.animations, 'Idle')).play();
    return { hero, legs, living, frame(dt, moving = false, busy = false) {
        living.rest();
        mixer.update(dt);
        living.stand(dt, moving, true);
        legs.update(dt, moving);
        living.live(dt, busy);
        hero.updateMatrixWorld(true);
    } };
}

test('he breathes and looks around, but stands upright on still feet for minutes', async () => {
    const { hero, frame } = await man(), at = name => hero.getObjectByName(name).getWorldPosition(new T.Vector3());
    for (let i = 0; i < 60; i++) frame(1 / 30);
    const foot = at('FootL'), head = at('Head'), box = new T.Box3(), turns = new Set();
    for (let i = 0; i < 6000; i++) {
        frame(1 / 30);
        const now = at('Head');
        box.expandByPoint(now);
        assert.ok(now.distanceTo(head) < .16, `after ${i} frames the head is ${now.distanceTo(head)} away`);
        assert.ok(at('FootL').distanceTo(foot) < .02, 'the foot stays');
        turns.add(Math.round(10 * new T.Euler().setFromQuaternion(hero.getObjectByName('Head').getWorldQuaternion(new T.Quaternion()), 'YXZ').y));
    }
    assert.ok(box.getSize(new T.Vector3()).x > .02, 'he shifts his weight');
    assert.ok(turns.size > 4, 'he looks around');
});

test('a blink closes the lids over the eye and opens them again', async () => {
    const { hero } = await man(), face = hero.getObjectByName('Face'), { position } = face.geometry.attributes, before = position.array.slice();
    const { lids, irises } = face.geometry.userData.eyes, look = eyes(face);
    assert.ok(lids.length > 60 && irises.length > 60);
    const away = i => Math.hypot(Math.abs(position.array[i]) - EYE[0], position.array[i + 1] - EYE[1], position.array[i + 2] - EYE[2]);
    for (const blink of [.3, .6, 1]) {
        look(blink, .1);
        // Halfway down a lid still lies on the ball, except the spark that goes out.
        for (const [i, dx, dy, dz] of lids) {
            const end = Math.hypot(Math.abs(before[i] + dx) - EYE[0], before[i + 1] + dy - EYE[1], before[i + 2] + dz - EYE[2]);
            if (end > .06) assert.ok(away(i) > .058, `a lid inside the eye: ${away(i)}`);
        }
    }
    look(0, 0);
    let most = 0;
    for (let i = 0; i < before.length; i++) most = Math.max(most, Math.abs(before[i] - position.array[i]));
    assert.ok(most < 1e-6, 'open again');
    assert.equal(blinkAt(-1), 0);
    assert.equal(blinkAt(.08), 1);
    assert.equal(blinkAt(.3), 0);
});

test('the head leads into a turn', async () => {
    const { hero, frame } = await man(), head = hero.getObjectByName('Head'), way = () => new T.Vector3(0, 0, 1).applyQuaternion(head.getWorldQuaternion(new T.Quaternion()));
    for (let i = 0; i < 30; i++) frame(1 / 30, true, false);
    const rest = way();
    for (let i = 0; i < 10; i++) { hero.rotation.y += .1; hero.position.z += .1; frame(1 / 30, true); }
    const now = way(), turned = Math.atan2(rest.z * now.x - rest.x * now.z, rest.x * now.x + rest.z * now.z);
    assert.ok(turned > 1.1, `the body turned 1.0, the head ${turned}`);
});
