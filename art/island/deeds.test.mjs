import assert from 'node:assert/strict';
import test from 'node:test';
import fs from 'node:fs';
import * as T from 'three';
import { bodyAt, blowAt, CHOP, CUT, deeds, DRINK, EAT, FALLS, GET, leftAt, LONG, MAKE, PUT, SAW, STROKES, TAKE } from './deeds.js';
import { arms } from './arms.js';
import { TILE } from './landscape.js';

const KINDS = [TAKE, CHOP, SAW, CUT, EAT, DRINK, MAKE, PUT, GET];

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
    // The next one is ended by his first step.
    step([2, TAKE, 0, 110 * 180 + 53, 0]);
    assert.equal(hands.kind, TAKE);
    step([2, TAKE, 0, 110 * 180 + 53, 0], true);
    assert.equal(hands.kind, 0);
    step([2, TAKE, 0, 110 * 180 + 53, 0]);
    assert.equal(hands.kind, 0, 'and does not begin again');
});
