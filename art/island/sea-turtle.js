import * as T from 'three';
import { crafted } from './craft.js';
import { withShade } from './draw-order.js';
import { TILE, noise } from './landscape.js';
import { ball, limb, skin } from './organic.js';
import { quality } from './quality.js';
import { layOn, slopeAt } from './relief.js';
import { through } from './sea-life.js';
import { Sculpt, mix, tone } from './sculpt.js';

// The green sea turtle on the beach, her nest with the tracks she left, and the little
// ones on their way to the water. Forward is +z.
const TAU = Math.PI * 2, { sin, cos, PI, abs, min, max, sqrt, floor, hypot, atan2 } = Math;
const { smoothstep, clamp } = T.MathUtils;
const few = quality.name === 'low';

// ---- the turtle ---------------------------------------------------------------
const FLESH = 0x6f7a55, SCALE = 0x474d3a, EDGE = 0xd9cf9c;
// The outline of the shell: broad shoulders, drawn out behind. `q` is 0 on the crest and 1 at the rim.
const rim = a => [.515 * sin(a) * (1 - .13 * cos(a) ** 2 * (cos(a) < 0 ? 1.5 : .5)) * (1 + .045 * sin(a) ** 2), .64 * cos(a) + (cos(a) < 0 ? -.05 * cos(a) ** 4 : 0)];
const dome = q => .165 + .335 * sqrt(max(0, 1 - q ** 2.3)) * (1 - .06 * q);
const onShell = (a, q, lift = 0) => { const [x, z] = rim(a); return [x * q, dome(q) + lift + .018 * max(0, 1 - abs(x * q) * 9) * (1 - q), z * q]; };
// A shield of the shell from its corners [angle, distance]: a little higher in the middle, with rays.
function scute(s, corners, seed, nv = 2) {
    const flat = corners.map(([a, q]) => [q * sin(a), q * cos(a)]), n = flat.length, mx = flat.reduce((k, p) => k + p[0], 0) / n, mz = flat.reduce((k, p) => k + p[1], 0) / n;
    s.sheet((u, v) => {
        const at = (u % 1) * n, i = floor(at), f = at - i, [a, b] = [flat[i], flat[(i + 1) % n]];
        const x = mx + (a[0] + (b[0] - a[0]) * f - mx) * v * .945, z = mz + (a[1] + (b[1] - a[1]) * f - mz) * v * .945;
        return onShell(atan2(x, z), min(1.02, hypot(x, z)), .017 * (1 - v ** 3) + .004);
    }, n * (n > 4 ? 1 : 2), nv, (x, y, z, u, v) => mix(mix(0x8a6a35, 0x4e4526, v * .8), 0xc79f4f, (.5 + .5 * sin(u * TAU * 5 + seed * 2)) * v * .75), 'shell', { flip: true });
}
function shell(s) {
    s.sheet((u, v) => { const a = u % 1 * TAU; return v === 0 ? [0, dome(0), 0] : v > .95 ? onShell(a, .97, -.075) : onShell(a, min(1.03, v / .9 * 1.03)); }, 22, 7, (x, y, z, u, v) => v > .9 ? 0xb9a566 : 0x2f2a18, 'shell', { flip: true });
    const zs = [.80, .46, .13, -.20, -.52, -.82], wide = .33, slim = .19, on = (x, z) => [atan2(x, z), hypot(x, z)], out = [.50, 1.10, 1.64, 2.14, 2.66];
    for (let i = 0; i < 5; i++) {
        const middle = (zs[i] + zs[i + 1]) / 2, a = zs[i], b = zs[i + 1];
        scute(s, i === 0 ? [[-out[0], .80], [0, .82], [out[0], .80], on(wide, middle), on(slim, b), on(-slim, b), on(-wide, middle)]
            : i === 4 ? [on(-slim, a), on(slim, a), on(wide, middle), [out[4], .80], [PI, .82], [-out[4], .80], on(-wide, middle)]
                : [on(-slim, a), on(slim, a), on(wide, middle), on(slim, b), on(-slim, b), on(-wide, middle)], i);
        if (i === 4) continue;
        const next = (b + zs[i + 2]) / 2;
        for (const e of [-1, 1]) {
            const four = [on(e * wide, middle), [e * out[i], .80], [e * (out[i] + out[i + 1]) / 2, .80], [e * out[i + 1], .80], on(e * wide, next), on(e * slim, b)];
            scute(s, e > 0 ? four : four.reverse(), i + 6);
        }
    }
    if (!s.rough) for (let i = 0; i < 22; i++) { const a = i / 22 * TAU, b = (i + 1) / 22 * TAU; scute(s, [[a, .825], [a, 1.02], [b, 1.02], [b, .825]], i * 3, 1); }
    // The pale plate below.
    s.sheet((u, v) => { const [x, z] = rim(u % 1 * TAU); return [x * .95 * v, .075 + .035 * v * v, z * .95 * v]; }, 16, 2, 0xd8c98e, 'shell');
}
// A flipper: rows of [x, y, z, half width], flat and broad, its width across its way.
function flipper(s, e, rows, thick, [nu, nv]) {
    s.sheet((u, v) => {
        const [x, y, z, w] = through(rows, v), p = through(rows, min(1, v + .04)), q = through(rows, max(0, v - .04)), l = hypot(p[0] - q[0], p[2] - q[2]) || 1, a = u % 1 * TAU, open = v < 1 ? 1 : 0;
        const across = open * w * cos(a), t = open * thick * (1 - .7 * v) * sin(a);
        return [e * (x + (p[2] - q[2]) / l * across), y + t - .02 * open * cos(a) ** 2 * v, z - (p[0] - q[0]) / l * across];
    }, nu, nv, (x, y, z, u, v) => mix(mix(FLESH, SCALE, .5 + .5 * sin(v * 23 + 2 * sin(u * 19))), EDGE, sin(u % 1 * TAU) < -.3 ? .8 : .5 * abs(cos(u * TAU)) ** 9), 'scales', { flip: e < 0 });
}
// Where the limbs turn: [name, place].
const joints = [['Shell', [0, 0, 0]], ['Head', [0, .19, .52]], ['ForeL', [-.36, .17, .42]], ['ForeR', [.36, .17, .42]], ['HindL', [-.27, .14, -.46]], ['HindR', [.27, .14, -.46]]];
function whole(s) {
    const part = [], mark = bone => { while (part.length < s.position.length / 3) part.push(bone); };
    shell(s);
    mark(0);
    skin(s, [limb([0, .19, .46], [0, .235, .78], .125, .105, .06), ball([0, .265, .90], [.112, .108, .150], .07), ball([0, .235, 1.00], [.062, .066, .075], .05)],
        (x, y, z, n) => mix(mix(FLESH, SCALE, smoothstep(n.y, .1, .9) * (.65 + .35 * sin(x * 60) * sin(z * 47))), EDGE, smoothstep(-n.y, .15, .7) * .9 + (z > .99 ? .25 : 0)), 'scales', .044);
    for (const e of [-1, 1]) {
        s.ball([e * .086, .292, .965], [.026, .030, .034], EDGE, 'skin', { nu: 8, nv: 6 });
        s.ball([e * .100, .292, .972], [.018, .023, .024], 0x17140f, 'glass', { nu: 7, nv: 5 });
        s.tube([[e * .085, .228, .965], [e * .056, .222, 1.040], [0, .224, 1.074]], .006, 0x3a3a2a, 'skin', { sides: 3, steps: 4 });
    }
    mark(1);
    for (const e of [-1, 1]) {
        flipper(s, e, [[.30, .17, .42, .105], [.50, .155, .52, .135], [.70, .115, .50, .150], [.89, .070, .35, .135], [1.01, .045, .13, .095], [1.05, .035, -.05, .02]], .050, [10, 9]);
        mark(e < 0 ? 2 : 3);
    }
    for (const e of [-1, 1]) {
        flipper(s, e, [[.22, .14, -.42, .075], [.34, .115, -.56, .095], [.44, .070, -.72, .125], [.49, .040, -.88, .110], [.50, .030, -.98, .02]], .040, [8, 6]);
        mark(e < 0 ? 4 : 5);
    }
    s.tube([[0, .12, -.62], [0, .08, -.80]], [.045, .010], FLESH, 'scales', { sides: 5, steps: 2 });
    mark(0);
    const geometry = s.geometry(), n = part.length;
    geometry.setAttribute('skinIndex', new T.BufferAttribute(Uint16Array.from({ length: 4 * n }, (_, i) => i % 4 ? 0 : part[i >> 2]), 4));
    geometry.setAttribute('skinWeight', new T.BufferAttribute(Float32Array.from({ length: 4 * n }, (_, i) => i % 4 ? 0 : 1), 4));
    return crafted(geometry, 'sea turtle');
}
let shape;
export function turtleShape() {
    return shape ??= withShade(...[0, 1].map(rough => whole(new Sculpt(11, rough))));
}

export function turtle(world, { heightAt, levels }, tile, way) {
    const tx = tile % 180, tz = floor(tile / 180), a = way * PI / 4, model = new T.Group(), mesh = new T.SkinnedMesh(turtleShape(), world.weathered), bone = {};
    for (const [name, at] of joints) (name === 'Shell' ? mesh : bone.Shell).add(bone[name] = Object.assign(new T.Bone(), { name })) && bone[name].position.set(...at);
    mesh.updateMatrixWorld(true);
    mesh.bind(new T.Skeleton(joints.map(([name]) => bone[name])));
    mesh.boundingSphere = new T.Sphere(new T.Vector3(0, .25, .05), 1.5);
    mesh.castShadow = mesh.receiveShadow = true;
    model.position.set(tx * TILE, heightAt(tx, tz), tz * TILE);
    model.rotation.y = atan2(cos(a), sin(a));
    layOn(model, slopeAt(world.height, tx, tz, TILE));
    model.add(mesh);
    const finer = levels(mesh);
    let seconds = tile % 7;
    // One stroke: both flippers reach forward together, dig in, and heave her on. Then she rests and breathes.
    const STROKE = 5.2;
    return {
        model, tx, tz,
        animate(dt, away) {
            seconds += dt;
            finer(away);
            const t = seconds % STROKE, reach = smoothstep(t, .1, 1.0) * (1 - smoothstep(t, 1.15, 2.5)), raised = sin(PI * clamp((t - .1) / .95, 0, 1)), heave = smoothstep(t, 1.2, 1.9) * (1 - smoothstep(t, 2.2, 3.4));
            const breath = smoothstep(t, 3.3, 3.9) * (1 - smoothstep(t, 4.3, 5.0));
            bone.Shell.position.set(0, .030 * heave, .055 * heave);
            bone.Shell.rotation.x = -.045 * heave - .010 * breath;
            bone.Shell.scale.set(1, 1 + .012 * sin(seconds * 1.4), 1);
            bone.Head.rotation.set(-.30 * breath - .10 * heave + .05 * sin(seconds * .8), .14 * sin(seconds * .37) * (1 - heave), 0);
            for (const e of [-1, 1]) {
                const fore = bone[e < 0 ? 'ForeL' : 'ForeR'], hind = bone[e < 0 ? 'HindL' : 'HindR'];
                fore.rotation.set(0, e * (-.52 * reach + .16 * heave + .06), e * (.34 * raised - .05 * heave), 'YXZ');
                hind.rotation.set(0, e * (-.22 * reach + .10 * heave), e * .10 * raised, 'YXZ');
            }
        },
    };
}

// ---- the nest -----------------------------------------------------------------
// Drawn on the sand itself, so that it always has the colour of the beach: heaped or dug
// up, with the drag of her belly and the strokes of her flippers down to the water.
const LONG = 2.15 * TILE, WIDTH = 2.7;
export const night = { value: 0 };
let marks;
const bed = () => new T.ShaderMaterial({
    name: 'nest', userData: { long: LONG },
    uniforms: { night, dug: { value: 0 } },
    vertexShader: `varying vec2 at; varying vec2 sun;
        void main(){ at=uv;
            sun=vec2(dot(normalize(modelMatrix[0].xyz),vec3(.62,0.,.78)),dot(normalize(modelMatrix[2].xyz),vec3(.62,0.,.78)));
            gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.); }`,
    fragmentShader: `uniform float night, dug; varying vec2 at; varying vec2 sun;
        ${noise}
        float lie(vec2 p) {
            float n=noise(p*2.3), r=length(p*vec2(1.,.92))+.16*(n-.5);
            float h=dug>.5 ? .17*exp(-pow(r-.62,2.)*9.)-.20*exp(-r*r*5.) : .30*exp(-r*r*2.1)+.05*exp(-pow(r-.80,2.)*26.);
            h+=.055*(noise(p*5.1+3.)-.5)*exp(-r*r*.9);
            // The way back to the sea.
            float on=smoothstep(.55,.95,p.y), x=abs(p.x+.07*sin(p.y*1.7)), step_=fract(p.y/.58+.04*sign(p.x))-.5;
            h-=on*(.030*exp(-x*x*22.)-.016*exp(-pow(x-.34,2.)*90.));
            vec2 q=vec2(x-.60,step_*.58+.34*(x-.60)+.9*(x-.60)*(x-.60));
            float stroke=exp(-pow(abs(q.x)/.30,4.)-pow(q.y/.075,2.));
            float heap=exp(-pow(abs(q.x)/.30,4.)-pow((q.y+.15)/.07,2.));
            return h+on*(.75+.5*n)*(.050*heap-.062*stroke);
        }
        void main(){
            float e=.022;
            vec2 rise=vec2(lie(at+vec2(e,0.))-lie(at-vec2(e,0.)),lie(at+vec2(0.,e))-lie(at-vec2(0.,e)))/(2.*e);
            float lit=-dot(rise,sun), deep=max(0.,-lie(at)*5.);
            float shade=clamp(.95*max(0.,-lit-.03)+.40*deep,0.,.74), light=clamp(.80*max(0.,lit-.03),0.,.50);
            float whole=(1.-smoothstep(.86,1.28,abs(at.x)))*(1.-smoothstep(${(LONG - 1).toFixed(2)},${LONG.toFixed(2)},at.y))*smoothstep(-1.36,-.95,at.y);
            float all=max(shade,light)*whole;
            if (all<.01) discard;
            gl_FragColor=vec4(mix(vec3(.17,.090,.036),mix(vec3(1.,.87,.64),vec3(.34,.42,.60),night),light/(shade+light+.001)),all);
            #include <colorspace_fragment>
        }`,
    transparent: true, depthWrite: false, polygonOffset: true, polygonOffsetFactor: -2, polygonOffsetUnits: -40,
});

function hatchling(s) {
    const top = 0x37393a, edge = 0xcfc6a6;
    s.sheet((u, v) => { const a = u % 1 * TAU; return v === 0 ? [0, .066, 0] : [.058 * v * sin(a) * (1 - .15 * v * max(0, -cos(a))), .020 + .046 * sqrt(max(0, 1 - v * v)), .078 * v * cos(a)]; }, 10, 3, (x, y, z, u, v) => v > .95 ? edge : mix(top, 0x5a5a4c, .5 + .5 * sin(u * TAU * 5) * v), 'shell', { flip: true });
    s.ball([0, .036, .098], [.026, .026, .032], top, 'skin', { nu: 7, nv: 5 });
    for (const e of [-1, 1]) {
        s.sheet((u, v) => [e * (.035 + .110 * v), .024 - .012 * v + .006 * cos(u * PI), .052 + (u - .5) * .046 * (1 - .6 * v) - .070 * v * v], 2, 3, (x, y, z, u) => u === .5 ? top : edge, 'skin', { flip: e < 0 });
        s.sheet((u, v) => [e * (.030 + .045 * v), .020 - .010 * v, -.055 + (u - .5) * .040 - .030 * v], 1, 2, top, 'skin', { flip: e < 0 });
    }
}
function shells(s) {
    // Torn white skins of the eggs, where they broke out.
    for (let i = 0; i < 9; i++) {
        const a = i * 2.4, r = .16 + .34 * ((i * .618) % 1);
        s.at([r * sin(a), .012 - .05 * exp4(r), r * cos(a)], [.9 * sin(i * 3), a, .8 * cos(i * 5)], 1, c => c.sheet((u, v) => { const b = u % 1 * TAU, w = v * (1.35 + .30 * sin(b * 3 + i)); return [.052 * sin(w) * sin(b), .052 * (1 - cos(w)), .052 * sin(w) * cos(b)]; }, 8, 2, (x, y, z, u, v) => v > .9 ? 0xd9cdb4 : 0xfbf4e4, 'shell'));
    }
}
const exp4 = r => Math.exp(-r * r * 9);
let young, broken;

const LITTLE = 8;
export function nest(world, { heightAt }, tile, stage, way) {
    marks ??= [0, 1].map(dug => Object.assign(bed(), { uniforms: { night, dug: { value: dug } } }));
    const tx = tile % 180, tz = floor(tile / 180), a = way * PI / 4, dx = cos(a), dz = sin(a), model = new T.Group();
    const y0 = heightAt(tx, tz), nx = few ? 8 : 12, nz = few ? 14 : 22, position = [], uv = [], index = [];
    // A net over the beach, raised where the sand is heaped.
    for (let j = 0; j <= nz; j++) for (let i = 0; i <= nx; i++) {
        const x = (i / nx - .5) * WIDTH, z = -1.36 + (LONG + 1.36) * (j / nz) ** 1.25, r = hypot(x, z * .92);
        const heap = stage ? .10 * Math.exp(-((r - .62) ** 2) * 9) : .24 * Math.exp(-r * r * 2.1);
        // The model is turned toward the water: x points to its left hand.
        position.push(x, heightAt(tx + (z * dx + x * dz) / TILE, tz + (z * dz - x * dx) / TILE) - y0 + .02 + heap, z);
        uv.push(x, z);
        if (i && j) { const d = j * (nx + 1) + i, c = d - 1, b = d - nx - 1, a1 = b - 1; index.push(a1, d, b, a1, c, d); }
    }
    const net = new T.BufferGeometry();
    net.setAttribute('position', new T.Float32BufferAttribute(position, 3));
    net.setAttribute('uv', new T.Float32BufferAttribute(uv, 2));
    net.setIndex(index);
    net.userData.own = true;
    const sand = new T.Mesh(net, marks[stage ? 1 : 0]);
    sand.renderOrder = 6;
    sand.raycast = () => {};
    model.position.set(tx * TILE, y0, tz * TILE);
    model.rotation.y = atan2(dx, dz);
    model.add(sand);
    if (!stage) return { model, tx, tz };

    young ??= [0, 1].map(rough => { const s = new Sculpt(3, rough); hatchling(s); return crafted(s.geometry(), 'hatchling'); });
    broken ??= (() => { const s = new Sculpt(9); shells(s); return crafted(s.geometry(), 'eggs'); })();
    const eggs = new T.Mesh(broken, world.weathered), pack = new T.InstancedMesh(young[0], world.weathered, LITTLE);
    pack.instanceMatrix.setUsage(T.DynamicDrawUsage);
    pack.castShadow = eggs.receiveShadow = pack.receiveShadow = true;
    pack.boundingSphere = new T.Sphere(new T.Vector3(0, 0, LONG / 2), LONG * .62);
    model.add(eggs, pack);
    const matrix = new T.Matrix4(), place = new T.Vector3(), turn = new T.Quaternion(), euler = new T.Euler(0, 0, 0, 'YXZ'), scale = new T.Vector3();
    let seconds = tile % 5;
    return {
        model, tx, tz, dispose: () => pack.dispose(),
        animate(dt, away) {
            seconds += dt;
            pack.geometry = young[away > 9 ? 1 : 0];
            for (let i = 0; i < LITTLE; i++) {
                // Each has its own pace and rests now and then; from the hollow to the water, and again.
                const round = 15 + 2.3 * sin(i * 5.1), age = (seconds / round + i * .618) % 1, along = LONG * (age + .012 * sin(age * TAU * 5 + i)), z = max(.05, along);
                const spread = .95 * sin(i * 2.4 + 1) * smoothstep(z, .1, 1.7) + .16 * sin(i * 1.7), x = spread + .05 * sin(z * 3.1 + i), beat = seconds * 11 + i * 2, rests = smoothstep(sin(seconds * .9 + i * 1.9), .72, .92);
                const wx = tx + (z * dx + x * dz) / TILE, wz = tz + (z * dz - x * dx) / TILE, ground = world.height(wx, wz);
                // Up out of the sand, and away under the first wave.
                const there = smoothstep(age, 0, .05) * smoothstep(ground, .0, .09) * (1 - smoothstep(age, .94, 1));
                const wag = (1 - rests) * .20 * sin(beat);
                euler.set(-.07 * abs(sin(beat)) * (1 - rests), wag + .20 * sin(z * 1.9 + i * 2), .12 * (1 - rests) * sin(beat + 1));
                matrix.compose(place.set(x, max(.0, ground) - y0 - .05 * (1 - there) + .008 * abs(sin(beat)) * (1 - rests), z), turn.setFromEuler(euler), scale.setScalar(1.5 * max(.001, there)));
                pack.setMatrixAt(i, matrix);
            }
            pack.instanceMatrix.needsUpdate = true;
        },
    };
}
