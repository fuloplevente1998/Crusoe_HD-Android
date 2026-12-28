import * as T from 'three';
import { TILE } from './landscape.js';

// beasts.js models forward along +Z and up along +Y. Distances are local
// model units, before itemScale. Stride is one complete cycle of the same paw.
const gait = {
    goat:      { stride: .83, lift: .105, lag: .08, chest: .725 },
    jaguar:    { stride: 1.04, lift: .081, lag: .17, chest: .562 },
    peccary:   { stride: .69, lift: .074, lag: .07, chest: .562 },
    porcupine: { stride: .56, lift: .066, lag: .13, chest: .562 },
    gator:     { stride: .58, lift: .047, lag: .12 },
    turtle:    { stride: .44, lift: .042, lag: .19 },
    iguana:    { stride: .52, lift: .055, lag: .06 },
};
const birds = { parrot: .37, toucan: .41, gull: .43, pelican: .53, ibis: .57 };
const tau = 2 * Math.PI;
const smooth = T.MathUtils.smoothstep;
const shapes = new WeakMap();

// The GLB is shared and also used by the static overview. Build relative
// targets once per species. Three applies them to shadows and ray hits too.
// Snakes mark their body vertices with the ring they sit on (see beasts.js).
export const RING = 9;
export function wildlifeGeometry(name, source) {
    if (!source.attributes.color) return source;
    if (shapes.has(source)) return shapes.get(source);
    const geometry = source.clone();
    const {position, grain} = geometry.attributes;
    // The native engine takes up to ten (thing.mat).
    const count = gait[name] ? 10 : birds[name] ? 8 : name === 'crab' ? 6 : name === 'shark' ? 2 : 4;
    const targets = Array.from({length: count}, () =>
        new T.BufferAttribute(new Float32Array(position.count * 3), 3));
    const spine = name === 'snake' || name === 'boa' ? coil() : null;
    for (let i=0; i<position.count; i++) {
        const x=position.getX(i), y=position.getY(i), z=position.getZ(i);
        if (gait[name]) quadruped(name, targets, i, x, y, z);
        else if (birds[name]) bird(name, targets, i, x, y, z);
        else if (name === 'crab') crab(targets, i, x, y, z);
        else if (name === 'shark') shark(targets, i, x, y, z);
        else if (spine) serpent(spine, name === 'boa' ? .088 : .062, targets, i, x, y, z, grain ? Math.round(grain.getZ(i)-RING) : -1);
    }
    geometry.morphTargetsRelative = true;
    geometry.morphAttributes.position = targets;
    // Signed influences and combined poses can reach beyond any single target.
    // Three otherwise sums all positive axes of the relative targets,
    // incorrectly moving the bounding centre several metres beyond the feet.
    if (!source.boundingBox) source.computeBoundingBox();
    geometry.boundingBox = source.boundingBox.clone().expandByScalar(spine ? .68 : .55);
    geometry.boundingSphere = geometry.boundingBox.getBoundingSphere(new T.Sphere());
    shapes.set(source, geometry);
    return geometry;
}

function quadruped(name, m, i, x, y, z) {
    const {chest} = gait[name];
    const side = x < 0 ? 0 : 1;
    const leg = z > 0 ? side : 3-side; // LF, RF, RH, LH
    let weight;
    if (chest) {
        // Keep the entire paw rigid below the ankle, taper toward the shoulder.
        weight = (1-smooth(y,.15,.44))*smooth(Math.abs(z),.06,.14)*(1-smooth(Math.abs(z),.54,.66));
        const muzzle = smooth(z,.36,.63) * smooth(y,.15,.34);
        const tail = smooth(-z,.56,1.14);
        const torso = smooth(y,.18,chest);
        // 8 lifts the head, 9 turns it to the left; the tail and the breath go with that.
        m[8].setXYZ(i,0,.19*muzzle,-.03*muzzle);
        m[9].setXYZ(i,x*.033*torso-.15*tail+.62*Math.max(0,z-.34)*muzzle,.018*torso+.046*tail,-.62*x*muzzle);
    } else {
        const limb = smooth(Math.abs(x),.22,.44)*(1-smooth(y,.11,.21));
        weight = limb * (1-smooth(Math.abs(z),.35,.49));
        const head = smooth(z,.34,.62), tail = smooth(-z,.32,1.42);
        m[8].setXYZ(i,0,.12*head+.009*y,.01*head);
        m[9].setXYZ(i,.5*Math.max(0,z-.32)*head-.15*tail,0,-.5*x*head);
    }
    m[leg*2].setXYZ(i,0,0,weight);
    m[leg*2+1].setXYZ(i,0,weight,0);
}

function bird(name, m, i, x, y, z) {
    const tall = name === 'ibis' || name === 'pelican';
    const h = tall ? .46 : .29;
    const foot = (1-smooth(y,.045,h*.73))*(1-smooth(Math.abs(z),.14,.24));
    const side = x < 0 ? 0 : 2;
    m[side].setXYZ(i,0,0,foot);
    m[side+1].setXYZ(i,0,foot,0);
    const head = smooth(y,h+.04,h+(tall ? .36 : .18))*smooth(z,-.04,.16);
    const wing = smooth(Math.abs(x),.135,.22)*(1-smooth(z,.09,.22))*smooth(y,.06,h-.06);
    m[4].setXYZ(i,head*.026,head*.029,head*.036);
    // 6 stretches the neck, 7 turns the head to the left.
    m[6].setXYZ(i,0,head*(tall ? .10 : .055),0);
    m[7].setXYZ(i,.7*z*head,0,-.7*x*head);
    m[5].setXYZ(i,Math.sign(x)*wing*.088,wing*.053,0);
}

function crab(m,i,x,y,z) {
    // Its claws are what lies in front of the shell.
    const claw = smooth(z,.21,.32)*smooth(Math.abs(x),.05,.14);
    const foot = smooth(Math.abs(x),.24,.39)*(1-smooth(y,.03,.19))*(1-smooth(z,.19,.27));
    const pair = (x>0) !== (Math.abs(z)<.08 || z<-.19) ? 0 : 2;
    m[pair].setXYZ(i,foot,0,0);
    m[pair+1].setXYZ(i,0,foot,0);
    m[x < 0 ? 4 : 5].setXYZ(i,Math.sign(x)*claw*.030,claw*.085,claw*.020);
}

function shark(m,i,x,y,z) {
    const tail = smooth(-z,.14,1.26);
    m[0].setXYZ(i,tail*.19,0,0);
    m[1].setXYZ(i,0,.07*smooth(Math.abs(x),.27,.77),0);
}

// Centres and transported cross sections of the coiled body, tail to neck.
// beasts.js models the skin around them, so a ring moves as one when uncoiling.
export function coil() {
    const count = 106, centers = [];
    for (let k = 0; k < count; k++) {
        const j = k/3, a = j*.42, r = .37-j*.007;
        const turn = new T.Vector3(r*Math.cos(a), .077+j*.008, -r*Math.sin(a));
        if (j > 33) turn.lerp(new T.Vector3(0,.497,-.029), Math.min(1,j-33));
        if (j > 34) turn.lerp(new T.Vector3(0,.614,.186), j-34);
        centers.push(turn);
    }
    let up = new T.Vector3(0,1,0);
    return centers.map((center, j) => {
        const axis = centers[Math.min(j+1,count-1)].clone().sub(centers[Math.max(0,j-1)]).normalize();
        const side = axis.clone().cross(up).normalize();
        up = side.clone().cross(axis);
        return { center, up, side };
    });
}

function serpent(spine, radius, m, i, x, y, z, ring) {
    let u = 1;
    let dx = 0, dy = -.36, dz = .55;
    if (ring>=0) {
        const {center, up, side} = spine[ring];
        const a = x-center.x, b = y-center.y, c = z-center.z;
        u = ring/(spine.length-1);
        dx = -(side.x*a+side.y*b+side.z*c)-x;
        dy = up.x*a+up.y*b+up.z*c+radius+.008+.08*smooth(u,.86,1)-y;
        dz = 1.48*(u-.5)-z;
    }
    const phase = u*tau*1.6;
    m[0].setXYZ(i,.165*Math.sin(phase),0,0);
    m[1].setXYZ(i,.165*Math.cos(phase),0,0);
    m[2].setXYZ(i,dx,dy,dz);
    m[3].setXYZ(i,0,.022*smooth(y,.29,.55),.026*smooth(y,.29,.55));
}

// Constant backward speed during contact cancels the root's forward
// travel. A smooth return (matching both endpoint velocities) lifts the paw.
function step(weights, index, cycle, stride, lift, amount) {
    const t = cycle - Math.floor(cycle);
    const contact = .56;
    const swing = Math.max(0, (t-contact)/(1-contact));
    weights[index] = (contact*.5 - t + swing*swing*(3-2*swing))*stride*amount;
    weights[index+1] = 16*swing*swing*(1-swing)*(1-swing)*lift*amount;
}

export function startAnimal(model, name) {
    model.userData.motion = {
        name, seed: 0, from: -1, heading: model.rotation.y,
        turn: 0, direction: 1, frame: -1,
        // How far it has come since it set out, for its legs, and whether this step follows another.
        went: 0, on: false,
        // How uneasy he makes it (Wary.java; below 0 it attacks), and what is seen of that.
        want: 0, eye: 0, head: 0, spin: 0,
        // Its step is one of a flight.
        runs: false,
    };
}

// Start each turn from the previous pose. A fresh view opened mid-glide
// already has a direction and must not replay a turn from an arbitrary yaw.
export function faceTravel(model, origin, dx, dz, retained, on = false) {
    const motion = model.userData.motion;
    if (origin === motion.from) return;
    motion.from = origin;
    // The native step survives a view change, the mesh may not. Pick the
    // same lead foot on both paths without ever advancing a local counter.
    const seed = Math.sin((origin+1)*12.9898 + model.userData.id*78.233)*43758.5453;
    motion.on = on && retained;
    motion.went = motion.on ? motion.went + (motion.far ?? 1)*TILE/model.scale.x : 0;
    motion.far = Math.hypot(dx,dz);
    if (!motion.on) motion.seed = seed - Math.floor(seed);
    let yaw = Math.atan2(dx,dz);
    motion.direction = 1;
    if (motion.name === 'crab') {
        yaw -= Math.PI/2;
        if (Math.cos(yaw-model.rotation.y)<0) {
            yaw += Math.PI;
            motion.direction = -1;
        }
    }
    motion.heading = yaw;
    const delta = model.rotation.y-yaw;
    motion.turn = retained ? Math.atan2(Math.sin(delta),Math.cos(delta)) : 0;
}

// It has noticed someone at hx, hz: the head turns first, then the body follows.
export function watchHim(model, hx, hz, dt) {
    const { motion } = model.userData, { damp, clamp } = T.MathUtils, uneasy = Math.abs(motion.want);
    motion.eye = damp(motion.eye, motion.want, uneasy > Math.abs(motion.eye) ? 6 : 1.6, dt);
    if (Math.abs(motion.eye) < .004 && !motion.want) { motion.eye = motion.head = motion.spin = 0; return; }
    const off = Math.atan2(hx - model.position.x, hz - model.position.z) - model.rotation.y - (motion.name === 'crab' ? Math.PI / 2 : 0);
    const rest = Math.atan2(Math.sin(off), Math.cos(off)), seen = uneasy > .12 && motion.from === -1;
    motion.head = damp(motion.head, seen ? clamp(rest / .62, -1, 1) : 0, seen ? 7 : 3, dt);
    // Standing it turns until it can see him with both eyes; a turtle takes its time.
    const quick = motion.name === 'turtle' ? .5 : motion.name === 'snake' || motion.name === 'boa' ? 1.6 : 3.2;
    motion.spin = damp(motion.spin, seen && uneasy > .3 && Math.abs(rest) > .5 ? Math.sign(rest) * quick * Math.min(1, Math.abs(rest)) : 0, 9, dt);
    model.rotation.y += motion.spin * dt;
}

// `joined`: 1 it comes from another step, 2 it goes on after this one, so the legs keep going (Roam.java).
export function poseAnimal(model, seconds, progress=1, joined=0) {
    const motion = model.userData.motion;
    const {name, seed, head, spin} = motion, eye = Math.max(0, motion.eye), threat = Math.max(0, -motion.eye);
    if (motion.from !== -1) {
        model.rotation.y = motion.heading + motion.turn*(1-smooth(progress,0,motion.on ? .4 : .19));
        if (progress === 1) motion.from = -1;
    }
    const weights = model.morphTargetInfluences;
    if (!weights) return;
    // A continuous offset at the interpolated position also survives
    // recreation. Keep breathing independent of the footfall seed.
    const {x,z} = model.position;
    const clock = seconds + .9*Math.sin(.28*seconds + .31*x - .25*z + model.userData.id);
    const amount = (joined & 1 ? 1 : smooth(progress,0,.085))*(joined & 2 ? 1 : 1-smooth(progress,.915,1));
    const distance = motion.went + progress*(motion.far ?? 1)*TILE/model.scale.x;
    const profile = gait[name];
    if (profile) {
        // Fleeing it leaps: longer strides, the fore feet nearly together.
        const { lag } = profile, stride = profile.stride*(motion.runs ? 1.7 : 1), lift = profile.lift*(motion.runs ? 1.5 : 1), pair = motion.runs ? .16 : .5;
        const cycle = distance/stride + seed;
        if (amount) {
            step(weights,0,cycle,stride,lift,amount);
            step(weights,2,cycle+pair,stride,lift,amount);
            step(weights,4,cycle+(motion.runs ? .5 : lag),stride,lift,amount);
            step(weights,6,cycle+(motion.runs ? .5 : lag)+pair,stride,lift,amount);
            if (motion.runs) model.position.y += .13*model.scale.y*Math.max(0, Math.sin(tau*(cycle-.1)));
        } else if (Math.abs(spin) > .05) {
            // Turning on the spot it lifts its feet.
            const beat = clock*1.7, much = Math.min(1, Math.abs(spin)*.7);
            for (let leg = 0; leg < 4; leg++) step(weights, leg*2, beat + (leg % 2)*.5, .12, lift*.6, much);
        } else weights.fill(0,0,8);
        // Head up at once when it has seen him; the jaguar and the alligator duck instead. Restless, it cannot keep still.
        const nerves = smooth(eye, .45, .9)*(1-amount);
        weights[8] = (.10*Math.sin(clock*2.35) + .08*amount*Math.sin(2*tau*cycle)) + smooth(eye, .08, .3)*(1-.5*amount) - .8*threat + .12*nerves*Math.sin(clock*7.3);
        weights[9] = (.26*Math.sin(clock*1.35) + .2*amount*Math.sin(tau*cycle))*(1-Math.min(1, Math.abs(motion.eye)*1.6)) + head + .10*nerves*Math.sin(clock*9.1);
    } else if (birds[name] || name === 'crab') {
        const crab = name === 'crab', stride = crab ? .32 : birds[name];
        const cycle = distance/stride + seed;
        const signed = stride*motion.direction;
        if (amount) {
            step(weights,0,cycle,signed,.051,amount);
            step(weights,2,cycle+.5,signed,.051,amount);
        } else weights.fill(0,0,4);
        if (crab) {
            weights[4] = Math.sin(2.7*clock)*.47 + amount*.42*Math.sin(tau*cycle);
            weights[5] = Math.cos(2.1*clock)*.51 - amount*.42*Math.sin(tau*cycle);
            // It threatens with its claws.
            const raised = smooth(eye, .1, .6);
            weights[4] += 1.5*raised;
            weights[5] += 1.5*raised;
        } else {
            const flutter = smooth(Math.sin(1.7*clock),.68,1);
            weights[4] = .48*Math.sin(3.1*clock) + .48*amount*Math.cos(2*tau*cycle);
            const nerves = smooth(eye, .45, .9);
            weights[5] = .12*Math.sin(3*clock) + flutter*.38 + amount*.48 + nerves*(.5+.5*Math.sin(clock*11));
            weights[6] = smooth(eye, .08, .3);
            weights[7] = head;
        }
    } else if (name === 'shark') {
        weights[0] = Math.sin(clock*2.4);
        weights[1] = Math.sin(clock*1.8)*.55;
    } else {
        const phase = clock*1.4 + distance*(name === 'boa' ? 3.4 : 4.7);
        const amplitude = .09+.91*amount;
        weights[0] = amplitude*Math.cos(phase);
        weights[1] = amplitude*Math.sin(phase);
        weights[2] = .94*(joined & 1 ? 1 : smooth(progress,0,.16))*(joined & 2 ? 1 : 1-smooth(progress,.84,1));
        // Before it strikes it draws itself up.
        weights[3] = Math.sin(2.2*clock) + 5*threat;
    }
}
