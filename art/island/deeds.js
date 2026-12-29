import * as T from 'three';
import { TILE } from './landscape.js';
import { turnBone } from './gait.js';
import { heldTools, roastMeat } from './held-tools.js';

// What he does with his hands: he bends for a thing and puts it into his pouch, fells a tree, eats,
// drinks, builds. The game has counted it already (Deed.java) and nobody waits for the movement:
// what he takes on his way he snatches up without stopping, and his first step ends all other work.
// Here are only the times and the places of the hands.
export const TAKE = 1, CHOP = 2, SAW = 3, CUT = 4, EAT = 5, DRINK = 6, MAKE = 7, PUT = 8, GET = 9, BLAST = 10, COOK = 11, SHAKE = 12, SHIVER = 13, PANT = 14, SIT = 15;
const { damp, clamp, lerp, smoothstep: smooth } = T.MathUtils;
const X = new T.Vector3(1, 0, 0), Y = new T.Vector3(0, 1, 0);
const V = (x = 0, y = 0, z = 0) => new T.Vector3(x, y, z);
// Nobody makes a branch: that is how the game tells of the torch he ties from one and dry grass (IslandCrafting.java), if not by its own number.
const BRANCH = 8, TORCH = 160, ties = (kind, item) => kind === MAKE && (item === BRANCH || item === TORCH);
const there = (t, from, to, back, end) => smooth(t, from, to) * (1 - smooth(t, back, end));

// The strokes of the axe, the saw and the hammer are heard at these times too (SoundScene.work).
export const STROKES = { [CHOP]: [.34, .77, 1.20], [SAW]: [.30, 1.10], [MAKE]: [.34, 1.14] };
export const FALLS = 1.63;
export const LONG = { [TAKE]: 1.05, [CHOP]: 2.3, [SAW]: 2.3, [CUT]: 1.2, [EAT]: 1.65, [DRINK]: 1.7, [MAKE]: 2.2, [PUT]: .95, [GET]: 1.1, [BLAST]: 2.05, [COOK]: 3.2, [SHAKE]: 1.6, [SHIVER]: 2.6, [PANT]: 3.2, [SIT]: 15 };
/** A rock: he lays the powder, it goes off, and from PIECE on he takes what is left of it. */
export const BANG = .80, PIECE = 1.0;
/** How high the spit is. */
const HIGH = 1.46;
/** So long his food turns over the fire (Deed.java: SPIT), then he takes it off. */
export const SPIT = 2.1;
// What ails him (Reactions.java) and his short rest (SitRest.java): nothing in his hands, only the way he is.
const ails = kind => kind >= SHAKE;
const walks = kind => kind === EAT || kind === DRINK, snatched = kind => kind === TAKE || kind === CUT || kind === GET;

// How far a blow has come, 0 raised and 1 struck: up slowly, down fast, and it stays a moment.
export function blowAt(t, strokes) {
    const next = strokes.find(at => t < at + .08) ?? strokes.at(-1);
    const before = strokes.indexOf(next) ? next - .43 : next - .34;
    return t > next ? 1 : t < before + .16 ? 1 - smooth(t, before, before + .16) : smooth(t, next - .14, next) ** 1.6;
}

/**
 * Where his body is `t` seconds after the beginning: `low` how deep he bends (1 to the ground), `lean` forward,
 * `nod` of the head, `step` toward the thing, and for each hand how much it is led.
 * `item`: 0 it is not to be seen, 1 at its place, 2 in his hand, 3 on its way into the pouch.
 */
export function bodyAt(kind, t) {
    const out = { low: 0, lean: 0, nod: 0, step: 0, right: 0, left: 0, item: 0, share: 0, twist: 0, sit: 0 };
    if (t < 0 || t >= LONG[kind]) return out;
    if (kind === BLAST) return t < PIECE ? { ...bodyAt(PUT, t), item: 1 } : bodyAt(TAKE, t - PIECE);
    if (ails(kind)) {
        const much = there(t, 0, .30, LONG[kind] - .45, LONG[kind] - .02);
        out.right = out.left = much;
        if (kind === SHAKE) {
            // Like a wet dog: all of him goes to and fro, the arms out.
            out.twist = .44 * much * Math.sin(t * 22);
            out.low = .30 * much;
            out.lean = .16 * much;
        } else if (kind === SHIVER) {
            // Drawn together, on bent knees.
            out.low = .24 * much;
            out.lean = .12 * much;
            out.nod = .34 * much;
            out.twist = .075 * much * Math.sin(t * 46);
        } else if (kind === SIT) {
            // Down on the ground, the knees up, breathing easy.
            out.sit = there(t, 0, .9, LONG[kind] - .8, LONG[kind] - .05);
            out.right = out.left = out.sit;
            out.lean = (.20 + .02 * Math.sin(t * 2.2)) * out.sit;
            out.nod = .06 * out.sit;
        } else {
            // His back rises with every breath he draws.
            const breath = Math.sin(t * 6.5);
            out.low = (.70 + .10 * breath) * much;
            out.lean = (.78 + .16 * breath) * much;
            out.nod = (.16 - .16 * breath) * much;
        }
        return out;
    }
    if (kind === COOK) {
        if (t >= SPIT) return bodyAt(GET, t - SPIT);
        // Down on his heels with the end of the spit in his hands.
        out.low = .72 * there(t, 0, .30, 1.85, SPIT);
        out.right = out.left = there(t, 0, .25, 1.85, SPIT);
        out.step = there(t, 0, .28, 1.9, SPIT);
        out.nod = .34 * out.right;
        return out;
    }
    if (kind === TAKE || kind === GET || kind === CUT) {
        const late = kind === CUT ? .18 : 0;
        out.low = there(t, 0, .28, .36 + late, .72 + late);
        out.step = there(t, 0, .26, .46 + late, .92 + late);
        out.right = there(t, 0, .22, .84 + late, 1.02 + late);
        if (kind === CUT) out.left = out.right;
        out.item = t < .30 + late ? kind === GET ? 0 : 1 : t < .60 + late ? 2 : t < .88 + late ? 3 : 0;
        out.share = out.item === 3 ? smooth(t, .60 + late, .88 + late) : 0;
        out.nod = .30 * out.low;
    } else if (kind === PUT) {
        out.low = there(t, 0, .28, .42, .88);
        out.right = out.left = there(t, 0, .20, .46, .86);
        out.step = there(t, 0, .26, .44, .86);
        out.nod = .30 * out.low;
    } else if (kind === CHOP || kind === SAW) {
        out.right = out.left = there(t, 0, .16, FALLS, 2.05);
        out.step = there(t, 0, .24, FALLS, 2.2);
        out.lean = kind === SAW ? .34 * out.right : .20 * out.right * blowAt(t, STROKES[CHOP]);
        out.low = kind === SAW ? .55 * out.right : .10 * out.right;
        out.item = 1;
        out.share = smooth(t, FALLS + .10, 2.2) ** 1.5;
    } else if (kind === EAT || kind === DRINK) {
        out.right = there(t, 0, .20, 1.32, 1.62);
        out.item = t < .10 ? 0 : t < 1.36 ? 2 : kind === DRINK ? 3 : 0;
        out.share = out.item === 3 ? smooth(t, 1.36, 1.62) : 0;
        out.nod = kind === DRINK ? -.42 * there(t, .44, .66, 1.12, 1.36) : .12 * [.52, .80, 1.08].reduce((sum, at) => sum + there(t, at - .08, at, at + .02, at + .14), 0);
    } else if (kind === MAKE) {
        out.low = .72 * there(t, 0, .26, 1.24, 1.56);
        out.right = there(t, 0, .22, 1.92, 2.16);
        out.left = there(t, 0, .22, 1.20, 1.46);
        out.nod = .34 * there(t, 0, .26, 1.18, 1.40);
        out.item = t < 1.36 ? 0 : t < 1.86 ? 2 : 3;
        out.share = out.item === 3 ? smooth(t, 1.86, 2.14) : 0;
    }
    return out;
}

/** How much of the food is left: three bites. */
export const leftAt = t => t < .52 ? 1 : t < .80 ? .74 : t < 1.08 ? .46 : 0;

/**
 * `make(item)` builds the model of a thing as it lies on the ground (live.js), `shown(item)` whether it fits into a hand,
 * `meat(item)` whether it is an animal, of which he eats a leg.
 */
export function deeds(scene, { hero, arms }, { make, shown, meat }) {
    const head = hero.getObjectByName('Head'), chest = hero.getObjectByName('Chest'), hips = hero.getObjectByName('Hips'), knees = ['ShinL', 'ShinR'].map(name => hero.getObjectByName(name));
    const root = new T.Group(), tools = heldTools(root);
    scene.add(root);
    // What flies off under the axe, the saw and the knife.
    const chips = new T.InstancedMesh(new T.BoxGeometry(.10, .022, .045), new T.MeshLambertMaterial(), 14), matrix = new T.Matrix4(), small = V(), flying = V();
    chips.material.userData.free = true;
    chips.frustumCulled = false;
    chips.count = 0;
    root.add(chips);
    function scatter(kind) {
        chips.count = 0;
        const blast = kind === BLAST, life = blast ? .95 : .55;
        const since = blast ? t - BANG : kind === CUT ? t - .40 : STROKES[kind]?.reduce((s, at) => t >= at ? t - at : s, 9) ?? 9;
        if (since < 0 || since > life || kind === MAKE) return;
        const beat = Math.round((t - since) * 100), many = kind === SAW || blast ? 14 : kind === CUT ? 7 : 11;
        for (let i = 0; i < many; i++) {
            const a = Math.sin(i * 12.99 + beat) * 43758.5, one = a - Math.floor(a), b = Math.sin(i * 78.2 + beat) * 12543.7, two = b - Math.floor(b);
            const round = blast ? i * 2.4 : hero.rotation.y + Math.PI + (one - .5) * 2.6;
            const speed = kind === CHOP || blast ? 1.2 + 1.6 * two : .5 + .8 * two, up = blast ? 2.6 + 2.2 * one : kind === CHOP ? 2.2 + 1.8 * one : 1.0 + one;
            flying.copy(bite).add(at.set(Math.sin(round) * speed * since, up * since - 5.5 * since * since, Math.cos(round) * speed * since));
            chips.setMatrixAt(i, matrix.compose(flying, turn.setFromEuler(spin.set(one * 6 + since * 14, two * 6, since * 9)), small.setScalar((blast ? 2.6 : kind === CHOP ? 1 : .5) * (.6 + .6 * two) * (1 - smooth(since, life - .17, life)))));
        }
        chips.count = many;
        chips.instanceMatrix.needsUpdate = true;
        chips.material.color.set(blast ? 0x8b9088 : kind === CUT ? 0x6f9a3c : 0xe0b878);
    }
    // The water he shakes out of his hair: drops in a ring about him, each on a way of its own.
    function shower() {
        const much = there(t, .12, .28, 1.05, 1.5);
        chips.count = much > 0 ? 14 : 0;
        for (let i = 0; i < chips.count; i++) {
            const beat = t * 2.3 + i / 14, since = beat % 1 * .44, a = Math.sin(i * 12.99 + Math.floor(beat) * 7.1) * 43758.5, one = a - Math.floor(a);
            const round = i * 2.4 + Math.floor(beat) * 1.3, out = .22 + (1.5 + 1.1 * one) * since;
            flying.copy(hero.position).add(at.set(Math.sin(round) * out, 1.15 + .45 * one + 1.5 * since - 5.5 * since * since, Math.cos(round) * out));
            small.set(.62, 2.4, 1.5).multiplyScalar((.8 + .6 * one) * much * (1 - smooth(since, .28, .44)));
            chips.setMatrixAt(i, matrix.compose(flying, turn.setFromEuler(spin.set(0, round, 1.2 - 3 * since)), small));
        }
        chips.instanceMatrix.needsUpdate = true;
        chips.material.color.set(0x9fdcff);
    }
    // Two forked sticks and a third across them, over the fire.
    const spit = new T.Group(), turning = new T.Group(), wood = new T.MeshLambertMaterial({ color: 0x6b4526 }), stick = new T.CylinderGeometry(.022, .03, 1, 6);
    wood.userData.free = true;
    function pole(x, y, length, lean, parent = spit) {
        const mesh = new T.Mesh(stick, wood);
        mesh.position.set(x, y, 0);
        mesh.scale.y = length;
        mesh.rotation.z = lean;
        mesh.castShadow = true;
        parent.add(mesh);
    }
    for (const side of [-1, 1]) {
        pole(side * .80, HIGH / 2 - .02, HIGH + .02, side * .05);
        pole(side * .85, HIGH + .05, .19, -side * .6);
        pole(side * .76, HIGH + .05, .19, side * .6);
    }
    pole(0, HIGH, 1.92, Math.PI / 2);
    turning.position.y = HIGH;
    spit.add(turning);
    spit.visible = false;
    root.add(spit);
    /** Three of what he roasts, on the stick: of an animal three joints. */
    function skewer(item) {
        turning.clear();
        for (let i = -1; i <= 1; i++) {
            const one = served(item);
            one.scale.multiplyScalar(.66 / Math.max(.05, measure(one, box)));
            one.position.copy(box.getCenter(at).multiply(one.scale)).negate();
            one.traverse(o => { o.castShadow = true; });
            // No two hang alike.
            const place = new T.Group();
            place.position.x = i * .43;
            place.rotation.x = i * 1.9;
            place.add(one);
            turning.add(place);
        }
    }
    const served = item => meat(item) ? roastMeat() : make(item);
    // While he cooks the fire is kept low, so that nothing of the food is lost in the flames.
    let flames = null, sunk = 0;
    function lower(dt) {
        if (!flames) return;
        sunk = damp(sunk, spit.visible ? 1 : 0, 9, dt);
        if (sunk < .004 && !spit.visible) sunk = 0;
        flames.scale.set(1 + .10 * sunk, 1 - .36 * sunk, 1 + .10 * sunk);
        if (!sunk) flames = null;
    }
    let now = null, t = 0, last = 0, thing = null, wide = 1, full = V(1, 1, 1), world = null, turned = 0, away = 0, size = 0;
    const bite = V(), spin = new T.Euler(), place = V(), spot = V(), right = V(), left = V(), from = V(), at = V(), box = new T.Box3(), turn = new T.Quaternion(), lain = new T.Quaternion();
    const body = { low: 0, lean: 0, nod: 0, twist: 0, sit: 0 };
    // A point in front of him: to his right, up, ahead.
    const ahead = (x, y, z, out) => { const s = Math.sin(hero.rotation.y), c = Math.cos(hero.rotation.y); return out.set(hero.position.x - x * c + z * s, hero.position.y + y, hero.position.z + x * s + z * c); };
    function drop() {
        if (thing) thing.removeFromParent();
        thing = null;
        chips.count = 0;
        spit.visible = false;
        tools.hide();
    }
    function begin([, kind, item, tile, tool], map) {
        drop();
        // `past`: how much he only passes by it.
        now = { kind, item, tile, tool, past: 0, meat: kind === EAT && meat(item) };
        t = 0;
        world = map;
        if (ails(kind)) return;
        const far = tile >= 0;
        if (far) place.set(tile % 180 * TILE, Math.max(.025, map.height(tile % 180, Math.floor(tile / 180))), Math.floor(tile / 180) * TILE);
        if (kind === COOK) {
            skewer(item);
            spit.position.copy(place);
            flames?.scale.set(1, 1, 1);
            flames = map.root?.children.find(({ userData: { tx, tz } }) => tx === tile % 180 && tz === Math.floor(tile / 180))?.getObjectByName('Flames');
        }
        if (kind === PUT || now.meat || ties(kind, item) || kind === MAKE && !shown(item)) return;
        thing = kind === COOK ? served(item) : make(item);
        thing.traverse(o => { o.castShadow = o.receiveShadow = true; });
        full.copy(thing.scale);
        size = measure(thing, box);
        // In a hand nothing is larger than this.
        wide = Math.min(1, .52 / Math.max(.05, size));
        thing.visible = false;
        if (far) { thing.position.copy(place); thing.rotation.y = tile * 2.399 % (2 * Math.PI); }
        lain.copy(thing.quaternion);
        root.add(thing);
    }
    // From the hand that held it he takes it into the other one, looks at it and puts it away.
    function torch(t, aim, other) {
        const size = smooth(t, .06, .20) * (1 - smooth(aim.share, .45, 1)), over = smooth(t, 1.22, 1.42), c = Math.cos(hero.rotation.y), s = Math.sin(hero.rotation.y);
        if (size < .01) return;
        from.copy(arms.left).lerp(arms.right, other ? 0 : over);
        // Its head leans to where the other hand winds, then up and a little forward.
        const side = lerp(.42, .10, over), on = lerp(.10, .30, over);
        at.set(from.x - side * c + on * s, from.y + 1, from.z + side * s + on * c);
        for (const name of ['stick', 'grass']) {
            const made = tools.along(name, from, at, spot.set(s, 0, c)), much = name === 'grass' ? lerp(.30, 1, smooth(t, .25, 1.15)) : 1;
            made.scale.set(size * much, size, size * much);
        }
    }
    // A blast is two movements, one after the other. `whole`: what is left of the thing's size.
    function part() {
        const { kind } = now, aim = bodyAt(kind, t);
        if (kind === COOK && t >= SPIT) return { kind: GET, t: t - SPIT, aim, whole: 1 };
        if (kind !== BLAST) return { kind, t, aim, whole: 1 };
        bite.copy(place).y += .35;
        scatter(BLAST);
        const second = t >= PIECE;
        return { kind: second ? TAKE : PUT, t: second ? t - PIECE : t, aim, whole: lerp(1, wide, smooth(t, BANG, BANG + .08)) };
    }
    return {
        get kind() { return now?.kind ?? 0; },
        /** Whether it only shows what ails him. */
        get ails() { return !!now && ails(now.kind); },
        /** How far down on the ground he is (gait.js puts his feet before him). */
        get sit() { return body.sit; },
        /** Whether it takes both hands. */
        get both() { return [CHOP, SAW, CUT, MAKE, COOK].includes(now?.kind); },
        /** The hands belong to the game (field.js, fight.js), or the island has changed. */
        stop() { now = null; drop(); },
        /** `deed` of the frame, or nothing. */
        update(deed, map) {
            if (world && map !== world) this.stop();
            if (!deed || deed[0] === last) return;
            last = deed[0];
            begin(deed, map);
        },
        /** Before anything of him is set: how far he has stepped toward the thing, and turned to it. */
        stand(dt, moving, out) {
            if (now) {
                t += dt * (1 + .5 * now.past);
                const { kind } = now;
                if (moving && !walks(kind) && !snatched(kind) || t >= LONG[kind]) this.stop();
                else if (moving && snatched(kind)) now.past = t < .1 ? 1 : damp(now.past, 1, 20, dt);
            }
            const aim = now && now.tile >= 0 && now.past < .5 ? bodyAt(now.kind, t) : null, dx = place.x - out.position.x, dz = place.z - out.position.z, off = Math.hypot(dx, dz);
            if (aim && off > .2) turned += (Math.atan2(Math.sin(Math.atan2(dx, dz) - out.rotation.y - turned), Math.cos(Math.atan2(dx, dz) - out.rotation.y - turned))) * (1 - Math.exp(-15 * dt));
            else if (moving) turned = damp(turned, 0, 14, dt);
            // Large things and trees are not stepped into.
            const reach = aim ? clamp(off - (now.kind === CHOP || now.kind === SAW ? 1.15 : now.kind === BLAST && t < PIECE || now.kind === COOK ? 1.05 : .72), 0, .85) * aim.step : 0;
            away = damp(away, reach, moving ? 24 : 18, dt);
            spit.visible = now?.kind === COOK && t < SPIT;
            lower(dt);
            out.rotation.y += turned;
            if (away > .002) { out.position.x += Math.sin(out.rotation.y) * away; out.position.z += Math.cos(out.rotation.y) * away; }
        },
        /** Between the clips and the legs, which find the ground again (gait.js). */
        bend(dt) {
            const aim = now ? bodyAt(now.kind, t) : null;
            // What stands higher is reached without bending so deep.
            const high = now && now.tile >= 0 && now.kind !== CHOP && now.kind !== SAW ? clamp(1.15 - (place.y - hero.position.y), .3, 1) : 1;
            body.low = damp(body.low, (aim?.low ?? 0) * high, 22, dt);
            body.lean = damp(body.lean, aim?.lean ?? 0, 24, dt);
            body.nod = damp(body.nod, aim?.nod ?? 0, 20, dt);
            // A tremble is too quick to be followed softly.
            body.twist = aim?.twist ?? damp(body.twist, 0, 20, dt);
            body.sit = damp(body.sit, aim?.sit ?? 0, 14, dt);
            const { low, lean, twist } = body;
            if (Math.abs(twist) > .002) { turnBone(hero, chest, Y, twist); turnBone(hero, head, Y, -.6 * twist); }
            if (low < .003 && Math.abs(lean) < .003 && body.sit < .003) return;
            hips.position.y -= .40 * low;
            hips.position.z -= .16 * low + .06 * lean;
            turnBone(hero, hips, X, .42 * low + .35 * lean);
            turnBone(hero, chest, X, .52 * low + .65 * lean);
        },
        /** After the legs and the head: the hands, and what they hold. With a light in his right hand (`other`) the left one does it. */
        hold(dt, other = false) {
            if (Math.abs(body.nod) > .003) turnBone(hero, head, X, body.nod - .45 * body.low);
            tools.hide();
            if (!now) { arms.rest(dt); return; }
            const { kind, t, aim, whole } = part(), { tile, past } = now, far = tile >= 0;
            hero.updateMatrixWorld(true);
            // The pouch hangs on his left hip.
            const side = other ? -1 : 1, pouch = ahead(-.24 * side, .98, .20, from);
            let use;
            if (ails(kind)) {
                if (kind === SHAKE) {
                    // Both hands flung out, to and fro.
                    const flick = .14 * Math.sin(t * 22 + .8);
                    ahead(.66 + flick, 1.02 + flick, .16, right);
                    ahead(-.66 + flick, 1.02 - flick, .16, left);
                    shower();
                } else if (kind === SHIVER) {
                    // Arms across his chest: each hand reaches around the other arm and rubs it, which shows from behind too.
                    const rub = .04 * Math.sin(t * 10);
                    ahead(-.20, 1.27 + rub, .42, right);
                    ahead(.20, 1.17 - rub, .38, left);
                } else for (const [knee, side, hand] of [[knees[0], 1, right], [knees[1], -1, left]]) {
                    // Hands on his knees, the elbows out.
                    if (knee) hand.copy(knee.getWorldPosition(spot)).add(ahead(.05 * side, .10, .09, at).sub(hero.position));
                    else ahead(.20 * side, .60, .26, hand);
                }
            } else if (kind === COOK) {
                // Across his way, and the food goes round on it.
                spit.rotation.y = hero.rotation.y;
                turning.rotation.x = t * 3.2;
                ahead(.20, .86, .60, right);
                ahead(-.20, .86, .60, left);
            } else if (kind === EAT || kind === DRINK) {
                head.getWorldPosition(right);
                spot.set(Math.sin(hero.rotation.y), 0, Math.cos(hero.rotation.y));
                right.addScaledVector(spot, .30).setY(right.y + (kind === DRINK ? .10 : .07));
                ahead(-.10 * side, 1.18, .34, spot);
                right.lerp(spot, 1 - there(t, .22, .46, 1.14, 1.36));
                if (kind === EAT) right.y -= .10 * (there(t, .56, .64, .70, .78) + there(t, .84, .92, .98, 1.06));
            } else if (kind === MAKE) {
                if (ties(kind, now.item)) {
                    // One hand holds the branch, the other winds the grass around its head.
                    const round = t * 11;
                    ahead(.10 + .12 * Math.cos(round), 1.06 + .05 * t, .52 + .10 * Math.sin(round), right);
                    ahead(-.12, .74, .50, left);
                } else {
                    const blow = blowAt(t, [.34, .74, 1.14]);
                    ahead(.16, lerp(1.18, .74, blow), lerp(.44, .56, blow), right);
                    ahead(-.16, .72, .58, left);
                    if (t < 1.24) use = 'hammer';
                }
                // Then he looks at it.
                if (ties(kind, now.item)) ahead(.40, 1.36, .34, spot); else ahead(.02, 1.34, .52, spot);
                right.lerp(spot, smooth(t, 1.24, 1.50)).lerp(pouch, aim.share);
            } else if (kind === CHOP) {
                const blow = blowAt(t, STROKES[CHOP]);
                ahead(lerp(.46, -.06, blow), lerp(1.86, 1.02, blow), lerp(-.02, .70, blow), right);
                ahead(lerp(.20, -.18, blow), lerp(1.58, .92, blow), lerp(.26, .52, blow), left);
                use = 'axe';
            } else if (kind === SAW) {
                const pull = Math.sin((t - .10) * 2 * Math.PI / .40);
                ahead(.10, .72, .62 + .17 * pull, right);
                ahead(-.24, .66, .72, left);
                use = 'saw';
            } else {
                const high = Math.max(.10, Math.min(size * whole * .4, .9));
                ahead((.10 + .14 * past) * side, .34, .62 - .10 * past, right);
                // The powder goes in front of the rock, not into its middle.
                if (far && !(now.kind === BLAST && kind === PUT)) right.lerp(spot.copy(place).setY(place.y + high), 1 - past);
                left.copy(right);
                if (kind === CUT) {
                    // One pulls the plant, the other cuts it off and lets it have the thing.
                    const cut = there(t, .24, .34, .40, .50);
                    ahead(.42 - .55 * cut, .58, .52, spot);
                    right.lerp(spot, .55);
                    if (t < .56) use = now.tool === 96 ? 'machete' : 'knife';
                }
                ahead(.06 * side, 1.20, .42, spot);
                const up = smooth(t, .34 + (kind === CUT ? .18 : 0), .62 + (kind === CUT ? .18 : 0));
                if (kind === PUT) { spot.copy(right); right.x += .14 * Math.cos(hero.rotation.y); left.x -= .14 * Math.cos(hero.rotation.y); }
                else for (const hand of kind === CUT ? [left, right] : [right]) hand.lerp(spot, up).lerp(pouch, aim.share);
            }
            if (other) arms.lead(dt, right, 0, right, aim.right); else arms.lead(dt, right, aim.right, left, aim.left);
            // The tool follows the hands where they really are.
            const c = Math.cos(hero.rotation.y), s = Math.sin(hero.rotation.y);
            if (use === 'axe') tools.along(use, arms.left, arms.right, spot.set(s, -.9, c));
            else if (use === 'saw') tools.along(use, arms.right, spot.set(s, -.12, c).add(arms.right), at.set(0, -1, 0));
            else if (use) tools.show(use, arms, use === 'hammer' ? -.55 : .3);
            if (use && kind !== MAKE) { bite.copy(place).setY(place.y + clamp(size * .3, .15, .7)); bite.lerp(arms.right, kind === CUT ? .7 : .45); scatter(kind); }
            if (now.meat && t > .10 && leftAt(t)) {
                const leg = tools.show('meat', arms, .5);
                leg.scale.setScalar(smooth(t, .10, .26) * leftAt(t));
                if (other) leg.position.copy(arms.left);
            }
            if (ties(kind, now.item)) torch(t, aim, other);
            if (!thing) return;
            thing.visible = aim.item > 0;
            if (!thing.visible) return;
            if (kind === CHOP || kind === SAW) {
                // It shakes at every stroke, then it cracks, and what he can use of it is his.
                const since = STROKES[kind].reduce((s, at) => t >= at ? t - at : s, 9), shake = .05 * Math.exp(-7 * since) * Math.sin(since * 46) + .16 * smooth(t, FALLS, FALLS + .12);
                at.set(Math.cos(hero.rotation.y), 0, -Math.sin(hero.rotation.y));
                thing.quaternion.copy(turn.setFromAxisAngle(at, shake)).multiply(lain);
                const much = 1 - aim.share;
                thing.scale.copy(full).multiplyScalar(Math.max(.001, much));
                thing.position.copy(place).lerp(pouch, aim.share);
                thing.visible = much > .02;
                return;
            }
            const hand = kind === CUT || other ? arms.left : arms.right;
            if (aim.item === 1) { thing.position.copy(place); thing.scale.copy(full).multiplyScalar(whole); return; }
            // From its place into the hand, however far that was.
            const late = kind === CUT ? .18 : 0, caught = kind === TAKE || kind === CUT ? smooth(t, .30 + late, .46 + late) : 1;
            const grown = kind === EAT || kind === DRINK ? smooth(t, .10, .26) * (kind === EAT ? leftAt(t) : 1) : kind === GET ? smooth(t, .30, .40) : kind === MAKE ? smooth(t, 1.36, 1.52) : 1;
            const much = lerp(whole, wide, caught) * grown * (1 - smooth(aim.share, .55, 1));
            thing.scale.copy(full).multiplyScalar(Math.max(.001, much));
            thing.visible = much > .01;
            // Held by its middle.
            box.getCenter(at).multiply(thing.scale);
            turn.setFromAxisAngle(Y, hero.rotation.y + .6);
            if (kind === DRINK) turn.multiply(tip.setFromAxisAngle(X, -.9 * there(t, .44, .66, 1.12, 1.36)));
            thing.quaternion.copy(lain).slerp(turn, caught);
            at.applyQuaternion(thing.quaternion);
            spot.copy(hand).sub(at);
            thing.position.copy(place).lerp(spot, far ? caught : 1);
            if (far && caught < 1) thing.position.y += .5 * Math.sin(Math.PI * caught) * Math.min(1, place.distanceTo(hand) * .5);
        },
    };
}
const tip = new T.Quaternion(), wideness = new T.Vector3();
/** The room a thing takes as it lies, without the poses an animal can take, and how long that is across. */
function measure({ geometry: { attributes: { position } }, scale }, box) { return box.setFromBufferAttribute(position).getSize(wideness).multiply(scale).length(); }
