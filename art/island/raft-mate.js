import * as T from 'three';
import { fridayBody } from './friday-figure.js';
import { arm, skinOf } from './friday.js';
import { TILE } from './landscape.js';

// Friday sitting down. On the raft he sits at the front edge with his feet over the water,
// looks where they go, and now and then round to Robinson. In the hut he has a stool.
const { sin, cos, PI, min, atan2 } = Math;
const { damp, clamp, smoothstep } = T.MathUtils;
const nearest = angle => atan2(sin(angle), cos(angle)), SAIL = 138;
// Where his hips are on the raft, and the height of what he sits on (camp-ships.js).
const seats = { sail: [.43, .515, .78], plain: [.35, .372, 1.03] };
const rests = [
    { wrist: [.225, 1.030, .285], elbow: [.8, -.2, -.7], turn: .3, bend: .15, tilt: -.9 },
    { wrist: [.255, 1.035, .250], elbow: [.9, -.2, -.6], turn: .2, bend: .10, tilt: -.9 },
];

export function raftMate(world, hero) {
    const { model, mesh, sit, dispose, fire } = seated(world, hero);
    return {
        model, mesh, dispose,
        animate(dt, { x, z, face = 0, raftArt }) {
            const [sx, high, sz] = raftArt === SAIL ? seats.sail : seats.plain;
            model.position.set(x * TILE + sx * cos(face) + sz * sin(face), 0, z * TILE - sx * sin(face) + sz * cos(face));
            sit(dt, face, high);
            // His own small fire light belongs to the land.
            fire.glow.value = 0;
        },
    };
}
// `high` is what he sits on, over the place of the model; `friend` the way to Robinson, `shin`
// how far his shins are drawn back, `swing` how much they dangle.
export function seated(world, hero) {
    const { material, fire } = skinOf(hero, world), { root: model, mesh, bone } = fridayBody(material);
    mesh.customDepthMaterial = hero.getObjectByName('Beach')?.customDepthMaterial;
    const hands = [arm(bone, 'L', -1), arm(bone, 'R', 1)];
    let seconds = 0, look = 0, nod = 0, eyes = 0, lean = 0, aim = 0, down = 0, left = 2, blink = 2, dice = .41, before = NaN, grin = .5;
    const chance = (a = 0, b = 1) => a + (b - a) * (dice = (dice * 9301 + .49297) % 1);
    return {
        model, mesh, fire,
        sit(dt, face, high, { friend = -1.28, shin: bent = 1.30, swing: dangle = .07, foot: sole = .18 } = {}) {
            seconds += dt;
            model.rotation.y = face;
            const veer = dt > 0 && before === before ? clamp(nearest(face - before) / dt, -1, 1) : 0;
            before = face;
            lean = damp(lean, veer * .16 + .020 * sin(seconds * 1.35), 2.6, dt);
            if ((left -= dt) < 0) {
                const what = chance();
                // Ahead, over the sea to one side, down at the water, or back to his friend.
                [aim, down] = what < .40 ? [chance(-.35, .35), chance(-.06, .06)] : what < .66 ? [chance(.5, 1.0) * (chance() < .6 ? 1 : -1), -.02] : what < .80 ? [chance(-.3, .3), .42] : [friend, -.10];
                left = what < .80 ? chance(2, 4.5) : chance(1.6, 3);
            }
            look = damp(look, aim, 3.6, dt);
            nod = damp(nod, down, 3.2, dt);
            eyes = damp(eyes, clamp(aim - look, -.4, .4), 16, dt);
            grin = damp(grin, aim < -1 ? 1.1 : .45, 4, dt);
            const breath = sin(seconds * 1.6), round = smoothstep(-look, .9, 1.25);
            bone.Hips.position.set(0, high + .092, 0);
            bone.Hips.rotation.set(-.05, 0, .5 * lean);
            bone.Chest.rotation.set(.14 - .012 * breath, .22 * look - .25 * round, -.9 * lean, 'YXZ');
            bone.Chest.scale.set(1 + .006 * breath, 1, 1 + .020 * breath);
            bone.Head.rotation.set(-.08 + nod + .010 * breath, .72 * look, .3 * lean - .05 * look, 'YXZ');
            bone.Head.scale.set(1 / bone.Chest.scale.x, 1, 1 / bone.Chest.scale.z);
            for (const eye of [bone.EyeL, bone.EyeR]) eye.rotation.y = eyes;
            if ((blink -= dt) < -.17) blink = chance(2.2, 5.2);
            bone.Lids.rotation.x = blink < 0 ? 1.04 * sin(PI * min(1, -blink / .17)) ** .6 : 0;
            bone.Smile.position.y = bone.Smile.userData.rest.y + .0105 * grin;
            // The thighs lie forward, the shins hang and swing a little with the swell.
            for (let i = 0; i < 2; i++) {
                const e = i ? 1 : -1, swing = dangle * sin(seconds * 1.1 + i * 1.9);
                const thigh = i ? bone.ThighR : bone.ThighL, shin = i ? bone.ShinR : bone.ShinL, foot = i ? bone.FootR : bone.FootL;
                thigh.rotation.set(-1.50, 0, e * .10, 'YXZ');
                shin.rotation.set(bent + swing, 0, e * -.10);
                foot.rotation.set(sole - swing, 0, 0);
            }
            for (let i = 0; i < 2; i++) hands[i](dt, rests[i], 5, .004 * breath);
        },
        dispose() { mesh.skeleton.dispose(); },
    };
}
