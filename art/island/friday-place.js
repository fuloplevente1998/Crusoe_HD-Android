import * as T from 'three';
import { crafted } from './craft.js';
import { withShade } from './draw-order.js';
import { firePower, fireClock, flames } from './fire.js';
import { bonfirePlace, hearthPlace, hutPlace } from './friday-camp.js';
import { person } from './friday.js';
import { fridayReady } from './friday-figure.js';
import { TILE } from './landscape.js';
import { quality } from './quality.js';
import { Sculpt } from './sculpt.js';

// The story of Friday in the 3D view: his footprints, his camp, the great fire and
// himself, and the light that his fires throw. homestead.js builds and drops them.
export const PRINTS = 4, CAMP = 5, FRIDAY = 6, BONFIRE = 7;
const { sin, cos, PI, min, max, hypot, floor, atan2 } = Math;
const { smoothstep } = T.MathUtils;
const few = quality.name === 'low';
const tileOf = tile => [tile % 180, floor(tile / 180)];
// How dark it is, by the clock of daylight.js.
export const darkness = hour => 1 - smoothstep(sin((hour - 6.5) * PI / 12), -.21, .10);
const flicker = (seconds, shift = 0) => 1 + .095 * sin(seconds * 6.7 + shift) + .055 * sin(seconds * 11.6 + shift * 2);
const night = { value: 0 };

// ---- footprints -------------------------------------------------------------
// Pressed in by bare feet: the ball, the arch, the heel and five toes, lit from one side.
const STEPS = 9, STRIDE = .60;
let sole;
function printMaterial() {
    return new T.ShaderMaterial({
        name: 'sole',
        uniforms: { night },
        vertexShader: `attribute float faint; varying vec2 at; varying vec2 sun; varying float fresh;
            void main(){ at=(uv*2.-1.)*vec2(.72,1.12); fresh=faint;
                // Where the light comes from, in the frame of the foot.
                mat3 turn=mat3(instanceMatrix);
                sun=normalize(vec2(dot(normalize(turn[0]),vec3(-.62,0.,-.78)),dot(normalize(turn[2]),vec3(.62,0.,.78))));
                gl_Position=projectionMatrix*viewMatrix*instanceMatrix*vec4(position,1.); }`,
        fragmentShader: `uniform float night; varying vec2 at; varying vec2 sun; varying float fresh;
            float drop(vec2 p, vec2 c, vec2 r) { return (length((p-c)/r)-1.)*min(r.x,r.y); }
            float melt(float a, float b, float k) { float h=max(k-abs(a-b),0.)/k; return min(a,b)-h*h*k*.25; }
            float foot(vec2 p) {
                float d=drop(p,vec2(.03,.34),vec2(.31,.27));
                d=melt(d,drop(p,vec2(.10,-.12),vec2(.17,.42)),.20);
                d=melt(d,drop(p,vec2(.02,-.60),vec2(.22,.25)),.16);
                d=min(d,drop(p,vec2(-.20,.74),vec2(.115,.145)));
                d=min(d,drop(p,vec2(.00,.80),vec2(.070,.095)));
                d=min(d,drop(p,vec2(.13,.76),vec2(.062,.085)));
                d=min(d,drop(p,vec2(.24,.68),vec2(.056,.075)));
                return min(d,drop(p,vec2(.33,.57),vec2(.050,.066)));
            }
            void main(){
                float d=foot(at), deep=1.-smoothstep(-.10,.035,d);
                // One wall of the print lies in shade, the other catches the light, and so does the sand it pushed up.
                float slope=foot(at+sun*.075)-foot(at-sun*.075), wall=1.-smoothstep(.0,.13,abs(d+.02));
                float rim=smoothstep(.0,.05,d)*(1.-smoothstep(.05,.17,d));
                float shade=clamp(.62*deep+.45*wall*max(0.,slope*7.)*step(d,.03),0.,.88), light=clamp(.62*wall*max(0.,-slope*7.)+.42*rim*(.4+max(0.,slope*7.)),0.,.78);
                float all=max(shade,light);
                if (all<.01) discard;
                vec3 colour=mix(vec3(.16,.085,.035),mix(vec3(1.,.86,.62),vec3(.34,.42,.60),night),light/(shade+light+.001));
                gl_FragColor=vec4(colour,all*fresh);
                #include <colorspace_fragment>
            }`,
        transparent: true, depthWrite: false, side: T.DoubleSide, polygonOffset: true, polygonOffsetFactor: -2, polygonOffsetUnits: -40,
    });
}
function trail(heightAt, tile, way, seen) {
    sole ??= [new T.PlaneGeometry(.335, .52).rotateX(-PI / 2).rotateY(PI), printMaterial()];
    const [tx, tz] = tileOf(tile), model = new T.InstancedMesh(sole[0].clone(), sole[1], STEPS), a = way * PI / 4, dx = cos(a), dz = sin(a), heading = atan2(dx, dz);
    model.geometry.userData.own = true;
    const up = new T.Vector3(0, 1, 0), normal = new T.Vector3(), turn = new T.Quaternion(), tilt = new T.Quaternion(), matrix = new T.Matrix4(), place = new T.Vector3(), scale = new T.Vector3(), faint = [];
    const height = (x, z) => heightAt(x / TILE, z / TILE);
    for (let i = 0; i < STEPS; i++) {
        // He wandered a little, as one does on sand.
        const side = i % 2 ? 1 : -1, along = (i - (STEPS - 1) / 2) * STRIDE + .05 * sin(i * 3.7), off = side * .125 + .10 * sin(i * .8 + tile);
        const x = tx * TILE + along * dx - off * dz, z = tz * TILE + along * dz + off * dx;
        normal.set(height(x - .2, z) - height(x + .2, z), .4, height(x, z - .2) - height(x, z + .2)).normalize();
        turn.setFromAxisAngle(up, heading - side * .13 + .07 * sin(i * 5));
        tilt.setFromUnitVectors(up, normal).multiply(turn);
        // The plane has its big toe on the right of a left foot; the other foot is its mirror.
        model.setMatrixAt(i, matrix.compose(place.set(x, height(x, z) + .014, z), tilt, scale.set(side, 1, 1)));
        // The wind has been at the old ones, and at all of them once he has seen them.
        faint.push((.62 + .38 * i / (STEPS - 1)) * (seen ? .82 : 1));
    }
    model.geometry.setAttribute('faint', new T.InstancedBufferAttribute(new Float32Array(faint), 1));
    model.computeBoundingSphere();
    model.renderOrder = 6;
    return { model, tx, tz, dispose: () => model.dispose() };
}

// ---- fire and its light -------------------------------------------------------
// The game has one light for the ground around the nearest fire (fire.js). Farther
// away a warm patch on the sand and a halo in the air stand for it, without a real light.
let flame, patch, halo;
const glowing = body => ({ uniforms: { power: { value: 0 } }, transparent: true, depthWrite: false, blending: T.AdditiveBlending, ...body });
export function warm(heightAt, tx, tz, wide, high) {
    patch ??= new T.ShaderMaterial(glowing({
        name: 'warm',
        vertexShader: 'varying vec2 at; void main(){ at=uv; gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.); }',
        fragmentShader: 'uniform float power; varying vec2 at; void main(){ float r=1.-min(1.,length(at)); gl_FragColor=vec4(mix(vec3(1.,.22,.02),vec3(1.,.36,.07),r)*power*r*r*(.35+.65*r),1.);\n#include <colorspace_fragment>\n}',
        polygonOffset: true, polygonOffsetFactor: -2, polygonOffsetUnits: -40,
    }));
    halo ??= new T.ShaderMaterial(glowing({
        name: 'halo',
        vertexShader: 'varying vec2 at; void main(){ at=position.xy; vec4 middle=modelViewMatrix*vec4(0.,0.,0.,1.); float size=length(modelMatrix[0].xyz); middle.xyz*=1.-min(.4,.55*size/length(middle.xyz)); gl_Position=projectionMatrix*(middle+vec4(position.xy*size,0.,0.)); }',
        fragmentShader: 'uniform float power; varying vec2 at; void main(){ float r=1.-min(1.,length(at)); gl_FragColor=vec4(mix(vec3(1.,.20,.02),vec3(1.,.50,.14),r)*power*r*r*r,1.);\n#include <colorspace_fragment>\n}',
    }));
    // A round net over the ground: rings that lie closer together near the fire.
    const rings = few ? 7 : 11, spokes = few ? 18 : 28, y0 = heightAt(tx, tz), position = [], uv = [], index = [];
    for (let j = 0; j <= rings; j++) for (let i = 0; i <= spokes; i++) {
        const r = (j / rings) ** 1.3, a = i / spokes * 2 * PI, x = wide * r * sin(a), z = wide * r * cos(a);
        position.push(x, heightAt(tx + x / TILE, tz + z / TILE) - y0 + .03, z);
        uv.push(r * sin(a), r * cos(a));
        if (i && j) { const d = j * (spokes + 1) + i, c = d - 1, b = d - spokes - 1, a1 = b - 1; index.push(a1, c, b, b, c, d); }
    }
    const net = new T.BufferGeometry();
    net.setAttribute('position', new T.Float32BufferAttribute(position, 3));
    net.setAttribute('uv', new T.Float32BufferAttribute(uv, 2));
    net.setIndex(index);
    net.userData.own = true;
    const sand = new T.Mesh(net, patch.clone()), air = new T.Mesh(new T.PlaneGeometry(2, 2), halo.clone());
    air.geometry.userData.own = true;
    air.position.y = high;
    air.scale.setScalar(high * 1.9);
    air.geometry.boundingSphere = new T.Sphere(new T.Vector3(), 2);
    sand.renderOrder = 6; air.renderOrder = 7;
    for (const mesh of [sand, air]) mesh.raycast = () => {};
    return { sand, air, dispose() { sand.material.dispose(); air.material.dispose(); } };
}

const shapes = new Map();
function shape(name, draw) {
    if (!shapes.has(name)) {
        const [full, far] = [0, 1].map(rough => { const s = new Sculpt(name.length * 31 + 7, rough); draw(s); return crafted(s.geometry(), name); });
        shapes.set(name, withShade(full, far));
    }
    return shapes.get(name);
}
// One shape in a frame: false until all of them are there.
function ready(...wanted) {
    const next = wanted.find(([name]) => !shapes.has(name));
    if (next) shape(...next);
    return !next;
}

export function fridays(world, hero, here, { heightAt, settled, levels, put }) {
    const lights = new Map();
    // A fire that burns: its flames, its glow, and its strength for the light of the ground.
    function burning(tx, tz, { sizes, wide, high, strength, reach, shift = 0 }) {
        const root = new T.Group(), glow = warm(heightAt, tx, tz, wide, high);
        flame ??= flames();
        for (const [x, y, z, size, turn] of sizes) {
            const tongue = flame.clone();
            tongue.position.set(x, y, z);
            tongue.scale.setScalar(size);
            tongue.rotation.y = turn;
            root.add(tongue);
        }
        root.add(glow.sand, glow.air);
        const at = new T.Vector3(tx * TILE, heightAt(tx, tz) + high, tz * TILE), light = { at, reach, power: 0 };
        lights.set(root, light);
        return {
            root, light,
            animate(away) {
                const beat = flicker(fireClock.value, shift);
                light.power = (.24 + .94 * night.value) * strength * beat;
                // Close by, the light of the ground (landscape.js) takes over.
                const near = light.used ? 1 - smoothstep(away, reach * .55, reach) : 0;
                glow.sand.material.uniforms.power.value = night.value * strength * beat * (.50 - .32 * near);
                glow.air.material.uniforms.power.value = (.04 + .34 * night.value) * beat;
            },
            dispose() { lights.delete(root); glow.dispose(); },
        };
    }

    function camp(tile, stage) {
        const hearth = ['friday hearth ' + stage, s => hearthPlace(s, stage)], shelter = ['friday hut', hutPlace];
        if (!ready(hearth, ...stage > 2 ? [shelter] : [])) return;
        const [tx, tz] = tileOf(tile), model = new T.Group(), { geometry } = settled(shape(...hearth), tx, tz, 3, 3);
        const place = put(geometry), finer = [levels(place)];
        place.position.set(tx * TILE, heightAt(tx, tz), tz * TILE);
        model.add(place);
        let fire;
        if (stage > 1) {
            fire = burning(tx, tz, { sizes: [[0, .02, 0, 1.12, 0]], wide: 6.2, high: .95, strength: 1, reach: 8 });
            fire.root.position.copy(place.position);
            model.add(fire.root);
        }
        if (stage > 2) {
            // The floor lies on the highest spot below it, the stilts reach down.
            const hut = put(shape(...shelter), world.standing ?? world.weathered);
            let floorAt = -9;
            for (const x of [-.42, 0, .42]) for (const z of [-.40, 0, .38]) floorAt = max(floorAt, heightAt(tx + x, tz - 1 + z));
            hut.position.set(tx * TILE, max(floorAt - .10, heightAt(tx, tz - .55)), (tz - 1) * TILE);
            finer.push(levels(hut));
            model.add(hut);
        }
        const animate = (dt, away) => { for (const choose of finer) choose(away); fire?.animate(away); };
        return { model, animate, tx, tz, dispose: fire?.dispose };
    }
    function bonfire(tile, lit) {
        const wood = ['friday bonfire ' + lit, s => bonfirePlace(s, lit)];
        if (!ready(wood)) return;
        const [tx, tz] = tileOf(tile), model = new T.Group(), { geometry } = settled(shape(...wood), tx, tz, 2, 2), pile = put(geometry), finer = levels(pile);
        pile.position.set(tx * TILE, heightAt(tx, tz), tz * TILE);
        model.add(pile);
        let fire;
        if (lit) {
            fire = burning(tx, tz, { sizes: [[0, -.08, 0, 2.25, .4], [.52, .06, .34, 1.15, 2.1], [-.50, .06, .30, 1.25, 3.9], [.02, .06, -.56, 1.15, 5.3]], wide: 14, high: 1.8, strength: 1.15, reach: 14, shift: 2 });
            fire.root.position.copy(pile.position);
            model.add(fire.root);
        }
        return { model, animate(dt, away) { finer(away); fire?.animate(away); }, tx, tz, dispose: fire?.dispose };
    }

    // Where he looks when he is alone: to the fire, but not with his back to the south.
    let home = [], used = null, spoken = null;
    const ours = new T.Vector2(NaN, NaN), theirs = new T.Vector2();
    function facing(tile) {
        const [tx, tz] = tileOf(tile);
        let best = 3.6, angle = 0;
        for (const [kind, place] of home) {
            if (kind !== CAMP && kind !== BONFIRE) continue;
            const [x, z] = tileOf(place), away = hypot(x - tx, z - tz);
            if (away < best) { best = away; angle = atan2(x - tx, z - tz); }
        }
        if (best === 3.6 && world.hearth && hypot(world.hearth.x / TILE - tx, world.hearth.y / TILE - tz) < 3.6) angle = atan2(world.hearth.x / TILE - tx, world.hearth.y / TILE - tz);
        return angle * .62;
    }
    return {
        build: {
            [PRINTS]: ([, tile, way, seen]) => trail(heightAt, tile, way, seen),
            [CAMP]: ([, tile, stage]) => camp(tile, stage),
            [FRIDAY]: ([, tile, mood, news]) => {
                if (!fridayReady()) return;
                const he = person(world, hero, heightAt, here, { tile, mood, news, facing: facing(tile) }), fuller = levels(he.mesh), { animate } = he;
                spoken = he;
                he.animate = (dt, away) => { fuller(away); animate(dt, away); };
                he.dispose = () => { if (spoken === he) spoken = null; };
                return he;
            },
            [BONFIRE]: ([, tile, lit]) => bonfire(tile, lit),
        },
        // Tiles without wild plants: where something of his stands.
        bare(kind, tile, stage, clear) {
            for (const step of kind === BONFIRE ? [0] : kind !== CAMP ? [] : stage < 2 ? [0, 180] : stage < 3 ? [0, 1, -1, 180] : [0, 1, -1, 180, -180, -181, -179]) clear(tile + step);
        },
        // After the campfires of the game have been placed (live.js), before the light is used.
        update({ home: next, hour = 12, x, z }) {
            if (next) home = next;
            night.value = darkness(hour);
            const { hearth } = world;
            used = null;
            if (!hearth) return;
            // live.js looks for its fire only on a new tile, so what was set here is taken back first.
            if (hearth.equals(ours)) hearth.copy(theirs); else theirs.copy(hearth);
            // A light right where he stands is the lamp in his hand, not a fire.
            let best = hypot(hearth.x / TILE - x, hearth.y / TILE - z);
            if (best < .5) best = Infinity;
            for (const light of lights.values()) {
                const away = hypot(light.at.x / TILE - x, light.at.z / TILE - z);
                light.used = false;
                if (away < light.reach && away < best) { best = away; used = light; light.away = away; }
            }
            if (used) { used.used = true; hearth.copy(ours.set(used.at.x, used.at.z)); }
        },
        // The light of his fires reaches farther than that of a small campfire. A lamp in
        // Robinson's hand moves the light to himself (lamp.js): then it stays there.
        animate() {
            const { hearth } = world;
            if (used && hearth.equals(ours)) firePower.value = max(firePower.value, used.power * (1 - smoothstep(used.away, used.reach * .55, used.reach)));
            if (!spoken) return;
            // The fire that shines on Friday himself.
            const { fire: { at, glow }, tx, tz } = spoken;
            let best = 3.4, power = 0;
            for (const light of lights.values()) {
                const away = hypot(light.at.x / TILE - tx, light.at.z / TILE - tz);
                if (away < best) { best = away; at.value.copy(light.at); power = light.power; }
            }
            if (!power && hearth) {
                const away = hypot(hearth.x / TILE - tx, hearth.y / TILE - tz);
                if (away < 3.4) { at.value.set(hearth.x, heightAt(tx, tz) + .8, hearth.y); power = firePower.value * min(1, 3.4 - away); }
            }
            glow.value = 2.1 * power * (.25 + .75 * night.value);
        },
    };
}
