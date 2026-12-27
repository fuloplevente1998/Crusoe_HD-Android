import * as T from 'three';
import { mergeGeometries } from 'three/addons/utils/BufferGeometryUtils.js';
import { TILE } from './landscape.js';
import { RING, SIGHT, ALERT, BAR } from './marks.js';
import { bend } from './strands.js';

// The bow, its arrows, the signs over the animals and the blows of a fight.
// Combat.java decides, SceneFrame.java tells, this draws.
const V = (x = 0, y = 0, z = 0) => new T.Vector3(x, y, z);
function part(geometry, hex) {
    const g = geometry.index ? geometry.toNonIndexed() : geometry, c = new T.Color(hex), colours = new Float32Array(g.attributes.position.count * 3);
    for (let i = 0; i < colours.length; i += 3) c.toArray(colours, i);
    g.setAttribute('color', new T.BufferAttribute(colours, 3));
    g.deleteAttribute('uv');
    return g;
}
// Along +z, the point at the origin.
function arrowShape() {
    const parts = [
        part(new T.CylinderGeometry(.019, .019, .86, 6).rotateX(Math.PI / 2).translate(0, 0, -.50), 0xe2c288),
        part(new T.ConeGeometry(.052, .16, 5).rotateX(Math.PI / 2).translate(0, 0, -.065), 0xaeb6b2),
    ];
    for (let i = 0; i < 3; i++) parts.push(part(new T.PlaneGeometry(.075, .20).rotateX(Math.PI / 2).translate(.05, 0, -.82).rotateZ(i * 2.094), 0xc8482f));
    return mergeGeometries(parts);
}
// Along +y from the hand.
const blades = {
    machete: () => [part(new T.CylinderGeometry(.026, .030, .20, 8).translate(0, .04, 0), 0x5a3820),
        part(new T.BoxGeometry(.012, .62, .10).translate(0, .44, .012), 0xc3cbc8), part(new T.ConeGeometry(.052, .12, 4).scale(.16, 1, 1).translate(0, .80, .012), 0xc3cbc8)],
    knife: () => [part(new T.CylinderGeometry(.024, .027, .17, 8).translate(0, .03, 0), 0x5a3820),
        part(new T.BoxGeometry(.012, .25, .065).translate(0, .235, .008), 0xc3cbc8), part(new T.ConeGeometry(.034, .10, 4).scale(.2, 1, 1).translate(0, .41, .008), 0xc3cbc8)],
    axe: () => [part(new T.CylinderGeometry(.022, .028, .78, 8).translate(0, .28, 0), 0x8a5a32),
        part(new T.BoxGeometry(.05, .15, .24).translate(0, .60, .07), 0x8f9894), part(new T.BoxGeometry(.018, .20, .06).translate(0, .60, .21), 0xd6dcd8)],
    hammer: () => [part(new T.CylinderGeometry(.022, .026, .58, 8).translate(0, .20, 0), 0x8a5a32),
        part(new T.BoxGeometry(.10, .11, .26).translate(0, .50, 0), 0x8f9894)],
};
const inHand = { 96: 'machete', 5: 'axe', 76: 'knife', 77: 'hammer' };

export function fights(scene, kit) {
    const { mark, strand, arms, hero } = kit, matte = new T.MeshLambertMaterial({ name: 'fading', vertexColors: true, side: T.DoubleSide, transparent: true });
    const arrow = new T.Mesh(arrowShape(), matte), tools = {};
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
    const from = V(), to = V(), hold = V(), way = V(), side = V(), a = V(), b = V(), k = V(), up = V(), Z = V(0, 0, 1), turn = new T.Quaternion();
    let world;
    const ground = (x, z) => Math.max(0, world.height(x, z));

    function pointing(position, direction) {
        arrow.position.copy(position);
        arrow.quaternion.setFromUnitVectors(Z, way.copy(direction).normalize());
    }
    // The bow stands upright in the stretched hand, its string goes back to the other one.
    function bow([x, z, size, ring, strain]) {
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
        mark.add(SIGHT, to, .34 + ring * TILE * .5, strain >= 1 ? 0xffd27a : 0xfff3cf, strain);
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
    function weapon(item) {
        const name = inHand[item] ?? 'machete';
        if (!tools[name]) {
            tools[name] = new T.Mesh(mergeGeometries(blades[name]()), new T.MeshLambertMaterial({ vertexColors: true }));
            tools[name].frustumCulled = false;
            tools[name].castShadow = tools[name].material.userData.free = true;
            scene.add(tools[name]);
        }
        return tools[name];
    }
    function blow(t, item) {
        const tool = weapon(item), forearm = arms.forearm;
        tool.visible = true;
        tool.position.copy(arms.right);
        // It goes on the way of the forearm, turned forward in the fist.
        forearm.getWorldQuaternion(tool.quaternion);
        tool.quaternion.multiply(turn.setFromAxisAngle(a.set(1, 0, 0), -.55));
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
            for (const tool of Object.values(tools)) tool.visible = false;
            if (!fight) return;
            world = map;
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
