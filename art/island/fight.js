import * as T from 'three';
import { mergeGeometries } from 'three/addons/utils/BufferGeometryUtils.js';
import { TILE } from './landscape.js';
import { RING, SIGHT, ALERT, BAR } from './marks.js';
import { heldTools, part } from './held-tools.js';
import { bend } from './strands.js';

// The bow, its arrows, the signs over the animals and the blows of a fight.
// Combat.java decides, SceneFrame.java tells, this draws.
const V = (x = 0, y = 0, z = 0) => new T.Vector3(x, y, z);
// Along +z, the point at the origin.
function arrowShape() {
    const parts = [
        part(new T.CylinderGeometry(.019, .019, .86, 6).rotateX(Math.PI / 2).translate(0, 0, -.50), 0xe2c288),
        part(new T.ConeGeometry(.052, .16, 5).rotateX(Math.PI / 2).translate(0, 0, -.065), 0xaeb6b2),
    ];
    for (let i = 0; i < 3; i++) parts.push(part(new T.PlaneGeometry(.075, .20).rotateX(Math.PI / 2).translate(.05, 0, -.82).rotateZ(i * 2.094), 0xc8482f));
    return mergeGeometries(parts);
}
const inHand = { 96: 'machete', 5: 'axe', 76: 'knife', 77: 'hammer' };

export function fights(scene, kit) {
    const { mark, strand, arms, hero } = kit, matte = new T.MeshLambertMaterial({ name: 'fading', vertexColors: true, side: T.DoubleSide, transparent: true });
    const arrow = new T.Mesh(arrowShape(), matte), tools = heldTools(scene);
    // The way of the blade, fading out behind it.
    const sweep = new T.RingGeometry(.66, 1.42, 24, 1, 0, 1.25), fade = new Float32Array(sweep.attributes.position.count * 4);
    for (let i = 0; i < fade.length / 4; i++) fade.set([1, .97, .87, (1 - i % 25 / 24) ** 1.6 * (i < 25 ? .1 : 1)], i * 4);
    sweep.setAttribute('color', new T.BufferAttribute(fade, 4));
    const trace = new T.Mesh(sweep, new T.MeshBasicMaterial({ name: 'flat', vertexColors: true, transparent: true, depthWrite: false, side: T.DoubleSide }));
    for (const mesh of [arrow, trace]) {
        mesh.frustumCulled = false;
        mesh.visible = false;
        scene.add(mesh);
    }
    trace.renderOrder = 7;
    // The ones that went wide stand in the ground until he finds them (Combat.java).
    const lost = new T.InstancedMesh(arrow.geometry, new T.MeshLambertMaterial({ vertexColors: true, side: T.DoubleSide }), 6), matrix = new T.Matrix4(), turn = new T.Quaternion(), big = V(1.35, 1.35, 1.35);
    lost.frustumCulled = false;
    lost.count = 0;
    scene.add(lost);
    const from = V(), to = V(), hold = V(), way = V(), side = V(), a = V(), b = V(), k = V(), up = V(), Z = V(0, 0, 1);
    let world;
    const ground = (x, z) => Math.max(0, world.height(x, z));

    function pointing(position, direction) {
        arrow.position.copy(position);
        arrow.quaternion.setFromUnitVectors(Z, way.copy(direction).normalize());
    }
    // The bow stands upright in the stretched hand, its string goes back to the other one.
    function bow([x, z, size, ring, strain, unaware]) {
        to.set(x * TILE, ground(x, z) + Math.min(1.1, .34 * size * TILE * .5), z * TILE);
        hold.copy(arms.left);
        way.subVectors(to, hold).normalize();
        side.set(-way.z, 0, way.x).normalize();
        up.crossVectors(side, way).normalize();
        const tall = .86 - .07 * strain, back = .10 + .13 * strain;
        const tipOf = (sign, out) => out.copy(hold).addScaledVector(up, sign * tall).addScaledVector(way, -back);
        const notch = b.copy(hold).addScaledVector(way, -back - .42 * strain);
        for (const sign of [-1, 1]) {
            tipOf(sign, a);
            k.copy(hold).addScaledVector(up, sign * tall * .62).addScaledVector(way, .12);
            const end = a.clone(), knee = k.clone();
            strand.curve((t, out) => bend(hold, knee, end, t, out), 7, t => .034 - .017 * t, 0xa06a3a);
            strand.add(end, notch, .007, 0xf1e7c8);
        }
        strand.add(a.copy(hold).addScaledVector(up, -.09), k.copy(hold).addScaledVector(up, .09), .041, 0x5a3820);
        arrow.visible = true;
        matte.opacity = 1;
        arrow.scale.setScalar(1);
        pointing(a.copy(notch).addScaledVector(way, .92), k.copy(way));
        mark.add(SIGHT, to, .34 + ring * TILE * .5, unaware ? 0xa6e07a : strain >= 1 ? 0xffd27a : 0xfff3cf, strain);
    }
    function shot([x0, z0, x1, z1, t, alpha]) {
        from.set(x0 * TILE, ground(x0, z0) + 1.55, z0 * TILE);
        to.set(x1 * TILE, ground(x1, z1) + (alpha < 1 || t >= 1 ? .05 : .45), z1 * TILE);
        const rise = .05 * from.distanceTo(to);
        a.lerpVectors(from, to, t);
        a.y += 4 * rise * t * (1 - t);
        k.subVectors(to, from);
        k.y += 4 * rise * (1 - 2 * t);
        // One that stays in the ground stands steeper.
        if (t >= 1) k.y -= .9 * Math.hypot(k.x, k.z);
        arrow.visible = true;
        matte.opacity = alpha;
        arrow.scale.setScalar(1.35);
        pointing(a, k.clone());
        // A streak behind it, so that the eye can follow.
        if (t < 1) strand.add(way.copy(a).addScaledVector(k.normalize(), -1.2), b.copy(way).addScaledVector(k, -2.2), .021, 0xffffff);
    }
    function blow(t, item) {
        // Turned forward in the fist.
        tools.show(inHand[item] ?? 'machete', arms, -.55);
        // As fast as the arm (arms.js).
        const swing = T.MathUtils.smoothstep(t, .02, .42), gone = T.MathUtils.smoothstep(t, .35, .75);
        trace.visible = swing > 0 && gone < 1;
        trace.position.copy(hero.position).setY(hero.position.y + 1.35);
        trace.rotation.set(0, hero.rotation.y - Math.PI / 2, 0, 'YXZ');
        trace.rotateX(-.35);
        trace.rotateZ(1.45 - 1.65 * swing);
        trace.material.opacity = .85 * Math.min(1, swing * 3) * (1 - gone);
    }

    return {
        pose: fight => fight.draw ? 'draw' : fight.swing !== undefined ? 'blow' : null,
        update(fight, map) {
            arrow.visible = trace.visible = false;
            tools.hide();
            lost.count = 0;
            lost.visible = false;
            if (!fight) return;
            world = map;
            for (const [x, z, x0, z0] of fight.lost ?? []) {
                turn.setFromUnitVectors(Z, k.set(x - x0, -1.15 * Math.hypot(x - x0, z - z0), z - z0).normalize());
                lost.setMatrixAt(lost.count++, matrix.compose(a.set(x * TILE, ground(x, z) + .05, z * TILE), turn, big));
            }
            lost.visible = lost.count > 0;
            lost.instanceMatrix.needsUpdate = true;
            for (const [x, z, size, windup, flash, left] of fight.beasts) {
                const y = ground(x, z), high = size * TILE * .5;
                if (windup > 0) {
                    mark.add(RING, a.set(x * TILE, y + .35 * high, z * TILE), .55 + .55 * (1 - windup), 0xff5a32, 1, .4 + .6 * windup);
                    mark.add(ALERT, a.setY(y + high + .75), .42 + .16 * windup, 0xffe08a);
                }
                if (flash > 0) mark.add(RING, a.set(x * TILE, y + .4 * high, z * TILE), .5 + .5 * (1 - flash), 0xffffff, 1, flash);
                if (left < 1) mark.add(BAR, a.set(x * TILE, y + high + .28, z * TILE), .42, 0xf0705a, left);
            }
            if (fight.draw) bow(fight.draw);
            else if (fight.arrow) shot(fight.arrow);
            if (fight.swing !== undefined) blow(fight.swing, fight.weapon);
        },
    };
}
