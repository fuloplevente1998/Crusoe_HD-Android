// The animals look at him, turn after him and calm down (Wary.java decides when).
import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import * as T from 'three';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';

globalThis.self ??= globalThis;
globalThis.ANDROID_GAME = true;
const { faceTravel, poseAnimal, startAnimal, watchHim, wildlifeGeometry } = await import('./wildlife.js');
const { beastShape } = await import('./beasts.js');
const bytes = readFileSync(new URL('./Crusoe.glb', import.meta.url));
await new GLTFLoader().parseAsync(bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength), '');

const names = ['goat', 'jaguar', 'peccary', 'porcupine', 'gator', 'turtle', 'iguana', 'parrot', 'gull', 'pelican', 'ibis', 'toucan', 'crab', 'snake', 'boa'];
function animal(name) {
    const model = new T.Mesh(wildlifeGeometry(name, beastShape(name)));
    model.userData.id = 4;
    startAnimal(model, name);
    return model;
}
/** The middle of the foremost points of the head, as the pose has it. */
function snout(model) {
    const { position } = model.geometry.attributes, targets = model.geometry.morphAttributes.position, weights = model.morphTargetInfluences;
    let front = -9;
    for (let i = 0; i < position.count; i++) if (position.getY(i) > .1) front = Math.max(front, position.getZ(i));
    const sum = new T.Vector3(), at = new T.Vector3();
    let n = 0;
    for (let i = 0; i < position.count; i++) if (position.getY(i) > .1 && position.getZ(i) > front - .06) {
        at.fromBufferAttribute(position, i);
        targets.forEach((t, k) => { at.x += weights[k] * t.getX(i); at.y += weights[k] * t.getY(i); at.z += weights[k] * t.getZ(i); });
        sum.add(at); n++;
    }
    return sum.divideScalar(n);
}
const live = (model, seconds, want, x, z, from = 0) => {
    for (let t = 0; t < seconds; t += 1 / 60) {
        model.userData.motion.want = want;
        watchHim(model, x, z, 1 / 60);
        poseAnimal(model, from + t);
    }
};
const off = (model, x, z) => { const a = Math.atan2(x, z) - model.rotation.y; return Math.abs(Math.atan2(Math.sin(a), Math.cos(a))); };

test('the native engine can take every pose', () => {
    for (const name of names) assert.ok(animal(name).morphTargetInfluences.length <= 10, name);
});

test('the head goes up and turns to him first, the body follows, and later it grazes again', () => {
    for (const name of names) {
        const model = animal(name), crab = name === 'crab', attacks = ['jaguar', 'gator', 'snake', 'boa'].includes(name);
        live(model, 2, 0, 5, 1);
        const calm = snout(model), heading = model.rotation.y;
        live(model, .12, .9 * (attacks ? -1 : 1), 5, 1, 2);
        assert.ok(Math.abs(model.rotation.y - heading) < .3, `${name} looks before it turns`);
        live(model, 3.4, .9 * (attacks ? -1 : 1), 5, 1, 2.2);
        if (!crab) assert.ok(off(model, 5, 1) < .62, `${name} stands towards him: ${off(model, 5, 1).toFixed(2)}`);
        const now = snout(model);
        if (['goat', 'peccary', 'porcupine', 'iguana', 'ibis', 'pelican', 'parrot'].includes(name)) assert.ok(now.y > calm.y + .03, `${name} lifts its head by ${(now.y - calm.y).toFixed(3)}`);
        if (name === 'jaguar') assert.ok(now.y < calm.y - .05, 'the jaguar ducks');
        live(model, 5, 0, 5, 1, 6);
        assert.ok(Math.abs(model.userData.motion.eye) < .01 && model.userData.motion.head === 0, `${name} is calm`);
    }
});

test('a flight is a chain of leaps without a jump between the tiles', () => {
    const model = animal('goat'), last = new T.Vector3();
    let high = 0, turned = 0, before = 0;
    for (const [k, [dx, dz]] of [[1, 0], [1, 1], [1, 0], [1, 1]].entries()) for (let i = 1; i <= 20; i++) {
        const t = i / 20;
        model.position.set((k + t) * 2.56, 0, 0);
        model.userData.motion.runs = true;
        faceTravel(model, k, dx, dz, k > 0);
        watchHim(model, -5, 0, 1 / 60);
        poseAnimal(model, k * .3 + t * .3, t);
        high = Math.max(high, model.position.y);
        if (k || i > 1) turned = Math.max(turned, Math.abs(model.rotation.y - before));
        before = model.rotation.y;
        last.copy(model.position);
    }
    assert.ok(high > .05 && high < .3, `leaps ${high.toFixed(2)} high`);
    assert.ok(turned < .6, `turns by ${turned.toFixed(2)} in a picture at most`);
});
