import test from 'node:test';
import assert from 'node:assert/strict';
import * as T from 'three';
import { discoveries } from './discoveries.js';

// The places to find: built only when he comes near, replaced when they are emptied.
const at = (x, y) => y * 180 + x;
function island() {
    const rock = new T.IcosahedronGeometry(1, 1);
    rock.setAttribute('color', new T.Float32BufferAttribute(new Float32Array(rock.attributes.position.count * 3).fill(.5), 3));
    // Flat ground up to a wall in the north of every tile row 127.
    const world = { root: new T.Group(), height: (x, z) => z < 127.7 ? .5 + (127.7 - z) * 4 : .5, stone: new T.MeshBasicMaterial(), weathered: new T.MeshBasicMaterial() };
    const places = discoveries({ size: 180 }, world, { getObjectByName: () => new T.Mesh(rock) });
    return { places, root: world.root.children[0] };
}

test('a cave opens before the wall and faces the south', () => {
    const { places, root } = island();
    places.update({ finds: [[1, at(27, 127), 0], [2, at(160, 20), 0]], x: 27, z: 130 });
    assert.equal(root.children.length, 1, 'the far one is not built');
    const cave = root.children[0], front = cave.position.z / 2.56;
    assert.ok(front > 127.45 && front < 128, 'at the foot of the wall ' + front);
    assert.equal(cave.position.y, .5, 'on the ground he stands on');
    assert.equal(cave.children.length, 2);
});

test('an emptied stash and the cross change without a new island', () => {
    const { places, root } = island(), here = { x: 57, z: 165 };
    places.update({ ...here, finds: [[2, at(57, 165), 0]] });
    const [closed] = root.children, high = new T.Box3().setFromObject(closed).max.y;
    places.update(here);
    assert.equal(root.children[0], closed, 'nothing is rebuilt from frame to frame');
    places.update({ ...here, finds: [[2, at(57, 165), 1], [3, at(58, 160), 0]] });
    assert.equal(root.children.length, 2);
    assert.ok(new T.Box3().setFromObject(root.children[0]).max.y < high * .6, 'the pile is gone');
    places.update({ x: 5, z: 5 });
    assert.ok(root.children.every(model => !model.visible), 'out of sight, out of the picture');
    let triangles = 0;
    root.traverse(o => { triangles += o.geometry ? (o.geometry.index ?? o.geometry.attributes.position).count / 3 : 0; });
    assert.ok(triangles < 9000, 'light enough: ' + triangles);
});
