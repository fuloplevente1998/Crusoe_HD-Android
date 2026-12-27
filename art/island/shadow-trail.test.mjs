import test from 'node:test';
import assert from 'node:assert/strict';
import * as T from 'three';
import { shadowTrail } from './shadow-trail.js';

test('Robinson finds his shadow where he stood when it was drawn', () => {
    const trail = shadowTrail(), { shadowAside, shadowBones, shadowHead } = trail.uniforms;
    const hero = new T.Group(), hat = new T.Group();
    hero.add(hat);
    hat.position.y = 1.6;
    const bone = new T.Bone(), skeleton = new T.Skeleton([bone]);
    hero.add(bone);
    const spot = new T.Vector3(.1, .2, .3), picture = () => { hero.updateMatrixWorld(true); skeleton.update(); };
    skeleton.computeBoneTexture();
    // Nothing has been drawn yet.
    trail.before(false, hat);
    assert.equal(shadowAside.value, 0);
    trail.before(true, hat);
    picture();
    trail.after(skeleton, hat);
    const drawn = spot.clone().applyMatrix4(hat.matrixWorld), pose = [...skeleton.boneMatrices.slice(0, 16)];
    hero.position.set(.05, 0, .02);
    hero.rotation.y = .1;
    trail.before(false, hat);
    picture();
    assert.equal(shadowAside.value, 1);
    const found = spot.clone().applyMatrix4(hat.matrixWorld).applyMatrix4(shadowHead.value);
    assert.ok(found.distanceTo(drawn) < 1e-6);
    // The bones moved on, the kept ones did not.
    assert.deepEqual([...shadowBones.value.image.data.slice(0, 16)], pose);
    assert.notDeepEqual([...skeleton.boneMatrices.slice(0, 16)], pose);
    trail.before(true, hat);
    assert.equal(shadowAside.value, 0);
});

test('the shader of three.js still has the place for it', () => {
    for (const name of ['lambert', 'standard']) {
        const text = T.ShaderLib[name].vertexShader, made = shadowTrail().vertex(text);
        assert.equal(made.split('#include <shadowmap_vertex>').length, 2);
        assert.ok(made.includes('shadowAside>.5'));
        assert.ok(text.indexOf('#include <worldpos_vertex>') < text.indexOf('#include <shadowmap_vertex>'));
    }
    assert.ok(T.ShaderChunk.skinning_vertex.includes('vec4 skinVertex'));
});
