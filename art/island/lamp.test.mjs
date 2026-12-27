import test from 'node:test';
import assert from 'node:assert/strict';
import * as T from 'three';

globalThis.document = { createElement: () => ({ getContext: () => ({ createRadialGradient: () => ({ addColorStop() {} }), fillRect() {} }) }) };
const { heldLight } = await import('./lamp.js');
const { fireClock, firePower, updateFirelight } = await import('./fire.js');
const { TILE } = await import('./landscape.js');

function man() {
    const hero = new T.Group(), chest = new T.Group(), arm = new T.Group(), forearm = new T.Group();
    chest.position.y = 1.2; arm.position.set(.25, .2, 0); forearm.position.y = .4;
    arm.name = 'ArmL'; forearm.name = 'ForearmL';
    hero.add(chest); chest.add(arm); arm.add(forearm);
    return hero;
}
const NIGHT = .28, STEP = 1 / 60;

/** One picture of viewer.js: the game looks for its fires, then he moves, then the light in his hand. */
function night(fires = []) {
    const hero = man(), hearth = new T.Vector2(-100, -100), lamp = heldLight(hero, null);
    let tile = -1;
    return {
        hero, hearth, lamp,
        frame(x, z) {
            lamp.release(hearth);
            // live.js: only on a new tile.
            const now = Math.floor(z) * 180 + Math.floor(x);
            if (now !== tile) {
                tile = now;
                const near = fires.find(f => Math.hypot(f[0] - x, f[1] - z) < 4);
                if (near) hearth.set(near[0] * TILE, near[1] * TILE); else hearth.set(-100, -100);
            }
            fireClock.value += STEP;
            updateFirelight(NIGHT, (x - hearth.x / TILE) ** 2 + (z - hearth.y / TILE) ** 2);
            hero.position.set(x * TILE, 0, z * TILE);
            lamp.update(STEP, hearth, () => 0);
        },
    };
}

test('the light of the torch goes with him and stays even', () => {
    const scene = night();
    scene.lamp.carry(2);
    for (let i = 0; i < 60; i++) scene.frame(20.5, 20.5);
    const powers = [];
    for (let i = 0; i < 600; i++) {
        const x = 20.5 + i * STEP * 2.4, z = 20.5 + Math.sin(i / 70);
        scene.frame(x, z);
        assert.ok(Math.hypot(scene.hearth.x - x * TILE, scene.hearth.y - z * TILE) < 1e-6, 'under him in picture ' + i);
        powers.push(firePower.value);
    }
    assert.ok(Math.min(...powers) > .7 * Math.max(...powers), `it only flickers: ${Math.min(...powers)} to ${Math.max(...powers)}`);
    const jump = Math.max(...powers.slice(1).map((p, i) => Math.abs(p - powers[i])));
    assert.ok(jump < .06 * Math.max(...powers), 'no flash: ' + jump);
});

test('at a campfire the fire shines, and it stays where it burns', () => {
    const scene = night([[24.5, 20.5]]);
    scene.lamp.carry(2);
    for (let i = 0; i < 60; i++) scene.frame(18.5, 20.5);
    for (let i = 0; i < 100; i++) scene.frame(18.5 + i * .05, 20.5);
    assert.deepEqual(scene.hearth.toArray(), [24.5 * TILE, 20.5 * TILE]);
    assert.ok(firePower.value > .5);
    for (let i = 0; i < 200; i++) scene.frame(23.5 + i * .05, 20.5);
    assert.ok(Math.abs(scene.hearth.x - scene.hero.position.x) < 1e-6, 'and behind it his torch again');
    // Put out in the open: nothing is left on the ground.
    scene.lamp.carry(0);
    for (let i = 0; i < 90; i++) scene.frame(33.5, 20.5);
    assert.ok(firePower.value < .01);
    assert.ok(!scene.lamp.held.visible);
});

test('for work with both hands it stands in the ground beside him and burns on', () => {
    const { hero, lamp, frame, hearth } = night();
    lamp.carry(2);
    for (let i = 0; i < 60; i++) frame(20.5, 20.5);
    const at = new T.Vector3(), seen = [];
    lamp.lent = true;
    for (let i = 0; i < 60; i++) {
        hero.rotation.y = i * .01;
        frame(20.5, 20.5);
        assert.ok(lamp.held.visible, 'never gone');
        hero.updateMatrixWorld(true);
        seen.push(lamp.held.getWorldPosition(at).clone());
    }
    assert.ok(seen[59].distanceTo(seen[40]) < .02, 'it stands still while he turns: ' + seen[59].distanceTo(seen[40]));
    assert.ok(seen[59].y < .3 && seen[59].y > 0, 'in the ground: ' + seen[59].y);
    assert.ok(firePower.value > .1);
    lamp.lent = false;
    for (let i = 0; i < 60; i++) { frame(20.5, 20.5); assert.ok(lamp.held.visible); }
    hero.updateMatrixWorld(true);
    assert.ok(lamp.held.getWorldPosition(at).y > 1, 'in his hand again: ' + at.y);
    assert.deepEqual(hearth.toArray(), [20.5 * TILE, 20.5 * TILE]);
});
