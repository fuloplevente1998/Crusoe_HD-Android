import * as T from 'three';
import { turnBone } from './gait.js';
import { stances } from './stances.js';

// What tells a living man from a figure: he breathes, shifts his weight from
// one leg to the other, looks around, looks where he is about to turn, and
// blinks. All of it goes on top of the clips, and gait.js keeps the feet still.
const { damp, clamp, smoothstep, lerp } = T.MathUtils;
const X = new T.Vector3(1, 0, 0), Y = new T.Vector3(0, 1, 0), Z = new T.Vector3(0, 0, 1);

// How far the lids are down, `t` seconds after a blink began: down fast, up slower.
export const blinkAt = t => t < 0 || t > .26 ? 0 : t < .07 ? smoothstep(t, 0, .07) : 1 - smoothstep(t, .1, .26);

// The lids and the irises are a few hundred points of the face. They are moved
// here, so the face needs no shader of its own.
export function eyes(face) {
    const { position } = face.geometry.attributes, { lids, irises } = face.geometry.userData.eyes ?? { lids: [], irises: [] };
    const open = position.array.slice();
    let closed = 0, turned = 0, shut = false;
    return (blink, gaze) => {
        if (Math.abs(blink - closed) < .004 && Math.abs(gaze - turned) < .004) return false;
        closed = blink; turned = gaze;
        const p = position.array, sin = Math.sin(gaze), cos = Math.cos(gaze);
        for (const [i, cx, cz] of irises) {
            const x = open[i] - cx, z = open[i + 2] - cz;
            p[i] = cx + x * cos + z * sin; p[i + 1] = open[i + 1]; p[i + 2] = cz + z * cos - x * sin;
        }
        if (blink || shut) for (const [i, dx, dy, dz, cx, cy, cz] of lids) {
            const x = open[i] - cx, y = open[i + 1] - cy, z = open[i + 2] - cz, a = x + dx * blink, b = y + dy * blink, c = z + dz * blink;
            const k = lerp(Math.hypot(x, y, z), Math.hypot(x + dx, y + dy, z + dz), blink) / Math.hypot(a, b, c);
            p[i] = cx + a * k; p[i + 1] = cy + b * k; p[i + 2] = cz + c * k;
        }
        shut = blink > 0;
        position.needsUpdate = true;
        return true;
    };
}

const nothing = {};
/** `random`: what he does while he stands (stances.js) comes as it likes. */
export function presence(hero, legs, random) {
    const bone = name => hero.getObjectByName(name), hips = bone('Hips'), chest = bone('Chest'), head = bone('Head');
    const arms = [bone('ArmL'), bone('ArmR')], forearms = [bone('ForearmL'), bone('ForearmR')], look = eyes(bone('Face')), idle = stances(hero, legs, random);
    let clock = 0, still = 1, side = 0, wide = 0, blink = -1, nextBlink = 1.7, stare = 0, goal = 0, nextLook = 2.4, lead = 0, last;
    // The same man every time, without looking random.
    let seed = 11;
    const chance = () => (seed = seed * 16807 % 2147483647) / 2147483647;
    // The mixer writes a bone only when its clip moves it. Give back what it
    // left, or every turn made here would add up.
    const kept = [hips, chest, head, ...arms, ...forearms].map(object => ({ object, position: object.position.clone(), quaternion: object.quaternion.clone() }));
    return {
        // Before the clips.
        rest() {
            for (const { object, position, quaternion } of kept) { object.position.copy(position); object.quaternion.copy(quaternion); }
        },
        idle,
        // Between the clips and the legs, which find the ground again. `free`: nothing is asked of him, `about`: stances.js.
        stand(dt, moving, planted, free = true, about = nothing) {
            for (const { object, position, quaternion } of kept) { position.copy(object.position); quaternion.copy(object.quaternion); }
            clock += dt;
            still = damp(still, moving || !planted ? 0 : 1, 5, dt);
            // On one leg for a while, then on the other.
            idle.think(dt, free && !moving && planted, about);
            side = still * idle.side;
            hips.position.x += .034 * side;
            hips.position.y -= .010 * Math.abs(side);
            turnBone(hero, hips, Z, -.050 * side);
            // Walking, the hip of the leg in the air sinks and swings forward.
            if (legs.weight > .01) {
                const beat = 2 * Math.PI * legs.phase, soft = legs.weight * planted;
                hips.position.x += lerp(.034, .026, legs.run) * soft * legs.legs[0].side * Math.sin(beat + .5);
                turnBone(hero, hips, Z, lerp(.050, .040, legs.run) * soft * legs.legs[0].side * Math.sin(beat + .5));
                turnBone(hero, hips, Y, -lerp(.10, .13, legs.run) * soft * legs.legs[0].side * Math.cos(beat));
            }
        },
        // After the legs. `busy` hands leave the head where the game wants it.
        live(dt, busy) {
            const heading = hero.rotation.y, veer = last === undefined || dt <= 0 ? 0 : Math.atan2(Math.sin(heading - last), Math.cos(heading - last)) / dt;
            last = heading;
            const breath = Math.sin(clock * lerp(3.4, 1.55, still));
            turnBone(hero, chest, X, -.014 * breath);
            turnBone(hero, chest, Z, .062 * side);
            for (const [i, arm] of arms.entries()) turnBone(hero, arm, Z, (i ? 1 : -1) * Math.sign(arm.position.x || 1) * .012 * breath);
            if (clock > nextLook) {
                goal = chance() < .4 ? 0 : (chance() - .5) * .9;
                nextLook = clock + 1.6 + 3.2 * chance();
                if (chance() < .5) nextBlink = Math.min(nextBlink, clock + .05);
            }
            const wish = still * (idle.yaw ?? goal);
            wide = damp(wide, busy ? 0 : wish, 3.2, dt);
            lead = damp(lead, busy ? 0 : clamp(veer * .10, -.38, .38), 7, dt);
            const aim = clamp(wide + lead, -.55, .55);
            turnBone(hero, head, Y, aim);
            turnBone(hero, head, Z, -.03 * side);
            idle.pose(dt, legs.weight);
            // The eyes are there first, the head follows.
            stare = damp(stare, clamp((busy ? 0 : wish - wide) * .8 + lead * .5, -.30, .30), 16, dt);
            if (clock > nextBlink) { blink = clock; nextBlink = clock + (chance() < .16 ? .34 : 2.1 + 3.4 * chance()); }
            look(blink < 0 ? 0 : blinkAt(clock - blink), stare);
        },
    };
}
