import test from 'node:test';
import assert from 'node:assert/strict';
import * as T from 'three';
import { arms } from './arms.js';
import { marks } from './marks.js';
import { strands } from './strands.js';
import { minigames } from './field.js';
import { fights } from './fight.js';
import { TILE } from './landscape.js';

// The minigames and the fights as SceneFrame.java tells them, on a flat shore.
function stage() {
    const scene = new T.Scene(), hero = new T.Group();
    for (const [side, x] of [['L', -.3], ['R', .3]]) {
        const arm = new T.Bone(), forearm = new T.Bone();
        arm.name = 'Arm' + side; forearm.name = 'Forearm' + side;
        arm.position.set(x, 1.4, 0); arm.rotation.z = Math.PI;
        forearm.position.y = .4;
        arm.add(forearm); hero.add(arm);
    }
    hero.position.set(10 * TILE, 0, 10 * TILE);
    scene.add(hero);
    const kit = { hero, mark: marks(), strand: strands(), arms: arms(hero) };
    scene.add(kit.mark.mesh, kit.strand.mesh);
    const world = { height: () => 0, crown: (x, z, out) => { out.set(x * TILE, 5, z * TILE); return 1; } };
    const field = minigames(scene, kit), fight = fights(scene, kit);
    return {
        scene, hero, kit, field, fight,
        show(state) {
            hero.updateMatrixWorld(true);
            kit.arms.update(.05, null);
            field.update(state.field, world);
            fight.update(state.fight, world);
            kit.mark.flush(); kit.strand.flush();
            return { signs: kit.mark.mesh.geometry.instanceCount, sticks: kit.strand.mesh.visible ? kit.strand.mesh.count : 0 };
        },
    };
}
// Every number that reaches the graphics card is a number.
function sound(scene) {
    scene.updateMatrixWorld(true);
    scene.traverse(o => {
        if (!o.visible) return;
        assert.ok(o.matrixWorld.elements.every(Number.isFinite), o.type);
        if (o.isInstancedMesh) assert.ok(o.instanceMatrix.array.slice(0, 16 * o.count).every(Number.isFinite), 'an instance');
    });
}
const nut = (hits = 0, fall = 0, left = 0, marked = 0) => [.2, -.5, hits, fall, left, marked, 0];
const coconuts = more => ({ tool: 3, look: 0, seconds: 2, palm: 6 * 180 + 10, nuts: [nut(), nut(1, 0, .5), nut(2, 1), nut(0, 0, 0, 1), nut()], ...more });
const rod = (phase, more) => ({ tool: 14, look: 0, seconds: 2, phase, done: false, bob: [10, 5, 1, 0], fish: [11, 5, 0], line: [0, 0], ...more });
const net = more => ({ tool: 83, look: 0, seconds: 2, shoal: Array.from({ length: 10 }, (_, i) => [9 + i * .2, 6, i]), ...more });

test('nothing is drawn while nothing is played', () => {
    const s = stage();
    assert.deepEqual(s.show({}), { signs: 0, sticks: 0 });
    s.show({ field: coconuts({ pull: [.2, -.5, .1, .6] }) });
    s.show({ fight: { beasts: [], arrow: [10, 10, 12, 8, .5, 1] } });
    assert.deepEqual(s.show({}), { signs: 0, sticks: 0 });
    s.scene.traverse(o => { if (o.isMesh && o.visible) for (let p = o.parent; p; p = p.parent) if (!p.visible) return; else if (p === s.scene) assert.fail('left behind: ' + o.geometry.type); });
});

test('the coconut that would be hit has a ring, a fallen one lies on the ground', () => {
    const s = stage();
    // One ring closes round the nut that was hit once, one marks the aim.
    assert.equal(s.show({ field: coconuts() }).signs, 2);
    const aimed = s.show({ field: coconuts({ pull: [.2, -.5, .1, .6] }) });
    assert.equal(aimed.signs, 2 + 16);
    assert.ok(aimed.sticks > 6, 'the sling');
    sound(s.scene);
    const nuts = s.scene.children.flatMap(o => o.children).find(o => o.isInstancedMesh && o.count === 5), m = new T.Matrix4(), at = new T.Vector3();
    nuts.getMatrixAt(0, m); assert.ok(at.setFromMatrixPosition(m).y > 4);
    nuts.getMatrixAt(2, m); assert.ok(at.setFromMatrixPosition(m).y < .3);
    s.show({ field: coconuts({ stone: [.2, -.5, .5] }) });
    sound(s.scene);
});

test('the rod bends, the float dips and the "!" stands over a bite only', () => {
    const s = stage(), wait = s.show({ field: rod(1) });
    assert.equal(wait.signs, 0);
    assert.ok(wait.sticks > 20 && wait.sticks < 60);
    sound(s.scene);
    assert.equal(s.show({ field: rod(2, { bob: [10, 5, 1, 1] }) }).signs, 1);
    // Hauled in, the fish ends at his feet.
    const shoal = s.scene.children.flatMap(o => o.children).filter(o => o.isInstancedMesh)[1], m = new T.Matrix4(), at = new T.Vector3();
    const away = reeled => { s.show({ field: rod(3, { line: [reeled, .6] }) }); shoal.getMatrixAt(0, m); return at.setFromMatrixPosition(m).distanceTo(s.hero.position); };
    assert.ok(away(0) > away(.5) && away(.5) > away(1));
    sound(s.scene);
});

test('a net is shown where it would fall, flies there and brings the fish', () => {
    const s = stage(), aimed = s.show({ field: net({ net: [10, 6, .5] }) });
    assert.equal(aimed.signs, 13);
    assert.ok(aimed.sticks >= 28);
    for (const cast of [[10, 6, .5, .4, 0, 0], [10, 6, .5, 1.3, 0, 4], [10, 6, .5, 2.4, .8, 6]]) {
        s.show({ field: net({ cast }) });
        sound(s.scene);
    }
});

test('the bow, the arrow and the blow of a fight', () => {
    const s = stage(), beast = [12, 10, 1.3, 0, 0, 1];
    assert.equal(s.show({ fight: { beasts: [beast] } }).signs, 0);
    assert.equal(s.show({ fight: { beasts: [[12, 10, 1.3, .6, 0, .5]] } }).signs, 3, 'ring, "!" and strength');
    const drawn = s.show({ fight: { beasts: [], draw: [12, 10, 1.3, .3, 1] } });
    assert.equal(drawn.signs, 1);
    assert.ok(drawn.sticks > 12);
    sound(s.scene);
    const flying = t => { s.show({ fight: { beasts: [], arrow: [10, 10, 14, 10, t, 1] } }); return s.scene.children.find(o => o.isMesh && o.visible && o.material.vertexColors).position.clone(); };
    const early = flying(.2), late = flying(.9);
    assert.ok(late.x > early.x + 2 * TILE);
    assert.ok(flying(1).y < .2, 'it sticks in the ground');
    for (const weapon of [96, 5, 77, 76, -1]) for (const swing of [0, .3, .9]) { s.show({ fight: { beasts: [], swing, weapon } }); sound(s.scene); }
});

test('there is room for the busiest moment, and more than that is left out', () => {
    const s = stage();
    s.show({ fight: { beasts: Array.from({ length: 60 }, (_, i) => [i, 9, 1, .5, .5, .5]) } });
    assert.equal(s.kit.mark.mesh.geometry.instanceCount, 72);
    const a = new T.Vector3(), b = new T.Vector3(1, 0, 0);
    for (let i = 0; i < 300; i++) s.kit.strand.add(a, b, .1, 0xffffff);
    s.kit.strand.add(a, a, .1, 0xffffff);
    s.kit.strand.flush();
    assert.equal(s.kit.strand.mesh.count, 170);
});

test('the arms take a pose and give it back', () => {
    const s = stage(), arm = s.hero.getObjectByName('ArmL'), rest = arm.quaternion.clone(), poser = s.kit.arms;
    const walk = () => { arm.quaternion.copy(rest); };
    for (let i = 0; i < 60; i++) { walk(); poser.update(.05, 'draw', .5); }
    assert.ok(poser.weight > .99);
    // Turned up to the crown, the hand is above the shoulder.
    assert.ok(poser.left.y > 1.5, 'left ' + poser.left.y);
    for (let i = 0; i < 60; i++) { walk(); poser.update(.05, null); }
    assert.equal(poser.weight, 0);
    walk(); poser.update(.05, null);
    assert.ok(arm.quaternion.angleTo(rest) < 1e-6);
});

// As Palm.behind and `crown` in world.js have it: he stands up to three and a half tiles
// from the trunk, and the crown leans away from it.
test('the whole crown is on an upright screen from wherever he throws', async () => {
    const { PerspectiveCamera, Vector3 } = await import('three');
    const { fitBoth, followCamera } = await import('./follow.js');
    const NUTS = 1.3;
    let cut = 0;
    for (const aspect of [.42, .46, .56, .75, 1.78, 2.17]) for (let r = 0; r < 1; r += .13) for (const seed of [-.5, 0, .5]) for (let way = 0; way < 6.28; way += .4) for (const away of [.6, 1.2, 2.2, 3.5]) for (const lift of [.06, .8, 1.7]) {
        const angle = r * 2 * Math.PI, scale = .74 + .28 * r, dx = (1.48 + 3.2 * seed) * scale, dz = (.166 + 1.2 * seed) * scale;
        const crown = new Vector3(dx * Math.cos(angle) + dz * Math.sin(angle), .4 + (5.02 + 2.1 * seed) * scale, dz * Math.cos(angle) - dx * Math.sin(angle));
        const feet = new Vector3(Math.sin(way) * away * TILE, .4, Math.cos(way) * away * TILE);
        let x = (feet.x - crown.x) / TILE, z = (feet.z - crown.z) / TILE;
        const off = Math.hypot(x, z), trunk = Math.max(.01, away), near = Math.max(0, 1 - off / 1.2);
        x += feet.x / TILE / trunk * near * 1.5; z += feet.z / TILE / trunk * near * 1.5;
        const yaw = Math.atan2(x, z) - Math.min(.42, .7 / Math.max(.6, off)), camera = new PerspectiveCamera(40, aspect, .1, 300);
        followCamera(camera, feet, yaw, 1, 15, lift, .8, true);
        const free = crown.clone().project(camera).x;
        fitBoth(camera, feet, crown.clone().setY(crown.y + 1.1), 1);
        const right = new Vector3(Math.cos(yaw), 0, -Math.sin(yaw));
        for (const side of [-1, 1]) {
            const nut = crown.clone().addScaledVector(right, side * NUTS).project(camera), foot = feet.clone().addScaledVector(right, side * .9).project(camera);
            assert.ok(Math.abs(nut.x) <= 1 && nut.y < .8 && nut.y > -.9, `coconut ${nut.x} ${nut.y}: ${[aspect, r, seed, way, away, lift]}`);
            assert.ok(Math.abs(foot.x) <= 1, `Robinson ${foot.x}: ${[aspect, r, seed, way, away, lift]}`);
        }
        cut += Math.abs(free) > .8;
    }
    assert.ok(cut > 0, 'he throws from places where it takes this');
});

test('the crown he throws at and his feet are on the screen together', async () => {
    const { PerspectiveCamera, Vector3 } = await import('three');
    const { FOOT, TOP, fitBoth, followCamera } = await import('./follow.js');
    const feet = new Vector3(30, .4, 50);
    for (const aspect of [.46, 1.78, 2.17]) for (const away of [.3, 2, 5, 9]) for (const high of [4, 6.5, 9]) {
        const camera = new PerspectiveCamera(40, aspect, .1, 300), yaw = .7;
        followCamera(camera, feet, yaw, 1, 15, .06, .8, true);
        const crown = new Vector3(feet.x - Math.sin(yaw) * away, feet.y + high, feet.z - Math.cos(yaw) * away);
        fitBoth(camera, feet, crown, 1);
        const top = crown.clone().project(camera).y, foot = feet.clone().project(camera).y;
        assert.ok(Math.abs(foot - FOOT) < .01, `feet ${foot}`);
        assert.ok(top <= TOP + .01 && top > foot, `crown ${top} at ${aspect} ${away} ${high}`);
    }
});
