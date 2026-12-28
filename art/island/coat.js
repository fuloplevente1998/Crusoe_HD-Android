import { noise } from './landscape.js';

// Painted detail for the wildlife of beasts.js: fur strands, rosettes, scales,
// shell, feathers and shark skin, drawn in the rest-pose model space so they
// ride the morph-target gait. `grain.w` names what a part is made of. Each
// species keeps its own mesh and draw call; all share one program.
// The pattern also returns a height, which tilts the shading normal (raised
// scales and plates, sunken seams), and each kind gets its own surface:
// a soft rim on fur and feathers, a wet glint on scales, shell and shark skin.
const kinds = {
    goat: 0, jaguar: 1, peccary: 2, porcupine: 2, gator: 3, iguana: 3, snake: 8, boa: 8,
    turtle: 4, toucan: 5, parrot: 5, ibis: 5, gull: 5, pelican: 5, crab: 6, shark: 7,
};
export const coatKind = name => kinds[name] ?? -1;

export const pattern = /* glsl */ `
vec2 cellPoint(vec2 cell) {
    return vec2(hash(cell), hash(cell + 17.3));
}
// Distance to the nearest scattered point and to the border with the next one.
vec2 cells(vec2 p) {
    vec2 base = floor(p), f = fract(p);
    float first = 8., second = 8.;
    for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) {
        vec2 o = vec2(i, j);
        float d = length(o + cellPoint(base + o) * .8 + .1 - f);
        if (d < first) { second = first; first = d; } else if (d < second) second = d;
    }
    return vec2(first, second - first);
}
// Fur strokes: fine across the lie of the hair, a few hand-widths long.
float strands(vec3 p, vec3 lie) {
    vec3 across = normalize(cross(lie, vec3(.31, .22, .92)));
    float a = dot(p, across), b = dot(p, cross(lie, across)), along = dot(p, lie);
    return .6 * noise(vec2(a * 74. + b * 41., along * 9. + b * 6.)) + .4 * noise(vec2(a * 150. - b * 90., along * 17.));
}
// Overlapping rounded plates, two rows deep: x = distance from the edge of the
// plate on top, y = its own shade. Used for feathers and for reptile scales.
vec2 shingles(vec2 q, float reach) {
    float row = floor(q.y);
    for (float k = 1.; k > -1.5; k--) {
        vec2 cell = vec2(q.x + .5 * mod(row + k, 2.), row + k);
        vec2 d = vec2(fract(cell.x) - .5, q.y - cell.y - .5);
        float r = length(d * vec2(1., d.y < 0. ? .72 : 1.4));
        if (r < reach) return vec2(reach - r, hash(vec2(floor(cell.x), cell.y)));
    }
    return vec2(0., .5);
}
vec3 paintCoat(vec3 color, vec4 q, float kind, float closeUp, out float height) {
    vec3 p = q.xyz;
    height = 0.;
    // Eyes, claws, bills and horns keep the clean paint of the model.
    bool pelt = q.w > 11.5, shell = q.w > 6.5 && q.w < 7.5, scaly = q.w > 7.5 && q.w < 8.5;
    if (!pelt && !scaly && !(shell && (kind == 4. || kind == 6.))) return color;
    float broad = kind > 7.5 ? .5 : noise(p.zy * 6. + p.x * 3.);
    color *= .93 + .14 * broad;
    if (kind < 2.5) {
        vec3 lie = normalize(vec3(p.x * 1.2, -.35 - .5 * smoothstep(.5, .1, p.y), -.8));
        float strand = strands(p, lie);
        color *= 1. + closeUp * (.18 * strand - .09);
        height = .45 * strand;
        if (kind > .5 && kind < 1.5 && color.r > .3) {
            // Rosettes wrap round the trunk; legs, neck and belly carry solid dots.
            float flank = (1. - smoothstep(.24, .36, p.z)) * smoothstep(-.52, -.44, p.z) * smoothstep(.36, .46, p.y);
            float around = .2 * atan(p.x, p.y - .5);
            vec2 r = cells(vec2(p.z * 9.5, around * 11.));
            float size = .33 + .09 * noise(p.zy * 9.);
            float ring = smoothstep(size - .19, size - .14, r.x) * (1. - smoothstep(size, size + .05, r.x));
            ring *= smoothstep(.26, .34, noise(vec2(p.z * 30., around * 34.)) + .10);
            color = mix(color, color * vec3(.88, .62, .34), flank * (1. - smoothstep(size - .18, size - .06, r.x)) * .8);
            vec2 d = cells(vec2(p.z * 17. + p.x * 9., p.y * 17.));
            float dots = (1. - smoothstep(.17, .23, d.x)) * (1. - smoothstep(.40, .46, p.z)) * smoothstep(.06, .12, p.y);
            color = mix(color, vec3(.035, .022, .016), mix(dots, ring, flank) * .93);
        } else if (kind > 1.5) {
            color *= .86 + .28 * strand;
        }
    } else if (kind < 3.5) {
        // Small scales on the flanks, broad belly plates, larger keeled ones on top.
        vec2 s = shingles(vec2((p.y + abs(p.x) * .8) * 24., -p.z * 24.), .74);
        float edge = 1. - smoothstep(.0, .16, s.x);
        color *= (.86 + .28 * s.y) * (1. - closeUp * .42 * edge);
        height = closeUp * smoothstep(.0, .3, s.x);
    } else if (kind < 4.5) {
        if (shell) {
            // Plates: one in the middle, six round it, twelve half plates at the edge, with dark seams; rays on the rim.
            vec2 g = p.xz / vec2(.40, .47);
            float a = atan(g.x, g.y) / 6.2831853, first = length(g), second = 9.;
            for (int j = 0; j < 4; j++) {
                float n = j < 2 ? 6. : 12., f = j < 2 ? 0. : .5, k = (floor(a * n - f) + float(j - (j / 2) * 2) + f) / n * 6.2831853;
                float d = length(g - (j < 2 ? .62 : 1.12) * vec2(sin(k), cos(k)));
                if (d < first) { second = first; first = d; } else second = min(second, d);
            }
            float dome = smoothstep(.236, .250, p.y), seam = smoothstep(.02, .075, second - first);
            color *= mix(p.y > .20 ? .82 + .30 * smoothstep(-.2, .5, sin(a * 6.2831853 * 26.)) : 1., (1.18 - .42 * smoothstep(.04, .34, first)) * mix(.42, 1., seam), dome);
            height = seam * dome;
        } else {
            // Soft pads on the skin.
            vec2 c = cells(vec2(p.z * 13. + p.x * 3., p.y * 13. + abs(p.x) * 11.));
            float pad = smoothstep(.05, .20, c.y);
            color = mix(color * 1.10, color * .95, pad);
            height = .5 * pad;
        }
    } else if (kind < 5.5) {
        // Soft overlapping feathers; long flight feathers are modelled.
        vec2 s = shingles(vec2(p.x * 13. + p.z * 5., (p.z * .55 - p.y) * 17.), .74);
        float edge = 1. - smoothstep(.0, .20, s.x);
        float barb = noise(vec2(p.x * 90. + p.z * 60., p.y * 22.));
        float loose = closeUp * (1. - smoothstep(.13, .17, abs(p.x)));
        color *= 1. + loose * (.09 * s.y - .03 - .11 * edge) + closeUp * .10 * (barb - .5);
        height = barb * .3;
    } else if (kind < 6.5) {
        // Crab shell: fine speckles and pores.
        float bump = noise(p.xz * 34.);
        color = mix(color, color * vec3(.72, .5, .4), smoothstep(.74, .86, bump) * .3);
        color *= 1. + .2 * smoothstep(.25, .4, p.y);
        height = .3 * bump;
    } else if (kind < 7.5) {
        color *= .92 + .16 * noise(p.zx * 20.);
    } else {
        // Snakes: x runs along the body, y around it with the back at the edges and the belly at 0.
        // A row of dark diamonds lies along the back.
        float back = (.2 - abs(p.y)) * 9. + abs(fract(p.x * 4.4) - .5) * 2.2;
        float patchy = step(abs(p.y), .201) * (1. - smoothstep(1.24, 1.30, back));
        color *= mix(vec3(1.), vec3(.32, .30, .42) * (1. + .30 * (1. - smoothstep(.88, .94, back))), patchy);
        vec2 s = shingles(vec2(p.y * 46., -p.x * 14.), .74);
        float edge = 1. - smoothstep(.0, .16, s.x);
        color *= (.86 + .28 * s.y) * (1. - closeUp * .45 * edge);
        height = closeUp * smoothstep(.0, .3, s.x);
    }
    return color;
}
// Bump the shading normal by the screen-space slope of the painted height.
vec3 coatNormal(vec3 normal, vec3 surface, float height, float amount, float facing) {
    vec3 sx = dFdx(surface), sy = dFdy(surface);
    vec3 r1 = cross(sy, normal), r2 = cross(normal, sx);
    float det = dot(sx, r1) * facing;
    vec3 grad = sign(det) * (dFdx(height) * r1 + dFdy(height) * r2);
    // No tilt where the height jumps within a pixel: it would sparkle.
    amount *= 1. - smoothstep(.15, .45, fwidth(height));
    return normalize(abs(det) * normal - amount * grad);
}
`;

// Strength of the bump, the rim (fur and feathers) and the wet glint per kind:
// goat, jaguar, bristles, scales, turtle, feathers, crab, shark, snakes.
export const surface = /* glsl */ `
const float coatBump[9] = float[9](.0030, .0026, .0034, .0045, .0040, .0016, .0040, .0, .0040);
const float coatRim[9] = float[9](.42, .42, .3, 0., 0., .3, 0., 0., 0.);
const float coatGlint[9] = float[9](0., 0., 0., .16, .12, 0., .35, .3, .22);
`;

// One coat material per base material and species, created on demand.
export function coats() {
    const made = new Map();
    function get(base, name) {
        const kind = coatKind(name);
        if (kind < 0) return base;
        const key = base.uuid + name;
        if (made.has(key)) return made.get(key);
        const material = base.clone();
        material.userData = { ...base.userData, paint: 8 + kind };
        const inner = base.onBeforeCompile;
        material.onBeforeCompile = (shader, renderer) => {
            inner.call(material, shader, renderer);
            shader.uniforms.coat = { value: kind };
            shader.vertexShader = 'attribute vec4 grain; uniform float coat; varying vec4 coatPos;\n' + shader.vertexShader.replace(
                '#include <begin_vertex>', '#include <begin_vertex>\ncoatPos = vec4(coat > 7.5 ? grain.xyz : position, grain.w);');
            shader.fragmentShader = 'uniform float coat; varying vec4 coatPos;\n' + noise + pattern + surface +
                shader.fragmentShader.replace('#include <color_fragment>', `#include <color_fragment>
                int coatIndex = int(coat + .5);
                float coatDetail = 1. - smoothstep(.012, .05, length(fwidth(coatPos.xyz)));
                float coatHeight;
                diffuseColor.rgb = paintCoat(diffuseColor.rgb, coatPos, coat, coatDetail, coatHeight);`
                ).replace('#include <normal_fragment_maps>', `#include <normal_fragment_maps>
                vec3 coatSmooth = normal;
                normal = coatNormal(normal, -vViewPosition, coatHeight, coatBump[coatIndex] * coatDetail, faceDirection);`
                ).replace('#include <emissivemap_fragment>', `#include <emissivemap_fragment>
                #if NUM_DIR_LIGHTS > 0
                {
                    // Lit by the sun (or moon) colour, so dusk and night follow on their own.
                    vec3 eye = normalize(vViewPosition);
                    vec3 sun = directionalLights[0].direction;
                    vec3 light = directionalLights[0].color;
                    float facing = saturate(dot(normal, eye));
                    float lit = saturate(dot(normal, sun) + .35);
                    totalEmissiveRadiance += diffuseColor.rgb * light * coatRim[coatIndex] * pow(1. - facing, 2.6) * lit;
                    // A broad wet sheen from the smooth body, only nudged by the scales
                    // (the bumped normal alone turns it into glitter).
                    vec3 sheen = normalize(mix(coatSmooth, normal, .3));
                    float glint = pow(saturate(dot(sheen, normalize(sun + eye))), 24.);
                    totalEmissiveRadiance += light * (coatPos.w > 10.5 && coatPos.w < 11.5 ? .9 : coatGlint[coatIndex]) * glint * saturate(dot(sheen, sun) * 4.);
                }
                #endif`);
        };
        // Same code for every species; the base decides the rest of the program.
        material.customProgramCacheKey = () => 'coat|' + base.customProgramCacheKey();
        made.set(key, material);
        return material;
    }
    return { get, dispose: () => made.forEach(material => material.dispose()) };
}
