import { readFile } from 'node:fs/promises';
import test from 'node:test';
import assert from 'node:assert/strict';
import * as T from 'three';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';
import { refineCastaway } from './refine.js';
import { trimCastaway } from './attire.js';
import { lowerWardrobe } from './castaway.js';
import { cuts, outfits, threads } from './outfit.js';

async function castaway() {
    const bytes = await readFile(new URL('./Crusoe.glb', import.meta.url));
    const gltf = await new GLTFLoader().parseAsync(bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength), '');
    const hero = gltf.scene.getObjectByName('Robinson');
    refineCastaway(hero);
    trimCastaway(hero);
    hero.traverse(part => { if (part.isSkinnedMesh) threads(part.geometry); });
    return { hero, animations: gltf.animations };
}

test('every garment is sewn onto the figure and moves with it', async () => {
    const { hero, animations } = await castaway();
    const dress = lowerWardrobe(hero), sew = outfits(hero);
    const mixer = new T.AnimationMixer(hero);
    mixer.clipAction(T.AnimationClip.findByName(animations, 'Walk')).play();
    const slot = name => hero.getObjectByName('Sewn-' + name), seen = new Set(), point = new T.Vector3();
    for (let i = -1; i < 4; i++) {
        const [top, legs, feet] = i < 0 ? [-1, -1, -1] : [99 + i, 103 + i, 107 + i];
        dress(feet, legs, top);
        sew(top, feet, legs);
        assert.equal(slot('top').visible, i >= 0);
        assert.equal(slot('feet').visible, i >= 0);
        assert.ok(slot('legs').visible, 'the first torn shorts carry their fringe');
        for (const name of ['top', 'legs', 'feet']) {
            const mesh = slot(name), { geometry } = mesh;
            if (!mesh.visible) continue;
            assert.ok(!seen.has(geometry));
            seen.add(geometry);
            const { position, normal, grain, finish, skinWeight, skinIndex } = geometry.attributes;
            assert.ok(geometry.index.count / 3 < 7000, `${name} ${i}: ${geometry.index.count / 3}`);
            assert.equal(grain.count, position.count);
            assert.equal(finish.count, position.count);
            for (const a of [position, normal, skinWeight]) assert.ok(a.array.every(Number.isFinite), `${name} ${i}`);
            for (let v = 0; v < position.count; v++) {
                const sum = [0, 1, 2, 3].reduce((n, k) => n + skinWeight.getComponent(v, k), 0);
                assert.ok(Math.abs(sum - 1) < .01, `${name} ${i} weight ${sum}`);
                assert.ok(skinIndex.getX(v) < mesh.skeleton.bones.length);
                // Nothing floats away from the body or sinks into the sand.
                assert.ok(Math.hypot(position.getX(v), position.getZ(v)) < .72 && position.getY(v) > -.03 && position.getY(v) < 1.8, `${name} ${i}`);
            }
            for (const t of [.1, .35, .7]) {
                mixer.setTime(t);
                hero.updateMatrixWorld(true);
                mesh.skeleton.update();
                for (let v = 0; v < position.count; v += 7) {
                    mesh.getVertexPosition(v, point);
                    assert.ok(point.length() < 2.4 && point.y > -.06, `${name} ${i} leaves the body at ${t}`);
                }
            }
        }
    }
    // Garments are made once and then kept.
    const before = slot('top').geometry;
    sew(99, 107, 103);
    sew(102, 110, 106);
    assert.equal(slot('top').geometry, before);
});

test('worn cloth is pieced from colours that do not match', () => {
    for (const { dye } of cuts.tops) {
        const shades = new Set([[-.4, 1.3, 0], [.4, 1.3, 0], [0, 1.5, .2], [.1, 1.1, .2], [-.1, 1.1, .2]].map(p => new T.Color(dye(...p)).getHexString()));
        assert.ok(shades.size > 1);
    }
    for (const { dye, short } of cuts.legs) if (!short) assert.notEqual(dye(.1, .5), dye(.1, .85));
});
