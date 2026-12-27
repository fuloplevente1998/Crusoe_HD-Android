import * as T from 'three';

// Robinson's feet on the ground. The clips of the model take short steps in
// place, so at his speed he used to skate. Here the length of the step follows
// the way he really travels: a foot that touches the ground stays on its spot,
// on a slope at the height of that spot, until it pushes off. The clips still
// move the arms, the back and the head.
const { clamp, lerp, damp, smoothstep, euclideanModulo } = T.MathUtils;
const X = new T.Vector3(1, 0, 0), Y = new T.Vector3(0, 1, 0), Z = new T.Vector3(0, 0, 1);
// World units per second at a stroll and at a full run (2.8 tiles a second).
export const strolling = 2, running = 7.17;
// The way of a whole cycle of two steps, and the share a foot spends on the ground.
// At full speed he lopes: long, easy steps, three a second, instead of pattering.
// A foot that stays longer than a unit on the ground would pull the hips down.
export const cycle = speed => { const more = Math.max(0, Math.min(speed, 8) - strolling); return .7 + .365 * Math.min(speed, 8) + (.215 + .013 * more) * more; };
export const duty = speed => clamp(Math.min(.62 - .0495 * speed, 1.02 / cycle(speed)), .2, .6);

// Where one foot is at `phase`: `along` from the landing (0) to the push-off (1)
// and back, how high it is lifted, and how far the heel is raised over the toes.
export function footAt(phase, speed) {
    const p = euclideanModulo(phase, 1), share = duty(speed), run = clamp((speed - strolling) / (running - strolling), 0, 1);
    const push = lerp(.55, .8, run);
    if (p < share) {
        const s = p / share;
        return { down: true, along: s, lift: 0, heel: push * smoothstep(s, .5, 1) - .22 * (1 - smoothstep(s, 0, .22)) };
    }
    const s = (p - share) / (1 - share);
    return {
        down: false, along: 1 - s * s * (3 - 2 * s),
        lift: lerp(.13, .27, run) * Math.sin(Math.PI * s ** .8),
        heel: lerp(push + run * .3 * Math.sin(Math.PI * Math.min(1, s * 1.6)), -.22, smoothstep(s, .1, .92)),
    };
}

const turn = new T.Quaternion(), parent = new T.Quaternion(), local = new T.Quaternion();
// Turn a bone about an axis of the hero, on top of the clip.
export function turnBone(hero, object, axis, angle) {
    parent.identity();
    for (let o = object.parent; o && o !== hero; o = o.parent) parent.premultiply(o.quaternion);
    turn.setFromAxisAngle(axis, angle);
    // parent * local' = turn * parent * local
    local.copy(parent).invert().multiply(turn).multiply(parent);
    object.quaternion.premultiply(local);
}

export function gait(hero, ground) {
    const bone = name => hero.getObjectByName(name);
    const hips = bone('Hips'), chest = bone('Chest'), head = bone('Head');
    hero.updateMatrixWorld(true);
    // The rest pose, in the frame of the hero.
    const inverse = hero.matrixWorld.clone().invert(), matrix = new T.Matrix4(), scratch = new T.Vector3();
    const restOf = object => {
        const position = new T.Vector3(), quaternion = new T.Quaternion();
        matrix.multiplyMatrices(inverse, object.matrixWorld).decompose(position, quaternion, scratch);
        return { position, quaternion };
    };
    const basis = new T.Matrix4(), e1 = new T.Vector3(), e2 = new T.Vector3(), e3 = new T.Vector3();
    // Along a bone, with the knee pointing forward.
    const frame = (from, to, pole, out) => {
        e1.subVectors(to, from).normalize();
        e3.crossVectors(e1, pole).normalize();
        e2.crossVectors(e3, e1);
        return out.setFromRotationMatrix(basis.makeBasis(e1, e2, e3));
    };
    const legs = ['L', 'R'].map((side, i) => {
        const [thigh, shin, foot] = ['Thigh', 'Shin', 'Foot'].map(name => bone(name + side));
        const [a, b, c] = [thigh, shin, foot].map(restOf), turn = new T.Quaternion();
        return {
            thigh, shin, foot, half: i * .5, side: Math.sign(c.position.x),
            upper: a.position.distanceTo(b.position), lower: b.position.distanceTo(c.position),
            // The rest rotation of each bone, seen from its own frame.
            thighRest: frame(a.position, b.position, Z, turn).clone().invert().multiply(a.quaternion),
            shinRest: frame(b.position, c.position, Z, turn).clone().invert().multiply(b.quaternion),
            footRest: c.quaternion.clone(), ankle: c.position.clone(),
            hip: new T.Vector3(), target: new T.Vector3(), knee: new T.Vector3(), turned: new T.Quaternion(),
            down: true, spot: new T.Vector3(),
        };
    });
    const arms = ['L', 'R'].map((side, i) => ({ arm: bone('Arm' + side), forearm: bone('Forearm' + side), way: i ? 1 : -1 }));
    // The ball of the foot lies this far before the ankle.
    const ball = .13;
    const state = { phase: 0, speed: 0, weight: 0, lean: 0, bank: 0, drop: 0, legs, landed: null };
    const hipTurn = new T.Quaternion(), hipPlace = new T.Vector3();
    let lastX, lastZ, lastHeading = 0;

    const twist = (object, axis, angle) => turnBone(hero, object, axis, angle);

    // After the clips. `moving` is what the game says, the way comes from the position.
    state.update = (dt, moving, planted = true) => {
        const { x, z } = hero.position, heading = hero.rotation.y;
        const way = lastX === undefined ? 0 : Math.hypot(x - lastX, z - lastZ);
        lastX = x;
        lastZ = z;
        const jumped = way > 2.56, pace = jumped || dt <= 0 ? 0 : way / dt;
        state.speed = damp(state.speed, moving ? pace : 0, moving ? 9 : 12, dt);
        state.weight = damp(state.weight, moving && planted ? 1 : 0, 13, dt);
        const speed = clamp(state.speed, .6, 8), run = clamp((speed - strolling) / (running - strolling), 0, 1);
        if (!jumped) state.phase = (state.phase + way / cycle(speed)) % 1;
        const { phase, weight } = state, sin = Math.sin(heading), cos = Math.cos(heading);
        const veer = dt > 0 ? Math.atan2(Math.sin(heading - lastHeading), Math.cos(heading - lastHeading)) / dt : 0;
        lastHeading = heading;
        const heightAt = (a, b) => planted ? ground(x + a * cos + b * sin, z - a * sin + b * cos) - hero.position.y : 0;
        const slope = clamp((heightAt(0, .5) - heightAt(0, -.5)), -.8, .8);
        state.lean = damp(state.lean, weight * (.05 + .08 * run) + .30 * slope * weight, 8, dt);
        state.bank = damp(state.bank, clamp(-veer * .05, -.16, .16) * weight * run, 7, dt);

        const travel = duty(speed) * cycle(speed), ahead = lerp(.5, .42, run);
        const step = 4 * Math.PI * (phase - duty(speed) / 2);
        let sink = 0;
        for (const leg of legs) {
            const now = footAt(phase + leg.half, speed), a = leg.ankle.x;
            const b = leg.ankle.z + ball + weight * travel * (ahead - now.along);
            const floor = heightAt(a, b), tilt = clamp(heightAt(a, b + .12) - heightAt(a, b - .12), -.2, .2) / .24;
            // The foot rolls over its ball, which stays on the ground.
            const heel = weight * now.heel - Math.atan(tilt) * (now.down ? 1 : 1 - weight), rise = leg.ankle.y;
            leg.target.set(a, floor + weight * now.lift + ball * Math.sin(heel) + rise * Math.cos(heel),
                b - ball * Math.cos(heel) + rise * Math.sin(heel));
            leg.turned.setFromAxisAngle(X, heel);
            if (now.down && !leg.down && weight > .5) state.landed?.(x + a * cos + b * sin, z - a * sin + b * cos, heading, leg.side);
            leg.down = now.down;
            leg.firm = now.down || weight < .5;
        }
        // The body dips onto the foot it lands on; walking, it rises over it.
        const bounce = weight * (lerp(-.018, .055, run) * -Math.cos(step) - lerp(.045, .07, run));
        hips.position.y += bounce;
        hipTurn.copy(hips.quaternion);
        hipPlace.copy(hips.position);
        for (const leg of legs) {
            leg.hip.copy(leg.thigh.position).applyQuaternion(hipTurn).add(hipPlace);
            if (!leg.firm) continue;
            const length = (leg.upper + leg.lower) * .992, across = Math.hypot(leg.target.x - leg.hip.x, leg.target.z - leg.hip.z);
            const most = leg.target.y + Math.sqrt(Math.max(.05, length * length - across * across));
            sink = Math.max(sink, leg.hip.y - most);
        }
        state.drop = damp(state.drop, sink, sink > state.drop ? 40 : 14, dt);
        hips.position.y -= state.drop;
        for (const leg of legs) {
            leg.hip.y -= state.drop;
            const { upper, lower, hip, target, knee } = leg;
            e1.subVectors(target, hip);
            const long = clamp(e1.length(), .25, (upper + lower) * .998);
            e1.normalize();
            target.copy(hip).addScaledVector(e1, long);
            const along = (upper * upper - lower * lower + long * long) / (2 * long), out = Math.sqrt(Math.max(0, upper * upper - along * along));
            // The knee bends forward, square to the line from hip to ankle.
            e2.set(leg.side * .12, 0, 1).addScaledVector(e1, -(leg.side * .12 * e1.x + e1.z)).normalize();
            knee.copy(hip).addScaledVector(e1, along).addScaledVector(e2, out);
            const upperTurn = frame(hip, knee, Z, leg.upperTurn ??= new T.Quaternion()).multiply(leg.thighRest);
            const lowerTurn = frame(knee, target, Z, leg.lowerTurn ??= new T.Quaternion()).multiply(leg.shinRest);
            leg.thigh.quaternion.copy(hipTurn).invert().multiply(upperTurn);
            leg.shin.quaternion.copy(upperTurn).invert().multiply(lowerTurn);
            leg.foot.quaternion.copy(lowerTurn).invert().multiply(leg.turned).multiply(leg.footRest);
        }
        // The legs are set; lean the rest over them, elbows bent on the run.
        if (weight < .01) return;
        const swing = Math.cos(2 * Math.PI * phase) * run * weight;
        twist(chest, X, state.lean);
        twist(chest, Z, state.bank);
        twist(chest, Y, -.16 * swing);
        twist(head, X, -.7 * state.lean);
        twist(head, Y, .12 * swing);
        for (const { arm, forearm, way: side } of arms) {
            twist(arm, X, -.42 * side * swing + .12 * run * weight);
            twist(forearm, X, -(.7 * run + .2) * weight);
        }
    };
    // The arms of the clip swing against the legs: its left foot stands at .97.
    state.clip = () => euclideanModulo(state.phase - duty(clamp(state.speed, .6, 8)) / 2 + .97, 1);
    return state;
}
