import * as T from 'three';

// Robinson's feet on the ground. The clips of the model take short steps in
// place, so at his speed he used to skate. Here the length of the step follows
// the way he really travels: a foot that touches the ground stays on its spot,
// on a slope at the height of that spot, until it pushes off. The clips still
// move the arms, the back and the head.
const { clamp, lerp, damp, smoothstep, euclideanModulo } = T.MathUtils;
const X = new T.Vector3(1, 0, 0), Y = new T.Vector3(0, 1, 0), Z = new T.Vector3(0, 0, 1);
// The demo and other characters infer the gait from speed. Android supplies Crusoe's run mode.
export const runs = speed => smoothstep(speed, 3.6, 5.2);
const paceAt = speed => clamp(speed, .6, 9.2);
// How far down and back his hips go when he sits on the ground, and how far his feet slide out. His seat has
// to reach the ground: the hip joint ends about a tenth above it, over the ground under him and not under his feet.
const SIT_DOWN = .78, SIT_BACK = .14, SIT_FEET = .42, SEAT = -.20;
// Two steps per cycle. A brisk walk lengthens the step, then picks up the cadence
// to stay within reach. A run uses a shorter contact and a longer swing.
export const cycle = (speed, run = runs(speed)) => {
    const v = paceAt(speed);
    const walkBeat = Math.max(1.25 + .42 * Math.min(v, 3.6), 2 * v * .51 / 1.3);
    return 2 * v / lerp(walkBeat, lerp(3.05, 3.75, smoothstep(v, 6, 8.7)), run);
};
export const duty = (speed, run = runs(speed)) =>
    lerp(clamp(.64 - .035 * speed, .51, .62), Math.min(.38, 1.19 / cycle(speed, 1)), run);

// Where one foot is at `phase`: `along` from the landing (0) to the push-off (1)
// and back, how high it is lifted, and how far the heel is raised over the toes.
export function footAt(phase, speed, run = runs(speed)) {
    const p = euclideanModulo(phase, 1), share = duty(speed, run);
    const push = lerp(.62, .85, run);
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

const turn = new T.Quaternion(), parent = new T.Quaternion(), local = new T.Quaternion(), spun = new T.Quaternion();
// Turn a bone about an axis of the hero, on top of the clip.
export function turnBone(hero, object, axis, angle) {
    parent.identity();
    for (let o = object.parent; o && o !== hero; o = o.parent) parent.premultiply(o.quaternion);
    turn.setFromAxisAngle(axis, angle);
    // parent * local' = turn * parent * local
    local.copy(parent).invert().multiply(turn).multiply(parent);
    object.quaternion.premultiply(local);
}

// `plants`: a foot that is down keeps its place in the world, also while he starts, stops and turns.
export function gait(hero, ground, plants = false) {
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
            down: true, on: false, spotX: 0, spotZ: 0, offX: 0, offZ: 0, step: 1, fromX: 0, fromZ: 0, up: 0,
            // Where he puts it down to stand, away from its place in the rest pose, and how far the toes point out (stances.js).
            standX: 0, standZ: 0, standOut: 0, out: 0,
        };
    });
    const arms = ['L', 'R'].map((side, i) => ({ arm: bone('Arm' + side), forearm: bone('Forearm' + side), way: i ? 1 : -1 }));
    // The ball of the foot lies this far before the ankle.
    const ball = .13;
    const state = { phase: 0, speed: 0, weight: 0, lean: 0, bank: 0, drop: 0, run: 0, push: 0, legs, landed: null, sit: 0 };
    const hipTurn = new T.Quaternion(), hipPlace = new T.Vector3();
    let lastX, lastZ, lastHeading = 0, walked = false, elsewhere = false;

    // Through a door he is in another place at once: his feet do not come after him from the old one.
    state.placed = () => { elsewhere = true; };

    const twist = (object, axis, angle) => turnBone(hero, object, axis, angle);

    // After the clips. `moving` is what the game says, the way comes from the position.
    state.update = (dt, moving, planted = true, sprint) => {
        const { x, z } = hero.position, heading = hero.rotation.y;
        const way = lastX === undefined ? 0 : Math.hypot(x - lastX, z - lastZ);
        lastX = x;
        lastZ = z;
        const jumped = way > 2.56 || elsewhere, pace = dt <= 0 ? 0 : elsewhere ? state.speed : jumped ? 0 : way / dt;
        elsewhere = false;
        // He starts with one foot under him, the other one lifts off at once.
        if (plants && moving && !walked && state.weight < .3) {
            const stand = legs[0].offZ >= legs[1].offZ ? legs[0] : legs[1];
            state.speed = Math.max(state.speed, .6, .7 * pace);
            state.phase = euclideanModulo(duty(state.speed, sprint === undefined ? runs(state.speed) : Number(sprint)) * .5 - stand.half, 1);
        }
        walked = moving;
        const before = state.speed;
        state.speed = damp(state.speed, moving ? pace : 0, moving ? 9 : 12, dt);
        // The body is thrown a little forward when he sets off, and nods over his feet when he stops.
        if (dt > 0) state.push = damp(state.push, clamp((state.speed - before) / dt * .007, -.13, .10), 7, dt);
        state.weight = damp(state.weight, moving && planted ? 1 : 0, 13, dt);
        const speed = paceAt(state.speed);
        const run = state.run = sprint === undefined ? runs(speed) : damp(state.run, Number(sprint && moving), 15, dt);
        const stride = cycle(speed, run), contact = duty(speed, run);
        if (!jumped) state.phase = (state.phase + way / stride) % 1;
        // The feet lift sooner than the body leans.
        const { phase, weight } = state, raise = plants && moving ? Math.min(1, 2.5 * weight) : weight, sin = Math.sin(heading), cos = Math.cos(heading);
        const veer = dt > 0 ? Math.atan2(Math.sin(heading - lastHeading), Math.cos(heading - lastHeading)) / dt : 0;
        lastHeading = heading;
        const heightAt = (a, b) => planted ? ground(x + a * cos + b * sin, z - a * sin + b * cos) - hero.position.y : 0;
        const slope = clamp((heightAt(0, .5) - heightAt(0, -.5)), -.8, .8);
        state.lean = damp(state.lean, weight * (.027 + .103 * run) + .30 * slope * weight, 8, dt);
        state.bank = damp(state.bank, clamp(-veer * .05, -.16, .16) * weight * run, 7, dt);

        const travel = contact * stride, ahead = lerp(.46, .42, run);
        const step = 4 * Math.PI * (phase - contact / 2);
        let sink = 0;
        for (const leg of legs) {
            const now = footAt(phase + leg.half, speed, run);
            let a = leg.ankle.x + (1 - weight) * leg.standX, b = leg.ankle.z + ball + (1 - weight) * leg.standZ + weight * travel * (ahead - now.along);
            if (plants) {
                plant(leg, now, a, b, dt, moving, planted, jumped, sin, cos);
                a += leg.offX;
                b += leg.offZ;
            }
            // Sitting, his feet are out before him.
            b += SIT_FEET * state.sit;
            const floor = heightAt(a, b), tilt = clamp(heightAt(a, b + .12) - heightAt(a, b - .12), -.2, .2) / .24;
            // The foot rolls over its ball, which stays on the ground.
            const heel = weight * now.heel - Math.atan(tilt) * (now.down ? 1 : 1 - weight), rise = leg.ankle.y;
            leg.target.set(a, floor + raise * now.lift + leg.up + ball * Math.sin(heel) + rise * Math.cos(heel),
                b - ball * Math.cos(heel) + rise * Math.sin(heel));
            leg.turned.setFromAxisAngle(X, heel);
            // The toes turn while the foot is in the air.
            if (leg.step < 1 || weight > .5) leg.out = damp(leg.out, moving ? 0 : leg.standOut, 12, dt);
            if (leg.out > .002) leg.turned.premultiply(spun.setFromAxisAngle(Y, leg.side * leg.out * (1 - weight)));
            if (now.down && !leg.down && weight > .5) state.landed?.(x + a * cos + b * sin, z - a * sin + b * cos, heading, leg.side);
            leg.down = now.down;
            leg.firm = (now.down || weight < .5) && leg.step >= 1;
        }
        // The body dips onto the foot it lands on; walking, it rises over it.
        const bounce = weight * (lerp(-.014, .058, run) * -Math.cos(step) - lerp(.04, .095, run));
        const seat = state.sit ? heightAt(0, SEAT) - heightAt(0, 0) : 0;
        hips.position.y += bounce - (SIT_DOWN - seat) * state.sit;
        hips.position.z -= SIT_BACK * state.sit;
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
            // The knee bends forward, square to the line from hip to ankle; sitting, it stands up: with the hip as low
            // as the ankle, "forward" would fold it down into the ground.
            const open = leg.side * (.12 + .6 * leg.out * (1 - weight)), up = 3 * state.sit;
            e2.set(open, up, 1).addScaledVector(e1, -(open * e1.x + up * e1.y + e1.z)).normalize();
            knee.copy(hip).addScaledVector(e1, along).addScaledVector(e2, out);
            const upperTurn = frame(hip, knee, Z, leg.upperTurn ??= new T.Quaternion()).multiply(leg.thighRest);
            const lowerTurn = frame(knee, target, Z, leg.lowerTurn ??= new T.Quaternion()).multiply(leg.shinRest);
            leg.thigh.quaternion.copy(hipTurn).invert().multiply(upperTurn);
            leg.shin.quaternion.copy(upperTurn).invert().multiply(lowerTurn);
            leg.foot.quaternion.copy(lowerTurn).invert().multiply(leg.turned).multiply(leg.footRest);
        }
        // The legs are set; lean the rest over them, elbows bent on the run.
        if (weight < .01) return;
        // Hips and shoulders turn against each other. The head keeps its eyes on the way, but it is carried:
        // it nods after each landing, and tips over the leg that stands.
        const swing = Math.cos(2 * Math.PI * phase) * weight, late = Math.cos(2 * Math.PI * phase - .45) * weight;
        const over = Math.sin(2 * Math.PI * phase + .5) * weight * legs[0].side, nod = Math.cos(step - 1.1) * weight;
        const pitch = state.lean + state.push;
        twist(chest, X, pitch + lerp(.012, .022, run) * nod);
        twist(chest, Z, state.bank - lerp(.040, .030, run) * over);
        twist(chest, Y, -lerp(.09, .21, run) * swing);
        twist(head, X, -.7 * state.lean - .3 * state.push + lerp(.030, .052, run) * nod);
        twist(head, Y, lerp(-.01, .08, run) * swing);
        twist(head, Z, lerp(.012, .022, run) * over);
        // Walking, the arms hang and swing from the shoulder, the elbow gives at the front.
        for (const { arm, forearm, way: side } of arms) {
            twist(arm, X, -lerp(.13, .44, run) * side * swing + .12 * run * weight);
            twist(forearm, X, -lerp(.16, 1.05, run) * weight - lerp(.14, .20, run) * (weight + side * late));
        }
    };

    // Where a foot is that stands, seen from him, against where its step would have it.
    function plant(leg, now, a, b, dt, moving, planted, jumped, sin, cos) {
        const { x, z } = hero.position, other = legs[leg.half ? 0 : 1];
        if (!planted || jumped) {
            leg.on = false;
            leg.offX = leg.offZ = leg.up = 0;
            leg.step = 1;
            return;
        }
        if (leg.step < 1 && !moving) {
            // A small step of its own, to stand properly again.
            leg.step = Math.min(1, leg.step + dt / (.24 - .09 * Math.min(1, Math.hypot(leg.fromX, leg.fromZ) / .6)));
            const rest = 1 - smoothstep(leg.step, 0, 1);
            leg.offX = leg.fromX * rest;
            leg.offZ = leg.fromZ * rest;
            leg.up = .075 * Math.sin(Math.PI * leg.step);
            return;
        }
        leg.step = 1;
        leg.up = damp(leg.up, 0, 22, dt);
        if (now.down || state.weight * now.lift < .03 && !moving) {
            if (!leg.on) {
                leg.on = true;
                leg.spotX = x + (a + leg.offX) * cos + (b + leg.offZ) * sin;
                leg.spotZ = z - (a + leg.offX) * sin + (b + leg.offZ) * cos;
                return;
            }
            const dx = leg.spotX - x, dz = leg.spotZ - z;
            leg.offX = dx * cos - dz * sin - a;
            leg.offZ = dx * sin + dz * cos - b;
            const off = Math.hypot(leg.offX, leg.offZ), most = moving ? .32 : .8;
            if (off > most) {
                // Too far: a sharp turn on the run. It comes along.
                leg.offX *= most / off;
                leg.offZ *= most / off;
                leg.on = false;
                if (!moving) {
                    // He has leaned far over (deeds.js): it lags behind, and may take its step.
                    leg.on = true;
                    leg.spotX = x + (a + leg.offX) * cos + (b + leg.offZ) * sin;
                    leg.spotZ = z - (a + leg.offX) * sin + (b + leg.offZ) * cos;
                }
            }
            if (!moving && off > .07 && state.weight < .5 && other.on && other.step >= 1) {
                leg.step = 0;
                leg.on = false;
                leg.fromX = leg.offX;
                leg.fromZ = leg.offZ;
            }
        } else {
            leg.on = false;
            leg.offX = damp(leg.offX, 0, 13, dt);
            leg.offZ = damp(leg.offZ, 0, 13, dt);
        }
    }
    // The arms of the clip swing against the legs: its left foot stands at .97.
    state.clip = () => euclideanModulo(state.phase - duty(paceAt(state.speed), state.run) / 2 + .97, 1);
    return state;
}
