import * as T from 'three';
import { crafted } from './craft.js';
import { TILE, noise } from './landscape.js';
import { quality } from './quality.js';
import { Sculpt, mix, tone } from './sculpt.js';

// What swims around the raft: a few dolphins by day, the fin of a shark by night. Each
// kind is one draw call. The sea hides what lies under it, so they are drawn after it:
// what is under water is laid on the surface, along the line of sight, and fades with depth.
export const DOLPHINS = 1, SHARK = 2;
const TAU = Math.PI * 2, { sin, cos, PI, abs, min, max, atan2, hypot, exp, sqrt, floor } = Math;
const { damp, clamp, smoothstep } = T.MathUtils;
const few = quality.name === 'low';
const nearest = angle => atan2(sin(angle), cos(angle));

// ---- shapes -------------------------------------------------------------------
// A smooth line through rows of numbers.
export function through(rows, t) {
    const n = rows.length - 1, at = min(n - 1e-6, max(0, t * n)), i = floor(at), f = at - i;
    const [a, b, c, d] = [rows[max(0, i - 1)], rows[i], rows[i + 1], rows[min(n, i + 2)]];
    return b.map((_, k) => .5 * (2 * b[k] + (c[k] - a[k]) * f + (2 * a[k] - 5 * b[k] + 4 * c[k] - d[k]) * f * f + (3 * b[k] - a[k] - 3 * c[k] + d[k]) * f ** 3));
}
// A body from nose to tail: [z, height of the middle, half width, up, down].
function trunk(s, rows, [sides, steps], colour) {
    s.sheet((u, v) => {
        const [z, y, w, up, down] = through(rows, v), a = u % 1 * TAU, open = v > 0 && v < 1 ? 1 : 0;
        return [open * max(0, w) * sin(a), y + open * max(0, cos(a) > 0 ? up : down) * cos(a), z];
    }, sides, steps, (x, y, z, u) => colour(x, y, z, cos(u * TAU)), 'skin');
}
// A flat limb: from its root along `way`, the chord along z, swept back toward the tip.
export function fin(s, root, way, { span, chord, sweep, thick, colour, kind = 'skin', nu = 6, nv = 4 }) {
    const l = hypot(...way), d = way.map(v => v / l), across = [d[1], -d[0]];
    s.sheet((u, v) => {
        const a = u % 1 * TAU, half = v < 1 ? chord(v) / 2 : 0, c = half * cos(a), t = (v < 1 ? thick * (1 - .8 * v) : 0) * sin(a);
        return [root[0] + d[0] * span * v + across[0] * t, root[1] + d[1] * span * v + across[1] * t, root[2] - sweep(v) + c];
    }, nu, nv, colour, kind);
}

function dolphin(s) {
    const cape = 0x43586b, flank = 0x8299a8, belly = 0xf3ece0;
    trunk(s, [[1.50, -.055, .02, .02, .02], [1.46, -.058, .046, .038, .036], [1.34, -.056, .066, .048, .052], [1.235, -.045, .082, .070, .066], [1.165, -.020, .120, .150, .100], [1.04, 0, .172, .205, .152],
        [.80, .005, .232, .258, .222], [.45, 0, .282, .292, .286], [.05, 0, .286, .296, .286], [-.35, .005, .240, .262, .240], [-.75, .015, .160, .200, .176], [-1.08, .020, .086, .134, .120], [-1.34, .018, .042, .076, .070], [-1.50, .012, .020, .030, .028]], [few ? 10 : 14, few ? 17 : 26],
    (x, y, z, up) => {
        // A dark cape over the back, a pale flank, a white belly, and a light blaze toward the tail.
        const line = up + .20 * sin(z * 2.1 + .8), c = mix(belly, flank, (line + .62) * 3.2).getHex();
        return mix(c, cape, (line - .22 - .16 * smoothstep(-z, .1, .7)) * 3.6);
    });
    const dark = (x, y, z) => mix(cape, 0x33465a, .5 + .5 * sin(z * 9));
    fin(s, [0, .25, .02], [0, 1, 0], { span: .37, chord: v => .50 * (1 - v) ** .8 + .03, sweep: v => .36 * v ** 1.35, thick: .035, colour: dark });
    for (const e of [-1, 1]) {
        fin(s, [e * .19, -.13, .66], [e * .78, -.62, 0], { span: .46, chord: v => .23 * (1 - v * v) ** .6 + .02, sweep: v => .26 * v ** 1.3, thick: .028, colour: dark });
        fin(s, [e * .005, .014, -1.44], [e, 0, 0], { span: .44, chord: v => .30 * (1 - v) ** .7 + .02, sweep: v => .27 * v ** 1.25 - .05 * (1 - v), thick: .026, colour: dark });
        s.ball([e * .163, .012, 1.055], [.018, .024, .026], 0x15181d, 'glass', { nu: 6, nv: 5 });
        // The line of the mouth, that always seems to smile.
        s.tube([[e * .034, -.060, 1.465], [e * .072, -.070, 1.30], [e * .110, -.062, 1.17], [e * .146, -.030, 1.10]], .007, 0x2c3a47, 'skin', { sides: 3, steps: 5, cap: false });
    }
}
function shark(s) {
    const back = 0x46545e, belly = 0xd9d8cf;
    trunk(s, [[2.08, .02, .02, .02, .02], [2.02, .02, .075, .05, .045], [1.86, .02, .165, .115, .105], [1.62, .015, .245, .185, .180], [1.25, .01, .315, .275, .275], [.75, .01, .355, .350, .335], [.20, .01, .345, .360, .330], [-.40, .02, .275, .300, .260], [-.95, .04, .180, .215, .175], [-1.40, .06, .098, .125, .105], [-1.72, .08, .055, .075, .060], [-1.86, .10, .03, .04, .035]], [few ? 9 : 12, few ? 14 : 20],
    (x, y, z, up) => {
        const slit = z > .92 && z < 1.34 && abs(up) < .55 && abs((z * 9.6) % 1 - .5) < .18;
        return tone(mix(belly, back, (up + .30 + .06 * sin(z * 5)) * 5), slit ? .55 : 1);
    });
    const dark = (x, y, z, u, v) => mix(back, 0x2f3a43, v * .7);
    fin(s, [0, .28, .30], [0, 1, 0], { span: .70, chord: v => .74 * (1 - v) ** .92 + .05, sweep: v => .50 * v ** 1.2, thick: .050, colour: dark, nv: 5 });
    fin(s, [0, .17, -1.06], [0, 1, 0], { span: .17, chord: v => .22 * (1 - v) + .03, sweep: v => .15 * v, thick: .020, colour: dark, nv: 2 });
    // The tail stands upright, its upper lobe the longer one.
    fin(s, [0, .10, -1.74], [0, 1, 0], { span: .78, chord: v => .30 * (1 - v) ** .6 + .05, sweep: v => .62 * v ** 1.1, thick: .030, colour: dark });
    fin(s, [0, .06, -1.72], [0, -1, 0], { span: .42, chord: v => .26 * (1 - v) ** .7 + .04, sweep: v => .26 * v, thick: .026, colour: dark, nv: 3 });
    for (const e of [-1, 1]) {
        fin(s, [e * .27, -.12, .82], [e * .90, -.42, 0], { span: .95, chord: v => .46 * (1 - v) ** .75 + .06, sweep: v => .62 * v ** 1.25, thick: .036, colour: dark, nv: 5 });
        fin(s, [e * .13, -.14, -.72], [e * .8, -.6, 0], { span: .27, chord: v => .24 * (1 - v) + .03, sweep: v => .18 * v, thick: .020, colour: dark, nv: 2 });
        s.ball([e * .215, .055, 1.60], [.018, .024, .026], 0x0d1013, 'glass', { nu: 6, nv: 4 });
    }
}
const shapes = new Map();
export function swimmer(kind) {
    if (!shapes.has(kind)) {
        const s = new Sculpt(kind + 40);
        (kind === SHARK ? shark : dolphin)(s);
        shapes.set(kind, crafted(s.geometry(), 'swimmer'));
    }
    return shapes.get(kind);
}

// ---- the surface ----------------------------------------------------------------
const seconds = { value: 0 }, night = { value: 0 };
// The long swells of the sea (`ocean` in landscape.js).
const swell = 'float swellAt(vec2 p) { return .042*sin(dot(p,vec2(.31,.18))+seconds*1.35)+.026*sin(dot(p,vec2(-.21,.35))-seconds*1.07); }\n';
const levelAt = (x, z) => .042 * sin(x * .31 + z * .18 + seconds.value * 1.35) + .026 * sin(z * .35 - x * .21 - seconds.value * 1.07);

// `pose`: beat of the tail, its strength, how the body curves, how much of it is there.
const skins = new Map();
function skinOf(kind) {
    if (skins.has(kind)) return skins.get(kind);
    const material = new T.MeshLambertMaterial({ name: 'swimmer', vertexColors: true, transparent: true });
    material.userData.of = [seconds, night, { value: Number(kind === SHARK) }];
    // The tail of a dolphin beats up and down, that of a shark from side to side.
    const axis = { value: kind === SHARK ? new T.Vector2(1, 0) : new T.Vector2(0, 1) }, body = { value: kind === SHARK ? new T.Vector2(2.08, 4.4) : new T.Vector2(1.5, 3.1) };
    material.onBeforeCompile = shader => {
        Object.assign(shader.uniforms, { seconds, night, axis, body });
        shader.vertexShader = 'uniform float seconds; uniform vec2 axis, body; attribute vec4 pose; varying float sunk, there;\n' + swell + shader.vertexShader
            .replace('#include <begin_vertex>', `#include <begin_vertex>
                float t=(body.x-position.z)/body.y;
                transformed.xy+=axis*(pose.y*(.02+.26*t*t)*sin(pose.x-t*3.3)-pose.z*position.z*position.z);
                there=pose.w;`)
            .replace('#include <project_vertex>', `
                vec4 at=modelMatrix*instanceMatrix*vec4(transformed,1.);
                float level=swellAt(at.xz);
                sunk=level-at.y;
                vec4 mvPosition=viewMatrix*at;
                gl_Position=projectionMatrix*mvPosition;
                // Where the eye meets the water on its way: a hand above it, and in the order of the true depth.
                float way=min(1.,(cameraPosition.y-level-.11)/max(.05,cameraPosition.y-at.y));
                vec4 seen=projectionMatrix*vec4(mvPosition.xyz*mix(way,1.,.012),1.);
                gl_Position.z=seen.z/seen.w*gl_Position.w;`);
        shader.fragmentShader = 'uniform float night; varying float sunk, there;\n' + shader.fragmentShader
            .replace('#include <lights_fragment_begin>', `#include <lights_fragment_begin>
                // Wet skin: a sharp light of the sun, and the sky along the edge.
                vec3 halfway=normalize(directLight.direction+geometryViewDir);
                float rim=1.-saturate(dot(normal,geometryViewDir)), dry=1.-smoothstep(-.02,.06,sunk);
                reflectedLight.directDiffuse+=directLight.color*dry*.34*pow(saturate(dot(normal,halfway)),38.);
                reflectedLight.indirectDiffuse+=dry*.42*rim*rim*rim*mix(vec3(.80,.94,1.08),vec3(.34,.48,.74),night);`)
            .replace('#include <opaque_fragment>', `
                float under=max(0.,sunk);
                outgoingLight=mix(mix(vec3(.006,.105,.170),vec3(.004,.016,.036),night),outgoingLight,exp(-under*1.7));
                outgoingLight+=mix(vec3(.62,.70,.72),vec3(.10,.15,.23),night)*(1.-smoothstep(.0,.045,abs(sunk-.005)))*.55;
                diffuseColor.a=there*(sunk>0.?.94*exp(-under*1.25):1.);
                if (diffuseColor.a<.02) discard;
                #include <opaque_fragment>`);
    };
    skins.set(kind, material);
    return material;
}

// Foam on the water and spray above it. Each patch is thrown once and flies by itself in the shader.
const PATCHES = few ? 28 : 44, FOAM = 2, SPRAY = .95;
function splashes() {
    const plane = new T.PlaneGeometry(2, 2), geometry = new T.InstancedBufferGeometry();
    geometry.index = plane.index;
    geometry.setAttribute('position', plane.attributes.position);
    const from = new T.InstancedBufferAttribute(new Float32Array(PATCHES * 4), 4), way = new T.InstancedBufferAttribute(new Float32Array(PATCHES * 4).fill(-99), 4);
    geometry.setAttribute('origin', from);
    geometry.setAttribute('way', way);
    geometry.instanceCount = PATCHES;
    geometry.userData.own = true;
    const mesh = new T.Mesh(geometry, new T.ShaderMaterial({
        name: 'spray',
        uniforms: { seconds, night },
        // The size is negative for foam that lies flat. `way.w` is when it was thrown.
        vertexShader: `uniform float seconds; attribute vec4 origin, way; varying vec2 at; varying vec3 look;
            ${swell}
            void main(){
                float flat_=step(origin.w,0.), life=mix(${SPRAY.toFixed(2)},${FOAM.toFixed(2)},flat_), age=(seconds-way.w)/life, size=abs(origin.w);
                at=position.xy; look=vec3(age,flat_,fract(way.w*7.31+origin.x));
                if (age<0.||age>1.) { gl_Position=vec4(2.,2.,2.,1.); return; }
                float s=age*life;
                vec3 p=origin.xyz+vec3(way.x,0.,way.z)*s*mix(1.,.35,flat_);
                if (flat_>.5) {
                    p.y=swellAt(p.xz)+.15;
                    p.xz+=position.xy*size*(.45+.85*sqrt(age));
                    gl_Position=projectionMatrix*viewMatrix*vec4(p,1.);
                } else {
                    p.y+=way.y*s-4.2*s*s;
                    vec4 middle=viewMatrix*vec4(p,1.);
                    middle.xy+=position.xy*size*(.55+.75*age);
                    gl_Position=projectionMatrix*middle;
                }
            }`,
        fragmentShader: `uniform float night; varying vec2 at; varying vec3 look;
            ${noise}
            void main(){
                float r=length(at), a;
                if (r>1.) discard;
                float left=1.-look.x;
                if (look.y>.5) {
                    float ring=smoothstep(look.x*.9-.25,look.x*.9+.15,r)*(1.-smoothstep(.62,1.,r));
                    a=ring*smoothstep(.34,.70,noise(at*3.4+look.z*40.)+.30*left)*left*.80;
                } else {
                    // A handful of drops in each patch, fewer and fewer.
                    vec2 q=at*3.2+look.z*30., cell=fract(q)-.5;
                    float drop=1.-smoothstep(.10,.34,length(cell-.24*(vec2(hash(floor(q)),hash(floor(q)+7.))-.5)));
                    a=(drop*step(.30+.5*look.x,hash(floor(q)+3.))+.34*(1.-r)*left)*(1.-r*r)*min(1.,left*2.2);
                }
                if (a<.01) discard;
                gl_FragColor=vec4(mix(vec3(.90,.97,1.),vec3(.22,.32,.48),night),a);
                #include <colorspace_fragment>
            }`,
        transparent: true, depthWrite: false, side: T.DoubleSide,
    }));
    mesh.frustumCulled = false;
    mesh.renderOrder = 7;
    mesh.visible = false;
    let next = 0, latest = -99, dice = .37;
    const chance = () => (dice = (dice * 9301 + .49297) % 1);
    function patch(x, y, z, size, vx, vy, vz) {
        from.setXYZW(next, x, y, z, size);
        way.setXYZW(next, vx, vy, vz, latest = seconds.value);
        next = (next + 1) % PATCHES;
        from.needsUpdate = way.needsUpdate = true;
    }
    return {
        mesh,
        foam: (x, z, size, vx = 0, vz = 0) => patch(x, 0, z, -size, vx, 0, vz),
        // `force` 0..1; it flies a little along with the body that caused it.
        burst(x, z, force, vx, vz) {
            const y = levelAt(x, z);
            for (let i = few ? 3 : 4 + 3 * force; i > 0; i--) {
                const a = chance() * TAU, out = (.35 + .75 * chance()) * force;
                patch(x + .20 * sin(a), y, z + .20 * cos(a), (.16 + .16 * chance()) * (.6 + .6 * force), .45 * vx + out * sin(a), (1.0 + 2.1 * chance()) * (.35 + .75 * force), .45 * vz + out * cos(a));
            }
            patch(x, 0, z, -(.42 + .62 * force), .3 * vx, 0, .3 * vz);
        },
        chance,
        rest: () => { mesh.visible = seconds.value - latest < FOAM; return !mesh.visible; },
    };
}

// ---- how they swim ----------------------------------------------------------------
// Distances from the raft in world units, and the water they need below them.
const BESIDE = 3.1, CIRCLE = 4.7 * TILE, DEEP = -.72, sizes = [1, .93, .76];

// `root` receives their meshes while they are there.
export function seaLife(world, root) {
    const raft = { x: NaN, z: NaN, vx: 0, vz: 0, speed: 0, course: 0 };
    let pod = null, water = null, wanted = 0;
    const deep = (x, z) => world.height(x / TILE, z / TILE) < DEEP;
    const place = new T.Vector3(), turn = new T.Quaternion(), euler = new T.Euler(0, 0, 0, 'YXZ'), scale = new T.Vector3(), matrix = new T.Matrix4();

    function gather(kind) {
        const n = kind === SHARK ? 1 : few ? 2 : 3, shape = swimmer(kind), geometry = new T.BufferGeometry();
        // Shares the shape; only the pose of each is its own.
        geometry.index = shape.index;
        for (const key of ['position', 'normal', 'color']) geometry.setAttribute(key, shape.attributes[key]);
        geometry.setAttribute('pose', new T.InstancedBufferAttribute(new Float32Array(n * 4), 4));
        geometry.userData.own = true;
        const mesh = new T.InstancedMesh(geometry, skinOf(kind), n);
        mesh.instanceMatrix.setUsage(T.DynamicDrawUsage);
        geometry.attributes.pose.setUsage(T.DynamicDrawUsage);
        mesh.renderOrder = 5.5;
        mesh.boundingSphere = new T.Sphere(new T.Vector3(), 6);
        mesh.raycast = () => {};
        const swimmers = Array.from({ length: n }, (_, i) => {
            const angle = raft.course + (kind === SHARK ? 2.4 : PI + (i - 1) * .5), far = kind === SHARK ? CIRCLE * 1.25 : 9 + i;
            return { x: raft.x + far * sin(angle), z: raft.z + far * cos(angle), y: -1.9, vy: 0, heading: angle + (kind === SHARK ? PI / 2 : PI), bend: 0, turning: 0, speed: 3, there: 0, phase: i * 2, pitch: 0, roll: 0,
                side: i % 2 ? -1 : 1, slot: angle - raft.course, act: 'swim', left: 1.6 + 1.3 * i, size: kind === SHARK ? 1 : sizes[i], look: .2 * i, wake: 0, out: false, i };
        });
        root.add(mesh);
        pod = { kind, mesh, swimmers, leaving: false };
    }
    function scatter() {
        root.remove(pod.mesh);
        pod.mesh.geometry.index = null;
        for (const key of ['position', 'normal', 'color']) pod.mesh.geometry.deleteAttribute(key);
        pod.mesh.geometry.dispose();
        pod.mesh.dispose();
        pod = null;
    }

    // Toward (x, z), no faster around than such a body turns.
    function steer(s, dt, x, z, most, slowest, fastest) {
        const dx = x - s.x, dz = z - s.z, off = nearest(atan2(dx, dz) - s.heading), ahead = dx * sin(s.heading) + dz * cos(s.heading);
        s.turning = damp(s.turning, clamp(off * 2.2, -most, most), 5, dt);
        s.heading += s.turning * dt;
        const flow = raft.vx * sin(s.heading) + raft.vz * cos(s.heading);
        s.speed = damp(s.speed, clamp(flow + 1.25 * ahead, slowest, fastest), 2.4, dt);
        s.x += sin(s.heading) * s.speed * dt;
        s.z += cos(s.heading) * s.speed * dt;
    }
    function swim(s, dt, wet) {
        // Beside the raft while it sails, slowly around it while it drifts.
        const sails = smoothstep(raft.speed, .5, 1.8), ahead = [.72, .84, 1.50][s.i];
        s.slot += (nearest(s.side * ahead - s.slot) * 1.1 * sails + s.side * .62 * (1 - sails)) * dt;
        if ((s.look -= dt) < 0) {
            s.look = .6;
            const a = raft.course + s.side * ahead;
            if (sails > .5 && !deep(raft.x + BESIDE * sin(a), raft.z + BESIDE * cos(a))) s.side = -s.side;
        }
        const a = raft.course + s.slot + (1 - sails) * s.side * .45, far = BESIDE + .7 * (1 - sails) + .4 * s.i + .25 * sin(seconds.value * .5 + s.i * 2);
        if (pod.leaving) steer(s, dt, s.x + 9 * sin(s.heading + .6 * s.side), s.z + 9 * cos(s.heading + .6 * s.side), 1, 3, 5);
        else steer(s, dt, raft.x + far * sin(a), raft.z + far * cos(a), 2.1, 1.9, 11);

        const hidden = pod.leaving || !wet;
        if (hidden) { if (s.act !== 'leap' || s.y < -.4) s.act = 'swim'; s.left = max(s.left, .8); }
        else if ((s.left -= dt) < 0) {
            if (s.act === 'swim') {
                // Up for air, and now and then right out of the water.
                const leaps = s.there > .9 && s.speed > 2 && water.chance() < .30 && !pod.swimmers.some(o => o.act === 'leap');
                s.act = leaps ? 'gather' : 'breathe';
                s.left = leaps ? .55 : 1.15;
            } else if (s.act === 'gather') { s.act = 'leap'; s.left = 5; }
            else { s.act = 'swim'; s.left = 1.5 + 2.6 * water.chance(); }
        }
        const size = s.size;
        let push;
        if (s.act === 'leap') {
            // Out of the water nothing but its own weight pulls at it.
            const flies = s.y > -.12;
            if (!flies && s.vy < -.5) { s.act = 'swim'; s.left = 2.2 + 2 * water.chance(); }
            push = flies ? -8.4 : 15;
        }
        if (s.act !== 'leap') push = 24 * ((hidden ? -1.8 : s.act === 'breathe' ? -.06 : s.act === 'gather' ? -1.15 : -.60 + .08 * sin(seconds.value * .9 + s.i)) - s.y) - 7.5 * s.vy;
        s.vy += push * dt;
        s.y += s.vy * dt;
        s.pitch = damp(s.pitch, clamp(atan2(s.vy, max(2.3, s.speed)) * .92, -1.15, 1.05), 11, dt);
        s.bend = damp(s.bend, s.act === 'leap' ? .12 - .05 * clamp(s.vy * .3, -1, 1) : s.act === 'breathe' ? .065 : .01, 5, dt);
        s.roll = damp(s.roll, clamp(-s.turning * .30, -.5, .5), 5, dt);
        s.phase += dt * (2.6 + 1.05 * s.speed);
        s.beat = s.act === 'leap' && s.y > 0 ? .35 : .55 + .05 * s.speed;
        // Spray where it breaks through, more of it when it falls back.
        const out = s.y + .20 * size > levelAt(s.x, s.z), reach = .8 * size;
        if (out !== s.out && s.there > .5) {
            const x = s.x + reach * sin(s.heading), z = s.z + reach * cos(s.heading), leap = abs(s.vy) > 2;
            if (leap || out) water.burst(x, z, leap ? out ? .55 : 1 : .12, s.speed * sin(s.heading), s.speed * cos(s.heading));
        }
        if (s.y > -.32 && s.y < .35 && (s.wake -= dt) < 0 && s.there > .5) { s.wake = .20; water.foam(s.x - .1 * sin(s.heading), s.z - .1 * cos(s.heading), .34 * size); }
        s.out = out;
    }
    function prowl(s, dt, wet) {
        // Around the raft in a wide ring; where the water ends it turns back.
        const angle = atan2(s.x - raft.x, s.z - raft.z), far = CIRCLE + 1.6 * sin(seconds.value * .21 + 1);
        const next = angle + s.side * .55, x = raft.x + far * sin(next), z = raft.z + far * cos(next);
        if ((s.look -= dt) < 0) { s.look = .5; if (!deep(x, z) && wet) { s.side = -s.side; s.look = 3; } }
        if (pod.leaving) steer(s, dt, s.x + 9 * sin(angle), s.z + 9 * cos(angle), .8, 2.4, 3.2);
        else steer(s, dt, x, z, .85, 2.3, 2.3 + raft.speed);
        // From time to time it goes down for a while.
        const hidden = pod.leaving || !wet;
        if ((s.left -= dt) < 0) { s.act = s.act === 'down' ? 'swim' : 'down'; s.left = s.act === 'down' ? 1.8 : 9 + 6 * water.chance(); }
        const goal = hidden ? -2 : s.act === 'down' ? -1.12 : -.50 + .05 * sin(seconds.value * .8);
        s.vy += (5 * (goal - s.y) - 4.4 * s.vy) * dt;
        s.y += s.vy * dt;
        s.pitch = damp(s.pitch, clamp(s.vy * .30, -.3, .3), 4, dt);
        s.phase += dt * (1.5 + 1.05 * s.speed);
        s.beat = .85;
        s.bend = damp(s.bend, clamp(-s.turning * .10, -.07, .07), 4, dt);
        s.roll = damp(s.roll, clamp(-s.turning * .25, -.2, .2), 4, dt);
        if (s.y > -.80 && (s.wake -= dt) < 0 && s.there > .6) { s.wake = .24; water.foam(s.x - .25 * sin(s.heading), s.z - .25 * cos(s.heading), .26, .5 * sin(s.heading + 1.5 * s.side), .5 * cos(s.heading + 1.5 * s.side)); }
    }
    return {
        update({ sea, afloat, x, z, hour = 12, face = 0 }) {
            wanted = afloat && sea ? sea : 0;
            if (!wanted && !pod) return;
            night.value = 1 - smoothstep(sin((hour - 6.5) * PI / 12), -.21, .10);
            raft.nextX = x * TILE; raft.nextZ = z * TILE; raft.face = face;
        },
        animate(dt) {
            if (!wanted && !pod) {
                // The last foam melts, then nothing of it is left behind.
                if (water) { seconds.value += dt; if (water.rest()) { root.remove(water.mesh); water.mesh.geometry.dispose(); water.mesh.material.dispose(); water = null; } }
                return;
            }
            seconds.value += dt;
            // How the raft travels, from where it is.
            const dx = raft.nextX - raft.x, dz = raft.nextZ - raft.z, jumped = !(hypot(dx, dz) < 6);
            raft.x = raft.nextX; raft.z = raft.nextZ;
            if (jumped || dt <= 0) { raft.vx = raft.vz = 0; if (jumped && !pod) raft.course = raft.face; }
            else { raft.vx = damp(raft.vx, dx / dt, 6, dt); raft.vz = damp(raft.vz, dz / dt, 6, dt); }
            raft.speed = hypot(raft.vx, raft.vz);
            const before = raft.course;
            if (raft.speed > .5) raft.course += nearest(atan2(raft.vx, raft.vz) - raft.course) * (1 - exp(-dt * 2.5));
            if (pod && jumped && !pod.leaving) for (const s of pod.swimmers) { s.x += dx || 0; s.z += dz || 0; }
            if (!pod) {
                if (!water) root.add((water = splashes()).mesh);
                gather(wanted);
            }
            pod.leaving = pod.kind !== wanted;
            const { mesh, swimmers, kind } = pod, { pose } = mesh.geometry.attributes, { center } = mesh.boundingSphere;
            center.set(0, 0, 0);
            let left = 0;
            for (const s of swimmers) {
                if (kind !== SHARK) s.slot -= nearest(raft.course - before);
                const wet = deep(s.x, s.z), steps = dt > .04 ? 2 : 1;
                for (let k = 0; k < steps; k++) (kind === SHARK ? prowl : swim)(s, dt / steps, wet);
                s.there = damp(s.there, pod.leaving || !wet ? 0 : 1, pod.leaving || !wet ? 3.2 : 1.6, dt);
                left = max(left, s.there);
                matrix.compose(place.set(s.x, s.y, s.z), turn.setFromEuler(euler.set(-s.pitch, s.heading, s.roll)), scale.setScalar(s.size));
                mesh.setMatrixAt(s.i, matrix);
                pose.setXYZW(s.i, s.phase, s.beat, s.bend, s.there);
                center.addScaledVector(place, 1 / swimmers.length);
            }
            let wide = 0;
            for (const s of swimmers) wide = max(wide, hypot(s.x - center.x, s.y - center.y, s.z - center.z));
            mesh.boundingSphere.radius = wide + 2.6;
            mesh.visible = left > .02;
            mesh.instanceMatrix.needsUpdate = pose.needsUpdate = true;
            water.rest();
            if (pod.leaving && left < .02) scatter();
        },
    };
}
