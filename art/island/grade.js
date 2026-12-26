import * as T from 'three';

// A per-pixel colour grade folded into Three's tone-mapping hook: no extra
// render target or full-screen pass, so it costs a few ALU ops per fragment
// on the phone. Linear in, linear out (the sRGB encode follows).
//  - a soft shoulder keeps sunlit sand, foam and canvas from clipping flat;
//  - shadows lean teal and light leans warm, the usual tropical split tone;
//  - the greens of leaves and grass are calmed toward olive;
//  - a little extra saturation in the mid-tones, never in the highlights.
export const grade = /* glsl */ `
vec3 calmGreen( vec3 c ) {
    float leafy = smoothstep(.02, .30, 1. - c.r / max(c.g, .001)) * smoothstep(.12, .55, 1. - c.b / max(c.g, .001));
    return mix(c, mix(vec3(dot(c, vec3(.2126, .7152, .0722))), c, .80) * vec3(1.09, .965, .92), leafy);
}
vec3 CustomToneMapping( vec3 color ) {
    color *= 1.16 * toneMappingExposure;
    // Identity below the knee, then an exponential roll-off into white.
    const float knee = .72;
    vec3 over = max(color - knee, 0.);
    color = min(color, knee) + (1. - knee) * (1. - exp(-over / (1. - knee)));
    float luma = dot(color, vec3(.2126, .7152, .0722));
    float mid = smoothstep(.0, .35, luma) * (1. - smoothstep(.55, .95, luma));
    color = max(mix(vec3(luma), color, 1.11 + .1 * mid), 0.);
    // Leaves and lawns reflect far less pure green than the paint box holds:
    // calm the greens toward olive. Sand, water and cloth are not green.
    color = calmGreen(color);
    vec3 shade = vec3(.90, 1., 1.08), sun = vec3(1.05, 1., .93);
    color *= mix(shade, sun, smoothstep(.04, .5, luma));
    // Deepen the low end slightly for contrast without crushing it.
    color *= mix(.86, 1., smoothstep(.0, .22, luma));
    return color;
}`;

let installed = false;
export function gradeRenderer(renderer, exposure = 1) {
    if (!installed) {
        T.ShaderChunk.tonemapping_pars_fragment = T.ShaderChunk.tonemapping_pars_fragment.replace(
            'vec3 CustomToneMapping( vec3 color ) { return color; }', grade);
        installed = true;
    }
    renderer.toneMapping = T.CustomToneMapping;
    renderer.toneMappingExposure = exposure;
}
