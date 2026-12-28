import * as T from 'three';
import { cord, lash, log, OAK, PALE, ROPE, row } from './carpentry.js';
import { crafted } from './craft.js';
import { withShade } from './draw-order.js';
import { heap, HEAPS } from './flotsam.js';
import { TILE } from './landscape.js';
import { quality } from './quality.js';
import { through } from './sea-life.js';
import { Sculpt, mix, smooth, tone } from './sculpt.js';

// What the sea brings and what Friday makes of it: his dugout canoe, a broken paddle, a
// bottle with a letter. In world units; the bow of the canoe points along +z.
const TAU = Math.PI * 2, { sin, cos, PI, abs, min, max, hypot, atan2, floor } = Math;
const few = quality.name === 'low';
const HALF = 3.05, WET = 0x5d4330, BLEACHED = 0x9b8265, HEART = 0xa8744a, SAND = 0xf0d6a2, PITCH = 0x2b2019;
const INK = 0x2e1b13, RUST = 0xa0401e, OCHRE = 0xe0a437;

// ---- the hull -----------------------------------------------------------------
// `t` runs from the stern (-1) to the bow (1), `q` across from one rim (-1) over the keel to the other (1).
const beam = t => .43 * (1 - abs(t) ** 2.7) ** .72 + .022;
const keel = t => .02 + .20 * abs(t) ** 3.4 + (t > 0 ? .10 * t ** 6 : 0);
const rail = t => .56 + .20 * abs(t) ** 2.6 + (t > .7 ? .26 * ((t - .7) / .3) ** 1.6 : 0);
const outer = (t, q, out = 0) => {
    const a = q * PI / 2, c = max(0, cos(a)), k = keel(t), h = rail(t), x = Math.sign(q) * abs(sin(a)) ** .82;
    return [x * (beam(t) + out), h - (h - k + out) * c ** .74, t * HALF];
};
const DEPTH = .87;
const inner = (t, q) => {
    const a = q * PI / 2, c = max(0, cos(a)), e = abs(t) / DEPTH, k = keel(t) + .085 + (rail(t) - keel(t) - .10) * e ** 9, h = rail(t);
    return [Math.sign(q) * abs(sin(a)) ** .82 * max(.004, (beam(t) - .052) * (1 - .55 * e ** 9)), h - (h - k) * c ** .70, t * HALF];
};
// Where the hull has burst: a jagged line from both rims to the keel, wider toward the rim.
const CRACK = .15, tooth = q => .030 * sin(q * 9.7 + 1) + .022 * sin(q * 23 + 2);
const gap = q => (q > 0 ? .052 : .030) * max(0, (abs(q) - .16) / .84) ** 1.2;

function hull(s, broken) {
    const bark = (x, y, z, dark = 1) => {
        // Hewn with an adze: shallow facets along the grain, darker toward the keel.
        const facet = .5 + .5 * sin(z * 6.1 + 3 * sin(x * 9 + y * 7)), c = broken ? mix(BLEACHED, WET, .30 + .35 * facet) : mix(HEART, WET, .34 + .34 * facet);
        return tone(c, dark * (.82 + .32 * min(1, max(0, y) / .5)));
    };
    const parts = broken ? [[-1, 0], [0, 1]] : [[-1, 1]];
    const span = (part, t, q, end) => {
        if (!broken) return end * (2 * t - 1);
        const edge = CRACK + tooth(q);
        return part[0] < 0 ? -end + (edge - gap(q) + end) * t : edge + gap(q) + (end - edge - gap(q)) * t;
    };
    const n = broken ? 12 : 26;
    for (const part of parts) {
        // The stern half has sagged a little out of line.
        s.at([0, broken && part[0] < 0 ? -.035 : 0, 0], broken && part[0] < 0 ? [0, 0, .045] : null, 1, h => {
            h.sheet((u, v) => outer(span(part, v, 2 * u - 1, 1), 2 * u - 1), 12, n, (x, y, z) => bark(x, y, z), 'wood', { grain: (u, v) => [v * HALF * (broken ? 1 : 2), u * 1.1, 0] });
            h.sheet((u, v) => inner(span(part, v, 2 * u - 1, DEPTH), 2 * u - 1), 10, n, (x, y, z) => bark(x, y, z, .78), 'wood', { flip: true, grain: (u, v) => [v * HALF * (broken ? 1 : 2), u, 1] });
            for (const e of [-1, 1]) {
                // The rim, worn pale by hands and paddles. The solid ends are cut flat.
                h.sheet((u, v) => { const a = outer(span(part, v, e, 1), e), b = inner(max(-DEPTH, min(DEPTH, span(part, v, e, DEPTH))), e), solid = abs(a[2]) > DEPTH * HALF; return u ? a : solid ? [0, a[1] + .004, a[2]] : [b[0], a[1] + .008, a[2]]; }, 1, n, (x, y) => tone(broken ? 0xc4ab88 : PALE, .80 + .1 * sin(y * 40)), 'wood', { flip: e < 0 });
            }
        });
    }
}
function wreckage(s) {
    // Splinters along the break, and a long check that runs on with the grain.
    for (const e of [-1, 1]) row(few ? 4 : 7, i => {
        const q = e * (.34 + .64 * i / (few ? 3 : 6)), side = i % 2 ? 1 : -1, t = CRACK + tooth(q) + side * gap(q), a = outer(t, q, -.02), l = .10 + .08 * abs(sin(i * 3.1));
        s.tube([[a[0], a[1], a[2] + side * .05], [a[0] * 1.01, a[1] + .02 * sin(i * 2), a[2] - side * l]], [.024, .003], 0xd9b98a, 'wood', { sides: 4, steps: 1, cap: false });
    });
    s.tube(Array.from({ length: 7 }, (_, i) => outer(.18 + .085 * i, .62 + .05 * sin(i * 2), .004)), t => .016 * sin(PI * min(1, .12 + t)) + .002, 0x1f1712, 'wood', { sides: 4, steps: 9 });
    // The sea has half filled it with sand.
    const level = t => .36 - .10 * cos(t * 2.4) + .05 * sin(t * 7);
    s.sheet((u, v) => {
        const t = -.80 + 1.60 * v, q = 2 * u - 1, y = level(t) + .035 * sin(u * 5 + v * 13), k = keel(t) + .085, h = rail(t), w = (beam(t) - .055) * min(1, Math.sqrt(max(0, 1 - ((h - y) / (h - k)) ** 2)) + .12);
        return [q * w, y + .035 * q * q, t * HALF];
    }, 6, few ? 12 : 20, (x, y, z) => mix(SAND, 0xc9a56c, .5 + .3 * sin(z * 5 + x * 9) * sin(x * 17)), 'stone', { flip: true });
    for (const [x, z, r] of [[.10, .9, .07], [-.14, -.5, .05], [.02, -1.5, .06]]) s.ball([x, level(z / HALF) + .02, z], [r, r * .45, r * .8], 0xf2e2c4, 'shell', { nu: 8, nv: 5 });
    // Of the outrigger only two stumps are left, and a loose end of rope.
    for (const [z, l] of [[1.35, .62], [-1.15, .36]]) {
        log(s, [-.55, rail(z / HALF) + .035, z], [l, rail(z / HALF) + .055, z + .04], .046, 0xb39a7a, { sides: 7, steps: 3, top: .040 });
        row(5, i => { const a = i / 5 * TAU; s.tube([[l - .02, rail(z / HALF) + .055 + .026 * cos(a), z + .04 + .026 * sin(a)], [l + .07 + .06 * abs(sin(i * 2.3)), rail(z / HALF) + .055 + .032 * cos(a), z + .04 + .030 * sin(a)]], [.013, .002], 0xe0c69c, 'wood', { sides: 3, steps: 1, cap: false }); });
        for (const e of [-1, 1]) lash(s, [e * (beam(z / HALF) - .03), rail(z / HALF) + .045, z], [1, 0, 0], .052, 2.5, .015, 0xb89866);
    }
    cord(s, smooth([[.40, .58, -1.14], [.50, .40, -1.10], [.56, .16, -1.22], [.74, .10, -1.40], [.70, .10, -1.70], [.92, .10, -1.82]], 14), .016, 0xb89866);
}

// A paddle with a blade like a leaf. From the grip at the origin along -y, `long` in all.
function paddle(s, long, from = 0) {
    s.tube([[0, from, 0], [0, -(long - .62), 0]], t => .024 + .003 * sin(t * 40), OAK, 'wood', { sides: 7, steps: 3 });
    s.sheet((u, v) => {
        const a = u % 1 * TAU, open = v > 0 && v < 1 ? 1 : 0, w = open * (.028 + .098 * sin(PI * min(1, v * 1.04)) ** .9 * (1.18 - .36 * v)), rib = .009 + .012 * (1 - v);
        return [w * cos(a), -(long - .74) - .74 * v, open * (rib + .010 * max(0, 1 - abs(cos(a)) * 5)) * sin(a)];
    }, 12, 9, (x, y, z, u, v) => v > .80 ? mix(RUST, INK, abs(v - .81) < .06 ? 1 : 0) : mix(0xc98a4c, 0x9a5f36, .5 + .5 * sin(x * 60 + v * 4)), 'wood', { flip: true });
}
function repaired(s) {
    // Planks laid over the crack, sewn on with cord, the seams black with pitch.
    for (const [e, q0, q1, wide] of [[1, .36, .97, .072], [-1, .44, .97, .056]]) {
        const at = (u, v, out) => outer(CRACK + wide * (2 * u - 1) * (1 + .10 * sin(v * 5 + e)), e * (q0 + (q1 - q0) * v), out);
        s.sheet((u, v) => at(-.10 + 1.20 * u, -.05 + 1.05 * v, .010), 2, 5, PITCH, 'leather', { flip: e > 0 });
        for (const k of [0, 1]) s.sheet((u, v) => at(k * .52 + .47 * u, v, u > 0 && u < 1 && v > 0 && v < 1 ? .038 : .010), 4, 6, (x, y, z) => mix(k ? 0xe0b27a : 0xd09a5c, 0xb07c48, .5 + .5 * sin(y * 33 + z * 5)), 'wood', { flip: e > 0, grain: (u, v) => [v * .6, u * .3, k] });
        for (const k of [0, 1]) {
            const seam = Array.from({ length: few ? 8 : 12 }, (_, i, n = few ? 7 : 11) => at((i % 2 ? .13 : -.13) + k, i / n, .046));
            s.tube(seam, .011, ROPE, 'straw', { sides: 4, steps: few ? 14 : 26 });
        }
        cord(s, Array.from({ length: 6 }, (_, i) => at(.5 + (i % 2 ? .10 : -.10), .06 + i * .18, .050)), .010);
    }
    // Two seats, and the booms of the outrigger lashed over the rims.
    for (const z of [-1.55, .10]) { const w = beam(z / HALF) - .02; s.box([0, rail(z / HALF) - .06, z], [2 * w, .035, .24], 0xc08a54, 'wood'); }
    const X = 1.62, top = z => rail(z / HALF) + .045;
    for (const z of [1.15, -.85]) {
        s.tube(smooth([[-.60, top(z) - .01, z], [0, top(z) + .03, z], [.80, top(z) + .06, z], [X - .10, .47, z], [X + .12, .39, z]], 9), t => .046 - .010 * t, (t, u) => mix(0xb98350, 0x8a5c36, .5 + .5 * sin(u * 21 + t * 9)), 'wood', { sides: 7, steps: 10 });
        for (const e of [-1, 1]) lash(s, [e * (beam(z / HALF) - .03), top(z) + .015, z], [1, 0, 0], .052, 4, .014);
        // Forked pegs down to the float.
        for (const d of [-1, 1]) log(s, [X + d * .02, .13, z + d * .13], [X - d * .02, .47, z - d * .015], .022, 0xa8744a, { sides: 5, steps: 1, ends: false });
        lash(s, [X, .425, z], [0, 1, 0], .046, 3, .014);
    }
    s.tube(smooth([[X, .30, -1.95], [X, .15, -1.60], [X, .105, -.60], [X, .105, .90], [X, .16, 1.95], [X, .34, 2.35]], 13), t => .105 * sin(PI * min(1, max(0, .10 + t * .80))) ** .45, (t, u) => mix(0xd2b48a, 0xa27c52, .5 + .5 * sin(u * 25 + 4 * sin(t * 9))), 'wood', { sides: 9, steps: 16 });
    // His signs along the bow and the stern, like on the cloth he wears.
    for (const e of [-1, 1]) for (const [t0, t1, n] of [[.52, .86, 7], [-.86, -.62, 5]]) {
        const at = (t, q) => outer(t, e * q, .007);
        s.sheet((u, v) => at(t0 + (t1 - t0) * u, .90 - .035 * v), n, 1, INK, 'leather', { flip: e < 0 });
        row(n, i => { const a = t0 + (t1 - t0) * i / n, b = t0 + (t1 - t0) * (i + 1) / n; s.sheet((u, v) => at(a + (b - a) * (v < 1 ? u * (1 - v) + v / 2 : .5), .86 - .20 * v), 1, 1, i % 2 ? OCHRE : RUST, 'leather', { flip: e < 0 }); });
    }
    // Paddles over the seats, ready to go.
    s.at([.14, .545, .62], [PI / 2 - .015, .05, 0], 1, p => paddle(p, 2.05));
    s.at([-.12, .560, -2.05], [-PI / 2 - .03, .04, 0], 1, p => paddle(p, 1.95));
    s.at([.02, .27, 1.05], null, 1, c => c.coil(.15, .020, 3, ROPE));
}

// ---- small things the tide left ---------------------------------------------------
function brokenPaddle(s) {
    // The blade with a stump of the shaft, half under the sand; the grip lies apart.
    s.at([-.02, .075, -.10], [PI / 2 - .10, .10, .42], 1, p => {
        paddle(p, 1.12, .02);
        row(5, i => { const a = i / 5 * TAU; p.tube([[.014 * cos(a), .0, .014 * sin(a)], [.018 * cos(a), .06 + .07 * abs(sin(i * 2.1)), .016 * sin(a)]], [.010, .001], 0xecd2a4, 'wood', { sides: 3, steps: 1, cap: false }); });
        p.sheet((u, v) => [(.012 + .006 * sin(v * 17)) * (2 * u - 1) + .03 * v, -.52 - .50 * v, .025], 1, 4, 0x20150f, 'wood');
    });
    s.at([.34, .045, .52], [PI / 2 + .03, 0, 1.15], 1, p => {
        p.tube([[0, -.30, 0], [0, .34, 0]], .025, OAK, 'wood', { sides: 7, steps: 2 });
        p.tube([[-.085, .35, 0], [.085, .35, 0]], .026, 0xb87c44, 'wood', { sides: 7, steps: 2 });
        row(5, i => { const a = i / 5 * TAU; p.tube([[.014 * cos(a), -.29, .014 * sin(a)], [.018 * cos(a), -.35 - .06 * abs(sin(i * 2.7)), .016 * sin(a)]], [.010, .001], 0xecd2a4, 'wood', { sides: 3, steps: 1, cap: false }); });
        p.at([0, .12, 0], null, 1, c => c.coil(.034, .014, 4, ROPE));
    });
    cord(s, smooth([[.20, .06, .46], [.06, .03, .58], [-.20, .025, .46], [-.36, .03, .64], [-.22, .035, .82], [.02, .03, .76], [.10, .04, .90]], 18), .016);
    row(4, i => cord(s, [[.10, .04, .90], [.10 + .07 * sin(i * 1.7), .02, .98 + .03 * cos(i * 2)]], .006));
}
function bottle(s) {
    // It lies askew, the neck up, with the letter showing through the glass.
    s.at([0, .045, 0], [.86, 0, .30], 1, b => {
        const wide = [[0, -.25], [.09, -.25], [.118, -.225], [.122, -.05], [.120, .10], [.098, .185], [.052, .245], [.042, .36], [.054, .372], [.054, .398], [.040, .404], [0, .404]];
        b.lathe(wide, (x, y, z) => {
            const paper = abs(x) < .062 && y < .16 && z > 0, red = paper && abs(y - .02) < .022;
            return red ? 0xb8402c : paper ? mix(0xf4e6b8, 0xcfe0b0, .5 + .5 * sin(x * 90)) : mix(0x2f7d5a, 0x8fd0a6, max(0, .4 + .6 * sin(atan2(x, z) * 2 + 1)));
        }, 'glass', { sides: 18 });
        b.lathe([[.036, .390], [.040, .440], [.036, .462], [0, .466]], 0xb98a5a, 'straw', { sides: 9 });
        b.at([0, .30, 0], null, 1, c => c.coil(.044, .009, 2, ROPE));
    });
    // Sand that has drifted against it, and a little weed.
    s.ball([0, -.035, -.02], [.27, .070, .25], (x, y, z) => mix(SAND, 0xd2ae76, .4 + .3 * sin(x * 9 + z * 5)), 'stone', { nu: 14, nv: 7, bump: (x, y, z) => 1 + .10 * sin(x * 5 + z * 7) });
    for (let i = 0; i < 4; i++) s.leaf([.16 - .05 * i, .02, .12 - .1 * i], [cos(i * 2), .1, sin(i * 2)], .20, .022, [0x6a7a2c, 0x55682a][i % 2], { droop: .2, steps: 3 });
}

const shapes = new Map();
export function shoreShape(name) {
    const draw = { canoe0: s => { hull(s, true); wreckage(s); }, canoe1: s => { hull(s, false); repaired(s); }, paddle: brokenPaddle, bottle,
        ...Object.fromEntries(Array.from({ length: HEAPS }, (_, i) => ['flotsam' + i, s => heap(s, i)])) }[name];
    if (!shapes.has(name)) shapes.set(name, withShade(...[0, 1].map(rough => { const s = new Sculpt(name.length * 17 + 5, rough); draw(s); return crafted(s.geometry(), name); })));
    return shapes.get(name);
}

// A star on the glass that comes and goes: found without a mark on the ground.
const seconds = { value: 0 }, night = { value: 0 };
let star;
function glint() {
    star ??= [new T.PlaneGeometry(2, 2), new T.ShaderMaterial({
        name: 'star',
        uniforms: { seconds, night },
        vertexShader: 'varying vec2 at; void main(){ at=position.xy; vec4 middle=modelViewMatrix*vec4(0.,0.,0.,1.); middle.xyz*=1.-min(.3,.35/length(middle.xyz)); gl_Position=projectionMatrix*(middle+vec4(position.xy*(.24+.012*length(middle.xyz)),0.,0.)); }',
        fragmentShader: `uniform float seconds, night; varying vec2 at;
            void main(){
                float t=fract(seconds/2.9), beat=sin(3.1416*min(1.,t*2.6)), a=.35+.5*t;
                beat*=beat;
                vec2 p=abs(mat2(cos(a),sin(a),-sin(a),cos(a))*at);
                float star=max(0.,1.-length(at))*(.016/(p.x*p.y*3.+.012)*.55+.8*exp(-dot(at,at)*42.));
                gl_FragColor=vec4(mix(vec3(1.,.97,.82),vec3(.55,.70,1.),night)*min(1.6,star)*beat*mix(1.,.55,night),1.);
                #include <colorspace_fragment>
            }`,
        transparent: true, depthWrite: false, blending: T.AdditiveBlending,
    })];
    star[0].boundingSphere ??= new T.Sphere(new T.Vector3(), 1.2);
    const mesh = new T.Mesh(...star);
    mesh.renderOrder = 7;
    mesh.raycast = () => {};
    return mesh;
}
export const shine = (dt, dark) => { seconds.value = (seconds.value + dt) % 2900; night.value = dark; };

export function washedUp({ heightAt, levels, put }, name, tile, way = null) {
    const tx = tile % 180, tz = floor(tile / 180), model = put(shoreShape(name)), finer = levels(model), long = way === null ? .10 : .82;
    model.rotation.order = 'YXZ';
    model.rotation.y = way === null ? sin(tile) * .9 + (name === 'bottle' ? .4 : 0) : atan2(cos(way * PI / 4), sin(way * PI / 4));
    // It rests on the beach over its whole length.
    const { y: heading } = model.rotation, fx = sin(heading), fz = cos(heading), side = way === null ? .10 : .35;
    const fore = heightAt(tx + fx * long, tz + fz * long), aft = heightAt(tx - fx * long, tz - fz * long), left = heightAt(tx + fz * side, tz - fx * side), right = heightAt(tx - fz * side, tz + fx * side);
    model.position.set(tx * TILE, max(heightAt(tx, tz), (fore + aft) / 2), tz * TILE);
    model.rotation.x = -atan2(fore - aft, 2 * long * TILE);
    model.rotation.z = atan2(left - right, 2 * side * TILE);
    if (name === 'canoe0') { model.position.y -= .10; model.rotation.z += .13; }
    if (name === 'canoe1') { model.position.y -= .015; model.rotation.z -= .02; }
    const heaped = name.startsWith('flotsam');
    if (heaped) model.scale.setScalar(1.45);
    if (name === 'bottle' || heaped) { const light = glint(); light.position.set(-.10, .28, .22); model.add(light); }
    return { model, tx, tz, animate: (dt, away) => finer(away) };
}
