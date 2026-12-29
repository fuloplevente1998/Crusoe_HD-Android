import * as T from 'three';
import { CURLS, TAPA, fridayBody, joints } from './friday-figure.js';
import { settleShadow } from './footprints.js';
import { gait } from './gait.js';
import { TILE } from './landscape.js';

// Friday himself: how he stands, looks and greets. He is a friend and an equal of
// Robinson. He never walks; the game says on which tile he is, whether he already
// trusts him (mood), and whether he has something to say (news).
const { sin, cos, PI, min, max, abs, hypot, atan2, sqrt, exp } = Math;
const { damp, clamp, smoothstep, lerp } = T.MathUtils;
const nearest = angle => atan2(sin(angle), cos(angle));

// ---- skin, curls and bark cloth ------------------------------------------
// Robinson's own shader, with two more materials and the light of the nearest fire.
export const fridayPaint = /* glsl */ `
    if (made==${TAPA}) {
        // Painted bark cloth: rows of triangles and diamonds above the hem, small flowers higher up.
        vec2 at=part.xy;
        float soft=max(fwidth(at.x),fwidth(at.y))*.8, y=at.y;
        vec3 ink=vec3(.050,.020,.010), rust=vec3(.34,.070,.022);
        diffuseColor.rgb*=.90+.16*noise(vec2(at.x*9.,y*70.))+.10*noise(at*31.);
        float lines=min(min(abs(y-.020),abs(y-.094)),min(abs(y-.196),abs(y-.430)));
        float inked=1.-smoothstep(.0036-soft,.0036+soft,lines);
        float tooth=abs(fract(at.x/.0514)-.5)*2.;
        inked=max(inked,(1.-smoothstep(-soft*22.,soft*22.,(y-.030)/.054-tooth))*step(.028,y)*step(y,.088));
        float band=smoothstep(.108-soft,.108+soft,y)*(1.-smoothstep(.182-soft,.182+soft,y));
        float gem=abs(fract(at.x/.0823)-.5)*2.+abs(y-.145)/.037;
        float red=band*smoothstep(.62-soft*20.,.62+soft*20.,gem);
        inked=max(inked,band*(1.-smoothstep(.24-soft*16.,.24+soft*16.,gem)));
        float row=(y-.215)/.070, line=floor(row);
        if (y>.215 && y<.425) {
            vec2 q=(vec2(fract(at.x/.0823+.5*mod(line,2.)),fract(row))-.5)*vec2(.0823,.070);
            float r=length(q), petal=.022*abs(cos(2.*atan(q.y,q.x)));
            red=max(red,1.-smoothstep(petal-soft,petal+soft,r));
            inked=max(inked,1.-smoothstep(.0045-soft,.0045+soft,r));
        }
        diffuseColor.rgb=mix(mix(diffuseColor.rgb,rust,red*.92),ink,inked*.94);
        rise=.35*broad+.2*fleck*closeUp; shine=vec2(0.,20.); edge=.06;
    } else if (made==${CURLS}) {
        // Small curls: tufts that wind around their middle.
        vec2 q=part.xy*42., base=floor(q), away=vec2(9.);
        for (int j=-1;j<=1;j++) for (int i=-1;i<=1;i++) {
            vec2 c=base+vec2(i,j), p=c+.5+.36*sin(vec2(dot(c,vec2(12.9,78.2)),dot(c,vec2(39.3,11.1))))-q;
            if (dot(p,p)<dot(away,away)) away=p;
        }
        float r=length(away), wind=sin(atan(away.y,away.x)+r*15.), tuft=1.-smoothstep(.10,.80,r);
        diffuseColor.rgb*=1.+closeUp*(1.2*tuft+.45*wind*smoothstep(.05,.3,r)-.55);
        rise=closeUp*(.55*tuft+.16*wind); shine=vec2(0.,16.); edge=0.;
    }`;
const skins = new WeakMap();
export function skinOf(hero, world) {
    const source = hero.getObjectByName('Beach')?.material;
    if (!source) return { material: world.weathered, fire: { at: { value: new T.Vector3() }, glow: { value: 0 } } };
    if (!skins.has(source)) {
        const material = source.clone(), fire = { at: { value: new T.Vector3() }, glow: { value: 0 } };
        material.side = T.DoubleSide;
        material.onBeforeCompile = (shader, renderer) => {
            source.onBeforeCompile(shader, renderer);
            // He stands still, and the bones kept there are Robinson's (shadow-trail.js).
            shader.uniforms.shadowAside = { value: 0 };
            shader.uniforms.fireAt = fire.at;
            shader.uniforms.fireGlow = fire.glow;
            shader.vertexShader = 'uniform vec3 fireAt; varying vec3 toFire;\n' + shader.vertexShader.replace('#include <project_vertex>', `#include <project_vertex>
                toFire=(viewMatrix*vec4(fireAt,1.)).xyz-mvPosition.xyz;`);
            shader.fragmentShader = '#define PALE_RIM\nuniform float fireGlow; varying vec3 toFire;\n' + shader.fragmentShader
                .replace('#include <alphamap_fragment>', fridayPaint + '\n#include <alphamap_fragment>')
                .replace('#include <lights_physical_fragment>', `
                // The pale rim of sky that suits Robinson would lie on him like dust.
                totalEmissiveRadiance-=vec3(.44,.49,.51)*rim*(made==12?.16:.42)*dayTone*(made==${CURLS}?.92:made==0?.90:.62);
                if (fireGlow>.001) {
                    float way=dot(toFire,toFire), lit=saturate(.18+.82*dot(normal,toFire*inversesqrt(way)));
                    totalEmissiveRadiance+=diffuseColor.rgb*vec3(1.,.40,.10)*fireGlow*lit*lit/(1.+.16*way);
                }
                #include <lights_physical_fragment>`);
        };
        // For the native engine (native.js).
        material.userData = { fire, paint: 3 };
        skins.set(source, { material, fire });
    }
    return skins.get(source);
}

// The soft shadow under his feet.
let ground;
function blob() {
    ground ??= [new T.PlaneGeometry(1.30, .86), new T.ShaderMaterial({
        name: 'blob',
        vertexShader: 'varying vec2 at; void main(){ at=uv*2.-1.; gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.); }',
        fragmentShader: 'varying vec2 at; void main(){ float r=1.-min(1.,length(at)); gl_FragColor=vec4(.030,.013,.004,.66*r*sqrt(r)); }',
        transparent: true, depthWrite: false, polygonOffset: true, polygonOffsetFactor: -2, polygonOffsetUnits: -80,
    })];
    const mesh = new T.Mesh(...ground);
    mesh.name = 'Contact';
    return mesh;
}

// ---- arms -----------------------------------------------------------------
// A pose is the place of the wrist in the figure at rest (x away from the middle),
// the way the elbow points, and how the hand turns, bends and tilts.
const HANG = { wrist: [.366, .945, .070], elbow: [.10, 0, -1], turn: .12, bend: .10, tilt: 0 };
const poses = {
    hang: HANG,
    // The other hand rests on the sash.
    sash: { wrist: [.345, 1.070, .115], elbow: [1, .05, -.75], turn: .25, bend: .55, tilt: .1 },
    wave: { wrist: [.665, 1.700, .190], elbow: [.35, -1, -.05], turn: 0, bend: 0, tilt: 0 },
    call: { wrist: [.500, 1.660, .270], elbow: [.6, -1, -.10], turn: 0, bend: .1, tilt: 0 },
    called: { wrist: [.300, 1.470, .330], elbow: [.8, -1, -.10], turn: .1, bend: 1.05, tilt: 0 },
    heart: { wrist: [.135, 1.320, .218], elbow: [1, -.75, .0], turn: .05, bend: .12, tilt: 0 },
    // Ready to step back: a hand before the chest, the other a little behind him.
    guard: { wrist: [.215, 1.335, .300], elbow: [.9, -1, -.1], turn: .15, bend: .15, tilt: 0 },
    back: { wrist: [.420, .985, -.075], elbow: [.5, 0, -1], turn: .1, bend: .25, tilt: 0 },
};
const place = Object.fromEntries(joints.map(([name, , at]) => [name, new T.Vector3(...at)]));
const basis = new T.Matrix4(), side = new T.Vector3(), square = new T.Vector3();
// Along a bone, with the hinge of the elbow across it.
const frame = (along, hinge, out) => { side.copy(hinge).addScaledVector(along, -hinge.dot(along)).normalize(); square.crossVectors(along, side); return out.setFromRotationMatrix(basis.makeBasis(along, side, square)); };
const X = new T.Vector3(1, 0, 0), Z = new T.Vector3(0, 0, 1), HINGE = new T.Vector3(-1, 0, 0);
export function arm(bone, name, e) {
    const [shoulder, elbow, wrist] = ['Arm', 'Forearm', 'Hand'].map(part => place[part + name]), one = bone['Arm' + name], two = bone['Forearm' + name], hand = bone['Hand' + name];
    const u0 = elbow.clone().sub(shoulder), f0 = wrist.clone().sub(elbow), a = u0.length(), b = f0.length();
    u0.normalize(); f0.normalize();
    const upperRest = frame(u0, HINGE, new T.Quaternion()).invert(), lowerRest = frame(f0, HINGE, new T.Quaternion()).invert();
    const now = structuredClone(HANG), aim = new T.Vector3(), pole = new T.Vector3(), u = new T.Vector3(), f = new T.Vector3(), hinge = new T.Vector3(), upper = new T.Quaternion(), lower = new T.Quaternion(), turn = new T.Quaternion();
    return (dt, want, quick, lift = 0) => {
        for (const key of ['wrist', 'elbow']) for (let k = 0; k < 3; k++) now[key][k] = damp(now[key][k], want[key][k], quick, dt);
        for (const key of ['turn', 'bend', 'tilt']) now[key] = damp(now[key], want[key], quick * 1.2, dt);
        aim.set(e * now.wrist[0], now.wrist[1] + lift, now.wrist[2]).sub(shoulder);
        const long = clamp(aim.length(), a - b + .02, (a + b) * .996);
        aim.normalize();
        pole.set(e * now.elbow[0], now.elbow[1], now.elbow[2]);
        pole.addScaledVector(aim, -pole.dot(aim)).normalize();
        const along = (a * a - b * b + long * long) / (2 * long);
        u.copy(aim).multiplyScalar(along).addScaledVector(pole, sqrt(max(0, a * a - along * along)));
        f.copy(aim).multiplyScalar(long).sub(u).normalize();
        u.normalize();
        hinge.crossVectors(u, f).normalize();
        one.quaternion.copy(frame(u, hinge, upper).multiply(upperRest));
        two.quaternion.copy(upper).invert().multiply(frame(f, hinge, lower).multiply(lowerRest));
        hand.quaternion.setFromAxisAngle(f0, -e * now.turn).multiply(turn.setFromAxisAngle(Z, -e * now.bend)).multiply(turn.setFromAxisAngle(X, now.tilt));
    };
}

// ---- the whole man --------------------------------------------------------
// `here` is Robinson's place in tiles, `facing` where he looks when he is alone.
export function person(world, hero, heightAt, here, { tile, mood, news, facing }) {
    const { material, fire } = skinOf(hero, world), { root: model, mesh, bone } = fridayBody(material), tx = tile % 180, tz = Math.floor(tile / 180);
    mesh.customDepthMaterial = hero.getObjectByName('Beach')?.customDepthMaterial;
    const contact = blob(), groundAt = (x, z) => heightAt(x / TILE, z / TILE);
    const right = arm(bone, 'L', -1), left = arm(bone, 'R', 1), legs = gait(model, groundAt);
    model.add(contact);
    model.position.set(tx * TILE, heightAt(tx, tz) - .012, tz * TILE);
    const toward = () => atan2(here[0] - tx, here[1] - tz), flee = nearest(facing - toward()) < 0 ? -1 : 1;
    let random = (tile * .618) % 1;
    const chance = (a = 0, b = 1) => a + (b - a) * (random = (random * 9301 + .49297) % 1);
    let friend = mood, seconds = chance(0, 9), heading = mood ? facing : facing + flee * .3, want = heading, spin = 0;
    let look = 0, nod = 0, turned = 0, glance = 0, glanced = 0, glancing = 2, sway = .8, weight = .8, shifting = 5, blink = 2, grin = mood, lifted = 0;
    let act = null, t = 0, met = false, waiting = news ? 1.5 : 9;
    model.rotation.y = heading;
    // Where his feet stand, as an angle around him. They follow the body step by step.
    const feet = legs.legs.map((leg, i) => ({ leg, rest: leg.ankle.clone().add(new T.Vector3(leg.side * -.012, 0, i ? -.030 : .045)), turn: leg.footRest.clone(), splay: leg.side * (i ? .30 : .16), yaw: heading, from: 0, to: 0, step: 1 }));
    const Y = new T.Vector3(0, 1, 0), q = new T.Quaternion();
    const begin = name => { act = name; t = 0; };
    const long = { wave: 2.5, heart: 1.9, call: 2.7, nod: .9 };

    function animate(dt, away) {
        seconds += dt;
        friend = damp(friend, mood, 2.5, dt);
        const near = away < 6, wary = 1 - friend, to = toward();
        // The body turns when the head would have to turn too far.
        const wanted = !near ? facing : mood ? to : to + flee * 1.05;
        if (abs(nearest(wanted - want)) > (act ? .25 : .55)) want = wanted;
        spin = damp(spin, clamp(nearest(want - heading) * 2.6, -1.7, 1.7), 7, dt);
        heading += spin * dt;
        model.rotation.y = heading;

        // What he does: a greeting when Robinson comes, and he calls him over when there is news.
        if (!near && away > 8) met = false;
        waiting -= dt;
        if (act) { if ((t += dt) > long[act]) { const last = act; act = null; if (last === 'wave' && away < 6) begin('heart'); } }
        else if (mood && away < 4.2 && !met) { met = true; begin('wave'); waiting = news ? 5 : chance(16, 30); }
        else if (mood && waiting < 0) {
            const seen = away < (news ? 9 : 6);
            if (seen) begin(news ? (away > 2 || chance() < .5 ? 'call' : 'heart') : chance() < .4 ? 'wave' : 'nod');
            waiting = news ? chance(4, 7) : chance(18, 34);
        }
        const ease = act ? smoothstep(t, 0, .35) * (1 - smoothstep(t, long[act] - .3, long[act])) : 0;

        // Eyes first, then the head, a little of it in the chest.
        if ((glancing -= dt) < 0) {
            const aside = !near || chance() < .35;
            glance = aside ? chance(-.8, .8) : 0;
            glanced = aside ? chance(-.12, .16) : 0;
            glancing = near ? (glance ? chance(.7, 1.5) : chance(3, 6)) : chance(1.6, 4);
        }
        const level = near ? atan2(heightAt(tx, tz) - heightAt(here[0], here[1]), max(1, away * TILE)) : 0;
        const aimed = clamp((near || act ? nearest(to - heading) : 0) + (act ? 0 : glance * (near ? .55 : 1)), -1.25, 1.25);
        look = damp(look, aimed, act ? 7 : 4.2, dt);
        nod = damp(nod, clamp(level, -.3, .3) + (act ? 0 : glanced) + .05 * wary, 5, dt);
        turned = damp(turned, clamp(aimed - look, -.40, .40), 18, dt);
        const bow = act === 'heart' ? .24 * ease : act === 'nod' ? .20 * sin(min(1, t / .8) * 2 * PI) ** 2 : 0;

        // Breath, and the weight that goes from one leg to the other.
        if ((shifting -= dt) < 0) { weight = -weight; shifting = chance(5, 11); }
        sway = damp(sway, act ? weight * .5 : weight, 2.4, dt);
        const breath = sin(seconds * (1.55 + .8 * wary)), drift = .10 * sin(seconds * .9) + .06 * sin(seconds * 1.7 + 1), lean = sway + drift;
        bone.Hips.position.copy(bone.Hips.userData.rest);
        bone.Hips.position.x += .054 * lean;
        bone.Hips.position.y -= .010 + .014 * wary + .006 * abs(sway);
        bone.Hips.position.z -= .016 * wary;
        bone.Hips.rotation.set(.02 + .10 * wary, .06 * sway + .12 * look * friend, .062 * lean);
        bone.Chest.rotation.set(-.03 - .012 * breath - .04 * wary + .5 * bow, .20 * look - .05 * sway, -.095 * lean);
        bone.Chest.scale.set(1 + .006 * breath, 1, 1 + .020 * breath);
        bone.Head.rotation.set(.01 + .010 * breath + nod + .55 * bow, .70 * look, .040 * lean + (act === 'wave' ? .08 * ease : 0) - .05 * look, 'YXZ');
        bone.Head.scale.set(1 / bone.Chest.scale.x, 1, 1 / bone.Chest.scale.z);
        for (const name of ['EyeL', 'EyeR']) bone[name].rotation.set(0, turned, 0);
        if ((blink -= dt) < -.17) blink = chance() < .15 ? .10 : chance(2.2, 5.2);
        bone.Lids.rotation.x = 1.04 * (blink < 0 ? sin(PI * min(1, -blink / .17)) ** .6 : 0) + .10 * (1 - friend) * 0;
        grin = damp(grin, wary > .5 ? -.45 : act ? 1.25 : near ? .75 : .30, 5, dt);
        lifted = damp(lifted, act ? 1 : wary > .5 ? -.25 : 0, 7, dt);
        bone.Smile.position.y = bone.Smile.userData.rest.y + .0105 * grin;
        bone.Brows.position.y = bone.Brows.userData.rest.y + .0110 * lifted;

        // Hands.
        const calm = .010 * sin(seconds * 1.1), beat = t * 2 * PI;
        let one = poses[mood ? 'hang' : 'guard'], other = poses[!mood ? 'back' : !act && sway < -.35 && !news ? 'sash' : 'hang'], quick = 5;
        if (act === 'wave' && t < long.wave - .3) {
            const swing = sin(beat * 1.75) * smoothstep(t, .25, .5);
            one = { ...poses.wave, wrist: [.665 + .105 * swing, 1.700 - .02 * abs(swing), .190], bend: -.55 * swing };
            quick = 11;
        } else if (act === 'call' && t < long.call - .3) {
            // The whole arm draws him nearer, three times.
            const k = .5 - .5 * cos(beat * 1.2), mixed = {};
            for (const key of ['turn', 'bend', 'tilt']) mixed[key] = lerp(poses.call[key], poses.called[key], k);
            for (const key of ['wrist', 'elbow']) mixed[key] = poses.call[key].map((v, i) => lerp(v, poses.called[key][i], k));
            one = mixed;
            quick = 12;
        } else if (act === 'heart' && t < long.heart - .25) { one = poses.heart; quick = 8; }
        right(dt, one, quick, .006 * breath + calm);
        left(dt, other, 4, .006 * breath - calm);

        // One foot after the other follows the turn; the rest is done by gait.js.
        for (const foot of feet) {
            const { leg, rest, turn } = foot, other = feet.find(f => f !== foot), off = nearest(want - foot.yaw);
            if (foot.step >= 1 && other.step >= 1 && (abs(nearest(heading - foot.yaw)) > .34 || abs(off) > .10 && abs(nearest(want - heading)) < .12)) Object.assign(foot, { step: 0, from: foot.yaw, to: foot.yaw + clamp(off, -1.0, 1.0) });
            if (foot.step < 1) { foot.step = min(1, foot.step + dt / .34); foot.yaw = lerp(foot.from, foot.to, smoothstep(foot.step, 0, 1)); }
            const angle = nearest(foot.yaw - heading), s = sin(angle), c = cos(angle), wide = 1 + .10 * wary;
            leg.ankle.set(wide * rest.x * c + rest.z * s, rest.y + .075 * sin(PI * foot.step), rest.z * c - wide * rest.x * s);
            leg.footRest.copy(q.setFromAxisAngle(Y, angle + foot.splay)).multiply(turn);
        }
        legs.update(dt, false);
        settleShadow(contact, model, groundAt, false);
    }
    return {
        model, mesh, animate, tx, tz, fire,
        set(nextMood, nextNews) {
            if (nextMood && !mood) begin('heart');
            if (nextNews && !news) waiting = min(waiting, 1.5);
            mood = nextMood; news = nextNews;
        },
    };
}
