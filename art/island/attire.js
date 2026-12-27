import * as T from 'three';
import { craftPaint, craftVertex } from './craft.js';
import { relief } from './glint.js';
import { noise } from './landscape.js';
import { quality } from './quality.js';

// Small sculpted trims for Robinson, built at load in castaway.py's Blender
// coordinates (x right, -y forward, z up) and bound rigidly to the exported
// skeleton. All of them share the character material and one draw call.
// Index order is [bare chest | always | bare feet], so the native wardrobe can
// hide what a shirt or boots would cover with a single draw range.

const BONES = ['Hips', 'Chest', 'Head', 'ArmL', 'ForearmL', 'ArmR', 'ForearmR',
    'ThighL', 'ShinL', 'FootL', 'ThighR', 'ShinR', 'FootR'];
const SKIN = 0xc97643;

// Face and Bandana were exported at 85 % around the neck.
const headScale = ([x, y, z]) => [x * .85, y * .85, 1.623 + (z - 1.623) * .85];

// finish: [gloss, metal]. Gloss lowers roughness; metal tints the highlight.
function builder() {
    const parts = { chest: [], always: [], feet: [] };
    let section = 'always', bone = 'Hips', head = false;
    const position = [], color = [], finish = [], joint = [];
    const shade = new T.Color();
    function vertex(p, hex, tone, gloss) {
        const [x, y, z] = head ? headScale(p) : p;
        position.push(x, z, -y);
        shade.setHex(hex).multiplyScalar(tone);
        color.push(shade.r, shade.g, shade.b);
        finish.push(gloss[0], gloss[1]);
        joint.push(BONES.indexOf(bone));
        return position.length / 3 - 1;
    }
    const tri = (a, b, c) => parts[section].push(a, b, c);
    const api = {
        set(options) {
            ({ section = section, bone = bone, head = head } = options);
            return api;
        },
        // Ellipsoid, optionally kept only above a height (a cap) and turned about z.
        ball(center, radii, hex, { cap = -1, turn = 0, sides = 10, rings = 7, gloss = [0, 0], shadeTop = 0 } = {}) {
            const [rx, ry, rz] = typeof radii === 'number' ? [radii, radii, radii] : radii;
            const c = Math.cos(turn), s = Math.sin(turn);
            const top = Math.acos(1), bottom = Math.acos(Math.max(-1, Math.min(1, cap)));
            const first = position.length / 3;
            for (let j = 0; j <= rings; j++) {
                const polar = top + (bottom - top) * j / rings;
                for (let k = 0; k <= sides; k++) {
                    const a = k * 2 * Math.PI / sides;
                    const lx = rx * Math.sin(polar) * Math.cos(a), ly = ry * Math.sin(polar) * Math.sin(a);
                    vertex([center[0] + c * lx - s * ly, center[1] + s * lx + c * ly, center[2] + rz * Math.cos(polar)],
                        hex, 1 + shadeTop * (Math.cos(polar) - .3), gloss);
                }
            }
            for (let j = 0; j < rings; j++) {
                for (let k = 0; k < sides; k++) {
                    const a = first + j * (sides + 1) + k, b = a + sides + 1;
                    tri(a, a + 1, b);
                    tri(a + 1, b + 1, b);
                }
            }
            return api;
        },
        // Tapered tube through points; ends are pinched shut by zero radii.
        tube(points, radii, hex, { sides = 6, gloss = [0, 0], tones } = {}) {
            const r = typeof radii === 'number' ? points.map(() => radii) : radii;
            const first = position.length / 3;
            const p = points.map(q => new T.Vector3(...q));
            const along = new T.Vector3(), side = new T.Vector3(), up = new T.Vector3(), ref = new T.Vector3();
            p.forEach((point, i) => {
                along.subVectors(p[Math.min(i + 1, p.length - 1)], p[Math.max(i - 1, 0)]).normalize();
                ref.set(0, 0, 1);
                if (Math.abs(along.z) > .9) ref.set(1, 0, 0);
                side.crossVectors(along, ref).normalize();
                up.crossVectors(side, along);
                for (let k = 0; k <= sides; k++) {
                    const a = k * 2 * Math.PI / sides;
                    const q = point.clone().addScaledVector(side, r[i] * Math.cos(a)).addScaledVector(up, r[i] * Math.sin(a));
                    vertex(q.toArray(), hex, tones?.[i] ?? 1, gloss);
                }
            });
            for (let i = 0; i < p.length - 1; i++) {
                for (let k = 0; k < sides; k++) {
                    const a = first + i * (sides + 1) + k, b = a + sides + 1;
                    tri(a, b, a + 1);
                    tri(a + 1, b, b + 1);
                }
            }
            // Close both ends with a fan so stubby pieces stay solid.
            for (const [i, flip] of [[0, true], [p.length - 1, false]]) {
                const centre = vertex(points[i], hex, tones?.[i] ?? 1, gloss);
                const ring = first + i * (sides + 1);
                for (let k = 0; k < sides; k++) flip ? tri(centre, ring + k + 1, ring + k) : tri(centre, ring + k, ring + k + 1);
            }
            return api;
        },
        // A patch hugging a vertical cylinder (thigh, sheath): angle range in radians from the front (-y).
        wrap(axis, radius, from, to, z0, z1, hex, { border = 0x6f5b42, grid = [6, 5], gloss = [0, 0] } = {}) {
            const [n, m] = grid;
            const first = position.length / 3;
            for (let j = 0; j <= m; j++) {
                const z = z0 + (z1 - z0) * j / m;
                const rr = radius(z);
                for (let k = 0; k <= n; k++) {
                    const a = from + (to - from) * k / n;
                    const edge = !j || j === m || !k || k === n;
                    vertex([axis[0] + rr * Math.sin(a), axis[1] - rr * Math.cos(a), z], edge ? border : hex,
                        edge ? 1 : .96 + .08 * ((j + k) % 2), gloss);
                }
            }
            for (let j = 0; j < m; j++) {
                for (let k = 0; k < n; k++) {
                    const a = first + j * (n + 1) + k, b = a + n + 1;
                    tri(a, b, a + 1);
                    tri(a + 1, b, b + 1);
                }
            }
            return api;
        },
        geometry() {
            const geometry = new T.BufferGeometry();
            const count = position.length / 3;
            geometry.setAttribute('position', new T.Float32BufferAttribute(position, 3));
            geometry.setAttribute('color', new T.Float32BufferAttribute(color, 3));
            geometry.setAttribute('finish', new T.Float32BufferAttribute(finish, 2));
            const skinIndex = new Uint16Array(4 * count), skinWeight = new Float32Array(4 * count);
            for (let i = 0; i < count; i++) {
                skinIndex[4 * i] = joint[i];
                skinWeight[4 * i] = 1;
            }
            geometry.setAttribute('skinIndex', new T.Uint16BufferAttribute(skinIndex, 4));
            geometry.setAttribute('skinWeight', new T.Float32BufferAttribute(skinWeight, 4));
            geometry.setIndex([...parts.chest, ...parts.always, ...parts.feet]);
            geometry.computeVertexNormals();
            geometry.userData.ranges = { chest: parts.chest.length, feet: parts.feet.length };
            return geometry;
        },
    };
    return api;
}

const WET = [1, 0], BRASS = [.85, .9], STONE = [.75, .15], LEATHER = [.35, 0], WOOD = [.2, 0];

function face(b) {
    b.set({ section: 'always', bone: 'Head', head: true });
    for (const s of [-1, 1]) {
        // Heavy upper lids with a dark lash line give the eyes a steady look.
        b.ball([s * .113, -.268, 2.016], [.075, .036, .062], SKIN, { cap: .38, sides: 12, rings: 4, shadeTop: .12 });
        b.tube([[s * .046, -.296, 2.04], [s * .084, -.304, 2.046], [s * .13, -.3, 2.046], [s * .178, -.284, 2.036]],
            [.006, .009, .009, .004], 0x2a1717, { sides: 5 });
        // Lower lid crease and a warm sun-touched cheek.
        b.tube([[s * .07, -.293, 1.969], [s * .113, -.295, 1.962], [s * .16, -.284, 1.968]], [.003, .006, .003], 0xa8552f, { sides: 4 });
        // Nostrils.
        b.ball([s * .025, -.333, 1.901], [.014, .011, .008], 0x5c2419, { sides: 7, rings: 4 });
    }
    // Lower lip under the teeth, and a faded scar across the left cheek.
    b.ball([0, -.296, 1.807], [.052, .02, .016], 0xa8483a, { sides: 10, rings: 5, gloss: [.45, 0] });
    b.tube([[-.235, -.21, 1.995], [-.205, -.245, 1.955], [-.175, -.262, 1.918]], [.002, .007, .002], 0xeaa27c, { sides: 4 });
    // Brow ridge highlight between the eyebrows.
    b.ball([0, -.287, 2.06], [.03, .014, .03], 0xd48452, { sides: 8, rings: 4 });
}

function hands(b) {
    for (const [s, suffix] of [[-1, 'L'], [1, 'R']]) {
        b.set({ section: 'always', bone: 'Forearm' + suffix, head: false });
        // Four curled fingers across the front of each fist, with pale nails on the outer two.
        for (let i = 0; i < 4; i++) {
            const z = .9 - i * .033;
            b.tube([[s * .42, -.19 + .004 * i, z], [s * .462, -.2 + .004 * i, z - .006], [s * .497, -.18 + .004 * i, z - .01]],
                [.017, .02, .016], SKIN, { sides: 7, tones: [1.02, .97, .9] });
        }
        b.ball([s * .401, -.226, .872], [.017, .012, .02], 0xf0b897, { sides: 6, rings: 4, gloss: [.5, 0] });
        // Knuckle ridge and a cord wrapped twice around the wrist band.
        b.tube([[s * .432, -.17, .91], [s * .5, -.15, .895]], .02, 0xd88a55, { sides: 6 });
        for (const z of [.962, .935]) {
            const ring = [];
            for (let k = 0; k <= 12; k++) {
                const a = k * Math.PI / 6;
                ring.push([s * .451 + .088 * Math.cos(a), -.095 + .088 * Math.sin(a), z + .006 * Math.sin(2 * a)]);
            }
            b.tube(ring, .009, 0xc9a77a, { sides: 4 });
        }
    }
}

function belt(b) {
    b.set({ section: 'always', bone: 'Hips', head: false });
    // A knife on the left hip, outside the swing of the thigh.
    b.tube([[-.292, .05, .955], [-.305, .055, .86], [-.318, .065, .76], [-.322, .07, .715]],
        [.046, .043, .032, .008], 0x6b3a24, { sides: 7, gloss: LEATHER, tones: [1.1, 1, .9, .8] });
    b.tube([[-.288, .05, .955], [-.29, .047, .975]], .05, 0x3b2220, { sides: 7 });
    b.tube([[-.288, .047, .975], [-.287, .044, 1.045]], [.022, .025], 0x7a4f2c, { sides: 7, gloss: WOOD });
    b.ball([-.287, .044, 1.06], .027, 0xf5b640, { sides: 8, rings: 5, gloss: BRASS });
    b.tube([[-.3, .055, .9], [-.302, .057, .88]], .052, 0xf5b640, { sides: 7, gloss: BRASS });
    // A sailcloth patch with darker stitching on the right thigh.
    b.set({ bone: 'ThighR' });
    b.wrap([.137, -.004, 0], z => .133 + .145 * (.8 - z) / .5 + .014, -.05, .85, .72, .85, 0xb9a27a, { border: 0x5e4a33 });
}

function bareChest(b, sculpted) {
    b.set({ section: 'chest', bone: 'Chest', head: false });
    // Shell, bone and sea-glass beads along the pendant cord.
    const beads = [0xeee0be, 0xb23a2a, 0x1e8f8a, 0xeee0be];
    for (const s of [-1, 1]) {
        const path = [[s * .126, -.094, 1.576], [s * .039, -.211, 1.4]];
        for (let i = 0; i < 4; i++) {
            const t = .3 + i * .18;
            const p = path[0].map((v, k) => v + (path[1][k] - v) * t);
            p[1] -= .012;
            b.ball(p, i % 2 ? .019 : [.016, .014, .024], beads[i], { sides: 7, rings: 5, gloss: i === 2 ? STONE : [.3, 0] });
        }
        // Collarbones.
        if (!sculpted) b.tube([[s * .045, -.132, 1.566], [s * .13, -.128, 1.574], [s * .215, -.108, 1.56]], [.006, .014, .008], 0xd98a54, { sides: 6 });
    }
    if (!sculpted) b.ball([0, -.149, 1.07], [.018, .006, .022], 0x8a4528, { sides: 8, rings: 4 });
}

function bareFeet(b) {
    for (const [s, suffix] of [[-1, 'L'], [1, 'R']]) {
        b.set({ section: 'feet', bone: 'Foot' + suffix, head: false });
        const x = s * .19;
        for (let i = 0; i < 5; i++) {
            b.ball([x + s * (i - 2) * .039, -.236 + .009 * i, .066], [.015, .018, .007], 0xf3c7aa,
                { sides: 7, rings: 4, gloss: [.45, 0] });
        }
        // Ankle knobs.
        for (const side of [-1, 1]) b.ball([x + side * .062, .004, .135], [.02, .026, .024], 0xc4703f, { sides: 7, rings: 5 });
    }
}

// robinson.js models its own face, hands and feet.
export function attireGeometry(sculpted = false) {
    const b = builder();
    bareChest(b, sculpted);
    if (!sculpted) face(b);
    if (!sculpted) hands(b);
    belt(b);
    if (!sculpted) bareFeet(b);
    return b.geometry();
}

// Surface finish of the exported paint, read once from the vertex colours:
// brass glints, the pendant and eyes look wet, leather and skin carry a soft sheen.
export function paintFinish(geometry, name) {
    const { color, position } = geometry.attributes;
    const finish = new Float32Array(color.count * 2);
    const c = new T.Color(), hsl = {};
    for (let i = 0; i < color.count; i++) {
        c.setRGB(color.getX(i), color.getY(i), color.getZ(i), T.LinearSRGBColorSpace).getHSL(hsl, T.SRGBColorSpace);
        let gloss = 0, metal = 0;
        if (hsl.h > .085 && hsl.h < .14 && hsl.s > .8 && hsl.l > .45 && hsl.l < .72) [gloss, metal] = BRASS;
        else if (hsl.h > .44 && hsl.h < .54 && hsl.s > .5) [gloss, metal] = STONE;
        else if (name === 'Face' && position.getY(i) > 1.88 && position.getY(i) < 1.99 && position.getZ(i) > .2
            && (hsl.l > .82 || hsl.l < .2)) [gloss, metal] = WET;
        else if (hsl.h > .03 && hsl.h < .075 && hsl.s > .4 && hsl.l > .45 && hsl.l < .62) gloss = .22;
        else if (hsl.h < .06 && hsl.l < .42 && hsl.l > .18 && hsl.s > .3) gloss = .3;
        finish[2 * i] = gloss;
        finish[2 * i + 1] = metal;
    }
    geometry.setAttribute('finish', new T.BufferAttribute(finish, 2));
}

// Sun and wear painted into the exported colours: a sunburnt nose and
// shoulders, sand on the soles, faded knees. Pure vertex colour, no cost.
export function weather(hero) {
    const c = new T.Color(), hsl = {};
    const burn = new T.Color(0xd8613f), sand = new T.Color(0xe2c08c), fade = new T.Color(0x8fb2c6);
    hero.traverse(part => {
        if (!part.isSkinnedMesh || part.name === 'Trims' || part.geometry.userData.sculpted) return;
        const { color, position } = part.geometry.attributes;
        for (let i = 0; i < color.count; i++) {
            c.setRGB(color.getX(i), color.getY(i), color.getZ(i), T.LinearSRGBColorSpace).getHSL(hsl, T.SRGBColorSpace);
            const x = position.getX(i), y = position.getY(i), z = position.getZ(i);
            const skin = hsl.h > .03 && hsl.h < .075 && hsl.s > .4 && hsl.l > .4 && hsl.l < .66;
            const denim = hsl.h > .53 && hsl.h < .62 && hsl.s > .3;
            let k = 0, target;
            const iris = z > .2 && y > 1.88 && y < 1.99 && Math.abs(x) < .16 && hsl.l < .2;
            if (part.name === 'Face' && (hsl.h > .75 || hsl.h < .01) && hsl.l < .42 && hsl.s < .55 && !iris) {
                // Warm the plum hair to the brown of the locks, combed into streaks.
                const streak = .84 + .16 * Math.sin(Math.atan2(x, z) * 17 + y * 23) + .08 * Math.sin(y * 61 + x * 9);
                c.setHSL(.045, .42, hsl.l * 1.02, T.SRGBColorSpace).multiplyScalar(streak);
                color.setXYZ(i, c.r, c.g, c.b);
                continue;
            }
            if (skin && part.name === 'Face') {
                // Nose tip and cheekbones.
                k = Math.max(Math.exp(-((x / .05) ** 2 + ((y - 1.89) / .05) ** 2)) * .55 * (z > .25),
                    Math.exp(-(((Math.abs(x) - .16) / .06) ** 2 + ((y - 1.88) / .05) ** 2)) * .35 * (z > .1));
                target = burn;
            } else if (skin && y > 1.38) {
                k = .3 * T.MathUtils.smoothstep(y, 1.38, 1.5) * T.MathUtils.smoothstep(Math.abs(x), .2, .32);
                target = burn;
            } else if (skin && y < .12) {
                k = .45 * (1 - y / .12);
                target = sand;
            } else if (denim && y < .62 && y > .44 && z > .02) {
                k = .55 * Math.exp(-(((y - .53) / .05) ** 2)) * T.MathUtils.smoothstep(z, .02, .1);
                target = fade;
            }
            if (k <= 0) continue;
            const t = new T.Color(color.getX(i), color.getY(i), color.getZ(i)).lerp(target, k);
            color.setXYZ(i, t.r, t.g, t.b);
        }
        color.needsUpdate = true;
    });
}

// Bind the trims to Robinson's skeleton. Returns the mesh; its draw range is
// managed by castaway.js lowerWardrobe in the game.
export function addTrims(hero) {
    const beach = hero.getObjectByName('Beach');
    const geometry = attireGeometry(!!beach.geometry.userData.sculpted);
    const trims = new T.SkinnedMesh(geometry, beach.material);
    trims.name = 'Trims';
    trims.castShadow = trims.receiveShadow = true;
    trims.frustumCulled = false;
    beach.parent.add(trims);
    trims.bind(beach.skeleton, beach.bindMatrix);
    return trims;
}

// After refineCastaway, before dressCastaway and the native wardrobe.
export function trimCastaway(hero) {
    weather(hero);
    hero.traverse(part => {
        if (part.isSkinnedMesh) paintFinish(part.geometry, part.name);
    });
    // robinson.js makes all of him; there is nothing left to pin on.
    return hero.getObjectByName('Beach').geometry.userData.sculpted ? null : addTrims(hero);
}

// The skin of the face, by its place in the bind pose (robinson.js): pores,
// freckles, the lines beside and below the eyes, stubble under the cheekbones.
const facePaint = `
            float across=abs(part.x), front=smoothstep(.02,.12,part.z);
            float pores=noise(part.xy*210.+part.z*90.), mottle=noise(part.xy*31.+part.z*17.);
            diffuseColor.rgb*=.955+.09*mottle+closeUp*.10*(pores-.5);
            rise=.05*pores*closeUp;
            // The sun has been at the nose and the cheeks for years.
            float sunned=exp(-pow((part.y-1.905)/.042,2.)-pow(across/.19,4.))*front;
            float freckle=smoothstep(.70,.80,noise(part.xy*88.+7.))*sunned;
            diffuseColor.rgb*=1.-vec3(.20,.34,.42)*freckle*closeUp;
            diffuseColor.rgb=mix(diffuseColor.rgb,diffuseColor.rgb*vec3(1.10,.86,.76),.45*sunned);
            // Crow's feet run out from the corner of the eye.
            vec2 corner=vec2(across-.146,part.y-1.950);
            float ray=atan(corner.y,corner.x), out1=length(corner);
            float feet=pow(.5+.5*cos(ray*11.),10.)*smoothstep(.006,.016,out1)*(1.-smoothstep(.030,.052,out1))*step(0.,corner.x);
            // A soft bag below the eye and the fold from the wing of the nose.
            vec2 eye=vec2((across-.093)/1.12,part.y-1.950);
            float below=smoothstep(.012,-.022,eye.y);
            float bag=exp(-pow((length(eye)-.074)/.0045,2.))*below*front;
            float fold=exp(-pow((across-.052-.62*(1.888-part.y))/.0055,2.))*smoothstep(1.900,1.880,part.y)*smoothstep(1.825,1.850,part.y)*front;
            // Two lines of a frown between the brows, one on the bridge.
            float frown=exp(-pow((across-.017)/.0042,2.))*smoothstep(1.992,2.008,part.y)*(1.-smoothstep(2.030,2.050,part.y))*front;
            float crease=clamp(.75*feet+.62*bag+.70*fold+.60*frown,0.,1.)*smoothstep(.12,.0,reach);
            diffuseColor.rgb*=1.-vec3(.30,.42,.46)*crease;
            rise-=.22*crease;
            // Stubble climbs from the beard to the cheekbone.
            float beard=smoothstep(1.875,1.815,part.y+.10*(across-.13))*smoothstep(.075,.12,across);
            float stubble=beard*(.35+.65*smoothstep(.42,.72,noise(part.xy*vec2(260.,170.))));
            diffuseColor.rgb=mix(diffuseColor.rgb,vec3(.115,.055,.030),.48*stubble);`;

// After craftPaint: his skin and face, and the hair. `bare` is the paint before it.
export const wornPaint = `
        if (made==21) {
            diffuseColor.rgb = bare; rise = 0.; shine = vec2(.03,18.); edge = .05;
            ${facePaint}
        } else if (made==0) { diffuseColor.rgb = bare; rise = 0.; shine = vec2(0.,20.); }
        else if (made==12) rise *= .45;`;

// Shared character shader: per-vertex gloss and metal from the finish attribute.
// Clothes also carry the weave, hide or fur of craft.js; skin stays as painted.
export function finishShader(shader) {
    const raised = quality.name !== 'low';
    shader.vertexShader = 'attribute vec2 finish;\nvarying vec2 vFinish;\n' + craftVertex.head + shader.vertexShader.replace(
        '#include <begin_vertex>', `#include <begin_vertex>\nvFinish = finish;\n${craftVertex.body}`);
    shader.fragmentShader = 'varying vec2 vFinish; varying vec3 part; flat varying float kind;\n' + noise + shader.fragmentShader
        .replace('void main() {', (raised ? relief : '') + 'void main() {')
        .replace('#include <color_fragment>', `#include <color_fragment>
        vec3 bare = diffuseColor.rgb;
        ${craftPaint}
        ${wornPaint}`)
        .replace('#include <normal_fragment_maps>', '#include <normal_fragment_maps>' + (raised ? '\nnormal = embossed(normal,.0075*rise);' : ''))
        .replace('#include <roughnessmap_fragment>', `#include <roughnessmap_fragment>
        roughnessFactor = mix(roughnessFactor, .26, max(vFinish.x, .7*min(1.,shine.x)));`)
        .replace('#include <lights_physical_fragment>', `#include <lights_physical_fragment>
        material.specularColor = mix(material.specularColor, vec3(.045), vFinish.x);
        material.specularColor = mix(material.specularColor, diffuseColor.rgb * .9, vFinish.y);
        material.diffuseColor *= 1. - .45 * vFinish.y;`);
}
