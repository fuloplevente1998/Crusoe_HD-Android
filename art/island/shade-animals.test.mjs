import test from 'node:test';
import assert from 'node:assert/strict';
import { Mesh, Vector3 } from 'three';
import { beastShape } from './beasts.js';
import { withShade } from './draw-order.js';
import { poseAnimal, startAnimal, wildlifeGeometry } from './wildlife.js';

test('an animal with a simpler shadow keeps its size while it breathes', () => {
    const at = new Vector3(), was = new Vector3();
    for (const name of ['goat', 'parrot', 'crab', 'iguana', 'snake']) {
        const full = wildlifeGeometry(name, beastShape(name)), both = withShade(full, wildlifeGeometry(name, beastShape(name, 1)));
        assert.notEqual(both, full);
        const plain = new Mesh(full), shaded = new Mesh(both);
        for (const mesh of [plain, shaded]) { mesh.userData.id = 3; startAnimal(mesh, name); }
        for (const seconds of [.4, 1.3, 2.9]) {
            for (const mesh of [plain, shaded]) poseAnimal(mesh, seconds);
            for (let i = 0; i < full.attributes.position.count; i += 97)
                assert.ok(shaded.getVertexPosition(i, at).distanceTo(plain.getVertexPosition(i, was)) < 1e-5, `${name} at ${seconds}s`);
        }
    }
});
