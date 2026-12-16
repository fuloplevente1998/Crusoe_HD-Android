import { noise } from './landscape.js';

// Painted detail for the wildlife: fur strands, rosettes, bristles, scales,
// shell plates, feathers and shark skin, drawn in the rest-pose model space
// so they ride the morph-target gait. Each species keeps its own mesh and
// draw call; only the material differs, and all species share one program.
// The pattern also returns a height, which tilts the shading normal (raised
// scales and plates, sunken seams), and each kind gets its own surface:
// a soft rim on fur and feathers, a wet glint on scales, shell and shark skin.
const kinds = {
    goat: 0, jaguar: 1, peccary: 2, porcupine: 2, gator: 3, iguana: 3, snake: 3, boa: 3,
    turtle: 4, toucan: 5, parrot: 5, ibis: 5, gull: 5, pelican: 5, crab: 6, shark: 7,
};
export const coatKind = name => kinds[name] ?? -1;

const pattern = /* glsl */ `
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
vec3 paintCoat(vec3 color, vec3 p, float kind, float closeUp, out float height) {
    float broad = noise(p.zy * 6. + p.x * 3.);
    color *= .92 + .16 * broad;
    height = 0.;
    if (kind < 2.5) {
        // Fur lies back along the body: long streaks in z, fine across.
        float strand = noise(vec2(p.x * 40. + p.y * 46., p.z * 7. + p.y * 3.));
        color *= 1. + closeUp * (.3 * strand - .15);
        height = strand * .5;
        if (kind > .5 && kind < 1.5 && color.r > .3 && color.r > 1.6 * color.b) {
            // Jaguar rosettes on the flanks and back: small broken rings around a
            // deeper tawny centre, between the large painted spots of the model.
            // Head and legs carry small solid dots instead (rings there read as a second face).
            float flank = (1. - smoothstep(.28, .4, p.z)) * smoothstep(.3, .42, p.y);
            vec2 r = cells(vec2(p.z * 13., p.y * 13. + p.x * 5.));
            float ring = smoothstep(.17, .24, r.x) * (1. - smoothstep(.3, .38, r.x));
            ring *= smoothstep(.35, .65, noise(p.zy * 34.) + .25);
            vec2 d = cells(vec2(p.z * 22. + p.x * 9., p.y * 22.));
            float spot = 1. - smoothstep(.1, .16, d.x);
            color = mix(color, color * vec3(.88, .66, .44), flank * (1. - smoothstep(.1, .24, r.x)));
            color = mix(color, vec3(.09, .06, .04), mix(spot * .6 * closeUp, ring * .7, flank));
        }
        if (kind > 1.5) {
            // Peccary and porcupine: fine coarse bristles, a few pale tips on the
            // back behind the head (on the face they read as scratches).
            float quill = noise(vec2(p.x * 64. + p.y * 52., p.z * 11.));
            color *= .8 + .3 * quill;
            float back = smoothstep(.4, .7, p.y) * (1. - smoothstep(.2, .45, p.z));
            color = mix(color, vec3(.8, .74, .6), closeUp * .3 * smoothstep(.7, .9, quill) * back);
            height = quill;
        }
    } else if (kind < 3.5) {
        // Scales in rows along the body, larger and ridged along the back.
        vec2 grid = vec2(p.z * 26., (p.y + abs(p.x)) * 26.);
        grid.x += .5 * mod(floor(grid.y), 2.);
        vec2 f = abs(fract(grid) - .5);
        float seam = smoothstep(.36, .5, max(f.x, f.y * 1.1));
        vec2 back = cells(vec2(p.z * 9., p.x * 9.));
        float ridge = smoothstep(.25, .45, p.y);
        float scute = ridge * (1. - smoothstep(.02, .09, back.y));
        color *= 1. - closeUp * .3 * seam - .3 * scute;
        color *= 1. + .18 * smoothstep(.55, .9, noise(grid * .5));
        // Pale belly scales below the flank line.
        color = mix(color, color * vec3(1.25, 1.22, .9), (1. - smoothstep(.06, .16, p.y)) * .5);
        height = (1. - seam) * (1. - ridge) + ridge * smoothstep(.02, .2, back.y) * 1.6;
    } else if (kind < 4.5) {
        // Turtle shell: domed plates with growth rings; the skin below gets fine scales.
        vec2 plate = cells(p.xz * 6.5);
        float shell = smoothstep(.2, .3, p.y);
        float rings = .5 + .5 * sin(plate.x * 38.);
        float suture = smoothstep(.02, .12, plate.y);
        color *= mix(1. - .2 * closeUp * smoothstep(.6, .9, noise(p.xz * 40.)),
                     (.8 + .22 * rings * closeUp) * (.7 + .55 * suture), shell);
        color = mix(color, color * vec3(1.18, 1.05, .7), shell * smoothstep(.55, .8, noise(p.xz * 9.)) * .6);
        height = shell * (1.4 * suture * (1. - .5 * plate.x) + .25 * rings)
            + (1. - shell) * .5 * noise(p.xz * 40.);
    } else if (kind < 5.5) {
        // Feathers overlap in scalloped rows; pale edges and dark shafts.
        // Rows wander a little, so necks and breasts do not read as rings.
        float row = p.y * 19. + 1.3 * noise(p.zx * 7.);
        vec2 q = vec2(p.z * 15. + abs(p.x) * 6. + .5 * floor(row), row);
        vec2 f = fract(q) - vec2(.5, 0.);
        float edge = smoothstep(.38, .5, length(f * vec2(1., .8)));
        float shaft = 1. - smoothstep(.02, .07, abs(f.x));
        // Wings and tails (away from the body axis) carry the strongest pattern.
        float wing = .45 + .55 * smoothstep(.08, .2, abs(p.x));
        color *= 1. + closeUp * wing * (.14 * edge - .1 * shaft * (1. - f.y));
        color *= 1. + .1 * wing * (smoothstep(.0, .6, f.y) - .5);
        // Each feather lies over the next row: thick at its root, thin at the tip.
        height = wing * (1. - f.y) * (1. - edge);
    } else if (kind < 6.5) {
        // Crab shell: speckles, bumps and a wet sheen on top.
        float bump = noise(p.xz * 34.);
        float speck = smoothstep(.7, .84, bump);
        color = mix(color, color * vec3(.6, .3, .2), speck * .7);
        color *= 1. + .25 * smoothstep(.25, .4, p.y);
        height = bump;
    } else {
        // Shark: mottled countershading and five gill slits behind the head.
        float gills = (1. - smoothstep(.01, .03, abs(fract(p.z * 28.) - .5) * .25)) *
            step(.2, p.z) * step(p.z, .38) * smoothstep(.05, .2, abs(p.x)) * (1. - smoothstep(.04, .2, abs(p.y)));
        color *= .9 + .2 * noise(p.zx * 20.);
        color *= 1. - .5 * gills * closeUp;
        height = -gills;
    }
    return color;
}
// Bump the shading normal by the screen-space slope of the painted height.
vec3 coatNormal(vec3 normal, vec3 surface, float height, float amount, float facing) {
    vec3 sx = dFdx(surface), sy = dFdy(surface);
    vec3 r1 = cross(sy, normal), r2 = cross(normal, sx);
    float det = dot(sx, r1) * facing;
    vec3 grad = sign(det) * (dFdx(height) * r1 + dFdy(height) * r2);
    return normalize(abs(det) * normal - amount * grad);
}
`;

// Strength of the bump, the rim (fur and feathers) and the wet glint per kind:
// goat, jaguar, bristles, scales, turtle, feathers, crab, shark.
const surface = /* glsl */ `
const float coatBump[8] = float[8](.008, .008, .006, .007, .008, .01, .006, .005);
const float coatRim[8] = float[8](.42, .42, .3, 0., 0., .3, 0., 0.);
const float coatGlint[8] = float[8](0., 0., 0., .2, .18, 0., .35, .3);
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
        const inner = base.onBeforeCompile;
        material.onBeforeCompile = (shader, renderer) => {
            inner.call(material, shader, renderer);
            shader.uniforms.coat = { value: kind };
            shader.vertexShader = 'varying vec3 coatPos;\n' + shader.vertexShader.replace(
                '#include <begin_vertex>', '#include <begin_vertex>\ncoatPos = position;');
            shader.fragmentShader = 'uniform float coat; varying vec3 coatPos;\n' + noise + pattern + surface +
                shader.fragmentShader.replace('#include <color_fragment>', `#include <color_fragment>
                int coatIndex = int(coat + .5);
                float coatDetail = 1. - smoothstep(.012, .05, length(fwidth(coatPos)));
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
                    totalEmissiveRadiance += light * coatGlint[coatIndex] * glint * saturate(dot(sheen, sun) * 4.);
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
