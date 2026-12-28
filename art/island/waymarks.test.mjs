import test from 'node:test';
import assert from 'node:assert/strict';
import * as T from 'three';
import { marks } from './marks.js';
import { waymarks, most } from './waymarks.js';
import { TILE } from './landscape.js';

// The way to a goal as Trail.java tells it, on a flat shore.
function shore(bridge = 0) {
    const mark = marks(), camera = new T.PerspectiveCamera(45, .5, .1, 300), feet = new T.Vector3(10 * TILE, 0, 10 * TILE);
    camera.position.set(feet.x, 9, feet.z + 20);
    const map = { cell: () => [0, 0, 0, -1, bridge] }, world = { height: () => .4 }, dots = waymarks(mark);
    const { spot, tint, kind } = mark.mesh.geometry.attributes;
    return {
        dots, feet, camera, mesh: mark.mesh,
        show(told, seconds = 1) {
            dots.update(told, map, world);
            dots.draw(seconds, camera, feet);
            mark.flush();
            return Array.from({ length: mark.mesh.visible ? mark.mesh.geometry.instanceCount : 0 }, (_, i) =>
                ({ kind: kind.getX(i), x: spot.getX(i) / TILE, y: spot.getY(i), z: spot.getZ(i) / TILE, alpha: tint.getW(i) }));
        },
    };
}
const east = n => [40, 10, ...Array.from({ length: n }, (_, i) => [10.5 + i * .5, 10]).flat()];

test('the dots lie on the way, brighter ahead, and leave when it is switched off', () => {
    const s = shore();
    assert.equal(s.show(undefined).length, 0);
    assert.equal(s.show([]).length, 0);
    const seen = s.show(east(30));
    assert.ok(seen.length > 20 && seen.length <= 30, `${seen.length} dots`);
    for (const { kind, x, y, z, alpha } of seen) {
        assert.equal(kind, 0, 'no ring while the goal is far');
        assert.ok(x > 10.6 && Math.abs(z - 10) < 1e-5 && Math.abs(y - .56) < 1e-5 && alpha > 0 && alpha <= 1);
    }
    assert.ok(seen.at(-1).alpha < .25, 'it fades out at the end of the shown part');
    // Left out means that nothing has changed.
    assert.equal(s.show(undefined).length, seen.length);
    assert.equal(s.show([]).length, 0);
    assert.equal(s.mesh.visible, false);
});

test('never more dots than the native engine has room for, with those of a fight', () => {
    const s = shore();
    assert.ok(s.show(east(60)).length <= most);
    assert.ok(most + 1 + 16 + 14 <= 72);
});

test('a ring stands around a goal he can see, on a bridge the dots lie on its deck', () => {
    const near = [15, 10, ...Array.from({ length: 8 }, (_, i) => [10.5 + i * .5, 10]).flat()];
    const seen = shore().show(near), ring = seen.at(-1);
    assert.equal(ring.kind, 1);
    assert.ok(Math.abs(ring.x - 15) < 1e-5);
    assert.ok(seen.at(-2).alpha > .5, 'and the way is bright up to it');
    assert.ok(Math.abs(shore(1).show(near)[0].y - .59) < 1e-5);
});

test('no dot shines through his body', () => {
    const s = shore();
    // Straight away from the camera: those behind him are hidden until they come out over his head.
    const seen = s.show([10, -20, ...Array.from({ length: 30 }, (_, i) => [10, 9.5 - i * .5]).flat()]);
    const eye = s.camera.position, middle = new T.Vector3(s.feet.x, 1.1, s.feet.z);
    for (const { x, y, z, alpha } of seen) {
        if (alpha < .1) continue;
        const line = new T.Line3(eye, new T.Vector3(x * TILE, y, z * TILE)), at = line.closestPointToPoint(middle, true, new T.Vector3());
        assert.ok(at.distanceTo(middle) > .8, `${at.distanceTo(middle)} from his middle`);
    }
    assert.ok(seen.length > 5);
});
