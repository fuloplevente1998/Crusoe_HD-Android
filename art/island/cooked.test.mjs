import assert from 'node:assert/strict';
import test from 'node:test';
import fs from 'node:fs';
import * as T from 'three';
import { boiled, COOKED, cooked, RAW, rawOf } from './cooked.js';
import { finds, isWeathered, itemScale } from './world.js';
import { drawItem } from './items.js';
import { nova, novaModels, room } from './items-nova.js';
import { makeObject } from './live.js';
import { TILE } from './landscape.js';

test('the cooked food is that of the game (Kitchen.java)', () => {
    const java = fs.readFileSync(new URL('../../native/app/src/main/java/hu/crusoe/standalone/Kitchen.java', import.meta.url), 'utf8');
    assert.deepEqual(java.match(/RAW=\{([^}]*)\}/)[1].split(',').map(Number), RAW);
    assert.equal(rawOf(COOKED), 30);
    assert.equal(rawOf(COOKED + RAW.length - 1), 74);
    for (const id of [0, 30, 143]) assert.equal(rawOf(id), id);
    assert.ok(RAW.every(id => finds[id]));
    assert.deepEqual(RAW.filter(boiled), [41, 64, 65, 67, 68, 70, 72, 74]);
});

test('it keeps its shape and gets another colour', () => {
    const raw = new T.SphereGeometry(.2, 12, 8), colors = new Float32Array(raw.attributes.position.count * 3).fill(.8);
    raw.setAttribute('color', new T.BufferAttribute(colors, 3));
    for (const id of [COOKED, COOKED + 4]) {
        const made = cooked(raw, id), { color } = made.attributes;
        assert.deepEqual(made.attributes.position.array, raw.attributes.position.array);
        assert.ok(color.getX(5) > color.getZ(5) * 1.8);
    }
    assert.ok(Math.abs(raw.attributes.color.getX(5) - .8) < 1e-6);
});

const java = fs.readFileSync(new URL('../../native/app/src/main/java/hu/crusoe/standalone/ExpansionCatalog.java', import.meta.url), 'utf8');

test('everything he can hold has a model', () => {
    const all = Number(java.match(/TOTAL_ITEMS\s*=\s*(\d+)/)[1]);
    assert.ok(all >= 179);
    // 95 is the empty place, 160 the torch: Java shows the branch it is made of.
    for (let id = 0; id < all; id++) if (id !== 95 && id !== 160) assert.ok(finds[rawOf(id)], 'item ' + id);
});


test('the things of the second wave have models of their own, none stands in for another', () => {
    // The numbers of the game, by its own names.
    const number = name => Number(java.match(new RegExp(name + '\\s*=\\s*(\\d+)'))[1]);
    const names = { VAKHAL: 'blindFish', SALT: 'saltBowl', SALTED_FISH: 'saltedFish', SALTED_MEAT: 'saltedMeat', HONEY: 'honey', WAX: 'wax', HONEY_TEA: 'honeyTea', GOAT_CHEESE: 'goatCheese',
        GUANO: 'guano', CARVED_BIRD: 'carvedBird', CARVED_GOAT: 'carvedGoat', CARVED_SHIP: 'carvedShip', STAR_CHART: 'starChart', SEAFOOD_POT: 'seafoodPot', MUSHROOM_OMELETTE: 'mushroomOmelette', SNAKE_STEW: 'snakeStew' };
    assert.deepEqual(Object.values(names).sort(), Object.keys(nova).sort());
    assert.deepEqual(Object.keys(room).sort(), Object.keys(nova).sort());
    const kit = new T.Group().add(...novaModels()), plain = new T.MeshBasicMaterial(), world = { stillMat: plain, weathered: plain }, seen = new Set(), size = new T.Vector3();
    for (const [key, name] of Object.entries(names)) {
        const id = number(key);
        assert.equal(finds[id], name, key);
        assert.equal(Object.values(finds).filter(other => other === name).length, 1, name);
        assert.ok(isWeathered(name), name + ' is painted like the other things');
        const model = makeObject(id, kit, world), near = model.geometry, far = [1, 2].map(level => drawItem(name, level).index.count / 3);
        assert.ok(!seen.has(near), name);
        seen.add(near);
        // As fine as what he already holds, and simpler from afar.
        assert.ok(near.index.count / 3 < 5000 && far[0] < .8 * near.index.count / 3 && far[1] < 1200, `${name} ${near.index.count / 3} ${far}`);
        // The box in the kit is as large as the model: that is what a finger touches.
        near.computeBoundingBox();
        near.boundingBox.getSize(size).toArray().forEach((wide, i) => assert.ok(Math.abs(wide - room[name][i]) < .012, `${name} ${size.toArray()}`));
        assert.ok(Math.abs(near.boundingBox.min.y) < 1e-3, name + ' stands on the ground');
        assert.ok(Math.max(size.x, size.z) * itemScale(id) < .5 * TILE, name);
    }
    // The roasted one is the same fish, browned over the flames.
    const roasted = number('COOKED_VAKHAL');
    assert.equal(rawOf(roasted), number('VAKHAL'));
    assert.equal(boiled(roasted), false);
    const raw = makeObject(number('VAKHAL'), kit, world).geometry.attributes, done = makeObject(roasted, kit, world).geometry.attributes;
    assert.deepEqual(done.position.array, raw.position.array);
    const warm = color => { let sum = 0; for (let i = 0; i < color.count; i++) sum += color.getX(i) / color.getZ(i); return sum / color.count; };
    assert.ok(warm(done.color) > 2 * warm(raw.color));
});
