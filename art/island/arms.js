import * as T from 'three';

// Poses of the two arms over whatever clip is playing. The directions of the
// upper arm and the forearm are in the frame of the chest, which looks along -z;
// `out` points away from the body on either side. The model names its sides from
// the front: L is his right hand.
const poses = {
    // Both hands on the butt of a rod.
    rod: { right: [[.22, -.80, -.55], [-.10, .30, -.95]], left: [[.18, -.62, -.76], [-.34, .26, -.90]] },
    // One arm stretched to the target, the other hand back at the cheek.
    draw: { right: [[.86, -.08, -.30], [-.62, .16, -.72]], left: [[.34, .04, -.94], [.10, .05, -1]] },
    // The net between both hands, ready to be thrown.
    net: { right: [[.52, -.30, -.78], [.06, .52, -.85]], left: [[.52, -.30, -.78], [.06, .52, -.85]] },
    // The arm over his shoulder, and where a blow ends.
    lifted: { right: [[.52, .72, -.28], [.10, .86, .20]] },
    struck: { right: [[.10, -.46, -.88], [-.34, -.34, -.88]] },
};
const { damp, smoothstep } = T.MathUtils;
const Y = new T.Vector3(0, 1, 0), upper = new T.Vector3(), lower = new T.Vector3(), turn = new T.Quaternion(), back = new T.Quaternion();

export function arms(hero) {
    const sides = Object.entries({ right: ['ArmL', 'ForearmL', 1], left: ['ArmR', 'ForearmR', -1] }).map(([side, [arm, forearm, out]]) => {
        const bone = hero.getObjectByName(arm), rest = bone.quaternion.clone();
        return { side, bone, forearm: hero.getObjectByName(forearm), rest, along: Y.clone().applyQuaternion(rest), out, hand: new T.Vector3() };
    });
    let pose = null, weight = 0;
    // Where each hand is led to, as he sees it, and how much.
    const led = sides.map(() => ({ to: new T.Vector3(), weight: 0 }));
    const chest = sides[0].bone.parent, face = new T.Quaternion(), to = new T.Vector3(), pole = new T.Vector3();
    const upperLong = sides[0].forearm.position.length(), lowerLong = .41;
    function reach({ bone, forearm, rest, along, out, hand }, { to: goal, weight }) {
        if (weight < .004) return;
        chest.updateWorldMatrix(true, false);
        chest.getWorldQuaternion(face).invert();
        to.copy(goal).applyMatrix4(hero.matrixWorld).sub(hand.copy(bone.position).applyMatrix4(chest.matrixWorld)).applyQuaternion(face);
        const far = Math.min(Math.max(to.length(), .16), (upperLong + lowerLong) * .995);
        to.normalize();
        // The elbow gives down and outward.
        pole.set(out * .62, -.72, .30).addScaledVector(to, -(out * .62 * to.x - .72 * to.y + .30 * to.z)).normalize();
        const cos = (upperLong * upperLong + far * far - lowerLong * lowerLong) / (2 * upperLong * far);
        upper.copy(to).multiplyScalar(cos).addScaledVector(pole, Math.sqrt(Math.max(0, 1 - cos * cos)));
        lower.copy(to).multiplyScalar(far).addScaledVector(upper, -upperLong).normalize();
        turn.setFromUnitVectors(along, upper).multiply(rest);
        bone.quaternion.slerp(turn, weight);
        lower.applyQuaternion(back.copy(turn).invert());
        forearm.quaternion.slerp(turn.setFromUnitVectors(Y, lower), weight);
        forearm.updateWorldMatrix(true, false);
        hand.set(0, lowerLong, .02).applyMatrix4(forearm.matrixWorld);
    }
    const blend = (name, side, i, out) => {
        const [x, y, z] = (poses[name][side] ?? poses.draw[side])[i];
        return out.set(x, y, z);
    };
    return {
        // The hands in the world, after `update`.
        right: sides[0].hand, left: sides[1].hand,
        forearm: sides[0].forearm,
        get weight() { return weight; },
        /** Leads the hands to two points of the world (deeds.js), after the clips and the legs. */
        lead(dt, right, much, left, more) {
            for (const [i, goal, wanted] of [[0, right, much], [1, left, more]]) {
                led[i].weight = damp(led[i].weight, wanted, 26, dt);
                if (wanted > 0) hero.worldToLocal(led[i].to.copy(goal));
                reach(sides[i], led[i]);
            }
        },
        /** Lets go of them. */
        rest(dt) {
            for (const [i, hand] of led.entries()) if (hand.weight) {
                hand.weight = damp(hand.weight, 0, 14, dt);
                if (hand.weight < .004) hand.weight = 0;
                reach(sides[i], hand);
            }
        },
        // After the clips, the legs and the lamp have moved him. `tilt` raises both arms, `blow` runs from 0 to 1.
        update(dt, next, tilt = 0, blow = 0) {
            if (next && next !== pose) { pose = next; }
            weight = damp(weight, next ? 1 : 0, next === 'blow' ? 26 : next ? 9 : 7, dt);
            if (weight < .004) weight = 0;
            for (const { side, bone, forearm, rest, along, out, hand } of sides) {
                if (weight && pose && (pose !== 'blow' || side === 'right')) {
                    if (pose === 'blow') {
                        const t = smoothstep(blow, .02, .42);
                        blend('lifted', side, 0, upper).lerp(blend('struck', side, 0, back0), t);
                        blend('lifted', side, 1, lower).lerp(blend('struck', side, 1, back0), t);
                    } else {
                        blend(pose, side, 0, upper);
                        blend(pose, side, 1, lower);
                    }
                    for (const v of [upper, lower]) {
                        v.x *= out;
                        v.normalize().applyAxisAngle(X, tilt);
                    }
                    turn.setFromUnitVectors(along, upper).multiply(rest);
                    bone.quaternion.slerp(turn, weight);
                    lower.applyQuaternion(back.copy(turn).invert());
                    forearm.quaternion.slerp(turn.setFromUnitVectors(Y, lower), weight);
                }
                forearm.updateWorldMatrix(true, false);
                hand.set(0, .41, .02).applyMatrix4(forearm.matrixWorld);
            }
        },
    };
}
const X = new T.Vector3(1, 0, 0), back0 = new T.Vector3();
