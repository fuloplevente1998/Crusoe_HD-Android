import * as T from 'three';
import { beak, gaze } from './beasts.js';
import { ball, limb, skin } from './organic.js';
import { Sculpt, mix, smooth, tone } from './sculpt.js';

// The parrot that can be tamed: the green one of beasts.js, on bones, so that he
// can fold and beat his wings, preen and look around. Forward is +z, his feet
// hold the point 0. He carries both a pair of folded wings and a pair of spread
// ones; the pair that is not in use has no size.
const { sin, cos, PI, min, max, abs, hypot, atan2 } = Math, TAU = 2 * PI;
const { damp, clamp, smoothstep, lerp } = T.MathUtils;
const step = (x, a, b) => { const t = max(0, min(1, (x - a) / (b - a))); return t * t * (3 - 2 * t); };
const GREEN = 0x23ad48, GOLD = 0xf9c31e, WING = 0x1fa04a, BLUE = 0x1f74d2, RED = 0xe8412a, LEG = 0x8c8079, FACE = 0xfbe9cd;
export const SIZE = .66;

// [name, parent, place in the pose he is modelled in]
const joints = [['body', null, [0, .20, 0]], ['head', 'body', [0, .40, .10]], ['jaw', 'head', [0, .505, .255]], ['tail', 'body', [0, .29, -.22]], ['legs', 'body', [0, .20, 0]],
    ['foldR', 'body', [.12, .38, .10]], ['foldL', 'body', [-.12, .38, .10]], ['wingR', 'body', [.09, .41, .06]], ['wingL', 'body', [-.09, .41, .06]],
    ['tipR', 'wingR', [.42, .41, .08]], ['tipL', 'wingL', [-.42, .41, .08]]];
const number = Object.fromEntries(joints.map(([name], i) => [name, i]));

let shape;
function parrotShape() {
    if (shape) return shape;
    const s = new Sculpt(17), bones = [], shares = [];
    // Everything drawn here hangs on one bone, or on two: holds(x, y, z) is the share of the second.
    const on = (first, draw, second = first, holds = () => 0) => {
        const from = s.position.length / 3;
        draw();
        for (let i = from; i < s.position.length / 3; i++) {
            const share = holds(s.position[3 * i], s.position[3 * i + 1], s.position[3 * i + 2]);
            bones.push(number[first], number[second], 0, 0);
            shares.push(1 - share, share, 0, 0);
        }
    };
    const h = .29, top = .53, hz = .175;
    const neck = (x, y, z) => step((y - .40) * .8 + (z - .02) * .75, .05, .19);
    on('body', () => skin(s, [
        ball([0, h + .025, -.015], [.158, .160, .245]), ball([0, h + .010, .110], [.138, .155, .135], .08), limb([0, h + .020, -.16], [0, h - .010, -.340], .095, .036, .08),
        limb([0, h + .060, .130], [0, top - .060, hz - .02], .130, .112, .10), ball([0, top, hz], [.118, .114, .128], .07), limb([.070, h - .040, .015], [.074, h - .13, 0], .062, .030, .06),
    ], (x, y, z, n) => {
        const a = z - hz, b = y - top;
        if (b > .036 && a > .030 && abs(x) < .085) return RED;
        if (a > -.005 && b > -.075 && abs(x) > .025 && b < .060) return FACE;
        if (a > -.040 && b > -.115 && b < .02) return RED;
        // A yellow nape, which shows him from behind against the leaves.
        if (a < -.03 && y > .40 && z > -.02) return mix(GREEN, 0xffd23a, step(b, -.10, .0) * step(-a, .03, .07));
        return mix(GREEN, GOLD, max(step(z - (y - h) * .1, -.05, .06) * step(n.z, -.5, .1), step(-n.y, .1, .5)) * step(.01 - b, .08, .13));
    }, 'fur', .032), 'head', neck);
    on('head', () => {
        beak(s, top - .012, hz + .085, [[0, .015, .050, .062], [.050, .010, .044, .056], [.092, -.020, .030, .042], [.106, -.070, .012, .020], [.098, -.098, .002, .004]], null, 0x8d8681);
        for (let i = 0; i < 5; i++) s.leaf([(i - 2) * .018, top + .098, hz - .01 - .012 * i], [(i - 2) * .16, .22 + .08 * sin(i * 3), -1], .13 - .012 * abs(i - 2), .028, i % 2 ? 0x3cc25c : GREEN, { droop: -.16, steps: 4, kind: 'fur' });
        gaze(s, [.090, top + .017, hz + .046], .036, 0x5a3216, [.86, .05, .50], { white: 0xffffff });
        for (const e of [-1, 1]) for (let i = 0; i < 3; i++) s.tube([[e * (.108 - .004 * i), top + .000 - i * .022, hz + .030], [e * (.103 - .006 * i), top - .010 - i * .022, hz + .085]], .0035, 0x4a5a3a, 'skin', { sides: 3, steps: 1, cap: false });
    });
    on('jaw', () => beak(s, top - .012, hz + .085, null, [[0, -.030, .038, .035], [.045, -.034, .030, .030], [.066, -.040, .006, .008]], 0x8d8681));
    on('legs', () => { for (const e of [-1, 1]) {
        s.tube([[e * .074, .19, 0], [e * .071, .035, 0]], [.021, .017], t => sin(t * 60) > .6 ? tone(LEG, .75) : LEG, 'leather', { sides: 7, steps: 7 });
        // Two toes in front, two behind, curled round what he sits on.
        for (const a of [-.35, .35, PI - .45, PI + .45]) s.tube([[e * .071, .030, 0], [e * .071 + .050 * sin(a), .026, .052 * cos(a)], [e * .071 + .078 * sin(a), -.012, .088 * cos(a)]], t => .015 * (1 - t) + .005, t => t > .8 ? 0x3a2a20 : LEG, 'leather', { sides: 5, steps: 4 });
    } });
    on('tail', () => { for (let i = 0; i < 9; i++) {
        const k = abs(i - 4), a = (i - 4) * .095, c = [RED, 0xd9362a, BLUE, WING, GREEN][k];
        s.leaf([a * .22, h + .012 - k * .006, -.245], [a, -.16, -1], (.66 - .115 * k), .040, (x, y, z, u, v) => mix(tone(c, u === .5 ? .72 : .95), k < 2 ? mix(c, BLUE, step(v, .45, 1)) : tone(c, 1.2), v), { droop: .04, fold: .25, steps: 5, kind: 'fur', shape: q => min(1, .5 + q) * (1 - q ** 6) ** .5 });
    } });
    for (const [side, e] of [['R', 1], ['L', -1]]) {
        const mirror = draw => () => s.at([0, 0, 0], null, [e, 1, 1], draw);
        on('fold' + side, mirror(w => {
            w.sheet((u, v) => { const a = u * PI, q = sin(PI * min(1, .10 + v * .86)) ** .65; return [.138 + .046 * sin(a) * q - .050 * v * v, h + .060 + .118 * cos(a) * q - .060 * v, .165 - .40 * v]; }, 10, 10, (x, y, z, u, v) => mix(mix(RED, WING, step(v + .3 * u, .12, .34)), WING, v), 'fur');
            const feather = (row, i, l, r, c) => { const t = i / 4; w.leaf([.172 - .012 * t + row * .006, h + .135 - .190 * t - row * .020, .050 - row * .090 + .04 * sin(t * PI)], [-.16, -.16 - .14 * t, -1], l * (1 - .22 * t), r, (x, y, z, u, v) => mix(tone(c, u === .5 ? .70 : .95), tone(c, 1.22), v * .7), { droop: .05, fold: -.35, steps: 4, twist: 1.25, kind: 'fur', shape: q => min(1, .55 + q * 2) * (1 - q ** 5) ** .5 }); };
            for (let i = 0; i < 5; i++) feather(0, i, .20, .042, RED);
            for (let i = 0; i < 5; i++) feather(1, i, .25, .042, WING);
            for (let i = 0; i < 5; i++) feather(2, i, .34, .038, BLUE);
        }));
        const outer = x => step(abs(x), .37, .47);
        on('wing' + side, mirror(w => {
            const blade = (base, turn, l, r, c, d, y = 0) => w.leaf([base[0], base[1] + y, base[2]], [sin(turn), -.02, -cos(turn)], l, r, (x, q, z, u, v) => mix(tone(c, u === .5 ? .74 : .96), d, step(v, .25, 1)), { droop: .02, fold: .22, steps: 4, kind: 'fur', shape: q => min(1, .55 + q * 1.8) * (1 - q ** 5) ** .5 });
            // The arm, with the leading edge of the wing.
            w.tube(smooth([[.06, .405, .04], [.24, .425, .125], [.42, .420, .105], [.60, .412, .055], [.70, .408, .010]], 9), t => .038 - .026 * t, t => mix(RED, GREEN, step(t, .10, .42)), 'fur', { sides: 6, steps: 9, flat: 1 });
            w.sheet((u, v) => [.06 + .60 * u, .408 + .030 * sin(PI * min(1, v * 1.1)) * (1 - .6 * u), .10 + .03 * sin(u * PI) - .06 * u - (.20 - .08 * u) * v], 8, 4, (x, y, z, u, v) => mix(mix(RED, GREEN, step(u + .4 * v, .14, .46)), WING, v * .7), 'fur');
            for (let i = 0; i < 7; i++) { const t = i / 6; blade([.10 + .34 * t, .400, .02 - .02 * t], .05 + .22 * t, .33 + .02 * sin(t * PI), .046, WING, tone(BLUE, .95)); }
            for (let i = 0; i < 8; i++) { const t = i / 7; blade([.46 + .22 * t, .402 - .002 * i, .015 - .03 * t], .30 + 1.02 * t, .34 + .10 * sin(.5 + t * 2.1), .036, BLUE, mix(BLUE, 0x123a7a, .55)); }
            for (let i = 0; i < 10; i++) { const t = i / 9; blade([.09 + .52 * t, .408, .035 - .02 * t], .05 + .75 * t * t, .20, .042, t < .7 ? GREEN : WING, mix(GREEN, 0x2c9ac0, .35 + .4 * t), .012); }
            for (let i = 0; i < 7; i++) { const t = i / 6; blade([.09 + .46 * t, .412, .065], .05 + .5 * t * t, .125, .036, t < .35 ? RED : GOLD, t < .35 ? 0xf5a23a : GREEN, .022); }
        }), 'tip' + side, outer);
    }
    shape = s.geometry();
    shape.setAttribute('skinIndex', new T.Uint16BufferAttribute(bones, 4));
    shape.setAttribute('skinWeight', new T.Float32BufferAttribute(shares, 4));
    return shape;
}

// One bird. The fields are his pose; `pose` moves the bones there.
export function parrotBird(world) {
    const mesh = new T.SkinnedMesh(parrotShape(), world.coat?.get(world.stillMat, 'parrot') ?? world.weathered), bone = {};
    for (const [name, parent, [x, y, z]] of joints) {
        const b = bone[name] = new T.Bone(), from = joints.find(j => j[0] === parent)?.[2] ?? [0, 0, 0];
        b.position.set(x - from[0], y - from[1], z - from[2]);
        b.userData.rest = b.position.clone();
        (bone[parent] ?? mesh).add(b);
    }
    mesh.updateMatrixWorld(true);
    mesh.bind(new T.Skeleton(joints.map(([name]) => bone[name])));
    mesh.boundingSphere = new T.Sphere(new T.Vector3(0, .35, 0), 1.3);
    mesh.scale.setScalar(SIZE);
    mesh.castShadow = mesh.receiveShadow = true;
    const at = {
        mesh, bone,
        // Upright on his perch or level in the air; wings spread; beat; head; a call; feathers ruffled.
        rise: .62, roll: 0, open: 0, beat: 0, strength: 1, glide: 0, yaw: 0, nod: 0, tilt: 0, call: 0, fluff: 0, fan: 0, twist: 0,
        pose() {
            const { open, strength, glide, rise } = at, air = smoothstep(open, .15, .9);
            bone.body.rotation.set(-rise, at.twist, at.roll);
            bone.body.scale.set(1 + .10 * at.fluff, 1 + .05 * at.fluff, 1 + .03 * at.fluff);
            // In the air the neck is stretched and the feet are drawn in.
            bone.head.position.copy(bone.head.userData.rest);
            bone.head.position.y -= .055 * air;
            bone.head.position.z += .075 * air;
            bone.head.rotation.set(rise * .96 + at.nod, at.yaw, at.tilt, 'YXZ');
            bone.head.rotation.order = 'XYZ';
            bone.jaw.rotation.x = .55 * at.call;
            bone.jaw.position.copy(bone.jaw.userData.rest);
            bone.tail.rotation.set(.10 * sin(at.beat) * air * strength - .22 * (1 - air), 0, 0);
            bone.tail.scale.set(1 + 1.1 * at.fan, 1, 1);
            const tuck = smoothstep(open, .55, 1);
            bone.legs.rotation.set(lerp(rise, 1.35, tuck), -at.twist * (1 - tuck), 0);
            bone.legs.scale.setScalar(1 - .3 * tuck);
            const folded = 1 - smoothstep(open, .10, .34), spread = smoothstep(open, .08, .85);
            const up = sin(at.beat), late = sin(at.beat - 1.0), lift = lerp(.10 + .72 * up * strength, .16, glide), bend = lerp(-.08 + .52 * late * strength, .06, glide);
            const sweep = .20 * max(0, cos(at.beat)) * strength * (1 - glide);
            for (const [side, e] of [['R', 1], ['L', -1]]) {
                bone['fold' + side].scale.setScalar(max(.001, folded));
                const wing = bone['wing' + side], tip = bone['tip' + side], size = open > .08 ? lerp(.42, 1, spread) : .001;
                wing.scale.set(size, max(.001, size), size);
                wing.rotation.set(0, e * (lerp(1.25, .02, spread) + sweep), e * lerp(-.25, lift, spread), 'ZYX');
                tip.rotation.set(0, e * (lerp(.9, .05, spread) + .5 * sweep), e * bend * spread, 'ZYX');
            }
        },
    };
    return at;
}

// What he does on a perch, one small thing after the other. `watch` is where he
// would like to look, as an angle from straight ahead (or null).
export function perching(bird, seed = 1) {
    let random = seed * 77.7 % 1, left = 1, act = 'rest', t = 0, side = 1, yaw = 0, nod = 0, tilt = 0;
    const chance = () => (random = (random * 9301 + .49297) % 1);
    return (dt, seconds, watch = null, wary = 0) => {
        t += dt;
        if ((left -= dt) < 0) {
            const dice = chance();
            side = chance() < .5 ? -1 : 1;
            t = 0;
            act = wary > .5 && dice < .5 ? 'look' : dice < .40 ? 'look' : dice < .56 ? 'cock' : dice < .76 ? 'preen' : dice < .86 ? 'ruffle' : dice < .93 ? 'stretch' : 'bob';
            left = { look: .8 + 2 * chance(), cock: 1.1 + chance(), preen: 2.6 + 1.6 * chance(), ruffle: 1.1, stretch: 1.9, bob: 1.6 }[act];
            const open = watch !== null && chance() < .6;
            yaw = act === 'look' ? (open ? clamp(watch, -1.35, 1.35) : side * (.25 + 1.0 * chance())) : act === 'cock' ? clamp(watch ?? side * .5, -1.2, 1.2) : 0;
            nod = act === 'look' ? .25 * (chance() - .4) : 0;
            tilt = act === 'cock' ? side * .55 : 0;
        }
        let toYaw = yaw, toNod = nod, toTilt = tilt, fluff = 0, open = 0, twist = 0, roll = 0;
        if (act === 'preen') {
            // Bill down into the feathers of the shoulder, nibbling.
            const deep = smoothstep(t, .1, .6) * smoothstep(left, 0, .4);
            toYaw = side * 1.75 * deep; toNod = (.62 + .10 * sin(t * 17)) * deep; toTilt = -side * .35 * deep; fluff = .5 * deep; twist = side * .12 * deep;
        } else if (act === 'ruffle') { fluff = sin(PI * min(1, t / 1.1)); roll = .16 * fluff * sin(t * 42); toTilt = .25 * fluff * sin(t * 42 + 1); }
        else if (act === 'stretch') open = .30 * sin(PI * min(1, t / 1.9));
        else if (act === 'bob') toNod = .38 * sin(t * 11);
        // Birds turn their heads at a jerk and hold them still in between.
        const quick = act === 'preen' ? 9 : 16;
        bird.yaw = damp(bird.yaw, toYaw, quick, dt);
        bird.nod = damp(bird.nod, toNod, quick, dt);
        bird.tilt = damp(bird.tilt, toTilt, quick, dt);
        bird.fluff = damp(bird.fluff, fluff + .10 + .06 * sin(seconds * 2.1), 10, dt);
        bird.twist = damp(bird.twist, twist, 6, dt);
        bird.roll = roll;
        bird.call = damp(bird.call, 0, 12, dt);
        bird.fan = damp(bird.fan, act === 'stretch' ? .5 : 0, 8, dt);
        bird.glide = 1;
        return open + .16 * wary;
    };
}

// The tame one. He lives on the left shoulder; now and then he takes a turn round
// Robinson, flies beside him on a run, and rises over his head when something is near.
const chestUp = new T.Vector3(), seat = new T.Vector3(), aim = new T.Vector3(), way = new T.Vector3(), speed = new T.Vector3(), from = new T.Vector3(), turn = new T.Quaternion();
const nearest = angle => atan2(sin(angle), cos(angle));
export function companion(world, hero) {
    const bird = parrotBird(world), { mesh } = bird, sit = perching(bird, 3.1), shoulder = hero.getObjectByName('ArmR'), chest = hero.getObjectByName('Chest');
    // Where he is, from Robinson's feet. That survives a jump of the map.
    const rel = new T.Vector3(), flight = new T.Vector3(), before = new T.Vector3(), carried = new T.Vector3(), stamp = { x: NaN };
    let mode = 'sit', wait = 9, clock = 0, spin = 0, turnWay = 1, landing = 1, heading = 0, run = 0, seconds = 0, height = 0, side = 1, drive = 1;
    function seatAt() {
        shoulder.updateWorldMatrix(true, false);
        seat.setFromMatrixPosition(shoulder.matrixWorld);
        chestUp.set(0, 1, 0).applyQuaternion(chest.getWorldQuaternion(turn));
        seat.addScaledVector(chestUp, SEAT[1]);
        aim.setFromMatrixPosition(chest.matrixWorld);
        way.subVectors(aim, seat).setY(0).normalize();
        return seat.addScaledVector(way, SEAT[0]).sub(hero.position);
    }
    const fly = next => { if (mode === 'sit') { flight.set(seat.x * 3, 1.4, seat.z * 3); landing = 0; } mode = next; clock = 0; };
    return {
        mesh, get mode() { return mode; },
        update(dt, { alarmed, angle = 0, yaw, moving, still, afloat }) {
            seconds += dt;
            clock += dt;
            run = moving ? run + dt : 0;
            const { x, z } = hero.position;
            if (dt > 0 && hypot(x - stamp.x, z - stamp.z) < 2.6) carried.set((x - stamp.x) / dt, 0, (z - stamp.z) / dt); else carried.set(0, 0, 0);
            stamp.x = x; stamp.z = z;
            const turned = hero.rotation.y;
            // What now?
            if (still) { if (mode !== 'sit') mode = 'home'; }
            else if (alarmed) { if (mode !== 'alarm') fly('alarm'); }
            else if (mode === 'alarm') { mode = 'home'; clock = 0; wait = 8; }
            else if (mode === 'sit' && !afloat && (wait -= dt) < 0) {
                spin = turned + PI / 2 + PI; turnWay = sin(seconds * 7.7) > 0 ? 1 : -1;
                // On the side of the picture where he sits already.
                side = seat.x * cos(yaw) - seat.z * sin(yaw) < 0 ? -1 : 1;
                fly(run > 1.2 ? 'beside' : 'round');
                wait = 14 + 16 * abs(sin(seconds * 3.3));
            } else if (mode === 'round' && (clock > 7.5 || run > 2.5)) { mode = run > 2.5 ? 'beside' : 'home'; clock = 0; }
            else if (mode === 'beside' && (clock > 8 || !moving && clock > 2.2)) { mode = 'home'; clock = 0; }

            seatAt();
            // Away from the camera, and to the right of the picture: he never comes between the two.
            const ax = -sin(yaw), az = -cos(yaw), rx = cos(yaw), rz = -sin(yaw);
            let level = .16, face = null, open = 0, busy = 1;
            if (mode === 'sit') {
                rel.copy(seat);
                flight.set(0, 0, 0);
                landing = min(1, landing + dt * 3);
                // He leans and half opens his wings to keep his balance on a run.
                const rough = clamp(hypot(carried.x, carried.z) / 7, 0, 1);
                open = max(sit(dt, seconds), (alarmed ? .34 : 0) + .24 * rough * max(0, sin(seconds * 1.9)) ** 6);
                heading += nearest(turned + .20 - heading) * (1 - Math.exp(-dt * 12));
                level = .62 - .14 * rough;
                bird.roll -= .13;
                if (alarmed) { bird.call = .5 + .5 * sin(seconds * 17); bird.yaw = clamp(nearest(atan2(cos(angle), sin(angle)) - heading), -1.6, 1.6); }
            } else {
                const round = hypot(rel.x, rel.z), out = max(.01, hypot(seat.x, seat.z));
                if (mode === 'home') {
                    // Down beside the brim of the hat, then in to the shoulder.
                    const above = rel.y > seat.y + .5;
                    if (above) aim.set(seat.x / out * 1.05, round < .78 ? BRIM + .15 : seat.y + .3, seat.z / out * 1.05);
                    else aim.copy(seat).setY(seat.y + .10 * min(1, hypot(rel.x - seat.x, rel.z - seat.z) * 2.2));
                }
                else if (mode === 'round') {
                    // A ring round a point behind Robinson as the camera sees him: never between the two.
                    spin += turnWay * dt * 1.75;
                    aim.set(1.75 * cos(spin) + 1.05 * ax, 2.75 + .35 * sin(clock * 1.3), 1.75 * sin(spin) + 1.05 * az);
                } else if (mode === 'beside') {
                    const wide = 1.35 + .20 * sin(clock * 1.1);
                    aim.set(side * wide * rx + .55 * ax, 2.05 + .22 * sin(clock * 1.7), side * wide * rz + .55 * az);
                } else {
                    // Over his head, darting at what comes.
                    const dart = .30 + .42 * max(0, sin(clock * 3.1)) ** 2;
                    aim.set(cos(angle) * dart + .25 * ax, 2.76 + .08 * sin(clock * 2.3) - .16 * (dart - .3), sin(angle) * dart + .25 * az);
                    face = atan2(cos(angle), sin(angle));
                }
                // Up beside the hat as well, not through it.
                if (mode === 'alarm' && rel.y < BRIM) { const r = max(.01, round); aim.x = rel.x / r * .95; aim.z = rel.z / r * .95; }
                // Drawn toward that point, and never faster than a bird turns.
                const pull = mode === 'alarm' ? 34 : mode === 'home' ? 26 : 13, drag = 2 * Math.sqrt(pull) * .88;
                way.subVectors(aim, rel);
                speed.copy(way).multiplyScalar(pull).addScaledVector(flight, -drag).clampLength(0, 30);
                flight.addScaledVector(speed, dt).clampLength(0, 9);
                rel.addScaledVector(flight, dt);
                if (mode === 'home' && way.length() < .16 && clock > .3) { mode = 'sit'; landing = 0; from.copy(rel); }
                before.copy(flight).add(carried);
                const pace = hypot(before.x, before.z);
                face ??= mode === 'home' && way.length() < .6 ? turned : pace > .5 ? atan2(before.x, before.z) : heading;
                const bend = nearest(face - heading);
                heading += bend * (1 - Math.exp(-dt * (mode === 'alarm' ? 9 : 5.5)));
                bird.roll = damp(bird.roll, mode === 'alarm' ? .10 * sin(clock * 5) : clamp(-bend * .75, -.6, .6), 6, dt);
                level = mode === 'alarm' ? .42 - .30 * max(0, sin(clock * 3.1)) ** 2 : mode === 'home' ? .34 + .4 * smoothstep(.8 - way.length(), 0, .7) : .10 + clamp(flight.y * .12, -.15, .35);
                open = 1;
                // Level and quick he glides for a moment between the beats.
                const rests = mode === 'round' || mode === 'beside' ? smoothstep(sin(clock * 1.45 + 1), .45, .8) * smoothstep(.9 - abs(flight.y), 0, .5) : 0;
                bird.glide = damp(bird.glide, rests, 8, dt);
                drive = damp(drive, mode === 'alarm' ? 1.25 : clamp(.75 + flight.y * .16, .6, 1.1), 6, dt);
                busy = mode === 'alarm' ? 1.35 : 1;
                bird.strength = drive;
                bird.fluff = damp(bird.fluff, 0, 8, dt);
                bird.twist = damp(bird.twist, 0, 8, dt);
                bird.fan = damp(bird.fan, mode === 'alarm' || mode === 'home' ? 1 : .35, 6, dt);
                bird.yaw = damp(bird.yaw, mode === 'round' ? -turnWay * .5 : 0, 7, dt);
                bird.nod = damp(bird.nod, mode === 'alarm' ? .22 : .04, 7, dt);
                bird.tilt = damp(bird.tilt, 0, 7, dt);
                bird.call = mode === 'alarm' ? max(0, sin(clock * 15)) * (sin(clock * 2.6) > -.3 ? 1 : 0) : 0;
            }
            bird.open = damp(bird.open, open, open > bird.open ? 13 : 9, dt);
            bird.beat += dt * 24 * busy * (1 - .75 * bird.glide);
            bird.rise = damp(bird.rise, level, 8, dt);
            height = bird.open > .5 ? -.035 * sin(bird.beat - .5) * bird.strength * (1 - bird.glide) : 0;
            // The last hand's breadth onto the shoulder.
            const settle = smoothstep(landing, 0, 1);
            if (mode === 'sit' && settle < 1) rel.lerpVectors(from, seat, settle);
            mesh.position.copy(hero.position).add(rel);
            mesh.position.y += height;
            mesh.rotation.y = heading;
            bird.pose();
        },
    };
}
// Outward from the joint of the arm, clear of his hair, and up to the cloth.
const SEAT = [-.125, .055], BRIM = 2.45;
