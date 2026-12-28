import * as T from 'three';
import { turnBone } from './gait.js';

// What he does with himself while nothing is asked of him. Between the stances he just stands: his
// weight on one leg or the other, a foot set forward, the arms hanging, never twice quite the same.
// Everything here goes on top of the clips and gives way at once to a step, a deed (deeds.js), a
// minigame or a light in his hand. Only for the eyes: the game does not know of it.
const { clamp, damp, lerp, smoothstep: smooth } = T.MathUtils;
const X = new T.Vector3(1, 0, 0), Y = new T.Vector3(0, 1, 0), Z = new T.Vector3(0, 0, 1);
const { sin, PI } = Math;
const there = (t, from, to, back, end) => smooth(t, from, to) * (1 - smooth(t, back, end));

// A hand goes to a point of his body in its rest pose: `on` which bone it moves with, x to the side of its own
// arm, y up, z forward. `elbow` is where the elbow gives to, `roll` turns the hand about the forearm, and
// on its way there it keeps `clear` of him.
const hand = (on, x, y, z, elbow, roll = 0, clear = [.05, 0, .12]) => ({ on, x, y, z, elbow, roll, clear });
const HIP = () => hand('Hips', .275, 1.035, .055, [1, -.1, -.35], .5, [.16, 0, .03]);

/**
 * `long`: the fewest and the most seconds. `often`: how likely it is. `needs`: what has to be so (see `may`).
 * `one` and `two`: the hands, the second one hangs where there is none. The first is the right or the left one, as it comes.
 * `move(t, p, long)` stirs him in it: p.one and p.two are added to the places of the hands, `yaw`, `nod`
 * and `tip` turn the head (without a yaw he looks about as he likes), `lean`, `twist` and `bow` the chest, `side` his weight.
 * `yaw`, `tip`, `twist`, `bow` and `side` go toward the side of the first hand.
 */
export const STANCES = {
    hip: { long: [5, 11], often: 3, one: HIP(), move(t, p) { p.side = -1; p.bow = -.03; } },
    hips: { long: [4, 9], often: 2, needs: ['both'], one: HIP(), two: HIP(), move(t, p) { p.lean = -.05; p.side = .2; } },
    crossed: {
        long: [6, 13], often: 3, needs: ['both'],
        one: hand('Chest', -.235, 1.255, .235, [.8, -.8, .25], 0, [.02, -.05, .24]), two: hand('Chest', -.215, 1.165, .285, [.8, -.8, .25], 0, [.02, -.05, .28]),
        move(t, p) { p.side = .8; p.lean = -.03; p.nod = .03; },
    },
    clasped: {
        long: [5, 11], often: 2, needs: ['both'],
        one: hand('Hips', .020, .930, .270, [.9, -.3, -.3], 0, [.04, 0, .10]), two: hand('Hips', .010, .890, .315, [.9, -.3, -.3], 0, [.04, 0, .12]),
        move(t, p) { p.side = -.5; p.nod = .04; },
    },
    chin: {
        long: [3.5, 6.5], often: 2, needs: ['both'],
        one: hand('Head', .030, 1.690, .235, [.5, -1, .25], 1.0, [.02, 0, .16]), two: hand('Chest', -.170, 1.185, .285, [.8, -.8, .1], 0, [.02, -.05, .22]),
        // He strokes his beard.
        move(t, p) { p.one.y = -.028 * (.5 + .5 * sin(t * 2.6)) * smooth(sin(t * .9), -.2, .3); p.nod = .07; p.yaw = .16 * sin(t * .45); p.tip = .05; p.side = .6; },
    },
    scratch: {
        long: [2.2, 3.2], often: 2, needs: ['high', 'bare'], one: hand('Head', .215, 2.110, -.010, [1, .3, .15], .2, [.14, 0, .26]),
        move(t, p, long) { const rub = sin(t * 17) * there(t, .5, .7, long - .5, long - .3); p.one.y = .020 * rub; p.one.z = .022 * rub; p.tip = -.13; p.nod = .10; p.yaw = -.12; },
    },
    nape: {
        long: [2.4, 3.8], often: 2, needs: ['high'], one: hand('Head', .160, 1.745, -.140, [1, .35, .35], 0, [.24, 0, .24]),
        move(t, p) { p.one.y = .018 * sin(t * 5.2); p.nod = .20; p.tip = -.10; p.yaw = -.10; },
    },
    brow: {
        long: [1.9, 2.4], often: 2, needs: ['high', 'bare', 'warm'], one: hand('Head', -.060, 1.945, .250, [1, .25, .35], 0, [.12, 0, .26]),
        // From one temple to the other, with the back of his hand.
        move(t, p, long) { const way = smooth(t, .45, long - .45); p.one.x = lerp(-.05, .20, way); p.one.z = -.10 * way ** 3; p.yaw = lerp(.14, -.14, way); p.nod = .05; p.lean = .03; },
    },
    brim: {
        long: [1.8, 2.6], often: 3, needs: ['high', 'hat'], one: hand('Head', .200, 1.960, .200, [.9, -.3, .4], 0, [.12, 0, .26]),
        move(t, p, long) { const pull = there(t, .55, .8, long - .5, long - .25); p.one.y = -.020 * pull; p.nod = .10 * pull; p.tip = .05 * pull; },
    },
    shade: {
        long: [3.6, 5.6], often: 3, needs: ['high', 'bare', 'day'], one: hand('Head', .085, 1.985, .270, [1, .55, .10], -1.45, [.12, 0, .26]),
        // Far out, along the horizon and back.
        move(t, p, long) { p.yaw = .46 * sin((t / long * 1.5 - .1) * PI); p.twist = .4 * p.yaw; p.nod = -.05; p.lean = .05; p.side = .5; },
    },
    stretch: {
        long: [2.6, 3.4], often: 1, needs: ['both', 'high', 'open'],
        one: hand('Chest', .400, 2.080, .030, [1, .1, -.4], 0, [.26, 0, .24]), two: hand('Chest', .430, 2.030, .020, [1, .1, -.4], 0, [.26, 0, .24]),
        move(t, p, long) { const much = there(t, .3, 1.1, long - .9, long - .2); p.one.y = p.two.y = .075 * much; p.lean = -.15 * much; p.nod = -.16 * much; p.bow = .07 * sin(t * 1.7) * much; p.yaw = 0; p.side = 0; },
    },
    neck: {
        long: [2.6, 3.6], often: 1,
        // The head goes around once, the shoulders with it.
        move(t, p, long) { const round = t / long * 2 * PI; p.tip = .20 * sin(round); p.nod = .15 * (1 - Math.cos(round)) * .5; p.lean = -.05 * sin(round * .5); p.bow = .04 * sin(round); p.yaw = 0; },
    },
    look: {
        long: [3.4, 6], often: 2,
        move(t, p, long) { p.yaw = .52 * sin(t / long * 2 * PI); p.twist = .34 * p.yaw; p.side = -clamp(2 * p.yaw, -1, 1); },
    },
    strap: {
        long: [4, 9], often: 2, needs: ['right'], one: hand('Chest', -.040, 1.300, .235, [.7, -1, .1], 0, [.02, -.04, .16]),
        move(t, p) { p.side = .9; },
    },
};
const NAMES = Object.keys(STANCES);
// So long he takes to get into a stance, to get out of it, and to drop it when something is asked of him.
const INTO = .90, OUT = .80, DROP = .28;

/** Whether a stance fits what is `about` him: { hat, dressed, lamp, bird, inside, wet, hour } on this side (1: his left hand first). */
export function may({ needs = [], one }, side, about) {
    // The lamp is in his right hand, the parrot sits on his left shoulder.
    if (one && side < 0 && about.lamp) return false;
    const day = about.hour === undefined || about.hour > 7 && about.hour < 18.2, open = !about.inside;
    return needs.every(what => what === 'both' ? !about.lamp : what === 'right' ? side < 0 : what === 'high' ? !(about.bird && side > 0)
        : what === 'hat' ? !!about.hat : what === 'bare' ? !about.hat
        : what === 'open' ? open && !about.bird : what === 'day' ? open && day && !about.wet : what === 'warm' ? day && !about.wet : false);
}

/** `chance` gives numbers from 0 to 1. */
export function stances(hero, legs, chance = Math.random) {
    const bone = name => hero.getObjectByName(name), [hips, chest, head] = ['Hips', 'Chest', 'Head'].map(bone);
    hero.updateMatrixWorld(true);
    const inverse = hero.matrixWorld.clone().invert(), spot = new T.Vector3();
    const chain = { Hips: hips, Chest: chest, Head: head }, frames = {};
    for (const [name, object] of Object.entries(chain)) frames[name] = {
        object, rest: object.getWorldPosition(new T.Vector3()).applyMatrix4(inverse),
        back: object.getWorldQuaternion(new T.Quaternion()).premultiply(hero.getWorldQuaternion(new T.Quaternion()).invert()).invert(),
        place: new T.Vector3(), turn: new T.Quaternion(), way: new T.Quaternion(),
    };
    // The model names its sides from the front: L is his right hand, at x < 0.
    const sides = ['L', 'R'].map((side, i) => {
        const arm = bone('Arm' + side), forearm = bone('Forearm' + side), rest = arm.quaternion.clone();
        return { arm, forearm, rest, along: Y.clone().applyQuaternion(rest), out: i ? 1 : -1, close: .225, swing: 0, bend: .20, nowClose: .225, nowSwing: 0, nowBend: .20 };
    });
    const upperLong = sides[0].forearm.position.length(), lowerLong = .41;
    const p = { one: new T.Vector3(), two: new T.Vector3(), yaw: undefined, nod: 0, tip: 0, lean: 0, twist: 0, bow: 0, side: 0 };
    const body = { nod: 0, tip: 0, lean: 0, twist: 0, bow: 0 };
    let now = null, name = '', way = 1, t = 0, long = 0, much = 0, leaving = 0, wait = 3, stood = false, weight = 0, base = 0, cloth = 0;
    const recent = [];

    // How he stands until the next stance: the leg that carries him, the other foot, and how the arms hang.
    function settle() {
        base = (chance() < .5 ? -1 : 1) * (chance() < .25 ? .25 : .7 + .3 * chance());
        const free = base > 0 ? 0 : 1, set = chance();
        for (const [i, leg] of legs.legs.entries()) {
            // legs[0] is the one at x < 0, `base` > 0 leans him to x > 0.
            leg.standX = i === free && set > .3 ? leg.side * (.02 + .05 * chance()) : 0;
            leg.standZ = i === free && set > .3 ? .09 + .06 * chance() : 0;
            leg.standOut = i === free && set > .3 ? .20 + .30 * chance() : .06;
        }
        for (const side of sides) {
            side.close = .205 + .045 * chance();
            side.swing = -.07 + .15 * chance();
            side.bend = .12 + .22 * chance();
        }
    }
    function begin(next, side) {
        now = STANCES[name = next];
        way = side;
        t = 0;
        leaving = 0;
        long = lerp(...now.long, chance());
        recent.push(next);
        if (recent.length > 4) recent.shift();
    }
    function choose(about) {
        const list = [];
        let sum = 0;
        for (const next of NAMES) for (const side of [-1, 1]) if (!recent.includes(next) && may(STANCES[next], side, about)) list.push([next, side, sum += STANCES[next].often]);
        const pick = chance() * sum, found = list.find(([, , upTo]) => pick < upTo);
        if (found) begin(found[0], found[1]);
    }

    const goal = new T.Vector3(), from = new T.Vector3(), to = new T.Vector3(), pole = new T.Vector3(), hang = new T.Vector3(), upper = new T.Vector3(), lower = new T.Vector3();
    const turn = new T.Quaternion(), back = new T.Quaternion(), spin = new T.Quaternion();
    // Where the hips, the chest and the head are now, seen from him.
    function find() {
        let place = null, turned = null;
        for (const frame of Object.values(frames)) {
            const { object } = frame;
            frame.place.copy(object.position);
            frame.turn.copy(object.quaternion);
            if (place) { frame.place.applyQuaternion(turned).add(place); frame.turn.premultiply(turned); }
            frame.way.copy(frame.turn).multiply(frame.back);
            ({ place, turn: turned } = frame);
        }
    }
    function lead({ arm, forearm, rest, along, out }, { on, x, y, z, elbow, roll, clear }, add, share) {
        if (share <= 0) return;
        const { turn: chestTurn, place } = frames.Chest, anchor = frames[on];
        from.copy(arm.position).applyQuaternion(chestTurn).add(place);
        // Where the hand and the elbow would hang.
        back.copy(chestTurn).multiply(arm.quaternion);
        hang.copy(forearm.position).applyQuaternion(back);
        pole.copy(hang);
        back.multiply(forearm.quaternion);
        hang.add(spot.set(0, lowerLong, 0).applyQuaternion(back));
        goal.set((x + add.x) * out, y + add.y, z + add.z).sub(anchor.rest).applyQuaternion(anchor.way).add(anchor.place).sub(from);
        const arc = sin(PI * share);
        to.copy(hang).lerp(goal, share).add(spot.set(clear[0] * out, clear[1], clear[2]).multiplyScalar(arc));
        const far = clamp(to.length(), .16, (upperLong + lowerLong) * .995);
        to.normalize();
        pole.normalize().lerp(spot.set(elbow[0] * out, elbow[1], elbow[2]).normalize(), smooth(share, 0, .6)).addScaledVector(to, -pole.dot(to)).normalize();
        const cos = clamp((upperLong * upperLong + far * far - lowerLong * lowerLong) / (2 * upperLong * far), -1, 1);
        upper.copy(to).multiplyScalar(cos).addScaledVector(pole, Math.sqrt(1 - cos * cos));
        lower.copy(to).multiplyScalar(far).addScaledVector(upper, -upperLong).normalize();
        back.copy(chestTurn).invert();
        upper.applyQuaternion(back);
        lower.applyQuaternion(back);
        const sure = smooth(share, 0, .25);
        turn.setFromUnitVectors(along, upper).multiply(rest);
        arm.quaternion.slerp(turn, sure);
        lower.applyQuaternion(back.copy(turn).invert());
        forearm.quaternion.slerp(turn.setFromUnitVectors(Y, lower).multiply(spin.setFromAxisAngle(Y, roll * share * out)), sure);
    }
    const eased = (of, late) => smooth(of, late, 1);
    return {
        get name() { return now ? name : ''; },
        /** How far he is in it, 0 to 1. */
        get much() { return much; },
        /** Where his weight is, -1 to 1 toward x. */
        get side() { return weight; },
        /** Where he wants to look, or nothing. */
        get yaw() { return now && !leaving && p.yaw !== undefined ? p.yaw * way : undefined; },
        begin,
        /** Before the legs: the time goes on. `free`: he stands and has nothing to do. */
        think(dt, free, about) {
            // Sleeves need some room.
            cloth = about.dressed ? 1 : 0;
            if (free && !stood) { settle(); wait = Math.min(wait, 2.5 + 4 * chance()); }
            stood = free;
            if (now) {
                t += dt;
                if (!free) leaving = DROP;
                else if (!leaving && (t > long - OUT || !may(now, way, about))) leaving = OUT;
                much = clamp(much + (leaving ? -dt / leaving : dt / INTO), 0, 1);
                if (leaving && !much) {
                    now = null;
                    // Mostly a while, sometimes one after the other.
                    wait = chance() < .2 ? 1.2 : 3.5 + 8 * chance();
                    if (free) settle();
                }
            } else if (free && (wait -= dt) < 0) choose(about);
            p.one.set(0, 0, 0);
            p.two.set(0, 0, 0);
            p.yaw = undefined;
            p.nod = p.tip = p.lean = p.twist = p.bow = 0;
            p.side = undefined;
            now?.move(t, p, long);
            const share = eased(much, 0);
            weight = damp(weight, free ? lerp(base, p.side === undefined ? base : p.side * way, share) : 0, free ? 2.6 : 6, dt);
            body.nod = p.nod * share;
            body.lean = p.lean * share;
            body.tip = p.tip * way * share;
            body.twist = p.twist * way * share;
            body.bow = p.bow * way * share;
        },
        /** After the legs, before the lamp and the deeds: the back, the head and the arms. `go` 0 standing, 1 walking. */
        pose(dt, go) {
            for (const side of sides) {
                // They hang from the shoulders, the hands beside the thighs. Swinging they need more room.
                side.nowClose = damp(side.nowClose, side.close, 3, dt);
                side.nowSwing = damp(side.nowSwing, side.swing, 3, dt);
                side.nowBend = damp(side.nowBend, side.bend, 3, dt);
                const close = lerp(side.nowClose, .135, go) - .035 * cloth, still = 1 - go;
                turnBone(hero, side.arm, X, -side.nowSwing * still);
                turnBone(hero, side.arm, Z, -side.out * close);
                turnBone(hero, side.forearm, Z, side.out * (close + .045 * still));
                turnBone(hero, side.forearm, X, -side.nowBend * still - .06 * go);
            }
            if (body.lean) turnBone(hero, chest, X, body.lean);
            if (body.twist) turnBone(hero, chest, Y, body.twist);
            if (body.bow) turnBone(hero, chest, Z, -body.bow);
            if (body.nod) turnBone(hero, head, X, body.nod - .5 * body.lean);
            if (body.tip) turnBone(hero, head, Z, -body.tip);
            if (!now || !much || !now.one) return;
            find();
            const [first, second] = way < 0 ? sides : [sides[1], sides[0]];
            lead(first, now.one, p.one, eased(much, 0));
            if (now.two) lead(second, now.two, p.two, eased(much, .14));
        },
    };
}
