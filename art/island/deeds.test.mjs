import assert from 'node:assert/strict';
import test from 'node:test';
import fs from 'node:fs';
import * as T from 'three';
import { BANG, BLAST, bodyAt, blowAt, CHOP, COOK, CUT, deeds, DRINK, EAT, FALLS, GET, leftAt, LONG, MAKE, PANT, PIECE, PUT, SAW, SHAKE, SHIVER, SPIT, STROKES, TAKE } from './deeds.js';
import { arms } from './arms.js';
import { TILE } from './landscape.js';

const KINDS = [TAKE, CHOP, SAW, CUT, EAT, DRINK, MAKE, PUT, GET, BLAST, COOK, SHAKE, SHIVER, PANT];

test('every movement begins and ends in the ordinary pose, without a jump on the way', () => {
    for (const kind of KINDS) {
        for (const t of [-1, 0, LONG[kind] - .001, LONG[kind], 9]) {
            const { low, lean, nod, step, right, left } = bodyAt(kind, t);
            for (const v of [low, lean, nod, step, right, left]) assert.ok(Math.abs(v) < .06, `${kind} at ${t}`);
        }
        let before = bodyAt(kind, 0);
        for (let t = 0; t < LONG[kind]; t += 1 / 60) {
            const now = bodyAt(kind, t);
            for (const name of ['low', 'lean', 'step', 'right', 'left']) assert.ok(Math.abs(now[name] - before[name]) < .2, `${kind} ${name} at ${t}`);
            before = now;
        }
    }
});

test('the times are those of the game (Deed.java)', () => {
    const java = fs.readFileSync(new URL('../../native/app/src/main/java/hu/crusoe/standalone/Deed.java', import.meta.url), 'utf8');
    const list = name => java.match(new RegExp(name + '=\\{([^}]*)\\}'))[1].split(',').map(parseFloat);
    const touch = list('TOUCH'), long = list('LONG');
    for (const kind of KINDS) assert.equal(long[kind], LONG[kind], `length of ${kind}`);
    for (const kind of [CHOP, SAW, MAKE]) assert.equal(touch[kind], STROKES[kind][0]);
    assert.equal(FALLS.toFixed(2), (STROKES[CHOP][0] + 3 * .43).toFixed(2));
    assert.equal(touch[BLAST], BANG);
    assert.equal(parseFloat(java.match(/SPIT=([\d.]+)f/)[1]), SPIT);
    assert.ok(touch[COOK] > SPIT && touch[COOK] < LONG[COOK], 'it lands in the bag after he has taken it off');
    assert.ok(leftAt(touch[EAT] - .01) === 1 && leftAt(touch[EAT]) < 1);
});

test('the axe is down when the stroke is heard and up between two', () => {
    for (const at of STROKES[CHOP]) assert.ok(blowAt(at, STROKES[CHOP]) > .97);
    for (const at of [.55, .98]) assert.ok(blowAt(at, STROKES[CHOP]) < .1);
});

// A man of the same bones, without a skin.
function figure() {
    const hero = new T.Group(), bone = (name, parent, x, y, z) => { const b = new T.Object3D(); b.name = name; b.position.set(x, y, z); parent.add(b); return b; };
    const hips = bone('Hips', hero, 0, .886, 0), chest = bone('Chest', hips, 0, .141, 0);
    hips.rotation.y = Math.PI;
    bone('Head', chest, 0, .6, 0);
    for (const [side, x] of [['L', .296], ['R', -.296]]) {
        const arm = bone('Arm' + side, chest, x, .45, 0);
        arm.quaternion.setFromUnitVectors(new T.Vector3(0, 1, 0), new T.Vector3(Math.sign(x) * .38, -.92, 0).normalize());
        bone('Forearm' + side, arm, 0, .374, 0);
    }
    return hero;
}

test('the thing lies where it was, goes into his hand and is gone; his feet stay his own', () => {
    const scene = new T.Scene(), hero = figure(), limbs = arms(hero), map = { height: () => 0 };
    scene.add(hero);
    let made;
    const hands = deeds(scene, { hero, arms: limbs }, { make: () => made = new T.Mesh(new T.BoxGeometry(.4, .3, .4), new T.MeshLambertMaterial()), shown: () => true, meat: () => false });
    const step = (deed, moving = false) => {
        hero.position.set(52 * TILE, 0, 110 * TILE); hero.rotation.y = 0;
        hands.update(deed, map); hands.stand(1 / 60, moving, hero); hands.bend(1 / 60); hands.hold(1 / 60);
    };
    const place = new T.Vector3(52.5 * TILE, .025, 110 * TILE), deed = [1, TAKE, 0, 110 * 180 + 53, 0];
    place.x = 53 * TILE;
    let t = 0;
    for (; t < .25; t += 1 / 60) step(deed);
    assert.ok(made.visible && made.position.distanceTo(place) < 1e-6);
    assert.ok(hero.rotation.y > 1.2, 'he looks at it');
    assert.ok(hero.position.x > 52 * TILE + .3 && hero.position.x < 53 * TILE - .4, 'a step toward it');
    for (; t < .60; t += 1 / 60) step(deed);
    assert.ok(made.visible && made.position.distanceTo(limbs.right) < .35, 'in his hand');
    for (; t < 1.2; t += 1 / 60) step(deed);
    assert.equal(hands.kind, 0);
    assert.equal(made.parent, null);
    // Work is ended by his first step.
    step([2, CHOP, 0, 110 * 180 + 53, 5]);
    assert.equal(hands.kind, CHOP);
    step([2, CHOP, 0, 110 * 180 + 53, 5], true);
    assert.equal(hands.kind, 0);
    step([2, CHOP, 0, 110 * 180 + 53, 5]);
    assert.equal(hands.kind, 0, 'and does not begin again');
});

test('on his way he bends for it too, without stopping and without turning back', () => {
    for (const kind of [TAKE, CUT]) {
        const scene = new T.Scene(), hero = figure(), limbs = arms(hero), hips = hero.getObjectByName('Hips'), chest = hero.getObjectByName('Chest'), map = { height: () => 0 };
        const stand = [hips.position.clone(), hips.quaternion.clone(), chest.quaternion.clone()];
        scene.add(hero);
        let made, low = 0, caught = false;
        const hands = deeds(scene, { hero, arms: limbs }, { make: () => made = new T.Mesh(new T.BoxGeometry(.4, .3, .4), new T.MeshLambertMaterial()), shown: () => true, meat: () => false });
        for (let i = 0; i < 72; i++) {
            const z = 110 * TILE + i / 60 * 2.6 * TILE;
            hips.position.copy(stand[0]); hips.quaternion.copy(stand[1]); chest.quaternion.copy(stand[2]);
            hero.position.set(52 * TILE, 0, z); hero.rotation.y = 0;
            hands.update([1, kind, 3, 111 * 180 + 53, kind === CUT ? 76 : 0], map); hands.stand(1 / 60, true, hero); hands.bend(1 / 60); hands.hold(1 / 60);
            assert.ok(hero.position.distanceTo(new T.Vector3(52 * TILE, 0, z)) < 1e-6 && Math.abs(hero.rotation.y) < 1e-6, 'he goes on his way');
            low = Math.max(low, stand[0].y - hips.position.y);
            caught ||= made.visible && made.position.distanceTo(kind === CUT ? limbs.left : limbs.right) < .35;
        }
        assert.ok(low > .25, `${kind}: bent ${low}`);
        assert.ok(caught, 'it came into his hand');
        assert.equal(hands.kind, 0);
        assert.equal(made.parent, null);
    }
});

test('a rock stands until the powder goes off, and he takes a piece of it', () => {
    const scene = new T.Scene(), hero = figure(), limbs = arms(hero), map = { height: () => 0 };
    scene.add(hero);
    let made, t = 0;
    const hands = deeds(scene, { hero, arms: limbs }, { make: () => made = new T.Mesh(new T.BoxGeometry(1.6, 1.4, 1.6), new T.MeshLambertMaterial()), shown: () => false, meat: () => false });
    const until = end => { for (; t < end; t += 1 / 60) {
        hero.position.set(52 * TILE, 0, 110 * TILE); hero.rotation.y = 0;
        hands.update([1, BLAST, 21, 110 * 180 + 53, 92], map); hands.stand(1 / 60, false, hero); hands.bend(1 / 60); hands.hold(1 / 60);
    } };
    const chips = () => { let n = 0; scene.traverse(o => { if (o.isInstancedMesh) n = o.count; }); return n; };
    until(BANG - .03);
    assert.ok(made.visible && made.scale.x === 1 && chips() === 0);
    until(BANG + .15);
    assert.ok(made.scale.x < .3 && chips() > 9, 'it breaks');
    until(PIECE + .55);
    assert.ok(made.visible && made.position.distanceTo(limbs.right) < .35, 'a piece in his hand');
    until(LONG[BLAST] + .05);
    assert.equal(hands.kind, 0);
});

test('what he cooks turns on a spit over the fire, then he takes it off', () => {
    const scene = new T.Scene(), hero = figure(), limbs = arms(hero), map = { height: () => 0 };
    scene.add(hero);
    const made = [];
    const make = () => { const mesh = new T.Mesh(new T.BoxGeometry(.4, .3, .4), new T.MeshLambertMaterial()); made.push(mesh); return mesh; };
    const hands = deeds(scene, { hero, arms: limbs }, { make, shown: () => true, meat: () => false });
    const step = () => {
        hero.position.set(52 * TILE, 0, 110 * TILE); hero.rotation.y = 0;
        hands.update([1, COOK, 147, 110 * 180 + 53, 0], map); hands.stand(1 / 60, false, hero); hands.bend(1 / 60); hands.hold(1 / 60);
    };
    let t = 0;
    for (; t < 1; t += 1 / 60) step();
    const thing = made.at(-1), food = made[0], spit = food.parent.parent.parent;
    assert.equal(made.length, 4, 'three on the stick, one for his hand');
    assert.ok(spit.visible && Math.abs(spit.position.x - 53 * TILE) < 1e-6, 'over the fire');
    assert.ok(!thing.visible, 'nothing in his hand yet');
    for (; t < SPIT + .5; t += 1 / 60) step();
    assert.ok(!spit.visible && thing.visible, 'taken off');
    for (; t < LONG[COOK] + .1; t += 1 / 60) step();
    assert.equal(hands.kind, 0);
});

test('standing about he shows what ails him, and walks out of it at once', () => {
    for (const kind of [SHAKE, SHIVER, PANT]) {
        const scene = new T.Scene(), hero = figure(), limbs = arms(hero), hips = hero.getObjectByName('Hips'), chest = hero.getObjectByName('Chest'), map = { height: () => 0 };
        const stand = [hips.position.clone(), hips.quaternion.clone(), chest.quaternion.clone()];
        scene.add(hero);
        const hands = deeds(scene, { hero, arms: limbs }, { make: () => assert.fail('nothing to build'), shown: () => true, meat: () => false });
        const step = (moving = false) => {
            hips.position.copy(stand[0]); hips.quaternion.copy(stand[1]); chest.quaternion.copy(stand[2]);
            hero.position.set(52 * TILE, 0, 110 * TILE); hero.rotation.y = 0;
            hands.update([1, kind, -1, -1, 0], map); hands.stand(1 / 60, moving, hero); hands.bend(1 / 60); hands.hold(1 / 60);
        };
        let changed = 0;
        for (let i = 0; i < 40; i++) { step(); changed = Math.max(changed, chest.quaternion.angleTo(stand[2])); }
        assert.ok(changed > .02, `${kind} moves him`);
        assert.ok(hero.position.distanceTo(new T.Vector3(52 * TILE, 0, 110 * TILE)) < 1e-6 && hero.rotation.y === 0, 'where he stands');
        step(true);
        assert.equal(hands.kind, 0);
    }
});

test('the torch is tied without a hammer: grass comes onto the branch, and it goes into the pouch', () => {
    const scene = new T.Scene(), hero = figure(), limbs = arms(hero), map = { height: () => 0 };
    scene.add(hero);
    const hands = deeds(scene, { hero, arms: limbs }, { make: () => assert.fail('no model of its own'), shown: () => true, meat: () => false });
    let t = 0;
    const until = end => {
        for (; t < end; t += 1 / 60) {
            hero.position.set(52 * TILE, 0, 110 * TILE); hero.rotation.y = 0;
            hands.update([1, MAKE, 8, -1, 0], map); hands.stand(1 / 60, false, hero); hands.bend(1 / 60); hands.hold(1 / 60);
        }
        const seen = [];
        scene.traverse(o => { if (o.isMesh && !o.isInstancedMesh && o.visible && o.parent.visible) seen.push(o); });
        return seen;
    };
    const [stick, grass, ...more] = until(.6);
    assert.equal(more.length, 0);
    const thin = grass.scale.x;
    assert.ok(stick.position.distanceTo(limbs.left) < 1e-6 && thin < .9);
    until(1.6);
    assert.ok(grass.scale.x > .99 && stick.position.distanceTo(limbs.right) < 1e-6);
    assert.equal(until(2.3).length, 0);
});
