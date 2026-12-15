import * as T from 'three';
import { TILE } from './landscape.js';

// fauna.py exports forward along +Z and up along +Y. Distances are local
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
// supplies.py fish face +X in the GLB, tail at -X. They were static items;
// stage 4 gives them a swim sway and painted scale/belly detail.
export const fish = new Set(['silverFish','brownFish','blueFish','yellowFish','puffer','goldfish']);
const tau = 2 * Math.PI;
const smooth = T.MathUtils.smoothstep;
const shapes = new WeakMap();

// The GLB is shared and also used by the static overview. Build relative
// targets once per species. Three applies them to shadows and ray hits too.
export function wildlifeGeometry(name, source) {
    if (!source.attributes.color) return source;
    if (shapes.has(source)) return shapes.get(source);
    const geometry = source.clone();
    const {position, color} = geometry.attributes;
    const count = gait[name] ? 10 : (birds[name] || name === 'crab') ? 6 : name === 'shark' || fish.has(name) ? 2 : 4;
    const targets = Array.from({length: count}, () =>
        new T.BufferAttribute(new Float32Array(position.count * 3), 3));
    const paint = new T.Color();
    const spine = name === 'snake' || name === 'boa' ? serpentSpine() : null;
    for (let i=0; i<position.count; i++) {
        const x=position.getX(i), y=position.getY(i), z=position.getZ(i);
        paint.fromBufferAttribute(color,i);
        if (gait[name]) quadruped(name, targets, i, x, y, z, paint);
        else if (birds[name]) bird(name, targets, i, x, y, z, paint);
        else if (name === 'crab') crab(targets, i, x, y, z, paint);
        else if (name === 'shark') shark(targets, i, x, y, z, paint);
        else if (fish.has(name)) swimmer(name, targets, i, x, y, z, paint);
        else if (spine) serpent(spine, name === 'boa' ? .088 : .058, targets, i, x, y, z, paint);
        color.setXYZ(i, paint.r, paint.g, paint.b);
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

function quadruped(name, m, i, x, y, z, paint) {
    const {chest} = gait[name];
    const side = x < 0 ? 0 : 1;
    const leg = z > 0 ? side : 3-side; // LF, RF, RH, LH
    let weight;
    if (chest) {
        // Keep the entire paw rigid below the ankle, taper toward the shoulder.
        weight = (1-smooth(y,.15,.44))*smooth(Math.abs(z),.06,.14)*(1-smooth(Math.abs(z),.54,.66));
        const muzzle = smooth(z,.36,.63);
        const tail = smooth(-z,.56,1.14);
        const torso = smooth(y,.18,chest);
        m[8].setXYZ(i,x*.033*torso,.018*torso+.032*muzzle,.018*muzzle);
        m[9].setXYZ(i,.15*tail+.044*muzzle,.046*tail,0);
        // Warm ridge light and darker socks. Preserve the jaguar's painted spots.
        paint.multiplyScalar(.72+.42*smooth(y,.07,chest+.19));
        // Painted finish (stage 4): dark dorsal line, warm flank, dark paws.
        const dorsal = (1-smooth(Math.abs(x),.03,.16))*smooth(y,chest-.06,chest+.22);
        paint.multiplyScalar(1-.24*dorsal);
        paint.lerp(gold,.10*smooth(Math.abs(x),.12,.3)*smooth(y,.3,chest));
        if (y<.12) paint.multiplyScalar(.62+.38*smooth(y,.02,.12));
        if (name === 'goat') {
            // Pale bib and narrow blaze, keeping eyes, muzzle and horns dark.
            if (paint.r>.25) {
                const bib = smooth(z,.31,.52)*(1-smooth(y,.65,1.03))*smooth(y,.34,.54);
                const blaze = smooth(z,.74,.83)*(1-smooth(Math.abs(x),.025,.108));
                paint.lerp(cream,.77*Math.max(bib,blaze));
            }
            if (y<.29 && y>.14) paint.multiplyScalar(.57);
        } else if (name === 'peccary') {
            const collar = 1-smooth(Math.abs(z-.31+.46*(y-.52)),.032,.094);
            paint.lerp(cream,.65*collar*smooth(y,.28,.48));
            if (z>.89 && y<.7) paint.lerp(snout,.65);
        } else if (name === 'porcupine') {
            paint.lerp(cream,.54*smooth(y,.91,1.14));
            if (z>.66) paint.multiplyScalar(1.38);
        } else if (paint.r>.2) {
            const belly = smooth(y,.2,.29)*(1-smooth(y,.34,.56));
            const toes = (1-smooth(y,.07,.155))*smooth(z,.24,.46);
            paint.lerp(cream,.65*Math.max(belly,toes));
        }
    } else {
        const limb = smooth(Math.abs(x),.22,.44)*(1-smooth(y,.11,.21));
        weight = limb * (1-smooth(Math.abs(z),.35,.49));
        const head = smooth(z,.34,.62), tail = smooth(-z,.32,1.42);
        m[8].setXYZ(i,0,.027*head+.009*y,.026*head);
        m[9].setXYZ(i,tail*.15+head*.028,0,0);
        if (name === 'turtle') {
            paint.multiplyScalar(.83+.42*smooth(y,.21,.53));
            // Pale plastron and a warm shell rim.
            paint.lerp(cream,.55*(1-smooth(y,.06,.2)));
            paint.lerp(gold,.28*smooth(Math.abs(x),.3,.48)*smooth(y,.18,.4));
        } else if (y<.1) paint.lerp(cream,.4*(1-smooth(y,.02,.1)));
        else {
            const band = .5+.5*Math.cos(z*21+Math.abs(x)*5);
            paint.multiplyScalar(.7+.43*smooth(y,.03,.35)+.16*band);
            if (name === 'iguana' && y>.25 && z<.31) paint.lerp(gold,.35*band);
        }
    }
    m[leg*2].setXYZ(i,0,0,weight);
    m[leg*2+1].setXYZ(i,0,weight,0);
}

const cream = new T.Color(0xffe6ad), snout = new T.Color(0xd0846d), gold = new T.Color(0xffbd3c);

function bird(name, m, i, x, y, z, paint) {
    const tall = name === 'ibis' || name === 'pelican';
    const h = tall ? .46 : .29;
    const foot = (1-smooth(y,.045,h*.73))*(1-smooth(Math.abs(z),.14,.24));
    const side = x < 0 ? 0 : 2;
    m[side].setXYZ(i,0,0,foot);
    m[side+1].setXYZ(i,0,foot,0);
    const head = smooth(y,h+.04,h+(tall ? .36 : .18))*smooth(z,-.04,.16);
    const wing = smooth(Math.abs(x),.135,.22)*(1-smooth(z,.09,.22))*smooth(y,.06,h-.06);
    m[4].setXYZ(i,head*.026,head*.029,head*.036);
    m[5].setXYZ(i,Math.sign(x)*wing*.088,wing*.053,0);
    paint.multiplyScalar(.83+.32*smooth(y,h-.2,h+.19));
    if (wing>0) paint.multiplyScalar(1+wing*.23*Math.sin(46*z+26*y));
    // Pale breast, a light wing bar and dark tail tips.
    const breast = smooth(z,.02,.2)*(1-smooth(y,h-.02,h+.16))*smooth(y,.05,h*.7);
    paint.lerp(cream,.5*breast);
    if (wing>0) paint.lerp(cream,.35*wing*(1-smooth(Math.abs(z+.02),.02,.09)));
    paint.multiplyScalar(1-.3*smooth(-z,.24,.42));
    if (name === 'toucan' && z>.46) paint.g *= .72;
}

function crab(m,i,x,y,z,paint) {
    const claw = smooth(y,.21,.37)*smooth(Math.abs(x),.18,.28);
    const foot = smooth(Math.abs(x),.24,.39)*(1-smooth(y,.03,.19));
    const pair = (x>0) !== (Math.abs(z)<.08) ? 0 : 2;
    m[pair].setXYZ(i,foot,0,0);
    m[pair+1].setXYZ(i,0,foot,0);
    m[x < 0 ? 4 : 5].setXYZ(i,Math.sign(x)*claw*.036,claw*.067,claw*.032);
    paint.multiplyScalar(.78+.36*smooth(y,.02,.4));
    paint.multiplyScalar(.9+.18*Math.sin(31*x+17*z)*Math.cos(23*z-11*x));
    if (y>.41 && claw>.5) paint.lerp(gold,smooth(y,.42,.55)*.76);
}

function shark(m,i,x,y,z,paint) {
    const tail = smooth(-z,.14,1.26);
    m[0].setXYZ(i,tail*.19,0,0);
    m[1].setXYZ(i,0,.07*smooth(Math.abs(x),.27,.77),0);
    paint.multiplyScalar(.79+.37*smooth(y,-.2,.36));
    // Countershading: pale belly, dark back, faint gill slits near the head.
    paint.lerp(cream,.62*(1-smooth(y,-.16,.08)));
    paint.multiplyScalar(1-.18*smooth(y,.14,.36));
    const gill = (1-smooth(Math.abs(z-.42),.015,.06))*(1-smooth(Math.abs(x),.1,.3));
    paint.multiplyScalar(1-.35*gill);
}

// Fish swim: tail sway grows toward the tail, body counter-bends gently.
function swimmer(name, m, i, x, y, z, paint) {
    const tail = smooth(-x,.02,.5);
    m[0].setXYZ(i,0,0,tail*.11);
    m[1].setXYZ(i,0,.018*smooth(Math.abs(z),.05,.2),0);
    // Scale sheen rows and a pale belly; keep species colours and stripes.
    const rows = .5+.5*Math.sin(34*x+9*y);
    paint.multiplyScalar(.86+.3*smooth(y,-.05,.3)+.1*rows*smooth(Math.abs(z),.03,.14));
    paint.lerp(cream,.45*(1-smooth(y,-.12,.05)));
    if (name === 'puffer') paint.multiplyScalar(.92+.16*Math.sin(21*x)*Math.cos(19*z));
}

// Reconstruct fauna.py's 36 tube rings and mesh.py's transported cross
// sections once. This keeps both sides of each loop together when uncoiling.
function serpentSpine() {
    const centers = [];
    for (let j=0; j<34; j++) {
        const a = j*.42, r = .37-j*.007;
        centers.push(new T.Vector3(r*Math.cos(a), .077+j*.008, -r*Math.sin(a)));
    }
    centers.push(new T.Vector3(0,.497,-.029), new T.Vector3(0,.614,.186));
    let up = new T.Vector3(0,1,0);
    return centers.map((center, j) => {
        const axis = centers[Math.min(j+1,35)].clone().sub(centers[Math.max(0,j-1)]).normalize();
        const side = axis.clone().cross(up).normalize();
        up = side.clone().cross(axis);
        return { center, up, side };
    });
}

function serpent(spine, radius, m, i, x, y, z, paint) {
    // Match by surface radius, not nearest centre (the coils overlap).
    let u = 1, best = Infinity;
    let dx = 0, dy = -.36, dz = .55;
    if (y<.56) {
        for (let j=0; j<spine.length-1; j++) {
            const {center, up, side} = spine[j];
            const a = x-center.x, b = y-center.y, c = z-center.z;
            const error = Math.abs(a*a+b*b+c*c-(j ? radius*radius : .014*.014));
            if (error>=best) continue;
            best = error;
            u = j/35;
            dx = -(side.x*a+side.y*b+side.z*c)-x;
            dy = up.x*a+up.y*b+up.z*c+radius+.008+.08*smooth(u,.86,1)-y;
            dz = 1.48*(u-.5)-z;
        }
    }
    const phase = u*tau*1.6;
    m[0].setXYZ(i,.165*Math.sin(phase),0,0);
    m[1].setXYZ(i,.165*Math.cos(phase),0,0);
    m[2].setXYZ(i,dx,dy,dz);
    m[3].setXYZ(i,0,.022*smooth(y,.29,.55),.026*smooth(y,.29,.55));
    paint.multiplyScalar(.74+.4*smooth(y,0,.45));
    if (y<.42 && Math.cos(u*tau*7)>.74) paint.lerp(cream,.32);
    // Diamond saddle marks along the coils, pale underside.
    if (y<.5 && Math.cos(u*tau*7+1.2)<-.55) paint.multiplyScalar(.68);
    paint.lerp(cream,.3*(1-smooth(y,.02,.16)));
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
    };
}

// Start each turn from the previous pose. A fresh view opened mid-glide
// already has a direction and must not replay a turn from an arbitrary yaw.
export function faceTravel(model, origin, dx, dz, retained) {
    const motion = model.userData.motion;
    if (origin === motion.from) return;
    motion.from = origin;
    // The native step survives a view change, the mesh may not. Pick the
    // same lead foot on both paths without ever advancing a local counter.
    const seed = Math.sin((origin+1)*12.9898 + model.userData.id*78.233)*43758.5453;
    motion.seed = seed - Math.floor(seed);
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

export function poseAnimal(model, seconds, progress=1) {
    const motion = model.userData.motion;
    const {name, seed} = motion;
    if (motion.from !== -1) {
        model.rotation.y = motion.heading + motion.turn*(1-smooth(progress,0,.19));
        if (progress === 1) motion.from = -1;
    }
    const weights = model.morphTargetInfluences;
    if (!weights) return;
    // A continuous offset at the interpolated position also survives
    // recreation. Keep breathing independent of the footfall seed.
    const {x,z} = model.position;
    const clock = seconds + .9*Math.sin(.28*seconds + .31*x - .25*z + model.userData.id);
    const amount = smooth(progress,0,.085)*(1-smooth(progress,.915,1));
    const distance = progress*TILE/model.scale.x;
    const profile = gait[name];
    if (profile) {
        const { stride, lift, lag } = profile;
        const cycle = distance/stride + seed;
        if (amount) {
            step(weights,0,cycle,stride,lift,amount);
            step(weights,2,cycle+.5,stride,lift,amount);
            step(weights,4,cycle+lag,stride,lift,amount);
            step(weights,6,cycle+lag+.5,stride,lift,amount);
        } else weights.fill(0,0,8);
        weights[8] = .45*Math.sin(clock*2.35) + .42*amount*Math.sin(2*tau*cycle);
        weights[9] = .48*Math.sin(clock*1.35) + .5*amount*Math.sin(tau*cycle);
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
        } else {
            const flutter = smooth(Math.sin(1.7*clock),.68,1);
            weights[4] = .48*Math.sin(3.1*clock) + .48*amount*Math.cos(2*tau*cycle);
            weights[5] = .12*Math.sin(3*clock) + flutter*.38 + amount*.48;
        }
    } else if (fish.has(name)) {
        weights[0] = Math.sin(clock*3.1);
        weights[1] = Math.sin(clock*2.2)*.6;
    } else if (name === 'shark') {
        weights[0] = Math.sin(clock*2.4);
        weights[1] = Math.sin(clock*1.8)*.55;
    } else {
        const phase = clock*1.4 + distance*(name === 'boa' ? 3.4 : 4.7);
        const amplitude = .09+.91*amount;
        weights[0] = amplitude*Math.cos(phase);
        weights[1] = amplitude*Math.sin(phase);
        weights[2] = .94*smooth(progress,0,.16)*(1-smooth(progress,.84,1));
        weights[3] = Math.sin(2.2*clock);
    }
}
