import * as T from 'three';
import { mergeGeometries } from 'three/addons/utils/BufferGeometryUtils.js';
import { fireClock, firePower, flames } from './fire.js';
import { itemShape } from './items.js';
import { mix, Sculpt, tone } from './sculpt.js';

// What Robinson holds up in the dark: 1 the lantern, 2 a burning torch
// (Exposure.lamp). It lights the ground through the one light of the nearest
// campfire, so at a fire the fire wins and nothing is paid for a second light.
const LANTERN = 1, TORCH = 2;
const { damp } = T.MathUtils;

const { sin, cos, PI } = Math;
const STRAW = [0xc8aa66, 0xa08045, 0xdfca92, 0x846636];

/** The branch of a torch, held at a third of its length. */
export function torchStick() {
    const s = new Sculpt(3);
    s.tube([[0, -.21, 0], [.012, .02, .008], [-.010, .24, 0], [0, .46, 0]], [.022, .032], (t, u) => tone(0x7d5230, .72 + .5 * Math.abs(sin(u * 9 + t * 14))), 'wood', { sides: 7, steps: 5 });
    s.tube([[-.006, .12, 0], [.035, .17, .012], [.050, .215, .018]], [.014, .007], 0x6a4426, 'wood', { sides: 5, steps: 2 });
    return s.geometry();
}
/** Its head: dry grass, bent over and tied with two turns of it. A burning one is black at the tips. */
export function torchHead(burnt = false) {
    const s = new Sculpt(5), ash = (hex, y) => burnt ? mix(hex, 0x2a180d, 2.6 * (y - .46) / .2) : hex;
    s.lathe([[.030, .30], [.046, .335], [.040, .365], [.060, .42], [.068, .48], [.060, .54], [.034, .575], [0, .58]], (x, y, z) => ash(tone(STRAW[Math.round((Math.atan2(x, z) + PI) * 2) % 4], .45 + .30 * Math.abs(sin(Math.atan2(x, z) * 9))), y), 'straw', { sides: 14, bump: (a, y) => 1 + .07 * sin(a * 7 + y * 30) });
    for (let i = 0; i < 40; i++) {
        const a = i * 2.39996, up = i < 31, r = up ? i < 20 ? .050 : .060 : .036, y = up ? i < 20 ? .375 : .47 : .345, long = (up ? i < 20 ? .20 : .15 : .12) + .06 * s.random();
        s.leaf([r * sin(a), y, r * cos(a)], [(up ? .30 : .8) * sin(a), up ? 1 : -.75, (up ? .30 : .8) * cos(a)], long, .017, (p, q) => ash(STRAW[i % 4], q), { droop: up ? .06 : -.05, steps: 2 });
    }
    for (const y of [.350, .368]) s.at([0, y, 0], [.10, y * 40, 0], 1, c => c.coil(.044, .010, 1.15, 0x7a4c22, 'straw', { rise: .008, steps: 8 }));
    return s.geometry();
}

function halo() {
    const picture = document.createElement('canvas');
    picture.width = picture.height = 64;
    const c = picture.getContext('2d'), light = c.createRadialGradient(32, 32, 0, 32, 32, 32);
    for (const [at, colour] of [[0, '#ffdf9ccc'], [.18, '#ffb65488'], [.5, '#ff8a2a2b'], [1, '#ff7a1800']]) light.addColorStop(at, colour);
    c.fillStyle = light;
    c.fillRect(0, 0, 64, 64);
    return new T.Sprite(new T.SpriteMaterial({ map: new T.CanvasTexture(picture), blending: T.AdditiveBlending, transparent: true, depthWrite: false, fog: false }));
}

// Where the upper arm and the forearm point, in the frame of the chest (which
// looks along -z). The model names its sides from the front: L is his right hand.
const raised = {
    [LANTERN]: [new T.Vector3(.62, -.70, -.34), new T.Vector3(.36, .40, -.84)],
    [TORCH]: [new T.Vector3(.74, -.56, -.36), new T.Vector3(.34, .84, -.42)],
};
for (const pose of Object.values(raised)) pose.forEach(v => v.normalize());

export function heldLight(hero, kit) {
    const arm = hero.getObjectByName('ArmL'), forearm = hero.getObjectByName('ForearmL');
    const Y = new T.Vector3(0, 1, 0), turn = new T.Quaternion(), restArm = arm.quaternion.clone();
    const restDirection = Y.clone().applyQuaternion(restArm), poses = {};
    for (const [kind, [upper, lower]] of Object.entries(raised)) {
        const a = turn.setFromUnitVectors(restDirection, upper).clone().multiply(restArm);
        const local = lower.clone().applyQuaternion(a.clone().invert());
        poses[kind] = [a, new T.Quaternion().setFromUnitVectors(Y, local)];
    }
    const matte = new T.MeshLambertMaterial({ vertexColors: true });
    const held = new T.Group(), glow = halo();
    const torch = new T.Mesh(mergeGeometries([torchStick(), torchHead(true)]), matte), flame = flames();
    flame.scale.setScalar(.36);
    flame.position.y = .47;
    torch.add(flame);
    const lantern = new T.Group();
    let ready = false;
    held.add(torch, lantern, glow);
    held.visible = false;
    hero.add(held);
    held.traverse(o => { o.castShadow = o.receiveShadow = false; o.frustumCulled = false; });
    let weight = 0, kind = 0, power = 0, stuck = 0, lit = false;
    const hand = new T.Vector3(), spot = new T.Vector3();
    const fire = new T.Vector2(), mine = new T.Vector2();
    return {
        held,
        // The ground has one light. Where the campfire of the game burns is given back before anyone asks for it
        // again: his own place would be taken for a fire, and shine there while he walks on.
        release(hearth) {
            if (lit && hearth.equals(mine)) hearth.copy(fire);
            lit = false;
        },
        // How bright it is now, for the walls of the hut.
        get power() { return power; },
        // The lantern is only modelled for someone who owns one.
        carry(next) {
            if (next === LANTERN && !ready) {
                ready = true;
                const shape = itemShape('lantern', kit.getObjectByName('lantern').geometry), body = new T.Mesh(shape, matte);
                body.scale.setScalar(.36);
                body.position.y = -1.24 * .36;
                lantern.add(body);
            }
            if (next) kind = next;
            this.on = !!next;
        },
        on: false,
        // Both hands are needed for something else: he sticks it into the ground beside him, and it burns on there.
        lent: false,
        // After the clips and the legs have moved him, before the light is used. `floor(x, z)` is how high the ground lies.
        update(dt, hearth, floor) {
            const up = this.on && !this.lent;
            weight = damp(weight, up ? 1 : 0, up ? 7 : 10, dt);
            if (weight < .004) weight = 0;
            stuck = damp(stuck, this.on && this.lent ? 1 : 0, 13, dt);
            if (stuck < .004) stuck = 0;
            held.visible = weight > .3 || this.on && stuck > .02;
            if (!weight && !this.on) { power = 0; return; }
            const [a, b] = poses[kind];
            arm.quaternion.slerp(a, weight);
            forearm.quaternion.slerp(b, weight);
            forearm.updateWorldMatrix(true, false);
            hand.set(0, .41, .02).applyMatrix4(forearm.matrixWorld);
            hero.worldToLocal(hand);
            held.position.copy(hand);
            const s = fireClock.value, burning = kind === TORCH;
            torch.visible = burning;
            lantern.visible = !burning;
            torch.rotation.set(.16, 0, -.14);
            lantern.rotation.set(.05 * Math.sin(s * 2.3), 0, .06 * Math.sin(s * 1.7));
            if (stuck) {
                // It stays where it stands while he turns and steps; a longer way it goes along with him.
                const at = hero.position, c = Math.cos(hero.rotation.y), sn = Math.sin(hero.rotation.y);
                if (stuck < .3 && this.lent || Math.hypot(spot.x - at.x, spot.z - at.z) > 1.6) {
                    spot.set(at.x - .62 * c - .10 * sn, 0, at.z + .62 * sn - .10 * c);
                    spot.y = (floor ? Math.max(floor(spot.x, spot.z), at.y - .4) : at.y) + (burning ? .16 : .45);
                }
                hero.updateMatrixWorld(true);
                held.position.lerp(hero.worldToLocal(hand.copy(spot)), stuck);
            }
            const flicker = burning ? 1 + .10 * Math.sin(s * 9.1) + .06 * Math.sin(s * 14.3) : 1 + .02 * Math.sin(s * 5);
            glow.position.set(burning ? .09 : 0, burning ? .62 : -.29, burning ? .10 : 0);
            glow.scale.setScalar((burning ? 1.7 : 1.25) * flicker);
            glow.material.opacity = Math.max(weight, stuck);
            // Fades in as the light of a campfire is left behind.
            const wanted = this.on ? (burning ? .25 : .21) : 0;
            power = damp(power, firePower.value > .12 ? 0 : wanted, 5, dt);
            if (power * flicker > firePower.value) {
                firePower.value = power * flicker;
                fire.copy(hearth);
                hearth.copy(mine.set(hero.position.x, hero.position.z));
                lit = true;
            }
        },
    };
}
