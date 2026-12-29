import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import * as T from 'three';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';
import { cycle, duty, gait, runs } from './gait.js';

globalThis.self ??= globalThis;
async function walker(ground) {
    const file = readFileSync(new URL('./Crusoe.glb', import.meta.url));
    const { scene } = await new Promise((done, fail) =>
        new GLTFLoader().parse(file.buffer.slice(file.byteOffset, file.byteOffset + file.length), '', done, fail));
    const hero = scene.getObjectByName('Robinson'), rest = new Map();
    hero.removeFromParent();
    hero.traverse(o => { if (o.isBone) rest.set(o, [o.position.clone(), o.quaternion.clone()]); });
    const legs = gait(hero, ground, true);
    return { hero, legs, frame(dt, moving, sprint) {
        // The clips write every bone before the legs are set.
        for (const [bone, [p, q]] of rest) { bone.position.copy(p); bone.quaternion.copy(q); }
        hero.position.y = ground(hero.position.x, hero.position.z);
        legs.update(dt, moving, true, sprint);
        hero.updateMatrixWorld(true);
    } };
}
const toe = (leg, out = new T.Vector3()) => leg.foot.localToWorld(out.copy(leg.sole));

for (const [name, speed, hill, sprint] of [
    ['a run on the flat', 8.704, 0, true], ['a slow walk', 2.4, 0, false],
    ['a full walk at 1.4 tiles/s', 3.584, 0, false], ['a full walk at 1.5 tiles/s', 3.84, 0, false],
    ['a full walk at 1.6 tiles/s', 4.096, 0, false], ['a full walk uphill', 3.84, .27, false],
    ['the easy run on a tapped route', 7.168, 0, true], ['a run uphill', 8.704, .27, true],
    ['a run downhill', 8.704, -.27, true],
]) {
    test(`a foot on the ground does not slide: ${name}`, async () => {
        const ground = (x, z) => hill * z;
        const { hero, legs, frame } = await walker(ground);
        // The ball of the foot, in the frame of the foot bone at rest.
        for (const leg of legs.legs) leg.sole = leg.foot.worldToLocal(new T.Vector3(leg.ankle.x, 0, leg.ankle.z + .13));
        const dt = 1 / 60, spots = new Map(), at = new T.Vector3(), pace = speed * Math.cos(Math.atan(hill));
        let worst = 0, off = 0, steps = 0, frames = 0, flight = 0;
        for (let i = 0; i < 240; i++) {
            hero.position.z += pace * dt;
            frame(dt, true, sprint);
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
        assert.ok(worst < .06, `slides ${worst.toFixed(3)}`);
        assert.ok(off < .07, `floats ${off.toFixed(3)}`);
        // Both feet leave the ground on the run, never on a walk.
        assert.equal(flight > 0, sprint);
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

test('one foot is always down on a walk, and he does not patter on the run', () => {
    // The game walks at 1.5 tiles a second at most, and not as if he were in a hurry.
    assert.ok(2 * 3.84 / cycle(3.84, 0) < 3.05, `${(2 * 3.84 / cycle(3.84, 0)).toFixed(2)} steps a second on a walk`);
    assert.ok(2 * 7.168 / cycle(7.168, 1) < 3.4);
    for (let speed = .8; speed < 8.8; speed += .1) {
        if (speed >= 5.2) assert.ok(2 * speed / cycle(speed) < 3.8, `${(2 * speed / cycle(speed)).toFixed(2)} steps a second at ${speed.toFixed(1)}`);
        if (speed <= 3.6) assert.ok(duty(speed) >= .5 && runs(speed) === 0, `walks at ${speed.toFixed(1)}`);
        // About half of the time in the air, no more: longer than that he floats.
        assert.ok(2 * duty(speed) > .47, `${(1 - 2 * duty(speed)).toFixed(2)} in the air at ${speed.toFixed(1)}`);
    }
    assert.equal(runs(5.3), 1);
});

for (const speed of [2.4, 7.17]) test(`setting off, turning and stopping at ${speed} the standing foot stays where it is`, async () => {
    const { hero, legs, frame } = await walker(() => 0), dt = 1 / 60, at = new T.Vector3(), spots = new Map(), head = hero.getObjectByName('Head');
    for (const leg of legs.legs) leg.sole = leg.foot.worldToLocal(new T.Vector3(leg.ankle.x, 0, leg.ankle.z + .13));
    let worst = 0, low = 9, high = 0, side = 0;
    const go = (seconds, pace, spin = 0) => {
        for (let i = 0; i < seconds * 60; i++) {
            hero.rotation.y += spin * dt;
            hero.position.x += Math.sin(hero.rotation.y) * pace * dt;
            hero.position.z += Math.cos(hero.rotation.y) * pace * dt;
            frame(dt, pace > 0);
            for (const leg of legs.legs) {
                toe(leg, at);
                // A foot is on the ground when it looks so, whatever the gait thinks of it.
                if (at.y > .03) { spots.delete(leg); continue; }
                if (!spots.has(leg)) spots.set(leg, at.clone());
                worst = Math.max(worst, at.distanceTo(spots.get(leg)));
            }
            head.getWorldPosition(at);
            if (pace && !spin) {
                low = Math.min(low, at.y); high = Math.max(high, at.y);
                side = Math.max(side, Math.abs((at.x - hero.position.x) * Math.cos(hero.rotation.y) - (at.z - hero.position.z) * Math.sin(hero.rotation.y)));
            }
        }
    };
    go(.3, 0); go(1.6, speed); go(1, speed, 1.6); go(1.2, 0);
    assert.ok(worst < .12, `slides ${worst.toFixed(3)}`);
    assert.ok(high - low > .05 && high - low < .2, `the head goes up and down by ${(high - low).toFixed(3)}`);
    // He ends on both feet, close to how he stands.
    for (const leg of legs.legs) {
        assert.ok(Math.hypot(leg.offX, leg.offZ) < .08 && leg.step === 1, `${leg.side}: ${Math.hypot(leg.offX, leg.offZ).toFixed(3)}`);
        assert.ok(Math.abs(toe(leg, at).y) < .01);
    }
    assert.ok(legs.weight < .01);
    // Turning on the spot he takes small steps; put somewhere else he just stands there.
    worst = 0; spots.clear();
    go(1, 0, 2.5); go(.8, 0);
    assert.ok(worst < .13, `slides ${worst.toFixed(3)} on the spot`);
    hero.position.set(40, 0, 40);
    go(.1, 0);
    for (const leg of legs.legs) assert.ok(Math.hypot(toe(leg, at).x - 40, at.z - 40) < .4);
});

test('through a door his feet arrive with him', async () => {
    const { hero, legs, frame } = await walker(() => 0);
    for (const leg of legs.legs) leg.sole = leg.foot.worldToLocal(new T.Vector3(leg.ankle.x, 0, leg.ankle.z + .13));
    for (let i = 0; i < 60; i++) frame(1 / 60, false);
    hero.position.x += 1.9;
    legs.placed();
    frame(1 / 60, false);
    for (const leg of legs.legs) {
        const at = toe(leg);
        assert.ok(Math.abs(at.x - 1.9 - leg.ankle.x) < .02 && Math.abs(at.y) < .01, `${leg.side}: ${at.toArray().map(v => v.toFixed(2))}`);
    }
});

// Seen on the phone: he sat in the air, his feet on the ground and his seat well above it.
for (const [name, hill] of [['on the flat', 0], ['facing uphill', .2], ['facing downhill', -.2]]) {
    test(`sitting ${name}, his seat is on the ground and his knees are up`, async () => {
        const ground = (x, z) => hill * z;
        const { hero, legs, frame } = await walker(ground);
        legs.sit = 1;
        for (let i = 0; i < 60; i++) frame(1 / 60, false, false);
        const at = name => hero.getObjectByName(name).getWorldPosition(new T.Vector3());
        const hips = at('Hips'), seat = hips.y - ground(hips.x, hips.z - .06);
        assert.ok(seat > 0 && seat < .15, `hips ${seat.toFixed(3)} over the ground`);
        for (const side of ['L', 'R']) {
            const knee = at('Shin' + side), foot = at('Foot' + side);
            assert.ok(knee.y - ground(knee.x, knee.z) > .2, `the knee ${side} is up`);
            assert.ok(Math.abs(foot.y - ground(foot.x, foot.z)) < .2, `the foot ${side} is on the ground`);
        }
    });
}
