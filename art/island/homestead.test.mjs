import test from 'node:test';
import assert from 'node:assert/strict';
import * as T from 'three';
import { homestead } from './homestead.js';

// The pen, the garden, the perch and the parrot: built near him, changed in place.
const at = (x, y) => y * 180 + x, TILE = 2.56;
function island(height = () => .5) {
    const hero = new T.Group(), chest = new T.Object3D(), arm = new T.Object3D();
    chest.name = 'Chest'; arm.name = 'ArmR';
    chest.position.y = 1.03; arm.position.set(.296, .45, 0);
    hero.add(chest.add(arm));
    const world = { root: new T.Group(), height, stillMat: new T.MeshBasicMaterial(), weathered: new T.MeshBasicMaterial(), bare: tiles => { world.cleared = tiles; } };
    const home = homestead({ size: 180 }, world, hero);
    const run = (state, seconds = 0, each = () => {}) => {
        const frames = Math.max(1, Math.round(seconds * 30));
        for (let i = 0; i < frames; i++) {
            home.update({ yaw: 0, moving: false, afloat: false, ...state, home: i ? undefined : state.home });
            hero.position.set(state.x * TILE, height(state.x, state.z), state.z * TILE);
            hero.updateMatrixWorld(true);
            home.animate(1 / 30);
            each();
        }
    };
    return { run, hero, world, root: world.root.children[0] };
}
const triangles = root => { let n = 0; root.traverseVisible(o => { const g = o.geometry; if (g) n += Math.min(g.drawRange.count, (g.index ?? g.attributes.position).count) / 3; }); return n; };
const birds = root => { const found = []; root.traverse(o => { if (o.isSkinnedMesh) found.push(o); }); return found; };

test('the wild parrot comes lower when he is fed, and the far things are not built', () => {
    const { run, root } = island(), here = { x: 50, z: 63 };
    run({ ...here, home: [[1, at(50, 60), 0], [1, at(150, 60), 0]] });
    assert.equal(root.children.length, 1, 'only the near one');
    const high = birds(root)[0].getWorldPosition(new T.Vector3()).y;
    run({ ...here, home: [[1, at(50, 60), 2]] });
    assert.equal(root.children.length, 1);
    assert.ok(birds(root)[0].getWorldPosition(new T.Vector3()).y < high - .5);
    assert.ok(triangles(root) < 13000, 'light enough: ' + triangles(root));
    run({ ...here, home: [] });
    assert.equal(root.children.length, 0, 'gone when he is tame');
});

test('the goats walk about, but not through the fence or each other', () => {
    const { run, root, world } = island(), here = { x: 41, z: 64 }, corner = at(40, 60);
    run({ ...here, home: [[2, corner, 1, 0]] });
    const [pen] = root.children, [fence, herd] = pen.children;
    assert.equal(herd.children.filter(g => g.visible).length, 1);
    assert.equal(fence.children[0].visible, true, 'the pail waits');
    run({ ...here, home: [[2, corner, 3, 1]] });
    assert.equal(root.children[0], pen, 'the same pen');
    assert.equal(fence.children[0].visible, false, 'milked');
    assert.equal(herd.children.length, 3);
    assert.equal(world.cleared.size, 6, 'no bushes inside');
    const middle = [41 * TILE, 60.5 * TILE], seen = herd.children.map(() => new T.Box2());
    let closest = 9;
    run(here, 240, () => {
        const [a, b, c] = herd.children.map((goat, i) => {
            const x = goat.position.x - middle[0], z = goat.position.z - middle[1], nose = 1.02 * goat.scale.x;
            assert.ok(Math.abs(x) < 2.7 && Math.abs(z) < 1.5, 'inside ' + x + ' ' + z);
            assert.ok(Math.abs(x + nose * Math.sin(goat.rotation.y)) < 3.72, 'nose within the side fences');
            seen[i].expandByPoint(new T.Vector2(x, z));
            return goat.position;
        });
        closest = Math.min(closest, a.distanceTo(b), b.distanceTo(c), a.distanceTo(c));
    });
    assert.ok(closest > .72, 'never one in the other: ' + closest);
    assert.ok(seen.every(box => box.getSize(new T.Vector2()).length() > .8), 'each of them moves');
});

test('three beds are one garden on the ground below it', () => {
    const slope = (x, z) => .5 + .2 * (x - 30), { run, root, world } = island(slope), here = { x: 31, z: 32 };
    const beds = [[3, at(30, 30), 1, 0], [3, at(31, 30), 2, 2], [3, at(32, 30), 3, 7]];
    run({ ...here, home: beds });
    assert.equal(root.children.length, 1, 'one thing to draw');
    const box = new T.Box3().setFromBufferAttribute(root.children[0].geometry.attributes.position);
    assert.ok(box.max.x - box.min.x > 2.9 * TILE && box.max.x - box.min.x < 3.2 * TILE);
    assert.ok(box.min.y < -.15 && box.max.y > .8, 'it follows the slope');
    assert.equal(world.cleared.size, 3);
    const [dry] = root.children;
    run(here, .2);
    assert.equal(root.children[0], dry, 'nothing is rebuilt from frame to frame');
    run({ ...here, home: [[3, at(30, 30), 1, 4], ...beds.slice(1)] });
    assert.notEqual(root.children[0], dry, 'watered');
    run({ ...here, home: [1, 2, 3].map((crop, i) => [3, at(30 + i, 30), crop, 3]) });
    assert.ok(triangles(root) < 75000, 'ripe: ' + triangles(root));
    // From afar the simpler model does.
    const near = triangles(root);
    run({ x: 31, z: 52 });
    assert.ok(triangles(root) < .7 * near);
    run({ x: 31, z: 90 });
    assert.ok(!root.children[0].visible, 'out of sight, out of the picture');
});

test('the tame parrot sits on his shoulder, flies a round and warns', () => {
    const { run, root, hero } = island(), here = { x: 20, z: 20 }, place = new T.Vector3();
    run({ ...here, home: [] });
    assert.equal(root.children.length, 0);
    run({ ...here, parrot: 0 }, 1);
    const [bird] = root.children, rel = () => place.copy(bird.position).sub(hero.position);
    assert.ok(rel().x > .3 && rel().x < .6 && rel().y > 1.4 && rel().y < 1.8, 'on the left shoulder ' + place.toArray());
    let up = 0, front = -9;
    run({ ...here, parrot: 0 }, 30, () => { rel(); up = Math.max(up, place.y); if (place.y < 2.6 && Math.abs(place.x) < .35) front = Math.max(front, place.z); });
    assert.ok(up > 2.4, 'he stretches his wings now and then');
    assert.ok(front < .3, 'never between the camera and the head');
    for (const angle of [0, 2.2, -1.4]) {
        run({ ...here, parrot: 1, alarm: angle }, 5);
        assert.ok(rel().y > 2.4 && Math.hypot(place.x, place.z) < 1.1, 'over his head');
        const toward = Math.sin(bird.rotation.y) * Math.cos(angle) + Math.cos(bird.rotation.y) * Math.sin(angle);
        assert.ok(toward > .95, 'he points at it: ' + toward);
    }
    run({ ...here, parrot: 0, field: { tool: 3 } }, 4);
    run({ ...here, parrot: 0, field: { tool: 3 } }, 40, () => assert.ok(rel().y < 1.8, 'he keeps still in a game'));
    run(here);
    assert.equal(root.children.length, 0);
});
