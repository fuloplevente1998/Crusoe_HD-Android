import test from 'node:test';
import assert from 'node:assert/strict';
import * as T from 'three';
import { daylight } from './daylight.js';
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

test('head details rotate with a rigged head and hiding the hat preserves the hair', () => {
    const hero = new T.Group();
    const head = new T.Bone();
    head.name = 'Head';
    head.position.y = 1.627;
    head.rotation.y = Math.PI;
    hero.add(head);
    const hat = finishCastaway(hero);
    const hair = hat.parent.children.find(child => child !== hat);
    hat.visible = false;
    assert.ok(hair.visible);
    for (const mesh of [hair, hat]) {
        assert.equal(mesh.geometry.attributes.position.count, mesh.geometry.attributes.color.count);
        assert.ok(mesh.castShadow && mesh.receiveShadow);
    }
    const bounds = new T.Box3().setFromObject(hair);
    assert.ok(bounds.max.z < .1 && bounds.min.z < -.35);
    head.rotation.y += Math.PI;
    hero.updateMatrixWorld(true);
    assert.ok(new T.Box3().setFromObject(hair).max.z > .35);
    assert.ok(new T.Box3().setFromObject(hat).max.y > 2.4);
});
