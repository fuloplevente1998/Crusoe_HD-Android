import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import * as T from 'three';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';
import { gait } from './gait.js';

globalThis.self ??= globalThis;
async function walker(ground) {
    const file = readFileSync(new URL('./Crusoe.glb', import.meta.url));
    const { scene } = await new Promise((done, fail) =>
        new GLTFLoader().parse(file.buffer.slice(file.byteOffset, file.byteOffset + file.length), '', done, fail));
    const hero = scene.getObjectByName('Robinson'), rest = new Map();
    hero.removeFromParent();
    hero.traverse(o => { if (o.isBone) rest.set(o, [o.position.clone(), o.quaternion.clone()]); });
    const legs = gait(hero, ground);
    return { hero, legs, frame(dt, moving) {
        // The clips write every bone before the legs are set.
        for (const [bone, [p, q]] of rest) { bone.position.copy(p); bone.quaternion.copy(q); }
        hero.position.y = ground(hero.position.x, hero.position.z);
        legs.update(dt, moving);
        hero.updateMatrixWorld(true);
    } };
}
const toe = (leg, out = new T.Vector3()) => leg.foot.localToWorld(out.copy(leg.sole));

for (const [name, speed, hill] of [['a run on the flat', 7.17, 0], ['a walk on the flat', 2.4, 0], ['a run uphill', 7.17, .27], ['a run downhill', 7.17, -.27]]) {
    test(`a foot on the ground does not slide: ${name}`, async () => {
        const ground = (x, z) => hill * z;
        const { hero, legs, frame } = await walker(ground);
        // The ball of the foot, in the frame of the foot bone at rest.
        for (const leg of legs.legs) leg.sole = leg.foot.worldToLocal(new T.Vector3(leg.ankle.x, 0, leg.ankle.z + .13));
        const dt = 1 / 60, spots = new Map(), at = new T.Vector3(), pace = speed * Math.cos(Math.atan(hill));
        let worst = 0, off = 0, steps = 0, frames = 0, flight = 0;
        for (let i = 0; i < 240; i++) {
            hero.position.z += pace * dt;
            frame(dt, true);
            if (i < 60) continue;
            frames++;
            if (legs.legs.every(leg => !leg.down)) flight++;
            for (const leg of legs.legs) {
                if (!leg.down) { spots.delete(leg); continue; }
                toe(leg, at);
                off = Math.max(off, Math.abs(at.y - ground(at.x, at.z)));
                if (!spots.has(leg)) { spots.set(leg, at.clone()); steps++; }
                worst = Math.max(worst, Math.hypot(at.x - spots.get(leg).x, at.z - spots.get(leg).z));
            }
        }
        assert.ok(steps >= 6, `${steps} steps`);
        assert.ok(worst < .09, `slides ${worst.toFixed(3)}`);
        assert.ok(off < .07, `floats ${off.toFixed(3)}`);
        // Both feet leave the ground on the run, never on a walk.
        assert.equal(flight > 0, speed > 5);
    });
}

test('standing across a slope both soles rest on it', async () => {
    const ground = x => .3 * x, { hero, legs, frame } = await walker(ground);
    for (const leg of legs.legs) leg.sole = leg.foot.worldToLocal(new T.Vector3(leg.ankle.x, 0, leg.ankle.z + .13));
    hero.position.set(3, 0, 5);
    for (let i = 0; i < 60; i++) frame(1 / 60, false);
    for (const leg of legs.legs) {
        const at = toe(leg);
        assert.ok(Math.abs(at.y - ground(at.x)) < .02, `${leg.side}: ${(at.y - ground(at.x)).toFixed(3)}`);
    }
});
