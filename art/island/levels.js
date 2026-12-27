import * as T from 'three';
import { cameraTravel } from './terrain-window.js';

// Plants and boulders have up to three models: the full one, one with the same
// leaves on fewer triangles, and the one of the horizon. Which one shows follows
// from its size on the screen, in pixels to a world unit. Around a limit the two
// models share the pixels between them, so one turns into the other unseen.
export const BAND = 1.18;
const SLACK = 1.04;
// The camera goes on a little before world.js chooses again (rounds.js). A plant at this
// distance can grow or shrink by so much until then.
export const slackAt = depth => SLACK * Math.min(2, depth / Math.max(.1, depth - cameraTravel));

// The share of the simpler model at this size: 0 well above the limit, 1 below it.
export const share = (seen, limit) => T.MathUtils.clamp((limit * BAND - seen) / (limit * (BAND - 1)), 0, 1);

// `limits` are the sizes where the second and the third model take over. Bits of the
// answer: 1 the full model shows, 2 the second, 4 the third.
export function levelsAt(seen, [first, second = 0], slack = SLACK) {
    return (seen * slack > first ? 1 : 0) | (seen < first * BAND * slack && seen * slack > second ? 2 : 0)
        | (second > 0 && seen < second * BAND * slack ? 4 : 0);
}

// `below` is the limit under which this model shows, `above` the one it gives way at.
export function markLevel(geometry, below = 0, above = 0) {
    const count = geometry.attributes.position.count, swap = new Uint8Array(2 * count);
    for (let i = 0; i < count; i++) { swap[2 * i] = below; swap[2 * i + 1] = above; }
    geometry.setAttribute('swap', new T.BufferAttribute(swap, 2));
}

// `unit` holds the pixels to a world unit at distance 1.
export function swapLevels(shader, unit) {
    shader.uniforms.unit = unit;
    shader.vertexShader = `attribute vec2 swap; uniform float unit; flat varying vec2 shown;
        float shareAt(float seen, float limit) { return clamp((limit*${BAND.toFixed(2)}-seen)/(limit*${(BAND - 1).toFixed(2)}),0.,1.); }\n` +
        shader.vertexShader.replace('#include <begin_vertex>', `#include <begin_vertex>
        #ifdef USE_INSTANCING
            float seen = unit*length(instanceMatrix[1].xyz)/distance(instanceMatrix[3].xyz,cameraPosition);
            shown = vec2(swap.y > 0. ? shareAt(seen,swap.y) : 0., swap.x > 0. ? shareAt(seen,swap.x) : 1.1);
            // Nothing of it is left: no triangle has to be filled.
            if (shown.x >= shown.y) transformed = vec3(0.);
        #else
            shown = vec2(0.,1.1);
        #endif`);
    shader.fragmentShader = 'flat varying vec2 shown;\n' + shader.fragmentShader.replace('#include <color_fragment>', `
        float turn = fract(52.982*fract(dot(gl_FragCoord.xy,vec2(.06711,.00584))));
        if (turn < shown.x || turn >= shown.y) discard;
        #include <color_fragment>`);
}
