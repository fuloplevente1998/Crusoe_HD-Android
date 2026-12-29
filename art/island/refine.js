import * as T from 'three';
import { finishShader } from './attire.js';
import { threads } from './outfit.js';

// Load-time refinements of the exported low-poly kit. Nothing here changes
// the native layout, picking tiles or animation clips: only how surfaces bend
// and how their normals catch the light.

// Exact position classes. The GLB splits vertices wherever the paint changes.
function weld(position) {
    const ids = new Int32Array(position.count);
    const seen = new Map();
    for (let i = 0; i < position.count; i++) {
        const key = `${position.getX(i)},${position.getY(i)},${position.getZ(i)}`;
        let id = seen.get(key);
        if (id === undefined) seen.set(key, id = seen.size);
        ids[i] = id;
    }
    return { ids, count: seen.size };
}

function faces(geometry) {
    const index = geometry.index;
    return index ? index.array : Uint32Array.from({ length: geometry.attributes.position.count }, (_, i) => i);
}

// Area-weighted normals shared across paint seams. A face only contributes to
// a corner when it bends less than the crease angle away from that corner's own
// faces, so the cuffs, belt and sharp folds keep a clean edge.
export function smoothNormals(geometry, creaseDegrees = 70) {
    const { position } = geometry.attributes;
    const tris = faces(geometry);
    const { ids, count } = weld(position);
    const faceNormals = new Float32Array(tris.length);
    const a = new T.Vector3(), b = new T.Vector3(), c = new T.Vector3();
    const ring = Array.from({ length: count }, () => []);
    const own = new Float32Array(position.count * 3);
    for (let f = 0; f < tris.length; f += 3) {
        a.fromBufferAttribute(position, tris[f]);
        b.fromBufferAttribute(position, tris[f + 1]);
        c.fromBufferAttribute(position, tris[f + 2]);
        c.sub(b);
        a.sub(b);
        c.cross(a); // length = twice the area
        c.toArray(faceNormals, f);
        for (let k = 0; k < 3; k++) {
            const v = tris[f + k];
            ring[ids[v]].push(f);
            own[3 * v] += c.x;
            own[3 * v + 1] += c.y;
            own[3 * v + 2] += c.z;
        }
    }
    const limit = Math.cos(T.MathUtils.degToRad(creaseDegrees));
    const normals = new Float32Array(position.count * 3);
    const reference = new T.Vector3(), face = new T.Vector3(), sum = new T.Vector3();
    for (let v = 0; v < position.count; v++) {
        reference.fromArray(own, 3 * v);
        if (reference.lengthSq() === 0) continue;
        reference.normalize();
        sum.set(0, 0, 0);
        for (const f of ring[ids[v]]) {
            face.fromArray(faceNormals, f);
            const length = face.length();
            if (!length || face.dot(reference) / length < limit) continue;
            sum.add(face);
        }
        if (sum.lengthSq() === 0) sum.copy(reference);
        sum.normalize().toArray(normals, 3 * v);
    }
    // Unreferenced vertices keep their exported normal.
    const old = geometry.attributes.normal;
    for (let v = 0; v < position.count; v++) {
        if (normals[3 * v] || normals[3 * v + 1] || normals[3 * v + 2]) continue;
        if (old) {
            normals[3 * v] = old.getX(v);
            normals[3 * v + 1] = old.getY(v);
            normals[3 * v + 2] = old.getZ(v);
        } else normals[3 * v + 1] = 1;
    }
    geometry.setAttribute('normal', new T.BufferAttribute(normals, 3));
    return geometry;
}

// The exporter paints every triangle in one flat tone, which reads as hard
// facets even with smooth normals. Average each corner with the corners of the
// same paint that share its position, so tones blend across the face like a
// gradient. Distinct paints (skin and leather, fur and spots) stay separate.
export function blendPaint(geometry, tolerance = .085) {
    const { position, color } = geometry.attributes;
    if (!color) return geometry;
    const { ids, count } = weld(position);
    const members = Array.from({ length: count }, () => []);
    for (let v = 0; v < position.count; v++) members[ids[v]].push(v);
    const blended = new Float32Array(color.count * 3);
    const own = new T.Color(), other = new T.Color(), sum = new T.Color();
    const similar = (a, b) => {
        const la = a.r + a.g + a.b + 1e-4, lb = b.r + b.g + b.b + 1e-4;
        const ratio = la / lb;
        if (ratio < .62 || ratio > 1.6) return false;
        return Math.abs(a.r / la - b.r / lb) + Math.abs(a.g / la - b.g / lb) + Math.abs(a.b / la - b.b / lb) < tolerance;
    };
    for (let v = 0; v < position.count; v++) {
        own.fromBufferAttribute(color, v);
        sum.setRGB(0, 0, 0);
        let n = 0;
        for (const u of members[ids[v]]) {
            other.fromBufferAttribute(color, u);
            if (u !== v && !similar(own, other)) continue;
            sum.add(other);
            n++;
        }
        sum.multiplyScalar(1 / n).toArray(blended, 3 * v);
    }
    for (let v = 0; v < color.count; v++) {
        color.setXYZ(v, blended[3 * v], blended[3 * v + 1], blended[3 * v + 2]);
    }
    color.needsUpdate = true;
    return geometry;
}

// Fully averaged normals per position class, used only to shape the surface.
function shapeNormals(geometry) {
    const { position } = geometry.attributes;
    const tris = faces(geometry);
    const { ids, count } = weld(position);
    const sums = new Float32Array(count * 3);
    const a = new T.Vector3(), b = new T.Vector3(), c = new T.Vector3();
    for (let f = 0; f < tris.length; f += 3) {
        a.fromBufferAttribute(position, tris[f]);
        b.fromBufferAttribute(position, tris[f + 1]);
        c.fromBufferAttribute(position, tris[f + 2]);
        c.sub(b).cross(a.sub(b));
        for (let k = 0; k < 3; k++) {
            const id = ids[tris[f + k]];
            sums[3 * id] += c.x;
            sums[3 * id + 1] += c.y;
            sums[3 * id + 2] += c.z;
        }
    }
    const normals = new Float32Array(position.count * 3);
    for (let v = 0; v < position.count; v++) {
        const id = ids[v];
        a.fromArray(sums, 3 * id);
        if (a.lengthSq() === 0) a.set(0, 1, 0);
        a.normalize().toArray(normals, 3 * v);
    }
    return normals;
}

// One level of Phong tessellation (Boubekeur & Alexa 2008): each edge gains a
// midpoint pulled toward the tangent planes of its two ends. Unlike Loop
// subdivision the exported vertices stay put, so the silhouette never shrinks
// and the rig, the feet on the ground and the painted seams keep their place.
// Shared edges compute bit-identical midpoints, so split paint seams cannot crack.
export function phongTessellate(geometry, alpha = .62) {
    const position = geometry.attributes.position;
    const tris = faces(geometry);
    const shape = shapeNormals(geometry);
    const names = Object.keys(geometry.attributes).filter(name => name !== 'normal');
    const sources = names.map(name => geometry.attributes[name]);
    const skinIndex = geometry.attributes.skinIndex, skinWeight = geometry.attributes.skinWeight;
    const midpoints = new Map();
    const extra = [];
    let next = position.count;
    const pa = new T.Vector3(), pb = new T.Vector3(), na = new T.Vector3(), nb = new T.Vector3();
    const mid = new T.Vector3(), qa = new T.Vector3(), qb = new T.Vector3();
    function midpoint(i, j) {
        const lo = Math.min(i, j), hi = Math.max(i, j);
        const key = lo * 4294967296 + hi;
        let id = midpoints.get(key);
        if (id !== undefined) return id;
        id = next++;
        midpoints.set(key, id);
        pa.fromBufferAttribute(position, lo);
        pb.fromBufferAttribute(position, hi);
        na.fromArray(shape, 3 * lo);
        nb.fromArray(shape, 3 * hi);
        mid.addVectors(pa, pb).multiplyScalar(.5);
        // Project the straight midpoint onto both tangent planes.
        const da = qa.subVectors(mid, pa).dot(na), db = qb.subVectors(mid, pb).dot(nb);
        qa.copy(mid).addScaledVector(na, -da);
        qb.copy(mid).addScaledVector(nb, -db);
        // Damp the bulge across sharp creases (thin cloth, the bandana knot).
        const bend = T.MathUtils.smoothstep(na.dot(nb), -.2, .5);
        mid.lerp(qa.add(qb).multiplyScalar(.5), alpha * bend);
        extra.push({ lo, hi, x: mid.x, y: mid.y, z: mid.z });
        return id;
    }
    const out = [];
    for (let f = 0; f < tris.length; f += 3) {
        const a = tris[f], b = tris[f + 1], c = tris[f + 2];
        const ab = midpoint(a, b), bc = midpoint(b, c), ca = midpoint(c, a);
        out.push(a, ab, ca, ab, b, bc, ca, bc, c, ab, bc, ca);
    }
    const result = new T.BufferGeometry();
    const total = next;
    names.forEach((name, k) => {
        const source = sources[k];
        const size = source.itemSize;
        const array = new source.array.constructor(total * size);
        array.set(source.array.subarray(0, source.count * size));
        const attribute = new T.BufferAttribute(array, size, source.normalized);
        if (name === 'position') {
            extra.forEach(({ x, y, z }, e) => attribute.setXYZ(position.count + e, x, y, z));
        } else if (name !== 'skinIndex' && name !== 'skinWeight') {
            extra.forEach(({ lo, hi }, e) => {
                for (let s = 0; s < size; s++) {
                    attribute.setComponent(position.count + e, s,
                        .5 * (source.getComponent(lo, s) + source.getComponent(hi, s)));
                }
            });
        }
        result.setAttribute(name, attribute);
    });
    if (skinIndex && skinWeight) {
        const joints = result.attributes.skinIndex, weights = result.attributes.skinWeight;
        const blend = new Map();
        extra.forEach(({ lo, hi }, e) => {
            blend.clear();
            for (const v of [lo, hi]) {
                for (let s = 0; s < 4; s++) {
                    const w = skinWeight.getComponent(v, s);
                    if (w <= 0) continue;
                    const j = skinIndex.getComponent(v, s);
                    blend.set(j, (blend.get(j) ?? 0) + .5 * w);
                }
            }
            const top = [...blend].sort((p, q) => q[1] - p[1]).slice(0, 4);
            const sum = top.reduce((total, [, w]) => total + w, 0) || 1;
            for (let s = 0; s < 4; s++) {
                joints.setComponent(position.count + e, s, top[s]?.[0] ?? 0);
                weights.setComponent(position.count + e, s, (top[s]?.[1] ?? 0) / sum);
            }
        });
    }
    result.setIndex(out);
    for (const group of geometry.groups) result.addGroup(group.start * 4, group.count * 4, group.materialIndex);
    return result;
}

// Small trims (arm bands, cords, rag tips) sit a few millimetres above the
// skin. Lift them past the rounded surface below so they stay continuous.
function liftTrims(geometry, distance) {
    const { position, normal } = geometry.attributes;
    const tris = faces(geometry);
    const { ids, count } = weld(position);
    const parent = Int32Array.from({ length: count }, (_, i) => i);
    const find = x => {
        while (parent[x] !== x) x = parent[x] = parent[parent[x]];
        return x;
    };
    for (let f = 0; f < tris.length; f += 3) {
        for (let k = 0; k < 3; k++) {
            const a = ids[tris[f + k]], b = ids[tris[f + (k + 1) % 3]];
            parent[find(a)] = find(b);
        }
    }
    const size = new Map();
    for (let f = 0; f < tris.length; f += 3) {
        const root = find(ids[tris[f]]);
        size.set(root, (size.get(root) ?? 0) + 1);
    }
    for (let v = 0; v < position.count; v++) {
        if (size.get(find(ids[v])) > 4 * 26) continue;
        position.setXYZ(v, position.getX(v) + distance * normal.getX(v),
            position.getY(v) + distance * normal.getY(v), position.getZ(v) + distance * normal.getZ(v));
    }
}

function refineSkinned(mesh, crease) {
    const old = mesh.geometry;
    const geometry = phongTessellate(blendPaint(old));
    smoothNormals(geometry, crease);
    liftTrims(geometry, .011);
    geometry.computeBoundingBox();
    geometry.computeBoundingSphere();
    mesh.geometry = geometry;
    old.dispose();
}

// Robinson: round the limbs, face and hair once at load. About 4x the
// triangles of a single skinned character (roughly 21k), drawn a handful of times.
export function refineCastaway(hero) {
    hero.traverse(part => {
        if (part.isSkinnedMesh) refineSkinned(part, part.name === 'Bandana' ? 50 : 68);
    });
}

// The rim of sky on his outline, by how far a place looks away from the eye. On Friday it stays as wide as it was; Robinson's
// comes from above only and his outline is drawn darker, like the ink around a painted figure: a pale line all round made him clay.
// The native engine has the same in thing.mat.
const skyRim = `
                    #ifdef PALE_RIM
                    totalEmissiveRadiance += (vec3(.44,.49,.51) + .63*diffuseColor.rgb) * rim * (made==12 ? .16 : .42) * dayTone;
                    #else
                    float above = saturate(.25 + .75*dot(normal, (viewMatrix*vec4(0.,1.,0.,0.)).xyz));
                    totalEmissiveRadiance += (vec3(.30,.32,.33) + .63*diffuseColor.rgb) * rim * above * .20 * dayTone;
                    diffuseColor.rgb *= 1. - .55*rim*(1. - .5*above);
                    #endif`;

// The light of the sky here knows only up and down (world.js), so in the shade, in the rain and at night a muscle beside a
// muscle looked flat. On Robinson it comes over the left shoulder of whoever looks at him, and leaves the far side darker.
// The same in thing.mat.
const modelling = `
                    float form = smoothstep(-.25, 1., dot(normal, vec3(-.52,.62,.59)));
                    bool bareSkin = made==0 || made==21;
                    #ifdef PALE_RIM
                    // Friday: more softly, and on his skin only.
                    form = bareSkin ? mix(.62, 1.24, form) : 1.;
                    #else
                    form = mix(.40, 1.32, form);
                    #endif
                    if (made==21) form = mix(1., form, .15); // his face stays open
                    reflectedLight.indirectDiffuse *= form;
                    reflectedLight.directDiffuse *= mix(1., form, .4);
                    // The brightest places stay skin, not oil.
                    if (bareSkin) reflectedLight.directDiffuse *= 1. - .20*saturate(dot(normal, directionalLights[0].direction));
                    // The warm light of the sand with it.
                    totalEmissiveRadiance += diffuseColor.rgb*vec3(.24,.18,.13)*dayTone*(form - 1.);`;

// The rounded surface is lit with smooth normals, but the shadow map still sees
// the low-poly hull and printed every facet back onto the skin. Cast from a
// slightly inset body instead; the ground shadow keeps its size to within a
// shadow texel.
export function dressCastaway(hero, tone, trail) {
    const inset = new T.MeshDepthMaterial({ depthPacking: T.RGBADepthPacking });
    inset.onBeforeCompile = shader => {
        shader.vertexShader = shader.vertexShader.replace('#include <begin_vertex>',
            '#include <begin_vertex>\ntransformed -= normal * .042;');
    };
    let skin;
    hero.traverse(part => {
        if (!part.isSkinnedMesh) return;
        threads(part.geometry);
        part.customDepthMaterial = inset;
        if (!skin) {
            skin = part.material.clone();
            skin.userData = { ...skin.userData, paint: 2 };
            skin.onBeforeCompile = shader => {
                finishShader(shader);
                shader.uniforms.dayTone = tone;
                if (trail) {
                    Object.assign(shader.uniforms, trail.uniforms);
                    shader.vertexShader = trail.vertex(shader.vertexShader);
                }
                shader.fragmentShader = 'uniform vec3 dayTone;\n' + shader.fragmentShader.replace(
                    '#include <emissivemap_fragment>', `#include <emissivemap_fragment>
                    float facing = saturate(dot(normal, normalize(vViewPosition)));
                    float rim = (1. - facing) * (1. - facing);
                    // Warm reflected sand on the figure, including under the canopy.
                    totalEmissiveRadiance += diffuseColor.rgb * vec3(.24,.18,.13) * dayTone;
                    ${skyRim}`)
                    .replace('#include <lights_fragment_end>', '#include <lights_fragment_end>' + modelling);
            };
        }
        part.material = skin;
    });
    return skin;
}
