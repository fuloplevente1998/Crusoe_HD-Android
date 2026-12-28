import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import * as T from 'three';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';
import { gait } from './gait.js';
import { presence } from './presence.js';
import { STANCES, may } from './stances.js';
import { refineCastaway } from './refine.js';
import { sculptRobinson } from './robinson.js';

globalThis.self ??= globalThis;
globalThis.ProgressEvent ??= class {};

async function man(seed = 7) {
    const bytes = await readFile(new URL('./Crusoe.glb', import.meta.url));
    const gltf = await new GLTFLoader().parseAsync(bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength), '');
    const hero = gltf.scene.getObjectByName('Robinson');
    refineCastaway(hero);
    sculptRobinson(hero);
    const legs = gait(hero, () => 0, true), living = presence(hero, legs, () => (seed = seed * 16807 % 2147483647) / 2147483647), mixer = new T.AnimationMixer(hero);
    mixer.clipAction(T.AnimationClip.findByName(gltf.animations, 'Idle')).play();
    // The hands as he sees them, right and left.
    const hand = side => hero.worldToLocal(new T.Vector3(0, .41, 0).applyMatrix4(hero.getObjectByName('Forearm' + side).matrixWorld));
    return { hero, legs, idle: living.idle, hands: () => [hand('L'), hand('R')], frame(dt, { speed = 0, free = true, about = {} } = {}) {
        hero.position.z += speed * dt;
        living.rest();
        mixer.update(dt);
        living.stand(dt, speed > 0, true, free, about);
        legs.update(dt, speed > 0);
        living.live(dt, !free);
        hero.updateMatrixWorld(true);
    } };
}

test('his arms hang beside his thighs, not away from him, and not quite alike', async () => {
    const { frame, hands } = await man();
    for (let i = 0; i < 40; i++) frame(1 / 30);
    const [right, left] = hands();
    for (const hand of [right, left]) {
        // The hips are .28 wide, the widest coat .34.
        assert.ok(Math.abs(hand.x) > .33 && Math.abs(hand.x) < .45, `hand ${hand.x}`);
        assert.ok(hand.y > .68 && hand.y < .84 && Math.abs(hand.z) < .22, `hand ${hand.toArray()}`);
    }
    assert.ok(Math.hypot(right.x + left.x, right.y - left.y, right.z - left.z) > .01, 'no mirror image');
});

test('in ten minutes he does many things, calmly, at uneven times and never jerks', async () => {
    const { frame, hands, idle, hero } = await man(), seen = [], pauses = [];
    let before = null, was = '', since = 0, held = 0;
    for (let i = 0; i < 18000; i++) {
        frame(1 / 30);
        const now = hands();
        if (before) for (const k of [0, 1]) assert.ok(now[k].distanceTo(before[k]) < .16, `${idle.name || was} hand ${k} jumps ${now[k].distanceTo(before[k])}`);
        before = now;
        since += 1 / 30;
        if (idle.name) held++;
        if (idle.name !== was) { if (idle.name) { seen.push(idle.name); pauses.push(since); } since = 0; was = idle.name; }
    }
    assert.ok(new Set(seen).size >= 10, `only ${[...new Set(seen)]}`);
    assert.ok(seen.every((name, i) => name !== seen[i - 1]), 'never the same twice');
    assert.ok(seen.length > 35 && seen.length < 75, `${seen.length} stances`);
    assert.ok(held / 18000 > .25 && held / 18000 < .65, `${held / 18000} of the time`);
    assert.ok(Math.max(...pauses) - Math.min(...pauses) > 5, 'uneven');
    assert.ok(hero.getObjectByName('Head').getWorldPosition(new T.Vector3()).distanceTo(new T.Vector3(0, 1.6, 0)) < .2);
});

test('a step or a deed ends every stance at once', async () => {
    for (const [name, { one, needs = [] }] of Object.entries(STANCES)) for (const now of [{ speed: 2.6 }, { free: false }]) {
        const { frame, hands, idle } = await man(), other = await man();
        for (let i = 0; i < 30; i++) { frame(1 / 30); other.frame(1 / 30); }
        const about = { hat: needs.includes('hat') };
        idle.begin(name, -1);
        for (let i = 0; i < 40; i++) { frame(1 / 30, { about }); other.frame(1 / 30, { free: false }); }
        if (one) assert.ok(Math.max(...hands().map((hand, k) => hand.distanceTo(other.hands()[k]))) > .1, `${name} is to be seen`);
        for (let i = 0; i < 12; i++) frame(1 / 30, { ...now, about });
        assert.equal(idle.name, '', name);
        assert.equal(idle.much, 0);
    }
});

test('what he holds, wears and has about him decides what he may do', () => {
    const can = about => Object.entries(STANCES).flatMap(([name, stance]) => [-1, 1].filter(side => may(stance, side, about)).map(side => name + side));
    const day = can({ hour: 12 }), lamp = can({ hour: 23, lamp: true }), hat = can({ hour: 12, hat: true }), bird = can({ hour: 12, bird: true });
    assert.ok(day.includes('shade-1') && day.includes('shade1') && day.includes('crossed1') && !day.includes('brim1'));
    // The light is in his right hand: only the left one is free.
    assert.ok(lamp.includes('hip1') && !lamp.some(name => STANCES[name.replace(/-?1$/, '')].one && name.endsWith('-1')));
    assert.ok(!lamp.includes('crossed1') && !lamp.includes('shade1') && !lamp.includes('stretch1'));
    assert.ok(hat.includes('brim1') && !hat.includes('scratch1') && !hat.includes('shade1') && !hat.includes('brow1'));
    assert.ok(!bird.includes('scratch1') && bird.includes('scratch-1') && !bird.includes('stretch1'));
    assert.ok(!can({ hour: 12, wet: true }).includes('shade1') && !can({ hour: 12, inside: true }).includes('stretch1'));
});

test('he sets a foot forward with a step, it never slides', async () => {
    const { frame, legs, hero } = await man(3), at = name => hero.getObjectByName(name).getWorldPosition(new T.Vector3());
    let moved = 0, before = null;
    for (let i = 0; i < 6000; i++) {
        frame(1 / 30);
        const now = ['FootL', 'FootR'].map(at);
        if (before) for (const k of [0, 1]) {
            const way = Math.hypot(now[k].x - before[k].x, now[k].z - before[k].z);
            if (way > .012) { moved++; assert.ok(legs.legs[k].step < 1 || legs.legs[k].up > 0, `foot ${k} slides ${way} at ${i}`); }
        }
        before = now;
    }
    assert.ok(moved > 10, 'he changes his stand');
});
